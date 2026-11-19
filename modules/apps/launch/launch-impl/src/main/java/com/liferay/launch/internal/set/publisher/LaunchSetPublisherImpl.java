/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.launch.internal.set.publisher;

import com.liferay.launch.internal.background.task.LaunchSetPublishBackgroundTaskExecutor;
import com.liferay.launch.internal.constants.LaunchDestinationNames;
import com.liferay.launch.internal.set.util.LaunchSetUtil;
import com.liferay.launch.set.publisher.LaunchSetPublisher;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.backgroundtask.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskManager;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.messaging.Message;
import com.liferay.portal.kernel.scheduler.SchedulerEngineHelper;
import com.liferay.portal.kernel.scheduler.SchedulerException;
import com.liferay.portal.kernel.scheduler.StorageType;
import com.liferay.portal.kernel.scheduler.TriggerFactory;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import java.io.Serializable;

import java.util.Date;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Alejandro Tardín
 * @author Jose Luis Navarro
 */
@Component(service = LaunchSetPublisher.class)
public class LaunchSetPublisherImpl implements LaunchSetPublisher {

	@Override
	public void publish(long launchSetId, long userId) throws PortalException {
		ObjectEntry launchSetObjectEntry =
			LaunchSetUtil.getLaunchSetObjectEntry(launchSetId);

		if (launchSetObjectEntry.getStatus() ==
				WorkflowConstants.STATUS_APPROVED) {

			throw new PortalException(
				"Launch set " + launchSetId + " was already published");
		}

		_validateNotBeingPublished(launchSetId);

		_deleteLaunchSetErrors(launchSetObjectEntry);

		_backgroundTaskManager.addBackgroundTask(
			userId, BackgroundTaskConstants.GROUP_ID_DEFAULT,
			String.valueOf(launchSetId), null,
			LaunchSetPublishBackgroundTaskExecutor.class,
			HashMapBuilder.<String, Serializable>put(
				"launchSetId", launchSetId
			).put(
				"scheduled",
				launchSetObjectEntry.getStatus() ==
					WorkflowConstants.STATUS_SCHEDULED
			).build(),
			null);
	}

	@Override
	public void schedulePublish(Date date, long launchSetId, long userId)
		throws PortalException {

		ObjectEntry launchSetObjectEntry =
			LaunchSetUtil.getLaunchSetObjectEntry(launchSetId);

		if (launchSetObjectEntry.getStatus() !=
				WorkflowConstants.STATUS_DRAFT) {

			throw new PortalException(
				"Launch set " + launchSetId + " must be open to be scheduled");
		}

		if ((date == null) ||
			(date.getTime() < (System.currentTimeMillis() + Time.MINUTE))) {

			SchedulerException schedulerException = new SchedulerException(
				"Launch set " + launchSetId +
					" must be scheduled at least one minute in the future");

			schedulerException.setType(
				SchedulerException.TYPE_INVALID_START_DATE);

			throw schedulerException;
		}

		_validateNotBeingPublished(launchSetId);

		_deleteLaunchSetErrors(launchSetObjectEntry);

		ServiceContext serviceContext = _createServiceContext(
			launchSetObjectEntry, userId);

		_updateScheduledDate(
			date, launchSetObjectEntry, serviceContext, userId);

		_objectEntryLocalService.updateStatus(
			userId, launchSetId, WorkflowConstants.STATUS_SCHEDULED,
			serviceContext);

		Message message = new Message();

		message.put("companyId", launchSetObjectEntry.getCompanyId());
		message.put("launchSetId", launchSetId);
		message.put("userId", userId);

		_deleteJob(launchSetObjectEntry);

		_schedulerEngineHelper.schedule(
			_triggerFactory.createTrigger(
				_getJobName(launchSetObjectEntry),
				LaunchDestinationNames.LAUNCH_SET_SCHEDULED_PUBLISH, date, null,
				0, null),
			StorageType.PERSISTED, String.valueOf(launchSetId),
			LaunchDestinationNames.LAUNCH_SET_SCHEDULED_PUBLISH, message);
	}

