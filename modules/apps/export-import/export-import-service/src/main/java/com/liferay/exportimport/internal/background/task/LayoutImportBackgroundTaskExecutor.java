/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.background.task;

import com.liferay.exportimport.internal.upload.ImportFileSource;
import com.liferay.exportimport.internal.upload.ImportFileSourceUtil;
import com.liferay.exportimport.kernel.exception.ExportImportIOException;
import com.liferay.exportimport.kernel.model.ExportImportConfiguration;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalService;
import com.liferay.exportimport.kernel.service.ExportImportLocalService;
import com.liferay.exportimport.report.service.ExportImportReportEntryLocalService;
import com.liferay.portal.kernel.backgroundtask.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskExecutor;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskResult;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.exception.SystemException;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.transaction.TransactionInvokerUtil;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.kernel.xml.SAXReaderUtil;
import com.liferay.portal.kernel.zip.ZipReader;

import java.io.File;
import java.io.IOException;
import java.io.Serializable;

import java.util.Map;
import java.util.concurrent.Callable;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Daniel Kocsis
 * @author Akos Thurzo
 */
@Component(
	property = "background.task.executor.class.name=com.liferay.exportimport.internal.background.task.LayoutImportBackgroundTaskExecutor",
	service = BackgroundTaskExecutor.class
)
public class LayoutImportBackgroundTaskExecutor
	extends BaseExportImportBackgroundTaskExecutor {

	public LayoutImportBackgroundTaskExecutor() {
		setBackgroundTaskStatusMessageTranslator(
			new LayoutExportImportBackgroundTaskStatusMessageTranslator());

		// Isolation level guarantees this will be serial in a group

		setIsolationLevel(BackgroundTaskConstants.ISOLATION_LEVEL_GROUP);
	}

	@Override
	public BackgroundTaskExecutor clone() {
		return this;
	}

	@Override
	public BackgroundTaskResult execute(BackgroundTask backgroundTask)
		throws Exception {

		ExportImportConfiguration exportImportConfiguration =
			getExportImportConfiguration(backgroundTask);

		setPhasesTotal(backgroundTask, exportImportConfiguration);

		Map<String, Serializable> taskContextMap =
			backgroundTask.getTaskContextMap();

		for (ImportFileSource importFileSource :
				ImportFileSourceUtil.getImportFileSources(
					backgroundTask, getLocale(backgroundTask))) {

			File file = null;

			try {
				file = FileUtil.createTempFile("lar");

				importFileSource.write(file);

				if (MapUtil.getBoolean(
						taskContextMap, "resolvePrivateLayout")) {

					exportImportConfiguration = _updatePrivateLayout(
						exportImportConfiguration, file);
				}

				TransactionInvokerUtil.invoke(
					transactionConfig,
					new LayoutImportCallable(exportImportConfiguration, file));
			}
			catch (IOException ioException) {
				ExportImportIOException exportImportIOException =
					new ExportImportIOException(
						LayoutImportBackgroundTaskExecutor.class.getName(),
						ioException);

				if (Validator.isNotNull(importFileSource.getFileName())) {
					exportImportIOException.setFileName(
						importFileSource.getFileName());
					exportImportIOException.setType(
						ExportImportIOException.LAYOUT_IMPORT_FILE);
				}
				else {
					exportImportIOException.setType(
						ExportImportIOException.LAYOUT_IMPORT);
				}

				throw exportImportIOException;
			}
			catch (Throwable throwable) {
				throw new SystemException(throwable);
			}
			finally {
				FileUtil.delete(file);

				importFileSource.delete();
			}
		}

		int count =
			_exportImportReportEntryLocalService.
				getExportImportReportEntriesCount(
					exportImportConfiguration.getCompanyId(),
					exportImportConfiguration.getExportImportConfigurationId());

		if (count > 0) {
			return BackgroundTaskResult.COMPLETED_WITH_ERRORS;
		}

		return BackgroundTaskResult.SUCCESS;
	}

	private ExportImportConfiguration _updatePrivateLayout(
			ExportImportConfiguration exportImportConfiguration, File file)
		throws Exception {

		boolean privateLayout = false;

		try (ZipReader zipReader = new ZipReader(file)) {
			Document document = SAXReaderUtil.read(
				zipReader.getEntryAsString("/manifest.xml"));

			Element rootElement = document.getRootElement();

			Element headerElement = rootElement.element("header");

			if (headerElement != null) {
				privateLayout = GetterUtil.getBoolean(
					headerElement.attributeValue("private-layout"));
			}
		}

		return _exportImportConfigurationLocalService.
			updateExportImportConfiguration(
				exportImportConfiguration.getUserId(),
				exportImportConfiguration.getExportImportConfigurationId(),
				exportImportConfiguration.getName(),
				exportImportConfiguration.getDescription(),
				HashMapBuilder.<String, Serializable>putAll(
					exportImportConfiguration.getSettingsMap()
				).put(
					"privateLayout", privateLayout
				).build(),
				new ServiceContext());
	}

	@Reference
	private ExportImportConfigurationLocalService
		_exportImportConfigurationLocalService;

	@Reference
	private ExportImportLocalService _exportImportLocalService;

	@Reference
	private ExportImportReportEntryLocalService
		_exportImportReportEntryLocalService;

	private class LayoutImportCallable implements Callable<Void> {

		public LayoutImportCallable(
			ExportImportConfiguration exportImportConfiguration, File file) {

			_exportImportConfiguration = exportImportConfiguration;
			_file = file;
		}

		@Override
		public Void call() throws PortalException {
			_exportImportLocalService.importLayoutsDataDeletions(
				_exportImportConfiguration, _file);

			_exportImportLocalService.importLayouts(
				_exportImportConfiguration, _file);

			return null;
		}

		private final ExportImportConfiguration _exportImportConfiguration;
		private final File _file;

	}

}