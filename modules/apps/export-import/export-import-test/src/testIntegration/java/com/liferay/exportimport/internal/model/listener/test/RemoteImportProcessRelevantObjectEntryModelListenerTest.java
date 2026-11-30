/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.internal.test.util.RemoteImportProcessTestUtil;
import com.liferay.object.exception.ObjectFieldReadOnlyException;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.portal.background.task.model.BackgroundTask;
import com.liferay.portal.background.task.service.BackgroundTaskLocalService;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.Serializable;

import java.util.Date;
import java.util.Map;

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
public class RemoteImportProcessRelevantObjectEntryModelListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_exportBackgroundTask =
			RemoteImportProcessTestUtil.addExportBackgroundTask();
		_remoteInstanceObjectEntry =
			RemoteImportProcessTestUtil.addRemoteInstanceObjectEntry();
	}

	@After
	public void tearDown() throws Exception {
		RemoteImportProcessTestUtil.deleteRemoteImportBackgroundTasks();
	}

	@Test
	public void testOnBeforeUpdate() throws Exception {
		_testOnBeforeUpdateWithCompletedImportStatus();
		_testOnBeforeUpdateWithDifferentExportProcessId();
		_testOnBeforeUpdateWithDifferentRemoteInstanceId();
		_testOnBeforeUpdateWithSameExportProcessIdAndRemoteInstanceId();
	}

	private ObjectEntry _addRemoteImportProcessObjectEntry(int importStatus)
		throws Exception {

		return RemoteImportProcessTestUtil.addRemoteImportProcessObjectEntry(
			_exportBackgroundTask, importStatus, _remoteInstanceObjectEntry,
			TestPropsValues.getUserId());
	}

	private void _testOnBeforeUpdateWithCompletedImportStatus()
		throws Exception {

		ObjectEntry objectEntry = _addRemoteImportProcessObjectEntry(
			BackgroundTaskConstants.STATUS_SUCCESSFUL);

		Date expirationDate = objectEntry.getExpirationDate();

		long delta =
			expirationDate.getTime() - System.currentTimeMillis() - Time.DAY;

		Assert.assertTrue(Math.abs(delta) < Time.MINUTE);
	}

	private void _testOnBeforeUpdateWithDifferentExportProcessId()
		throws Exception {

		ObjectEntry objectEntry = _addRemoteImportProcessObjectEntry(
			BackgroundTaskConstants.STATUS_IN_PROGRESS);

		BackgroundTask exportBackgroundTask =
			RemoteImportProcessTestUtil.addExportBackgroundTask();

		AssertUtils.assertFailure(
			ObjectFieldReadOnlyException.class,
			"Object field exportProcessId is read only",
			() -> _updateObjectEntry(
				exportBackgroundTask.getBackgroundTaskId(), objectEntry,
				_remoteInstanceObjectEntry.getObjectEntryId()));

		_backgroundTaskLocalService.deleteBackgroundTask(exportBackgroundTask);
	}

	private void _testOnBeforeUpdateWithDifferentRemoteInstanceId()
		throws Exception {

		ObjectEntry objectEntry = _addRemoteImportProcessObjectEntry(
			BackgroundTaskConstants.STATUS_IN_PROGRESS);

		ObjectEntry remoteInstanceObjectEntry =
			RemoteImportProcessTestUtil.addRemoteInstanceObjectEntry();

		AssertUtils.assertFailure(
			ObjectFieldReadOnlyException.class,
			"Object field r_remoteInstanceToRemoteImportProcesses_c_" +
				"remoteInstanceId is read only",
			() -> _updateObjectEntry(
				_exportBackgroundTask.getBackgroundTaskId(), objectEntry,
				remoteInstanceObjectEntry.getObjectEntryId()));

		_objectEntryLocalService.deleteObjectEntry(remoteInstanceObjectEntry);
	}

	private void _testOnBeforeUpdateWithSameExportProcessIdAndRemoteInstanceId()
		throws Exception {

		ObjectEntry objectEntry = _updateObjectEntry(
			_exportBackgroundTask.getBackgroundTaskId(),
			_addRemoteImportProcessObjectEntry(
				BackgroundTaskConstants.STATUS_IN_PROGRESS),
			_remoteInstanceObjectEntry.getObjectEntryId());

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertEquals(
			_exportBackgroundTask.getBackgroundTaskId(),
			MapUtil.getLong(values, "exportProcessId"));
		Assert.assertEquals(
			_remoteInstanceObjectEntry.getObjectEntryId(),
			MapUtil.getLong(
				values,
				"r_remoteInstanceToRemoteImportProcesses_c_remoteInstanceId"));
	}

	private ObjectEntry _updateObjectEntry(
			long exportProcessId, ObjectEntry objectEntry,
			long remoteInstanceId)
		throws Exception {

		return _objectEntryLocalService.updateObjectEntry(
			TestPropsValues.getUserId(), objectEntry.getObjectEntryId(), 0,
			HashMapBuilder.<String, Serializable>put(
				"exportProcessId", exportProcessId
			).put(
				"r_remoteInstanceToRemoteImportProcesses_c_remoteInstanceId",
				remoteInstanceId
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	@Inject
	private BackgroundTaskLocalService _backgroundTaskLocalService;

	@DeleteAfterTestRun
	private BackgroundTask _exportBackgroundTask;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@DeleteAfterTestRun
	private ObjectEntry _remoteInstanceObjectEntry;

}