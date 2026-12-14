/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.test.util;

import com.liferay.batch.engine.test.util.BatchEngineTestUtil;
import com.liferay.counter.kernel.service.CounterLocalServiceUtil;
import com.liferay.exportimport.kernel.background.task.BackgroundTaskExecutorNames;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalServiceUtil;
import com.liferay.object.service.ObjectEntryLocalServiceUtil;
import com.liferay.portal.background.task.model.BackgroundTask;
import com.liferay.portal.background.task.service.BackgroundTaskLocalServiceUtil;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;

import java.io.Serializable;

import java.util.HashMap;

/**
 * @author Adolfo Pérez
 */
public class RemoteImportProcessTestUtil {

	public static BackgroundTask addExportBackgroundTask() throws Exception {
		BackgroundTask backgroundTask =
			BackgroundTaskLocalServiceUtil.createBackgroundTask(
				CounterLocalServiceUtil.increment());

		Group group = GroupLocalServiceUtil.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CONTROL_PANEL);

		backgroundTask.setGroupId(group.getGroupId());

		backgroundTask.setCompanyId(TestPropsValues.getCompanyId());
		backgroundTask.setUserId(TestPropsValues.getUserId());
		backgroundTask.setName(RandomTestUtil.randomString());
		backgroundTask.setTaskExecutorClassName(
			BackgroundTaskExecutorNames.LAYOUT_EXPORT_BACKGROUND_TASK_EXECUTOR);
		backgroundTask.setTaskContextMap(new HashMap<>());
		backgroundTask.setCompleted(true);
		backgroundTask.setStatus(BackgroundTaskConstants.STATUS_SUCCESSFUL);

		return BackgroundTaskLocalServiceUtil.updateBackgroundTask(
			backgroundTask);
	}

	public static ObjectEntry addRemoteImportProcessObjectEntry(
			BackgroundTask exportBackgroundTask, int importStatus,
			ObjectEntry remoteInstanceObjectEntry, long userId)
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionLocalServiceUtil.
				getObjectDefinitionByExternalReferenceCode(
					"L_REMOTE_IMPORT_PROCESS", TestPropsValues.getCompanyId());

		ObjectEntry objectEntry = ObjectEntryLocalServiceUtil.addObjectEntry(
			0, userId, objectDefinition.getObjectDefinitionId(), 0, null,
			HashMapBuilder.<String, Serializable>put(
				"exportProcessId", exportBackgroundTask.getBackgroundTaskId()
			).put(
				"r_remoteInstanceToRemoteImportProcesses_c_remoteInstanceId",
				remoteInstanceObjectEntry.getObjectEntryId()
			).build(),
			ServiceContextTestUtil.getServiceContext());

		return ObjectEntryLocalServiceUtil.partialUpdateObjectEntry(
			userId, objectEntry.getObjectEntryId(), 0,
			HashMapBuilder.<String, Serializable>put(
				"importStatus", importStatus
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	public static ObjectEntry addRemoteInstanceObjectEntry() throws Exception {
		return addRemoteInstanceObjectEntry(RandomTestUtil.randomString(), 0);
	}

	public static ObjectEntry addRemoteInstanceObjectEntry(
			String hostname, int port)
		throws Exception {

		BatchEngineTestUtil.processBatchEngineUnits(
			"com.liferay.exportimport.service",
			RemoteImportProcessTestUtil.class,
			new String[] {
				".com.liferay.exportimport.internal.batch.01.object.definition"
			});

		ObjectDefinition objectDefinition =
			ObjectDefinitionLocalServiceUtil.
				getObjectDefinitionByExternalReferenceCode(
					"L_REMOTE_INSTANCE", TestPropsValues.getCompanyId());

		return ObjectEntryLocalServiceUtil.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), 0, null,
			HashMapBuilder.<String, Serializable>put(
				"clientId", RandomTestUtil.randomString()
			).put(
				"clientSecret", RandomTestUtil.randomString()
			).put(
				"hostname", hostname
			).put(
				"name", RandomTestUtil.randomString()
			).put(
				"port", port
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	public static void deleteRemoteImportBackgroundTasks() throws Exception {
		Group group = GroupLocalServiceUtil.getCompanyGroup(
			TestPropsValues.getCompanyId());

		for (BackgroundTask backgroundTask :
				BackgroundTaskLocalServiceUtil.getBackgroundTasks(
					group.getGroupId(),
					"com.liferay.exportimport.internal.background.task." +
						"RemoteImportBackgroundTaskExecutor")) {

			BackgroundTaskLocalServiceUtil.deleteBackgroundTask(backgroundTask);
		}
	}

}