	@Override
	public void unschedulePublish(long launchSetId) throws PortalException {
		ObjectEntry launchSetObjectEntry =
			LaunchSetUtil.getLaunchSetObjectEntry(launchSetId);

		_validateNotPublishing(launchSetId);

		if (launchSetObjectEntry.getStatus() ==
				WorkflowConstants.STATUS_SCHEDULED) {

			long userId = PrincipalThreadLocal.getUserId();

			ServiceContext serviceContext = _createServiceContext(
				launchSetObjectEntry, userId);

			_objectEntryLocalService.updateStatus(
				userId, launchSetId, WorkflowConstants.STATUS_DRAFT,
				serviceContext);

			_updateScheduledDate(
				null, launchSetObjectEntry, serviceContext, userId);
		}

		_deleteJob(launchSetObjectEntry);
	}

	private ServiceContext _createServiceContext(
		ObjectEntry launchSetObjectEntry, long userId) {

		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setCompanyId(launchSetObjectEntry.getCompanyId());
		serviceContext.setUserId(userId);
		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		return serviceContext;
	}

	private void _deleteJob(ObjectEntry launchSetObjectEntry)
		throws PortalException {

		_schedulerEngineHelper.delete(
			_getJobName(launchSetObjectEntry),
			LaunchDestinationNames.LAUNCH_SET_SCHEDULED_PUBLISH,
			StorageType.PERSISTED);
	}

	private void _deleteLaunchSetErrors(ObjectEntry launchSetObjectEntry)
		throws PortalException {

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.getObjectRelationship(
				launchSetObjectEntry.getObjectDefinitionId(),
				"launchSetToLaunchSetErrors");

		for (ObjectEntry launchSetErrorObjectEntry :
				_objectEntryLocalService.getRelatedObjectEntries(
					launchSetObjectEntry.getGroupId(),
					objectRelationship.getObjectRelationshipId(), null, false,
					launchSetObjectEntry.getObjectEntryId(), true, null,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null)) {

			_objectEntryLocalService.deleteObjectEntry(
				launchSetErrorObjectEntry);
		}
	}

	private String _getJobName(ObjectEntry launchSetObjectEntry) {
		return StringBundler.concat(
			launchSetObjectEntry.getObjectEntryId(), StringPool.AT,
			launchSetObjectEntry.getCompanyId());
	}

	private void _updateScheduledDate(
			Date date, ObjectEntry launchSetObjectEntry,
			ServiceContext serviceContext, long userId)
		throws PortalException {

		Map<String, Serializable> values = launchSetObjectEntry.getValues();

		values.put("scheduledDate", date);

		_objectEntryLocalService.updateObjectEntry(
			userId, launchSetObjectEntry.getObjectEntryId(),
			launchSetObjectEntry.getObjectEntryFolderId(), values,
			serviceContext);
	}

	private void _validateNotBeingPublished(long launchSetId)
		throws PortalException {

		int backgroundTasksCount =
			_backgroundTaskManager.getBackgroundTasksCount(
				BackgroundTaskConstants.GROUP_ID_DEFAULT,
				String.valueOf(launchSetId),
				LaunchSetPublishBackgroundTaskExecutor.class.getName(), false);

		if (backgroundTasksCount > 0) {
			throw new PortalException(
				"Launch set " + launchSetId + " is already being published");
		}
	}

	private void _validateNotPublishing(long launchSetId)
		throws PortalException {

		for (BackgroundTask backgroundTask :
				_backgroundTaskManager.getBackgroundTasks(
					BackgroundTaskConstants.GROUP_ID_DEFAULT,
					LaunchSetPublishBackgroundTaskExecutor.class.getName(),
					BackgroundTaskConstants.STATUS_IN_PROGRESS)) {

			if (Objects.equals(
					backgroundTask.getName(), String.valueOf(launchSetId))) {

				throw new PortalException(
					"Launch set " + launchSetId +
						" is already being published");
			}
		}
	}

	@Reference
	private BackgroundTaskManager _backgroundTaskManager;

	@Reference
	private ObjectEntryLocalService _objectEntryLocalService;

	@Reference
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	@Reference
	private SchedulerEngineHelper _schedulerEngineHelper;

	@Reference
	private TriggerFactory _triggerFactory;

}