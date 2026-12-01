/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.engine.internal;

import com.liferay.batch.engine.BatchEngineContentProcessor;
import com.liferay.batch.engine.BatchEngineImportTaskExecutor;
import com.liferay.batch.engine.BatchEngineTaskContentType;
import com.liferay.batch.engine.BatchEngineTaskExecuteStatus;
import com.liferay.batch.engine.BatchEngineTaskItemDelegate;
import com.liferay.batch.engine.BatchEngineTaskItemDelegateRegistry;
import com.liferay.batch.engine.BatchEngineTaskItemDelegateRegistry.BatchEngineTaskItemDelegateSafeCloseable;
import com.liferay.batch.engine.BatchEngineTaskOperation;
import com.liferay.batch.engine.ItemClassRegistry;
import com.liferay.batch.engine.action.ImportTaskPostAction;
import com.liferay.batch.engine.action.ImportTaskPreAction;
import com.liferay.batch.engine.action.ItemReaderPostAction;
import com.liferay.batch.engine.configuration.BatchEngineTaskCompanyConfiguration;
import com.liferay.batch.engine.constants.BatchEngineImportTaskConstants;
import com.liferay.batch.engine.constants.DeleteStrategy;
import com.liferay.batch.engine.context.ImportTaskContext;
import com.liferay.batch.engine.exception.BatchEngineImportTaskExecutorException;
import com.liferay.batch.engine.exception.handler.BatchEngineImportTaskExceptionHandler;
import com.liferay.batch.engine.internal.reader.BatchEngineImportTaskItemReader;
import com.liferay.batch.engine.internal.reader.BatchEngineImportTaskItemReaderBuilder;
import com.liferay.batch.engine.internal.reader.BatchEngineImportTaskItemReaderUtil;
import com.liferay.batch.engine.internal.task.progress.BatchEngineTaskProgress;
import com.liferay.batch.engine.internal.task.progress.BatchEngineTaskProgressFactory;
import com.liferay.batch.engine.internal.util.ErrorMessageUtil;
import com.liferay.batch.engine.internal.util.ItemIndexThreadLocal;
import com.liferay.batch.engine.internal.util.PasswordFieldUtil;
import com.liferay.batch.engine.internal.util.ZipInputStreamUtil;
import com.liferay.batch.engine.language.LanguageKeyResolver;
import com.liferay.batch.engine.model.BatchEngineImportTask;
import com.liferay.batch.engine.service.BatchEngineImportTaskErrorLocalService;
import com.liferay.batch.engine.service.BatchEngineImportTaskErrorLocalServiceUtil;
import com.liferay.batch.engine.service.BatchEngineImportTaskLocalService;
import com.liferay.batch.engine.thread.local.BatchEngineThreadLocal;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.osgi.service.tracker.collections.ActivationScope;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.osgi.service.tracker.collections.map.PropertyServiceReferenceMapper;
import com.liferay.osgi.service.tracker.collections.map.ServiceReferenceMapper;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskStatusMessageSender;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.exception.NoSuchModelException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.spring.orm.LastSessionRecorderHelperUtil;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.TransactionConfig;
import com.liferay.portal.kernel.transaction.TransactionInvokerUtil;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.Validator;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.Serializable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Ivica Cardic
 */
