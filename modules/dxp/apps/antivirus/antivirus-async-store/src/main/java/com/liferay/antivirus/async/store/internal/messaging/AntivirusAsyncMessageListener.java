/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.antivirus.async.store.internal.messaging;

import com.liferay.antivirus.async.store.configuration.AntivirusAsyncConfiguration;
import com.liferay.antivirus.async.store.internal.AntivirusAsyncDLStore;
import com.liferay.antivirus.async.store.internal.constants.AntivirusAsyncConstants;
import com.liferay.antivirus.async.store.internal.constants.AntivirusAsyncDestinationNames;
import com.liferay.antivirus.async.store.internal.constants.AntivirusAsyncPortletKeys;
import com.liferay.antivirus.async.store.internal.event.AntivirusAsyncEventListenerManager;
import com.liferay.antivirus.async.store.internal.jmx.AntivirusAsyncStatisticsManager;
import com.liferay.antivirus.async.store.internal.retry.AntivirusAsyncRetryScheduler;
import com.liferay.antivirus.async.store.internal.util.AntivirusAsyncUtil;
import com.liferay.document.library.kernel.antivirus.AntivirusScanner;
import com.liferay.document.library.kernel.antivirus.AntivirusScannerException;
import com.liferay.document.library.kernel.antivirus.AntivirusVirusFoundException;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryLocalService;
import com.liferay.document.library.kernel.service.DLFileVersionLocalService;
import com.liferay.document.library.kernel.store.DLStore;
import com.liferay.document.library.kernel.store.Store;
import com.liferay.document.library.kernel.util.DLValidator;
import com.liferay.osgi.service.tracker.collections.ActivationScope;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.audit.AuditRouter;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.messaging.Destination;
import com.liferay.portal.kernel.messaging.DestinationConfiguration;
import com.liferay.portal.kernel.messaging.DestinationFactory;
import com.liferay.portal.kernel.messaging.Message;
import com.liferay.portal.kernel.messaging.MessageBus;
import com.liferay.portal.kernel.messaging.MessageListener;
import com.liferay.portal.kernel.messaging.MessageRunnable;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserNotificationDeliveryConstants;
import com.liferay.portal.kernel.scheduler.SchedulerEngineHelper;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.UserNotificationEventLocalService;
import com.liferay.portal.kernel.util.File;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.security.audit.event.generators.constants.EventTypes;

import java.io.InputStream;

import java.util.Map;
import java.util.Objects;

import javax.management.DynamicMBean;
import javax.management.NotCompliantMBeanException;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Raymond Augé
 */
@Component(
	configurationPid = "com.liferay.antivirus.async.store.configuration.AntivirusAsyncConfiguration",
	configurationPolicy = ConfigurationPolicy.REQUIRE,
	property = "destination.name=" + AntivirusAsyncDestinationNames.ANTIVIRUS,
	service = MessageListener.class
)
public class AntivirusAsyncMessageListener implements MessageListener {

	@Override
	public void receive(Message message) {
		try {
			_receive(message);
		}
		catch (Exception exception) {
			_antivirusAsyncEventListenerManager.onProcessingError(
				message, exception);

			_antivirusAsyncStatisticsManager.incrementProcessingErrorCount();

			_antivirusAsyncRetryScheduler.schedule(message);
		}
	}

