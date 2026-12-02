/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.batch.engine.test.util.BatchEngineTestUtil;
import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.exportimport.kernel.background.task.BackgroundTaskExecutorNames;
import com.liferay.object.exception.ObjectEntryValuesException;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.portal.background.task.model.BackgroundTask;
import com.liferay.portal.background.task.service.BackgroundTaskLocalService;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.Serializable;

import java.util.HashMap;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Adolfo Pérez
 */
@FeatureFlag("LPD-71352")
@RunWith(Arquillian.class)
public class RemoteInstanceRelevantObjectEntryModelListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		BatchEngineTestUtil.processBatchEngineUnits(
			"com.liferay.exportimport.service",
			RemoteInstanceRelevantObjectEntryModelListenerTest.class,
			new String[] {
				".com.liferay.exportimport.internal.batch.01.object.definition"
			});

		Group group = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CONTROL_PANEL);

		_backgroundTask = _backgroundTaskLocalService.createBackgroundTask(
			_counterLocalService.increment());

		_backgroundTask.setGroupId(group.getGroupId());
		_backgroundTask.setCompanyId(TestPropsValues.getCompanyId());
		_backgroundTask.setUserId(TestPropsValues.getUserId());
		_backgroundTask.setName(RandomTestUtil.randomString());
		_backgroundTask.setTaskExecutorClassName(
			BackgroundTaskExecutorNames.LAYOUT_EXPORT_BACKGROUND_TASK_EXECUTOR);
		_backgroundTask.setTaskContextMap(new HashMap<>());
		_backgroundTask.setCompleted(true);
		_backgroundTask.setStatus(BackgroundTaskConstants.STATUS_SUCCESSFUL);

		_backgroundTask = _backgroundTaskLocalService.updateBackgroundTask(
			_backgroundTask);

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "RemoteInstance");

		_remoteInstanceObjectEntry = _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), 0, null,
			HashMapBuilder.<String, Serializable>put(
				"clientId", RandomTestUtil.randomString()
			).put(
				"clientSecret", RandomTestUtil.randomString()
			).put(
				"hostname", RandomTestUtil.randomString()
			).put(
				"name", RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	@After
	public void tearDown() throws Exception {
		ObjectEntry remoteInstanceObjectEntry =
			_objectEntryLocalService.fetchObjectEntry(
				_remoteInstanceObjectEntry.getObjectEntryId());

		if (remoteInstanceObjectEntry != null) {

			// The remote instance cannot be deleted while it has remote imports
			// in progress

			_objectEntryLocalService.partialUpdateObjectEntry(
				TestPropsValues.getUserId(),
				_remoteImportProcessObjectEntry.getObjectEntryId(), 0,
				HashMapBuilder.<String, Serializable>put(
					"importStatus", BackgroundTaskConstants.STATUS_FAILED
				).build(),
				ServiceContextTestUtil.getServiceContext());

			// The rule would delete the remote instance without its remote
			// import processes

			_objectEntryLocalService.deleteObjectEntry(
				remoteInstanceObjectEntry);
		}

		Group group = _groupLocalService.getCompanyGroup(
			TestPropsValues.getCompanyId());

		for (BackgroundTask backgroundTask :
				_backgroundTaskLocalService.getBackgroundTasks(
					group.getGroupId(),
					"com.liferay.exportimport.internal.background.task." +
						"RemoteImportBackgroundTaskExecutor")) {

			_backgroundTaskLocalService.deleteBackgroundTask(backgroundTask);
		}
	}

	@Test
	public void testOnBeforeRemove() throws Exception {
		_remoteImportProcessObjectEntry = _addRemoteImportProcessObjectEntry();

		_testOnBeforeRemoveWithRemoteImportProcessInProgress();
		_testOnBeforeRemoveWithoutRemoteImportProcessInProgress();
	}

	private ObjectEntry _addRemoteImportProcessObjectEntry() throws Exception {
		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "RemoteImportProcess");

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), 0, null,
			HashMapBuilder.<String, Serializable>put(
				"exportProcessId", _backgroundTask.getBackgroundTaskId()
			).put(
				"r_remoteInstanceToRemoteImportProcesses_c_remoteInstanceId",
				_remoteInstanceObjectEntry.getObjectEntryId()
			).build(),
			ServiceContextTestUtil.getServiceContext());

		return _objectEntryLocalService.partialUpdateObjectEntry(
			TestPropsValues.getUserId(), objectEntry.getObjectEntryId(), 0,
			HashMapBuilder.<String, Serializable>put(
				"importStatus", BackgroundTaskConstants.STATUS_IN_PROGRESS
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	private void _testOnBeforeRemoveWithRemoteImportProcessInProgress()
		throws Exception {

		try {
			_objectEntryLocalService.deleteObjectEntry(
				_remoteInstanceObjectEntry.getObjectEntryId());

			Assert.fail();
		}
		catch (ModelListenerException modelListenerException) {
			Throwable throwable = modelListenerException.getCause();

			Assert.assertTrue(
				throwable instanceof
					ObjectEntryValuesException.InvalidObjectField);

			ObjectEntryValuesException.InvalidObjectField invalidObjectField =
				(ObjectEntryValuesException.InvalidObjectField)throwable;

			Assert.assertEquals(
				"the-remote-environment-cannot-be-deleted-while-it-has-" +
					"remote-imports-in-progress",
				invalidObjectField.getMessageKey());
		}

		Assert.assertNotNull(
			_objectEntryLocalService.fetchObjectEntry(
				_remoteImportProcessObjectEntry.getObjectEntryId()));
		Assert.assertNotNull(
			_objectEntryLocalService.fetchObjectEntry(
				_remoteInstanceObjectEntry.getObjectEntryId()));
	}

	private void _testOnBeforeRemoveWithoutRemoteImportProcessInProgress()
		throws Exception {

		_objectEntryLocalService.partialUpdateObjectEntry(
			TestPropsValues.getUserId(),
			_remoteImportProcessObjectEntry.getObjectEntryId(), 0,
			HashMapBuilder.<String, Serializable>put(
				"importStatus", BackgroundTaskConstants.STATUS_SUCCESSFUL
			).build(),
			ServiceContextTestUtil.getServiceContext());

		_objectEntryLocalService.deleteObjectEntry(
			_remoteInstanceObjectEntry.getObjectEntryId());

		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(
				_remoteImportProcessObjectEntry.getObjectEntryId()));
		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(
				_remoteInstanceObjectEntry.getObjectEntryId()));
	}

	@DeleteAfterTestRun
	private BackgroundTask _backgroundTask;

	@Inject
	private BackgroundTaskLocalService _backgroundTaskLocalService;

	@Inject
	private CounterLocalService _counterLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	private ObjectEntry _remoteImportProcessObjectEntry;
	private ObjectEntry _remoteInstanceObjectEntry;

}