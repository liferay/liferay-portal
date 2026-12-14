/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.engine.internal.unit;

import com.liferay.batch.engine.BatchEngineImportTaskExecutor;
import com.liferay.batch.engine.BatchEngineTaskExecuteStatus;
import com.liferay.batch.engine.BatchEngineTaskItemDelegate;
import com.liferay.batch.engine.BatchEngineTaskOperation;
import com.liferay.batch.engine.constants.BatchEngineImportTaskConstants;
import com.liferay.batch.engine.internal.bundle.BundleBatchEngineUnit;
import com.liferay.batch.engine.internal.util.BatchEngineTaskItemDelegateUtil;
import com.liferay.batch.engine.model.BatchEngineImportTask;
import com.liferay.batch.engine.service.BatchEngineImportTaskLocalService;
import com.liferay.batch.engine.unit.BatchEngineUnit;
import com.liferay.batch.engine.unit.BatchEngineUnitConfiguration;
import com.liferay.batch.engine.unit.BatchEngineUnitMetaInfo;
import com.liferay.batch.engine.unit.BatchEngineUnitProcessor;
import com.liferay.batch.engine.unit.BatchEngineUnitThreadLocal;
import com.liferay.petra.concurrent.BaseFutureListener;
import com.liferay.petra.concurrent.DefaultNoticeableFuture;
import com.liferay.petra.executor.PortalExecutorManager;
import com.liferay.petra.io.StreamUtil;
import com.liferay.petra.io.unsync.UnsyncByteArrayOutputStream;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.NoSuchUserException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.File;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.vulcan.batch.engine.VulcanBatchEngineTaskItemDelegateAdaptorFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Filter;
import org.osgi.framework.ServiceObjects;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.util.tracker.ServiceTracker;

/**
 * @author Matija Petanjek
 */
@Component(service = BatchEngineUnitProcessor.class)
public class BatchEngineUnitProcessorImpl implements BatchEngineUnitProcessor {

	@Override
	public void processBatchEngineUnits(
			Collection<BatchEngineUnit> batchEngineUnits)
		throws Exception {

		List<BatchEngineUnitData> batchEngineUnitDatas = new ArrayList<>();
		Exception exception1 = null;
		Map<Map.Entry<Long, String>, List<BatchEngineUnit>>
			featureFlagBatchEngineUnitsMap = new LinkedHashMap<>();

		for (BatchEngineUnit batchEngineUnit : batchEngineUnits) {
			try {
				BatchEngineUnitMetaInfo batchEngineUnitMetaInfo =
					batchEngineUnit.getBatchEngineUnitMetaInfo();

				String featureFlagKey =
					batchEngineUnitMetaInfo.getFeatureFlagKey();

				if (_isFeatureFlagDisabled(featureFlagKey)) {
					List<BatchEngineUnit> featureFlagBatchEngineUnits =
						featureFlagBatchEngineUnitsMap.computeIfAbsent(
							Map.entry(
								batchEngineUnitMetaInfo.getCompanyId(),
								featureFlagKey),
							key -> new ArrayList<>());

					featureFlagBatchEngineUnits.add(batchEngineUnit);

					continue;
				}

				if ((exception1 != null) || _isProcessed(batchEngineUnit)) {
					continue;
				}

				batchEngineUnitDatas.add(
					_getBatchEngineUnitData(batchEngineUnit));
			}
			catch (Exception exception2) {
				if (_log.isWarnEnabled()) {
					_log.warn(exception2);
				}

				if (exception1 == null) {
					exception1 = exception2;
				}
			}
		}

		for (Map.Entry<Map.Entry<Long, String>, List<BatchEngineUnit>> entry :
				featureFlagBatchEngineUnitsMap.entrySet()) {

			Map.Entry<Long, String> key = entry.getKey();

			long companyId = key.getKey();
			String featureFlagKey = key.getValue();

			_featureFlagBatchEngineUnitProcessor.registerBatchEngineUnits(
				companyId, featureFlagKey,
				() -> _processFeatureFlagBatchEngineUnits(
					entry.getValue(), companyId, featureFlagKey));
		}

		if (exception1 != null) {
			throw exception1;
		}

		DefaultNoticeableFuture<Void> defaultNoticeableFuture =
			new DefaultNoticeableFuture<>();

		_processBatchEngineUnits(
			batchEngineUnitDatas.iterator(), defaultNoticeableFuture);

		_processDefaultNoticeableFuture(
			defaultNoticeableFuture, "Unable to process batch engine units");
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_bundleContext = bundleContext;

		_featureFlagBatchEngineUnitProcessor =
			new FeatureFlagBatchEngineUnitProcessor(
				bundleContext, _portalExecutorManager);
	}