	@Activate
	protected void activate(
			BundleContext bundleContext, Map<String, Object> properties)
		throws NotCompliantMBeanException {

		AntivirusAsyncConfiguration antivirusAsyncConfiguration =
			ConfigurableUtil.createConfigurable(
				AntivirusAsyncConfiguration.class, properties);

		_antivirusAsyncRetryScheduler = _activationScope.add(
			new AntivirusAsyncRetryScheduler(
				bundleContext, this::receive,
				antivirusAsyncConfiguration.retryCronExpression()));

		_antivirusAsyncStatisticsManager = new AntivirusAsyncStatisticsManager(
			_messageBus, _schedulerEngineHelper);

		_activationScope.add(
			bundleContext.registerService(
				DynamicMBean.class, _antivirusAsyncStatisticsManager,
				HashMapDictionaryBuilder.<String, Object>put(
					"jmx.objectname",
					"com.liferay.antivirus:classification=antivirus_async," +
						"name=AntivirusAsyncStatistics"
				).put(
					"jmx.objectname.cache.key", "AntivirusAsyncStatistics"
				).build()));

		DestinationConfiguration destinationConfiguration =
			DestinationConfiguration.createSerialDestinationConfiguration(
				AntivirusAsyncDestinationNames.ANTIVIRUS);

		int maximumQueueSize = antivirusAsyncConfiguration.maximumQueueSize();

		if (maximumQueueSize == 0) {
			maximumQueueSize = Integer.MAX_VALUE;
		}

		destinationConfiguration.setMaximumQueueSize(maximumQueueSize);

		destinationConfiguration.setRejectedExecutionHandler(
			(runnable, threadPoolExecutor) -> {
				MessageRunnable messageRunnable = (MessageRunnable)runnable;

				Message message = messageRunnable.getMessage();

				if (_log.isDebugEnabled()) {
					_log.debug(
						StringBundler.concat(
							"Schedule ",
							AntivirusAsyncUtil.getFileIdentifier(message),
							" for retry because the async antivirus queue is ",
							"overflowing: ", message.getValues()));
				}

				_antivirusAsyncRetryScheduler.scheduleOverflow(message);
			});

		Destination destination = _destinationFactory.createDestination(
			destinationConfiguration);

		_activationScope.add(
			bundleContext.registerService(
				Destination.class, destination,
				MapUtil.singletonDictionary(
					"destination.name", destination.getName())));

		_activationScope.add(
			bundleContext.registerService(
				DLStore.class,
				new AntivirusAsyncDLStore(
					_antivirusAsyncEventListenerManager, _dlValidator, _file,
					_messageBus, _store),
				MapUtil.singletonDictionary("service.ranking", 1000)));
	}

	@Deactivate
	protected void deactivate() {
		_activationScope.close();
	}

	private long _getRepositoryId(
		long companyId, String fileName, long repositoryId,
		String versionLabel) {

		if (_store.hasFile(companyId, repositoryId, fileName, versionLabel)) {
			return repositoryId;
		}

		if (_store.hasFile(
				companyId, AntivirusAsyncConstants.REPOSITORY_ID_QUARANTINE,
				fileName, versionLabel)) {

			return AntivirusAsyncConstants.REPOSITORY_ID_QUARANTINE;
		}

		return repositoryId;
	}

	private String _getVersion(String versionLabel) {
		if (versionLabel == null) {
			return StringPool.BLANK;
		}

		return StringUtil.split(versionLabel, StringPool.TILDE)[0];
	}

