/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.engine.service.impl;

import com.liferay.batch.engine.BatchEngineTaskExecuteStatus;
import com.liferay.batch.engine.BatchEngineTaskItemDelegate;
import com.liferay.batch.engine.BatchEngineTaskItemDelegateRegistry;
import com.liferay.batch.engine.BatchEngineTaskItemDelegateRegistry.BatchEngineTaskItemDelegateSafeCloseable;
import com.liferay.batch.engine.ItemClassRegistry;
import com.liferay.batch.engine.constants.DeleteStrategy;
import com.liferay.batch.engine.exception.BatchEngineImportTaskParametersException;
import com.liferay.batch.engine.internal.sanitizer.BatchEngineTaskContentSanitizer;
import com.liferay.batch.engine.internal.util.PasswordFieldUtil;
import com.liferay.batch.engine.model.BatchEngineImportTask;
import com.liferay.batch.engine.service.base.BatchEngineImportTaskLocalServiceBaseImpl;
import com.liferay.batch.engine.service.persistence.BatchEngineImportTaskErrorPersistence;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.petra.function.UnsafeSupplier;
import com.liferay.petra.io.AutoDeleteFileInputStream;
import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.change.tracking.CTAware;
import com.liferay.portal.kernel.dao.jdbc.OutputBlob;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.Transactional;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Serializable;

import java.sql.Blob;
import java.sql.SQLException;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Shuyang Zhou
 */