@Component(service = BatchEngineImportTaskExecutor.class)
public class BatchEngineImportTaskExecutorImpl
	implements BatchEngineImportTaskExecutor {

	@Override
	public void execute(BatchEngineImportTask batchEngineImportTask) {
		try (BatchEngineTaskItemDelegateSafeCloseable
				batchEngineTaskItemDelegateSafeCloseable =
					_batchEngineTaskItemDelegateRegistry.
						getBatchEngineTaskItemDelegateWithSafeCloseable(
							batchEngineImportTask.getCompanyId(),
							batchEngineImportTask.getClassName(),
							batchEngineImportTask.getTaskItemDelegateName())) {

			execute(
				batchEngineImportTask,
				batchEngineTaskItemDelegateSafeCloseable.
					getBatchEngineTaskItemDelegate(),
				true);
		}
	}

	@Override
	public void execute(
		BatchEngineImportTask batchEngineImportTask,
		BatchEngineTaskItemDelegate<?> batchEngineTaskItemDelegate,
		boolean checkPermissions) {

		long startTime = 0;

		if (_log.isInfoEnabled()) {
			_log.info(
				"Started batch engine import task " +
					batchEngineImportTask.getBatchEngineImportTaskId());

			startTime = System.currentTimeMillis();
		}

		SafeCloseable safeCloseable1 =
			CompanyThreadLocal.setCompanyIdWithSafeCloseable(
				batchEngineImportTask.getCompanyId(),
				CTCollectionThreadLocal.getCTCollectionId());

		File file;

		try (InputStream inputStream =
				_batchEngineImportTaskLocalService.openContentInputStream(
					batchEngineImportTask.getBatchEngineImportTaskId())) {

			file = FileUtil.createTempFile(inputStream);
		}
		catch (Throwable throwable) {
			_log.error(
				"Unable to save batch engine import task content as temp file" +
					batchEngineImportTask,
				throwable);

			_updateBatchEngineImportTask(
				BatchEngineTaskExecuteStatus.FAILED, batchEngineImportTask,
				batchEngineTaskItemDelegate, throwable);

			return;
		}

		try (SafeCloseable safeCloseable2 =
				BatchEngineThreadLocal.setBatchImportInProcessWithSafeCloseable(
					true)) {

			batchEngineImportTask.setExecuteStatus(
				BatchEngineTaskExecuteStatus.STARTED.toString());
			batchEngineImportTask.setStartTime(new Date());

			BatchEngineTaskProgress batchEngineTaskProgress =
				_batchEngineTaskProgressFactory.create(
					BatchEngineTaskContentType.valueOf(
						batchEngineImportTask.getContentType()));

			try (InputStream inputStream = new FileInputStream(file)) {
				batchEngineImportTask.setTotalItemsCount(
					batchEngineTaskProgress.getTotalItemsCount(inputStream));
			}

			batchEngineImportTask =
				_batchEngineImportTaskLocalService.updateBatchEngineImportTask(
					batchEngineImportTask, batchEngineTaskItemDelegate);

			User user = _userLocalService.getUser(
				batchEngineImportTask.getUserId());

			BatchEngineImportTask finalBatchEngineImportTask =
				batchEngineImportTask;

			try (SafeCloseable safeCloseable3 = SearchContext.openBatchMode()) {
				batchEngineImportTask = BatchEngineTaskExecutorUtil.execute(
					checkPermissions,
					() -> _importFile(
						finalBatchEngineImportTask, batchEngineTaskItemDelegate,
						file, user),
					user);
			}

			_updateBatchEngineImportTask(
				BatchEngineTaskExecuteStatus.COMPLETED, batchEngineImportTask,
				batchEngineTaskItemDelegate, null);
		}
		catch (Throwable throwable) {
			_log.error(
				"Unable to update batch engine import task " +
					batchEngineImportTask,
				throwable);

			_updateBatchEngineImportTask(
				BatchEngineTaskExecuteStatus.FAILED, batchEngineImportTask,
				batchEngineTaskItemDelegate, throwable);
		}
		finally {
			file.delete();

			// LPS-167011 Because of call to _updateBatchEngineImportTask when
			// catching a Throwable

			safeCloseable1.close();
		}

		if (_log.isInfoEnabled()) {
			_log.info(
				StringBundler.concat(
					"Finished batch engine import task ",
					batchEngineImportTask.getBatchEngineImportTaskId(), " in ",
					System.currentTimeMillis() - startTime, "ms"));
		}
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_batchEngineImportTaskExceptionHandlers = _activationScope.add(
			ServiceTrackerListFactory.open(
				bundleContext, BatchEngineImportTaskExceptionHandler.class));
		_importTaskPostActions = _activationScope.add(
			ServiceTrackerListFactory.open(
				bundleContext, ImportTaskPostAction.class));
		_importTaskPreActions = _activationScope.add(
			ServiceTrackerListFactory.open(
				bundleContext, ImportTaskPreAction.class));
		_itemReaderPostActions = _activationScope.add(
			ServiceTrackerListFactory.open(
				bundleContext, ItemReaderPostAction.class));

		ServiceReferenceMapper<String, BatchEngineContentProcessor>
			propertyServiceReferenceMapper =
				new PropertyServiceReferenceMapper<>("field.name");

		_serviceTrackerMap = _activationScope.add(
			ServiceTrackerMapFactory.openMultiValueMap(
				bundleContext, BatchEngineContentProcessor.class, null,
				(serviceReference, emitter) -> {
					String modelClassName =
						(String)serviceReference.getProperty(
							"model.class.name");

					if (serviceReference.getProperty("field.name") == null) {
						emitter.emit(_getKey("*", modelClassName));
					}
					else {
						propertyServiceReferenceMapper.map(
							serviceReference,
							key -> emitter.emit(_getKey(key, modelClassName)));
					}
				}));
	}

	protected <T> void addBatchEngineImportTaskError(
		BatchEngineImportTask batchEngineImportTask,
		BatchEngineTaskItemDelegate<T> batchEngineTaskItemDelegate,
		Exception exception, T item, int itemIndex) {

		try {

			// Record the error in a nested savepoint on the shared connection.
			// The failing item has already rolled back to its own savepoint, so
			// the connection is usable again and the error survives with the
			// enclosing transaction. A separate connection is not needed and
			// would risk deadlocking against the outer import transaction.

			TransactionInvokerUtil.invoke(
				_nestedTransactionConfig,
				() -> {
					String errorMessage = ErrorMessageUtil.getErrorMessage(
						exception, batchEngineImportTask.getUserId());

					BatchEngineImportTaskErrorLocalServiceUtil.
						addBatchEngineImportTaskError(
							batchEngineImportTask.getCompanyId(),
							batchEngineImportTask.getUserId(),
							batchEngineImportTask.getBatchEngineImportTaskId(),
							PasswordFieldUtil.toString(item), itemIndex,
							errorMessage);

					_batchEngineImportTaskExceptionHandlers.forEach(
						batchEngineImportTaskExceptionHandler ->
							batchEngineImportTaskExceptionHandler.handle(
								batchEngineImportTask,
								batchEngineTaskItemDelegate, exception, item,
								errorMessage));

					return null;
				});
		}
		catch (Throwable throwable) {
			throw new RuntimeException(throwable);
		}
	}

	@Deactivate
	protected void deactivate() {
		_activationScope.close();
	}

	private <T> BatchEngineImportTask _commitItems(
			BatchEngineImportTask batchEngineImportTask,
			BatchEngineTaskItemDelegate<T> batchEngineTaskItemDelegate,
			List<T> items, Map<String, Serializable> parameters,
			int processedItemsCount)
		throws Throwable {

		BatchEngineTaskOperation batchEngineTaskOperation =
			BatchEngineTaskOperation.valueOf(
				batchEngineImportTask.getOperation());

		if (batchEngineTaskOperation == BatchEngineTaskOperation.CREATE) {
			batchEngineTaskItemDelegate.create(items, parameters);
		}
		else if (batchEngineTaskOperation == BatchEngineTaskOperation.DELETE) {
			batchEngineTaskItemDelegate.delete(items, parameters);
		}
		else {
			batchEngineTaskItemDelegate.update(items, parameters);
		}

		batchEngineImportTask.setProcessedItemsCount(processedItemsCount);

		return _batchEngineImportTaskLocalService.updateBatchEngineImportTask(
			batchEngineImportTask, batchEngineTaskItemDelegate);
	}

	private BatchEngineImportTaskItemReader _getBatchEngineImportTaskItemReader(
			BatchEngineImportTask batchEngineImportTask,
			InputStream inputStream, Map<String, Serializable> parameters)
		throws Exception {

		BatchEngineImportTaskItemReaderBuilder
			batchEngineImportTaskItemReaderBuilder =
				new BatchEngineImportTaskItemReaderBuilder();

		Map<String, Serializable> fieldNameMapping =
			batchEngineImportTask.getFieldNameMapping();

		if (fieldNameMapping == null) {
			fieldNameMapping = Collections.emptyMap();
		}

		BatchEngineTaskContentType batchEngineTaskContentType =
			BatchEngineTaskContentType.valueOf(
				batchEngineImportTask.getContentType());

		return batchEngineImportTaskItemReaderBuilder.
			batchEngineTaskContentType(
				batchEngineTaskContentType
			).csvFileColumnDelimiter(
				_getCSVFileColumnDelimiter(batchEngineImportTask.getCompanyId())
			).fieldNames(
				ListUtil.fromCollection(fieldNameMapping.keySet())
			).inputStream(
				ZipInputStreamUtil.asZipInputStream(inputStream)
			).parameters(
				parameters
			).build();
	}

	private String _getCSVFileColumnDelimiter(long companyId) throws Exception {
		BatchEngineTaskCompanyConfiguration
			batchEngineTaskCompanyConfiguration =
				_configurationProvider.getCompanyConfiguration(
					BatchEngineTaskCompanyConfiguration.class, companyId);

		return batchEngineTaskCompanyConfiguration.csvFileColumnDelimiter();
	}

	private <T> Callable<Void> _getImportItemCallable(
		BatchEngineImportTask batchEngineImportTask,
		BatchEngineTaskItemDelegate<T> batchEngineTaskItemDelegate, T item,
		UnsafeFunction<T, T, Exception> unsafeFunction) {

		return () -> {
			ImportTaskContext importTaskContext = new ImportTaskContext();

			for (ImportTaskPreAction importTaskPreAction :
					_importTaskPreActions) {

				importTaskPreAction.run(
					batchEngineImportTask, batchEngineTaskItemDelegate,
					importTaskContext, item);
			}

			T persistedItem = unsafeFunction.apply(item);

			if (persistedItem == null) {
				return null;
			}

			for (ImportTaskPostAction importTaskPostAction :
					_importTaskPostActions) {

				importTaskPostAction.run(
					batchEngineImportTask, batchEngineTaskItemDelegate,
					importTaskContext, item, persistedItem);
			}

			return null;
		};
	}

	private String _getKey(String key, String modelClassName) {
		if (modelClassName == null) {
			return key;
		}

		return modelClassName + StringPool.POUND + key;
	}

	private Map<String, Serializable> _getParameters(
		BatchEngineImportTask batchEngineImportTask) {

		Map<String, Serializable> parameters =
			batchEngineImportTask.getParameters();

		if (parameters == null) {
			parameters = new HashMap<>();
		}

		return parameters;
	}

	private void _handleException(
			BatchEngineImportTask batchEngineImportTask,
			BatchEngineTaskItemDelegate<?> batchEngineTaskItemDelegate,
			Exception exception1, int processedItemsCount)
		throws Exception {

		if (exception1 instanceof
				BatchEngineImportTaskExecutorException
					batchEngineImportTaskExecutorException) {

			Exception exception2 =
				_unwrapBatchEngineImportTaskExecutorException(
					batchEngineImportTaskExecutorException);

			Object item = batchEngineImportTaskExecutorException.getItem();

			_batchEngineImportTaskExceptionHandlers.forEach(
				batchEngineImportTaskExceptionHandler ->
					batchEngineImportTaskExceptionHandler.handle(
						batchEngineImportTask, batchEngineTaskItemDelegate,
						exception2, item,
						ErrorMessageUtil.getErrorMessage(
							exception2, batchEngineImportTask.getUserId())));
		}

		_batchEngineImportTaskErrorLocalService.addBatchEngineImportTaskError(
			batchEngineImportTask.getCompanyId(),
			batchEngineImportTask.getUserId(),
			batchEngineImportTask.getBatchEngineImportTaskId(), null,
			processedItemsCount,
			ErrorMessageUtil.getErrorMessage(
				exception1, batchEngineImportTask.getUserId()));

		if (batchEngineImportTask.getImportStrategy() ==
				BatchEngineImportTaskConstants.
					IMPORT_STRATEGY_ON_ERROR_CONTINUE) {

			_log.error(exception1);
		}
		else if (batchEngineImportTask.getImportStrategy() ==
					BatchEngineImportTaskConstants.
						IMPORT_STRATEGY_ON_ERROR_FAIL) {

			throw exception1;
		}
	}

	private <T> BatchEngineImportTask _importFile(
			BatchEngineImportTask batchEngineImportTask,
			BatchEngineTaskItemDelegate<T> batchEngineTaskItemDelegate,
			File file, User user)
		throws Throwable {

		Map<String, Serializable> parameters = _getParameters(
			batchEngineImportTask);

		try (InputStream inputStream = new FileInputStream(file);

			BatchEngineImportTaskItemReader batchEngineImportTaskItemReader =
				_getBatchEngineImportTaskItemReader(
					batchEngineImportTask, inputStream, parameters)) {

			BatchEngineTaskExecutorUtil.setContextFields(
				batchEngineImportTask.getCompanyId(),
				batchEngineTaskItemDelegate, parameters, user);

			BatchEngineImportTask finalBatchEngineImportTask =
				batchEngineImportTask;

			batchEngineTaskItemDelegate.setImportItemUnsafeBiConsumer(
				(item, unsafeFunction) -> _importItem(
					finalBatchEngineImportTask, batchEngineTaskItemDelegate,
					item, unsafeFunction));

			List<T> items = new ArrayList<>();

			Class<?> itemClass = _itemClassRegistry.getItemClass(
				batchEngineTaskItemDelegate);

			Set<String> passwordFieldNames = Collections.emptySet();

			if (Validator.isNotNull(PropsValues.BATCH_ENGINE_ENCRYPTION_KEY)) {
				passwordFieldNames = PasswordFieldUtil.getPasswordFieldNames(
					itemClass);
			}

			int processedItemsCount = 0;

			while (true) {
				if (Thread.interrupted()) {
					throw new InterruptedException();
				}

				try {
					T item = _readItem(
						batchEngineImportTask, batchEngineImportTaskItemReader,
						batchEngineImportTask.getFieldNameMapping(), itemClass,
						passwordFieldNames);

					if (item == null) {
						break;
					}

					items.add(item);

					processedItemsCount++;

					ItemIndexThreadLocal.add(processedItemsCount);
				}
				catch (Exception exception) {
					processedItemsCount++;

					_handleException(
						batchEngineImportTask, batchEngineTaskItemDelegate,
						exception, processedItemsCount);
				}

				if (items.size() != batchEngineImportTask.getBatchSize()) {
					continue;
				}

				batchEngineImportTask = _commitItems(
					batchEngineImportTask, batchEngineTaskItemDelegate, items,
					parameters, processedItemsCount);

				BatchEngineTaskExecutorUtil.sendBatchProgressMessage(
					_backgroundTaskStatusMessageSender, processedItemsCount);

				items.clear();

				ItemIndexThreadLocal.clear();
			}

			if (!items.isEmpty()) {
				batchEngineImportTask = _commitItems(
					batchEngineImportTask, batchEngineTaskItemDelegate, items,
					parameters, processedItemsCount);
			}

			if (processedItemsCount > 0) {
				BatchEngineTaskExecutorUtil.sendBatchProgressMessage(
					_backgroundTaskStatusMessageSender, processedItemsCount);
			}
		}

		return batchEngineImportTask;
	}

	private <T> void _importItem(
			BatchEngineImportTask batchEngineImportTask,
			BatchEngineTaskItemDelegate<T> batchEngineTaskItemDelegate, T item,
			UnsafeFunction<T, T, Exception> unsafeFunction)
		throws Exception {

		Callable<Void> importItemCallable = _getImportItemCallable(
			batchEngineImportTask, batchEngineTaskItemDelegate, item,
			unsafeFunction);

		try {

			// Run every item in a nested savepoint. A failing item rolls back
			// to the savepoint, which restores the shared connection to a
			// usable state even on PostgreSQL, where any statement error
			// otherwise aborts the whole transaction. Because the savepoint
			// shares the enclosing connection, there is no second connection
			// that could deadlock against the outer import transaction on
			// databases that take table level write locks.

			TransactionInvokerUtil.invoke(
				_nestedTransactionConfig, importItemCallable);

			LastSessionRecorderHelperUtil.syncLastSessionState();
		}
		catch (Throwable throwable) {
			if ((throwable instanceof NoSuchModelException) &&
				Objects.equals(
					batchEngineImportTask.getOperation(),
					BatchEngineTaskOperation.DELETE.name()) &&
				Objects.equals(
					batchEngineImportTask.getParameterValue("deleteStrategy"),
					DeleteStrategy.DELETE_IF_EXISTS.getDBOperation())) {

				if (_log.isDebugEnabled()) {
					_log.debug(throwable);
				}

				return;
			}

			Exception exception =
				throwable instanceof Exception ? (Exception)throwable :
					new Exception(throwable.getMessage(), throwable);

			_log.error(exception);

			addBatchEngineImportTaskError(
				batchEngineImportTask, batchEngineTaskItemDelegate, exception,
				item, ItemIndexThreadLocal.get());

			if (batchEngineImportTask.getImportStrategy() ==
					BatchEngineImportTaskConstants.
						IMPORT_STRATEGY_ON_ERROR_FAIL) {

				throw exception;
			}
		}
		finally {
			ItemIndexThreadLocal.remove();
		}
	}

	private String _invokeBatchEngineContentProcessors(
		List<BatchEngineContentProcessor> batchEngineContentProcessors,
		Map<String, Object> fieldNameValueMap, String value) {

		if (ListUtil.isEmpty(batchEngineContentProcessors)) {
			return value;
		}

		for (BatchEngineContentProcessor batchEngineContentProcessor :
				batchEngineContentProcessors) {

			value = batchEngineContentProcessor.process(
				value, fieldNameValueMap);
		}

		return value;
	}

	private String _invokeBatchEngineContentProcessors(
		Map<String, Object> fieldNameValueMap, String key,
		String modelClassName, String value) {

		value = _invokeBatchEngineContentProcessors(
			_serviceTrackerMap.getService(key), fieldNameValueMap, value);

		return _invokeBatchEngineContentProcessors(
			_serviceTrackerMap.getService(_getKey(key, modelClassName)),
			fieldNameValueMap, value);
	}

	private Map<String, Object> _processFieldNameValueMap(
		Map<String, Object> map, String modelClassName, String name) {

		Map<String, Object> fieldNameValueMap = Collections.unmodifiableMap(
			map);

		for (Map.Entry<String, Object> entry : map.entrySet()) {
			entry.setValue(
				_processValue(
					entry.getKey(), fieldNameValueMap, modelClassName, name,
					entry.getValue()));
		}

		return map;
	}

	private Object _processValue(
		String fieldName, Map<String, Object> fieldNameValueMap,
		String modelClassName, String parentFieldName, Object value) {

		if (value instanceof List) {
			List<Object> list = (List<Object>)value;

			list.replaceAll(
				item -> _processValue(
					fieldName, fieldNameValueMap, modelClassName,
					parentFieldName, item));
		}
		else if (value instanceof Map) {
			_processFieldNameValueMap(
				(Map<String, Object>)value, modelClassName, fieldName);
		}
		else if (value instanceof String valueString) {
			valueString = _invokeBatchEngineContentProcessors(
				fieldNameValueMap, "*", modelClassName, valueString);

			String key = fieldName;

			if (parentFieldName != null) {
				key = parentFieldName + StringPool.PERIOD + fieldName;
			}

			return _invokeBatchEngineContentProcessors(
				fieldNameValueMap, key, modelClassName, valueString);
		}

		return value;
	}

	private <T> T _readItem(
			BatchEngineImportTask batchEngineImportTask,
			BatchEngineImportTaskItemReader batchEngineImportTaskItemReader,
			Map<String, Serializable> fieldNameMapping, Class<?> itemClass,
			Set<String> passwordFieldNames)
		throws Exception {

		Map<String, Object> fieldNameValueMap =
			batchEngineImportTaskItemReader.read();

		if (fieldNameValueMap == null) {
			return null;
		}

		_languageKeyResolver.expand(
			batchEngineImportTask.getCompanyId(), fieldNameValueMap);

		if (ExportImportThreadLocal.isImportInProcess()) {
			_processFieldNameValueMap(
				fieldNameValueMap, itemClass.getName(), null);
		}

		return (T)BatchEngineImportTaskItemReaderUtil.convertValue(
			batchEngineImportTask, itemClass,
			PasswordFieldUtil.replacePasswordFields(
				BatchEngineImportTaskItemReaderUtil.mapFieldNames(
					fieldNameMapping, fieldNameValueMap),
				passwordFieldNames, PasswordFieldUtil::decrypt),
			_itemReaderPostActions.toList());
	}

	private Exception _unwrapBatchEngineImportTaskExecutorException(
		BatchEngineImportTaskExecutorException
			batchEngineImportTaskExecutorException) {

		Throwable throwable = batchEngineImportTaskExecutorException.getCause();

		if (throwable instanceof Exception) {
			return (Exception)throwable;
		}

		return batchEngineImportTaskExecutorException;
	}

	private void _updateBatchEngineImportTask(
		BatchEngineTaskExecuteStatus batchEngineTaskExecuteStatus,
		BatchEngineImportTask batchEngineImportTask,
		BatchEngineTaskItemDelegate<?> batchEngineTaskItemDelegate,
		Throwable throwable) {

		batchEngineImportTask.setEndTime(new Date());
		batchEngineImportTask.setErrorMessage(
			ErrorMessageUtil.getErrorMessage(
				throwable, batchEngineImportTask.getUserId()));
		batchEngineImportTask.setExecuteStatus(
			batchEngineTaskExecuteStatus.toString());

		batchEngineImportTask =
			_batchEngineImportTaskLocalService.updateBatchEngineImportTask(
				batchEngineImportTask, batchEngineTaskItemDelegate);

		BatchEngineTaskCallbackUtil.sendCallback(
			batchEngineImportTask.getCallbackURL(),
			batchEngineImportTask.getCompanyId(),
			batchEngineImportTask.getExecuteStatus(),
			batchEngineImportTask.getBatchEngineImportTaskId());
	}

	private static final Log _log = LogFactoryUtil.getLog(
		BatchEngineImportTaskExecutorImpl.class);

	private static final TransactionConfig _nestedTransactionConfig =
		TransactionConfig.Factory.create(
			Propagation.NESTED, new Class<?>[] {Exception.class});

	private final ActivationScope _activationScope = new ActivationScope();

	@Reference
	private BackgroundTaskStatusMessageSender
		_backgroundTaskStatusMessageSender;

	@Reference
	private BatchEngineImportTaskErrorLocalService
		_batchEngineImportTaskErrorLocalService;

	private ServiceTrackerList<BatchEngineImportTaskExceptionHandler>
		_batchEngineImportTaskExceptionHandlers;

	@Reference
	private BatchEngineImportTaskLocalService
		_batchEngineImportTaskLocalService;

	@Reference
	private BatchEngineTaskItemDelegateRegistry
		_batchEngineTaskItemDelegateRegistry;

	private final BatchEngineTaskProgressFactory
		_batchEngineTaskProgressFactory = new BatchEngineTaskProgressFactory();

	@Reference
	private ConfigurationProvider _configurationProvider;

	private ServiceTrackerList<ImportTaskPostAction> _importTaskPostActions;
	private ServiceTrackerList<ImportTaskPreAction> _importTaskPreActions;

	@Reference
	private ItemClassRegistry _itemClassRegistry;

	private ServiceTrackerList<ItemReaderPostAction> _itemReaderPostActions;

	@Reference
	private LanguageKeyResolver _languageKeyResolver;

	private ServiceTrackerMap<String, List<BatchEngineContentProcessor>>
		_serviceTrackerMap;

	@Reference
	private UserLocalService _userLocalService;

}