	private void _receive(Message message) throws Exception {
		long classPK = message.getLong("classPK");
		long companyId = message.getLong("companyId");
		long repositoryId = message.getLong("repositoryId");
		String fileName = message.getString("fileName");
		String versionLabel = message.getString("versionLabel");

		if (classPK > 0) {
			repositoryId = _getRepositoryId(
				companyId, fileName, repositoryId, versionLabel);
		}

		boolean fileExists = _store.hasFile(
			companyId, repositoryId, fileName, versionLabel);

		if (!fileExists) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					StringBundler.concat(
						AntivirusAsyncUtil.getFileIdentifier(message),
						" is no longer present: ", message.getValues()));
			}

			_antivirusAsyncEventListenerManager.onMissing(message);

			_antivirusAsyncRetryScheduler.unschedule(message);

			return;
		}

		try (InputStream inputStream = _store.getFileAsStream(
				companyId, repositoryId, fileName, versionLabel)) {

			_antivirusScanner.scan(inputStream);

			if (_log.isDebugEnabled()) {
				_log.debug(
					StringBundler.concat(
						AntivirusAsyncUtil.getFileIdentifier(message),
						" was scanned successfully: ", message.getValues()));
			}

			_antivirusAsyncEventListenerManager.onSuccess(message);

			_antivirusAsyncStatisticsManager.incrementTotalScannedCount();

			_antivirusAsyncRetryScheduler.unschedule(message);
		}
		catch (AntivirusScannerException antivirusScannerException) {
			int type = antivirusScannerException.getType();

			if (antivirusScannerException instanceof
					AntivirusVirusFoundException) {

				AntivirusVirusFoundException antivirusVirusFoundException =
					(AntivirusVirusFoundException)antivirusScannerException;

				if (classPK <= 0) {
					if (_log.isDebugEnabled()) {
						_log.debug(
							StringBundler.concat(
								"Antivirus scanner detected a virus in the ",
								"file ", fileName),
							antivirusScannerException);
					}

					// Quarantine original file

					_store.addFile(
						companyId,
						AntivirusAsyncConstants.REPOSITORY_ID_QUARANTINE,
						fileName, versionLabel,
						_store.getFileAsStream(
							companyId, repositoryId, fileName, versionLabel));

					// Delete original file

					_store.deleteFile(
						companyId, repositoryId, fileName, versionLabel);
				}
				else {
					String sourceFileName = message.getString("sourceFileName");

					if (_log.isDebugEnabled()) {
						_log.debug(
							StringBundler.concat(
								"Antivirus scanner detected a virus in the ",
								"file ", fileName),
							antivirusScannerException);
					}

					int fileVersionsCount =
						_dlFileVersionLocalService.getFileVersionsCount(
							classPK, WorkflowConstants.STATUS_ANY);

					DLFileEntry dlFileEntry =
						_dlFileEntryLocalService.getDLFileEntry(classPK);

					String version = _getVersion(versionLabel);

					if (fileVersionsCount <= 1) {
						_dlAppLocalService.deleteFileEntry(classPK);
					}
					else if (!Objects.equals(
								version,
								DLFileEntryConstants.
									PRIVATE_WORKING_COPY_VERSION)) {

						_dlFileEntryLocalService.deleteFileVersion(
							dlFileEntry.getUserId(),
							dlFileEntry.getFileEntryId(), version);
					}

					_store.deleteFile(
						companyId, repositoryId, fileName, versionLabel);

					String userEmailAddress = StringPool.BLANK;
					long userId = message.getLong("userId");
					String userName = StringPool.BLANK;

					if (userId != 0) {
						User user = _userLocalService.getUser(userId);

						userEmailAddress = user.getEmailAddress();
						userName = user.getFullName();
					}

					_auditRouter.route(
						new AuditMessage(
							companyId, 0, StringPool.BLANK,
							JSONUtil.put(
								"fileEntryId", classPK
							).put(
								"fileName", sourceFileName
							).put(
								"userEmailAddress", userEmailAddress
							).put(
								"userId", userId
							).put(
								"userName", userName
							).put(
								"virusName",
								antivirusVirusFoundException.getVirusName()
							),
							DLFileEntry.class.getName(),
							String.valueOf(classPK), EventTypes.DELETE, null));

					ServiceContext serviceContext = new ServiceContext();

					serviceContext.setCompanyId(companyId);
					serviceContext.setUuid(dlFileEntry.getUuid());

					_userNotificationEventLocalService.addUserNotificationEvent(
						userId,
						AntivirusAsyncPortletKeys.ANTIVIRUS_ASYNC_NOTIFICATION,
						System.currentTimeMillis(),
						UserNotificationDeliveryConstants.TYPE_WEBSITE, 0,
						JSONUtil.put(
							"companyId", companyId
						).put(
							"fileName", sourceFileName
						).put(
							"repositoryId", repositoryId
						).put(
							"version", version
						).put(
							"versionLabel", versionLabel
						).put(
							"virusName",
							antivirusVirusFoundException.getVirusName()
						).toString(),
						false, serviceContext);
				}

				_antivirusAsyncEventListenerManager.onVirusFound(
					message, antivirusVirusFoundException,
					antivirusVirusFoundException.getVirusName());

				_antivirusAsyncStatisticsManager.incrementTotalScannedCount();
				_antivirusAsyncStatisticsManager.incrementVirusFoundCount();

				_antivirusAsyncRetryScheduler.unschedule(message);
			}
			else if (type == AntivirusScannerException.SIZE_LIMIT_EXCEEDED) {
				_antivirusAsyncEventListenerManager.onSizeExceeded(
					message, antivirusScannerException);

				_antivirusAsyncStatisticsManager.incrementSizeExceededCount();

				_antivirusAsyncRetryScheduler.unschedule(message);
			}
			else {
				throw antivirusScannerException;
			}
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		AntivirusAsyncMessageListener.class);

	private final ActivationScope _activationScope = new ActivationScope();

	@Reference
	private AntivirusAsyncEventListenerManager
		_antivirusAsyncEventListenerManager;

	private AntivirusAsyncRetryScheduler _antivirusAsyncRetryScheduler;
	private AntivirusAsyncStatisticsManager _antivirusAsyncStatisticsManager;

	@Reference
	private AntivirusScanner _antivirusScanner;

	@Reference
	private AuditRouter _auditRouter;

	@Reference
	private DestinationFactory _destinationFactory;

	@Reference
	private DLAppLocalService _dlAppLocalService;

	@Reference
	private DLFileEntryLocalService _dlFileEntryLocalService;

	@Reference
	private DLFileVersionLocalService _dlFileVersionLocalService;

	@Reference
	private DLValidator _dlValidator;

	@Reference
	private File _file;

	@Reference
	private MessageBus _messageBus;

	@Reference
	private SchedulerEngineHelper _schedulerEngineHelper;

	@Reference(target = "(default=true)")
	private Store _store;

	@Reference
	private UserLocalService _userLocalService;

	@Reference
	private UserNotificationEventLocalService
		_userNotificationEventLocalService;

}