	@Deactivate
	protected void deactivate() {
		_featureFlagBatchEngineUnitProcessor.destroy();
	}

	private void _execute(
			BatchEngineUnit batchEngineUnit,
			BatchEngineUnitConfiguration batchEngineUnitConfiguration,
			byte[] content, String contentType, Object service)
		throws Exception {

		int importStrategy =
			BatchEngineImportTaskConstants.IMPORT_STRATEGY_ON_ERROR_FAIL;

		Map<String, Serializable> parameters =
			batchEngineUnitConfiguration.getParameters();

		if (Validator.isNotNull(parameters.get("importStrategy"))) {
			importStrategy = BatchEngineImportTaskConstants.getImportStrategy(
				(String)parameters.get("importStrategy"));
		}

		BatchEngineTaskItemDelegate<?> batchEngineTaskItemDelegate =
			BatchEngineTaskItemDelegateUtil.toBatchEngineTaskItemDelegate(
				service, _vulcanBatchEngineTaskItemDelegateAdaptorFactory);

		String name = PrincipalThreadLocal.getName();

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					batchEngineUnitConfiguration.getCompanyId())) {

			PrincipalThreadLocal.setName(
				batchEngineUnitConfiguration.getUserId(), false);

			BatchEngineImportTask batchEngineImportTask =
				_batchEngineImportTaskLocalService.addBatchEngineImportTask(
					null, batchEngineUnitConfiguration.getCompanyId(),
					batchEngineUnitConfiguration.getUserId(), 100,
					batchEngineUnitConfiguration.getCallbackURL(),
					batchEngineUnitConfiguration.getClassName(), content,
					StringUtil.toUpperCase(contentType),
					BatchEngineTaskExecuteStatus.INITIAL.name(),
					batchEngineUnitConfiguration.getFieldNameMappingMap(),
					importStrategy, BatchEngineTaskOperation.CREATE.name(),
					parameters,
					batchEngineUnitConfiguration.getTaskItemDelegateName(),
					batchEngineTaskItemDelegate);

			BatchEngineUnitThreadLocal.setFileName(
				batchEngineUnit.getFileName());

			_batchEngineImportTaskExecutor.execute(
				batchEngineImportTask, batchEngineTaskItemDelegate,
				batchEngineUnitConfiguration.isCheckPermissions());

			batchEngineImportTask =
				_batchEngineImportTaskLocalService.getBatchEngineImportTask(
					batchEngineImportTask.getBatchEngineImportTaskId());

			BatchEngineTaskExecuteStatus batchEngineTaskExecuteStatus =
				BatchEngineTaskExecuteStatus.valueOf(
					batchEngineImportTask.getExecuteStatus());

			if (batchEngineTaskExecuteStatus !=
					BatchEngineTaskExecuteStatus.COMPLETED) {

				throw new Exception(
					StringBundler.concat(
						"Unable to deploy batch engine file ",
						batchEngineUnit.getFileName(), StringPool.SPACE,
						batchEngineUnit.getDataFileName(), ": ",
						batchEngineImportTask.getErrorMessage()));
			}
		}
		finally {
			BatchEngineUnitThreadLocal.setFileName(StringPool.BLANK);

			PrincipalThreadLocal.setName(name, false);
		}

		if (_log.isInfoEnabled()) {
			_log.info(
				StringBundler.concat(
					"Successfully deployed batch engine file ",
					batchEngineUnit.getFileName(), " ",
					batchEngineUnit.getDataFileName()));
		}
	}

	private void _execute(
		BatchEngineUnitData batchEngineUnitData,
		Iterator<BatchEngineUnitData> iterator,
		DefaultNoticeableFuture<Void> defaultNoticeableFuture) {

		BatchEngineUnit batchEngineUnit = batchEngineUnitData._batchEngineUnit;

		DefaultNoticeableFuture<ServiceReference<Object>>
			serviceReferenceDefaultNoticeableFuture =
				new DefaultNoticeableFuture<>();

		ServiceTracker<Object, Object> serviceTracker =
			new ServiceTracker<Object, Object>(
				_bundleContext, batchEngineUnitData._filter, null) {

				@Override
				public Object addingService(
					ServiceReference<Object> serviceReference) {

					serviceReferenceDefaultNoticeableFuture.set(
						serviceReference);

					return null;
				}

			};

		serviceReferenceDefaultNoticeableFuture.addFutureListener(
			new BaseFutureListener<>() {

				@Override
				public void completeWithResult(
					Future<ServiceReference<Object>> future,
					ServiceReference<Object> serviceReference) {

					boolean imported = false;

					ServiceObjects<Object> serviceObjects =
						_bundleContext.getServiceObjects(serviceReference);

					Object service = null;

					try {
						_markProcessed(batchEngineUnit);

						service = serviceObjects.getService();

						if (service == null) {
							throw new IllegalStateException(
								StringBundler.concat(
									"Unable to get service ", serviceReference,
									" to process ",
									batchEngineUnit.getDataFileName()));
						}

						_execute(
							batchEngineUnit,
							batchEngineUnitData._batchEngineUnitConfiguration,
							batchEngineUnitData._content,
							batchEngineUnitData._contentType, service);

						imported = true;
					}
					catch (Throwable throwable) {
						defaultNoticeableFuture.setException(throwable);
					}

					try {
						if (service != null) {
							serviceObjects.ungetService(service);
						}
					}
					catch (Exception exception) {
						if (_log.isWarnEnabled()) {
							_log.warn(exception);
						}
					}

					try {
						serviceTracker.close();
					}
					catch (Exception exception) {
						if (_log.isWarnEnabled()) {
							_log.warn(exception);
						}
					}

					if (imported) {
						_processBatchEngineUnits(
							iterator, defaultNoticeableFuture);
					}
				}

			});

		serviceTracker.open();

		if (!serviceReferenceDefaultNoticeableFuture.isDone() &&
			_log.isInfoEnabled()) {

			_log.info(
				StringBundler.concat(
					"Waiting for a service matching ",
					batchEngineUnitData._filter, " to process ",
					batchEngineUnit.getDataFileName()));
		}
	}

	private long _getAdminUserId(long companyId) throws PortalException {
		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(companyId)) {

			Role role = _roleLocalService.getRole(
				companyId, RoleConstants.ADMINISTRATOR);

			for (long userId :
					_userLocalService.getRoleUserIds(role.getRoleId())) {

				User user = _userLocalService.fetchUser(userId);

				if ((user != null) && user.isActive()) {
					return user.getUserId();
				}
			}

			throw new NoSuchUserException(
				StringBundler.concat(
					"No active user exists in company ", companyId,
					" with role ", role.getName()));
		}
	}

	private BatchEngineUnitData _getBatchEngineUnitData(
			BatchEngineUnit batchEngineUnit)
		throws Exception {

		BatchEngineUnitConfiguration batchEngineUnitConfiguration = null;
		byte[] content = null;
		String contentType = null;

		if (batchEngineUnit.isValid()) {
			batchEngineUnitConfiguration =
				batchEngineUnit.getBatchEngineUnitConfiguration();

			UnsyncByteArrayOutputStream compressedUnsyncByteArrayOutputStream =
				new UnsyncByteArrayOutputStream();

			try (InputStream inputStream = batchEngineUnit.getDataInputStream();
				ZipOutputStream zipOutputStream = new ZipOutputStream(
					compressedUnsyncByteArrayOutputStream)) {

				zipOutputStream.putNextEntry(
					new ZipEntry(batchEngineUnit.getDataFileName()));

				StreamUtil.transfer(inputStream, zipOutputStream, false);
			}

			content = compressedUnsyncByteArrayOutputStream.toByteArray();

			contentType = _file.getExtension(batchEngineUnit.getDataFileName());
		}

		if ((batchEngineUnitConfiguration == null) || (content == null) ||
			Validator.isNull(contentType)) {

			throw new IllegalStateException(
				StringBundler.concat(
					"Invalid batch engine file ", batchEngineUnit.getFileName(),
					" ", batchEngineUnit.getDataFileName()));
		}

		batchEngineUnitConfiguration = _updateBatchEngineUnitConfiguration(
			batchEngineUnitConfiguration);

		return new BatchEngineUnitData(
			batchEngineUnit, batchEngineUnitConfiguration, content, contentType,
			_bundleContext.createFilter(
				StringBundler.concat(
					"(|(&(batch.engine.entity.class.name=",
					batchEngineUnitConfiguration.getClassName(), ")",
					"(!(batch.engine.task.item.delegate.name=*)))",
					"(&(batch.engine.entity.class.name=",
					_getObjectEntryClassName(batchEngineUnitConfiguration),
					")(batch.engine.task.item.delegate=true)",
					"(batch.engine.task.item.delegate.name=",
					batchEngineUnitConfiguration.getTaskItemDelegateName(),
					")(companyId=", batchEngineUnitConfiguration.getCompanyId(),
					"))(&(batch.engine.entity.class.name=",
					batchEngineUnitConfiguration.getClassName(),
					")(batch.engine.task.item.delegate.name=",
					batchEngineUnitConfiguration.getTaskItemDelegateName(),
					")))")));
	}

	private Bundle _getBundle(BatchEngineUnit batchEngineUnit) {
		if (!(batchEngineUnit instanceof BundleBatchEngineUnit)) {
			return null;
		}

		BundleBatchEngineUnit bundleBatchEngineUnit =
			(BundleBatchEngineUnit)batchEngineUnit;

		return bundleBatchEngineUnit.getBundle();
	}

	private String _getObjectEntryClassName(
		BatchEngineUnitConfiguration batchEngineUnitConfiguration) {

		String className = batchEngineUnitConfiguration.getClassName();

		String taskItemDelegateName =
			batchEngineUnitConfiguration.getTaskItemDelegateName();

		if (Validator.isNotNull(taskItemDelegateName)) {
			className = StringBundler.concat(
				className, StringPool.POUND, taskItemDelegateName);
		}

		return className;
	}

	private java.io.File _getProcessedFile(
			BatchEngineUnit batchEngineUnit, Bundle bundle)
		throws IOException {

		BatchEngineUnitConfiguration batchEngineUnitConfiguration =
			batchEngineUnit.getBatchEngineUnitConfiguration();

		String dataFileName = batchEngineUnit.getDataFileName();

		return bundle.getDataFile(
			com.liferay.petra.string.StringUtil.merge(
				Arrays.asList(
					dataFileName.replaceAll("\\W+", "."),
					batchEngineUnitConfiguration.getCompanyId(), "processed"),
				"."));
	}

	private boolean _isFeatureFlagDisabled(String featureFlagKey) {
		if (Validator.isNotNull(featureFlagKey) &&
			!FeatureFlagManagerUtil.isEnabled(featureFlagKey)) {

			return true;
		}

		return false;
	}

	private boolean _isProcessed(BatchEngineUnit batchEngineUnit) {
		Bundle bundle = _getBundle(batchEngineUnit);

		if (bundle == null) {
			return false;
		}

		try {
			java.io.File processedFile = _getProcessedFile(
				batchEngineUnit, bundle);

			if (processedFile == null) {
				return false;
			}

			if (processedFile.exists() &&
				Objects.equals(
					_file.read(processedFile),
					String.valueOf(bundle.getLastModified()))) {

				return true;
			}

			return false;
		}
		catch (IOException ioException) {
			ReflectionUtil.throwException(ioException);
		}

		return false;
	}

	private void _markProcessed(BatchEngineUnit batchEngineUnit) {
		Bundle bundle = _getBundle(batchEngineUnit);

		if (bundle == null) {
			return;
		}

		try {
			java.io.File processedFile = _getProcessedFile(
				batchEngineUnit, bundle);

			if (processedFile == null) {
				return;
			}

			if (!processedFile.exists()) {
				processedFile.createNewFile();
			}

			_file.write(
				processedFile, String.valueOf(bundle.getLastModified()), true);
		}
		catch (IOException ioException) {
			ReflectionUtil.throwException(ioException);
		}
	}

	private void _processBatchEngineUnits(
		Iterator<BatchEngineUnitData> iterator,
		DefaultNoticeableFuture<Void> defaultNoticeableFuture) {

		// Exactly one thread advances the iterator at any time: the caller
		// until the current unit's tracker is opened, then only the unit's
		// single listener firing, which imports the unit and reenters this
		// method. The handoff is serialized by the unit's
		// DefaultNoticeableFuture: its set-once semantics pick exactly one
		// continuation and its listener registration publishes the iterator
		// state to the continuing thread.

		if (!iterator.hasNext()) {
			defaultNoticeableFuture.set(null);

			return;
		}

		try {
			_execute(iterator.next(), iterator, defaultNoticeableFuture);
		}
		catch (Throwable throwable) {
			defaultNoticeableFuture.setException(throwable);
		}
	}

	private void _processDefaultNoticeableFuture(
			DefaultNoticeableFuture<Void> defaultNoticeableFuture,
			String message)
		throws Exception {

		if (defaultNoticeableFuture.isDone()) {
			try {
				defaultNoticeableFuture.get();
			}
			catch (ExecutionException executionException) {
				Throwable throwable = executionException.getCause();

				if (throwable instanceof Exception exception) {
					throw exception;
				}

				throw executionException;
			}
			catch (InterruptedException interruptedException) {
				Thread currentThread = Thread.currentThread();

				currentThread.interrupt();

				throw interruptedException;
			}

			return;
		}

		defaultNoticeableFuture.addFutureListener(
			new BaseFutureListener<>() {

				@Override
				public void completeWithException(
					Future<Void> future, Throwable throwable) {

					_log.error(message, throwable);
				}

			});
	}

	private void _processFeatureFlagBatchEngineUnits(
			List<BatchEngineUnit> batchEngineUnits, long companyId,
			String featureFlagKey)
		throws Exception {

		List<BatchEngineUnitData> batchEngineUnitDatas = new ArrayList<>();

		for (BatchEngineUnit batchEngineUnit : batchEngineUnits) {
			if (_isProcessed(batchEngineUnit)) {
				continue;
			}

			batchEngineUnitDatas.add(_getBatchEngineUnitData(batchEngineUnit));
		}

		DefaultNoticeableFuture<Void> defaultNoticeableFuture =
			new DefaultNoticeableFuture<>();

		_processBatchEngineUnits(
			batchEngineUnitDatas.iterator(), defaultNoticeableFuture);

		_processDefaultNoticeableFuture(
			defaultNoticeableFuture,
			StringBundler.concat(
				"Unable to process batch engine units deferred for feature ",
				"flag ", featureFlagKey, " in company ", companyId));
	}

	private BatchEngineUnitConfiguration _updateBatchEngineUnitConfiguration(
		BatchEngineUnitConfiguration batchEngineUnitConfiguration) {

		if ((batchEngineUnitConfiguration.getUserId() == 0) &&
			batchEngineUnitConfiguration.isCheckPermissions() &&
			batchEngineUnitConfiguration.isMultiCompany()) {

			batchEngineUnitConfiguration.setCheckPermissions(false);
		}

		if (batchEngineUnitConfiguration.getCompanyId() == 0) {
			if (_log.isInfoEnabled()) {
				_log.info("Using default company ID for this batch process");
			}

			try {
				Company company = _companyLocalService.getCompanyByWebId(
					PropsUtil.get(PropsKeys.COMPANY_DEFAULT_WEB_ID));

				batchEngineUnitConfiguration.setCompanyId(
					company.getCompanyId());
			}
			catch (PortalException portalException) {
				_log.error("Unable to get default company ID", portalException);
			}
		}

		if (batchEngineUnitConfiguration.getUserId() == 0) {
			if (_log.isInfoEnabled()) {
				_log.info("Using default user ID for this batch process");
			}

			try {
				batchEngineUnitConfiguration.setUserId(
					_getAdminUserId(
						batchEngineUnitConfiguration.getCompanyId()));
			}
			catch (PortalException portalException) {
				_log.error("Unable to get default user ID", portalException);
			}
		}

		return batchEngineUnitConfiguration;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		BatchEngineUnitProcessorImpl.class);

	@Reference
	private BatchEngineImportTaskExecutor _batchEngineImportTaskExecutor;

	@Reference
	private BatchEngineImportTaskLocalService
		_batchEngineImportTaskLocalService;

	private BundleContext _bundleContext;

	@Reference
	private CompanyLocalService _companyLocalService;

	private FeatureFlagBatchEngineUnitProcessor
		_featureFlagBatchEngineUnitProcessor;

	@Reference
	private File _file;

	@Reference
	private PortalExecutorManager _portalExecutorManager;

	@Reference
	private RoleLocalService _roleLocalService;

	@Reference
	private UserLocalService _userLocalService;

	@Reference
	private VulcanBatchEngineTaskItemDelegateAdaptorFactory
		_vulcanBatchEngineTaskItemDelegateAdaptorFactory;

	private static class BatchEngineUnitData {

		private BatchEngineUnitData(
			BatchEngineUnit batchEngineUnit,
			BatchEngineUnitConfiguration batchEngineUnitConfiguration,
			byte[] content, String contentType, Filter filter) {

			_batchEngineUnit = batchEngineUnit;
			_batchEngineUnitConfiguration = batchEngineUnitConfiguration;
			_content = content;
			_contentType = contentType;
			_filter = filter;
		}

		private final BatchEngineUnit _batchEngineUnit;
		private final BatchEngineUnitConfiguration
			_batchEngineUnitConfiguration;
		private final byte[] _content;
		private final String _contentType;
		private final Filter _filter;

	}

}