@Component(
	property = "model.class.name=com.liferay.batch.engine.model.BatchEngineImportTask",
	service = AopService.class
)
@CTAware
public class BatchEngineImportTaskLocalServiceImpl
	extends BatchEngineImportTaskLocalServiceBaseImpl {

	@Override
	@Transactional(propagation = Propagation.NESTED)
	public BatchEngineImportTask addBatchEngineImportTask(
			String externalReferenceCode, long companyId, long userId,
			long batchSize, String callbackURL, String className,
			byte[] content, String contentType, String executeStatus,
			Map<String, String> fieldNameMappingMap, int importStrategy,
			String operation, Map<String, Serializable> parameters,
			String taskItemDelegateName)
		throws PortalException {

		try (BatchEngineTaskItemDelegateSafeCloseable
				batchEngineTaskItemDelegateSafeCloseable =
					_batchEngineTaskItemDelegateRegistry.
						getBatchEngineTaskItemDelegateWithSafeCloseable(
							companyId, className, taskItemDelegateName)) {

			return addBatchEngineImportTask(
				externalReferenceCode, companyId, userId, batchSize,
				callbackURL, className, content, contentType, executeStatus,
				fieldNameMappingMap, importStrategy, operation, parameters,
				taskItemDelegateName,
				batchEngineTaskItemDelegateSafeCloseable.
					getBatchEngineTaskItemDelegate());
		}
	}

	@Override
	@Transactional(propagation = Propagation.NESTED)
	public BatchEngineImportTask addBatchEngineImportTask(
			String externalReferenceCode, long companyId, long userId,
			long batchSize, String callbackURL, String className,
			byte[] content, String contentType, String executeStatus,
			Map<String, String> fieldNameMappingMap, int importStrategy,
			String operation, Map<String, Serializable> parameters,
			String taskItemDelegateName,
			BatchEngineTaskItemDelegate<?> batchEngineTaskItemDelegate)
		throws PortalException {

		if ((parameters != null) && !parameters.isEmpty()) {
			_validateDeleteStrategy(
				(String)parameters.getOrDefault("deleteStrategy", null));
			_validateDelimiter(
				(String)parameters.getOrDefault("delimiter", null));
			_validateEnclosingCharacter(
				(String)parameters.getOrDefault("enclosingCharacter", null));
			_validateStrategies(
				batchEngineTaskItemDelegate,
				(String)parameters.getOrDefault("createStrategy", null),
				(String)parameters.getOrDefault("updateStrategy", null));
		}

		BatchEngineImportTask batchEngineImportTask =
			batchEngineImportTaskPersistence.create(
				counterLocalService.increment(
					BatchEngineImportTask.class.getName()));

		batchEngineImportTask.setExternalReferenceCode(externalReferenceCode);
		batchEngineImportTask.setCompanyId(companyId);
		batchEngineImportTask.setUserId(userId);
		batchEngineImportTask.setBatchSize(batchSize);
		batchEngineImportTask.setCallbackURL(callbackURL);
		batchEngineImportTask.setClassName(className);
		batchEngineImportTask.setContentType(contentType);
		batchEngineImportTask.setExecuteStatus(executeStatus);

		if ((fieldNameMappingMap != null) && !fieldNameMappingMap.isEmpty()) {
			batchEngineImportTask.setFieldNameMapping((Map)fieldNameMappingMap);
		}

		batchEngineImportTask.setImportStrategy(importStrategy);
		batchEngineImportTask.setOperation(operation);
		batchEngineImportTask.setParameters(parameters);
		batchEngineImportTask.setTaskItemDelegateName(taskItemDelegateName);

		return _updateBatchEngineImportTask(
			batchEngineImportTask,
			_getBlob(
				batchEngineImportTask, batchEngineTaskItemDelegate, content));
	}

	@Override
	public BatchEngineImportTask deleteBatchEngineImportTask(
			long batchEngineImportTaskId)
		throws PortalException {

		_batchEngineImportTaskErrorPersistence.removeByBatchEngineImportTaskId(
			batchEngineImportTaskId);

		return batchEngineImportTaskPersistence.remove(batchEngineImportTaskId);
	}

	@Override
	public List<BatchEngineImportTask> getBatchEngineImportTasks(
		String executeStatus) {

		return batchEngineImportTaskPersistence.findByExecuteStatus(
			executeStatus);
	}

	@Override
	@Transactional(propagation = Propagation.NESTED)
	public BatchEngineImportTask updateBatchEngineImportTask(
		BatchEngineImportTask batchEngineImportTask) {

		return _updateBatchEngineImportTask(
			batchEngineImportTask,
			() -> _itemClassRegistry.getItemClass(
				batchEngineImportTask.getClassName()));
	}

	@Override
	@Transactional(propagation = Propagation.NESTED)
	public BatchEngineImportTask updateBatchEngineImportTask(
		BatchEngineImportTask batchEngineImportTask,
		BatchEngineTaskItemDelegate<?> batchEngineTaskItemDelegate) {

		return _updateBatchEngineImportTask(
			batchEngineImportTask,
			() -> _itemClassRegistry.getItemClass(batchEngineTaskItemDelegate));
	}

	private Blob _getBatchEngineImportTaskSanitizedContentBlob(
			BatchEngineImportTask batchEngineImportTask,
			UnsafeSupplier<InputStream, Exception> inputStreamUnsafeSupplier,
			Class<?> itemClass,
			UnsafeFunction<String, String, Exception>
				passwordFieldValueUnsafeFunction)
		throws Exception {

		Set<String> passwordFieldNames =
			PasswordFieldUtil.getPasswordFieldNames(itemClass);

		if (passwordFieldNames.isEmpty()) {
			return null;
		}

		File file = FileUtil.createTempFile();

		try (InputStream inputStream = inputStreamUnsafeSupplier.get();
			OutputStream outputStream = new FileOutputStream(file)) {

			BatchEngineTaskContentSanitizer batchEngineTaskContentSanitizer =
				new BatchEngineTaskContentSanitizer(
					batchEngineImportTask, _configurationProvider,
					passwordFieldNames, passwordFieldValueUnsafeFunction);

			batchEngineTaskContentSanitizer.sanitize(inputStream, outputStream);

			return new OutputBlob(
				new AutoDeleteFileInputStream(file), file.length());
		}
		catch (Exception exception) {
			FileUtil.delete(file);

			throw exception;
		}
	}

	private Blob _getBlob(
			BatchEngineImportTask batchEngineImportTask,
			BatchEngineTaskItemDelegate<?> batchEngineTaskItemDelegate,
			byte[] content)
		throws PortalException {

		if (Validator.isNull(PropsValues.BATCH_ENGINE_ENCRYPTION_KEY)) {
			return new OutputBlob(
				new UnsyncByteArrayInputStream(content), content.length);
		}

		try {
			Blob blob = _getBatchEngineImportTaskSanitizedContentBlob(
				batchEngineImportTask,
				() -> new UnsyncByteArrayInputStream(content),
				_itemClassRegistry.getItemClass(batchEngineTaskItemDelegate),
				PasswordFieldUtil::encrypt);

			if (blob == null) {
				return new OutputBlob(
					new UnsyncByteArrayInputStream(content), content.length);
			}

			return blob;
		}
		catch (Exception exception) {
			throw new PortalException(
				"Unable to encrypt password fields of the batch engine " +
					"import task",
				exception);
		}
	}

	private BatchEngineImportTask _updateBatchEngineImportTask(
		BatchEngineImportTask batchEngineImportTask, Blob blob) {

		try {
			batchEngineImportTask.setContent(blob);

			return batchEngineImportTaskPersistence.update(
				batchEngineImportTask);
		}
		finally {
			try {
				blob.free();
			}
			catch (SQLException sqlException) {
				_log.error(sqlException);
			}
		}
	}

	private BatchEngineImportTask _updateBatchEngineImportTask(
		BatchEngineImportTask batchEngineImportTask,
		UnsafeSupplier<Class<?>, Exception> itemClassUnsafeSupplier) {

		if (!StringUtil.equals(
				batchEngineImportTask.getExecuteStatus(),
				BatchEngineTaskExecuteStatus.COMPLETED.toString()) &&
			!StringUtil.equals(
				batchEngineImportTask.getExecuteStatus(),
				BatchEngineTaskExecuteStatus.FAILED.toString())) {

			return super.updateBatchEngineImportTask(batchEngineImportTask);
		}

		Blob blob = null;

		try {
			blob = _getBatchEngineImportTaskSanitizedContentBlob(
				batchEngineImportTask,
				() -> openContentInputStream(
					batchEngineImportTask.getBatchEngineImportTaskId()),
				itemClassUnsafeSupplier.get(), value -> null);
		}
		catch (Exception exception) {
			Class<?> clazz = exception.getClass();

			_log.error(
				StringBundler.concat(
					"Unable to remove password fields from batch engine ",
					"import task ",
					batchEngineImportTask.getBatchEngineImportTaskId(), ": ",
					clazz.getName()));

			batchEngineImportTask.setContent(null);
		}

		if (blob == null) {
			return super.updateBatchEngineImportTask(batchEngineImportTask);
		}

		return _updateBatchEngineImportTask(batchEngineImportTask, blob);
	}

	private void _validateDeleteStrategy(String deleteStrategyString)
		throws BatchEngineImportTaskParametersException {

		if (Validator.isNull(deleteStrategyString)) {
			return;
		}

		for (DeleteStrategy deleteStrategy : DeleteStrategy.values()) {
			if (deleteStrategyString.equals(deleteStrategy.getDBOperation())) {
				return;
			}
		}

		throw new BatchEngineImportTaskParametersException(
			"Illegal delete strategy " + deleteStrategyString);
	}

	private void _validateDelimiter(String delimiter)
		throws BatchEngineImportTaskParametersException {

		if (Validator.isNull(delimiter)) {
			return;
		}

		if (_INVALID_ENCLOSING_CHARACTERS.contains(delimiter)) {
			throw new BatchEngineImportTaskParametersException(
				"Illegal delimiter value " + delimiter);
		}
	}

	private void _validateEnclosingCharacter(String enclosingCharacter)
		throws BatchEngineImportTaskParametersException {

		if (Validator.isNull(enclosingCharacter)) {
			return;
		}

		if (!_INVALID_ENCLOSING_CHARACTERS.contains(enclosingCharacter)) {
			throw new BatchEngineImportTaskParametersException(
				"Illegal enclosing character value " + enclosingCharacter);
		}
	}

	private void _validateStrategies(
			BatchEngineTaskItemDelegate<?> batchEngineTaskItemDelegate,
			String createStrategy, String updateStrategy)
		throws BatchEngineImportTaskParametersException {

		if (Validator.isNotNull(createStrategy) &&
			!batchEngineTaskItemDelegate.hasCreateStrategy(createStrategy)) {

			throw new BatchEngineImportTaskParametersException(
				"Illegal create strategy " + createStrategy);
		}

		if (Validator.isNotNull(updateStrategy) &&
			!batchEngineTaskItemDelegate.hasUpdateStrategy(updateStrategy)) {

			throw new BatchEngineImportTaskParametersException(
				"Illegal update strategy " + updateStrategy);
		}
	}

	private static final String _INVALID_ENCLOSING_CHARACTERS =
		StringPool.APOSTROPHE + StringPool.QUOTE;

	private static final Log _log = LogFactoryUtil.getLog(
		BatchEngineImportTaskLocalServiceImpl.class);

	@Reference
	private BatchEngineImportTaskErrorPersistence
		_batchEngineImportTaskErrorPersistence;

	@Reference
	private BatchEngineTaskItemDelegateRegistry
		_batchEngineTaskItemDelegateRegistry;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private ItemClassRegistry _itemClassRegistry;

}