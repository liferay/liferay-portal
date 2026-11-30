/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.scheduler.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.internal.test.util.RemoteImportProcessTestUtil;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.portal.background.task.model.BackgroundTask;
import com.liferay.portal.background.task.service.BackgroundTaskLocalService;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserNotificationEvent;
import com.liferay.portal.kernel.scheduler.SchedulerJobConfiguration;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserNotificationEventLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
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
public class CheckRemoteImportProcessesSchedulerJobConfigurationTest {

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
			RemoteImportProcessTestUtil.addRemoteInstanceObjectEntry(
				"localhost", 1);
		_user = UserTestUtil.addUser();
	}

	@After
	public void tearDown() throws Exception {
		for (ObjectEntry remoteImportProcessObjectEntry :
				_remoteImportProcessObjectEntries) {

			_objectEntryLocalService.deleteObjectEntry(
				remoteImportProcessObjectEntry.getObjectEntryId());
		}

		_objectEntryLocalService.deleteObjectEntry(_remoteInstanceObjectEntry);

		_backgroundTaskLocalService.deleteBackgroundTask(_exportBackgroundTask);
	}

	@Test
	public void testGetCompanyJobExecutorUnsafeConsumer() throws Exception {
		_testGetCompanyJobExecutorUnsafeConsumerWithCheckError();
		_testGetCompanyJobExecutorUnsafeConsumerWithSustainedCheckError();
	}

	private ObjectEntry _addRemoteImportProcessObjectEntry() throws Exception {
		ObjectEntry objectEntry =
			RemoteImportProcessTestUtil.addRemoteImportProcessObjectEntry(
				_exportBackgroundTask,
				BackgroundTaskConstants.STATUS_IN_PROGRESS,
				_remoteInstanceObjectEntry, _user.getUserId());

		_remoteImportProcessObjectEntries.add(objectEntry);

		return objectEntry;
	}

	private void _assertValues(
			int importStatus, ObjectEntry objectEntry, int retryDelayMinutes)
		throws Exception {

		objectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertEquals(
			importStatus, MapUtil.getInteger(values, "importStatus"));
		Assert.assertEquals(
			retryDelayMinutes, MapUtil.getInteger(values, "retryDelayMinutes"));
	}

	private void _checkRemoteImportProcesses() throws Exception {
		UnsafeConsumer<Long, Exception> unsafeConsumer =
			_schedulerJobConfiguration.getCompanyJobExecutorUnsafeConsumer();

		unsafeConsumer.accept(TestPropsValues.getCompanyId());
	}

	private int _getCancelledUserNotificationEventsCount() throws Exception {
		List<UserNotificationEvent> userNotificationEvents =
			_userNotificationEventLocalService.getUserNotificationEvents(
				_user.getUserId(), QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		int count = 0;

		for (UserNotificationEvent userNotificationEvent :
				userNotificationEvents) {

			JSONObject jsonObject = _jsonFactory.createJSONObject(
				userNotificationEvent.getPayload());

			if (jsonObject.getInt("status") !=
					BackgroundTaskConstants.STATUS_CANCELLED) {

				continue;
			}

			count++;
		}

		return count;
	}

	private void _testGetCompanyJobExecutorUnsafeConsumerWithCheckError()
		throws Exception {

		ObjectEntry objectEntry = _addRemoteImportProcessObjectEntry();

		_checkRemoteImportProcesses();

		_assertValues(
			BackgroundTaskConstants.STATUS_IN_PROGRESS, objectEntry, 1);

		_checkRemoteImportProcesses();

		_assertValues(
			BackgroundTaskConstants.STATUS_IN_PROGRESS, objectEntry, 1);

		_updateRetryDelayMinutes(objectEntry, 8);

		_checkRemoteImportProcesses();

		_assertValues(
			BackgroundTaskConstants.STATUS_IN_PROGRESS, objectEntry, 16);

		Assert.assertEquals(0, _getCancelledUserNotificationEventsCount());
	}

	private void _testGetCompanyJobExecutorUnsafeConsumerWithSustainedCheckError()
		throws Exception {

		ObjectEntry objectEntry = _addRemoteImportProcessObjectEntry();

		_updateRetryDelayMinutes(objectEntry, 32);

		_checkRemoteImportProcesses();

		_assertValues(BackgroundTaskConstants.STATUS_CANCELLED, objectEntry, 0);

		objectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		Assert.assertTrue(
			Validator.isNotNull(
				MapUtil.getString(objectEntry.getValues(), "errorMessage")));

		Assert.assertEquals(1, _getCancelledUserNotificationEventsCount());
	}

	private void _updateRetryDelayMinutes(
			ObjectEntry objectEntry, int retryDelayMinutes)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setModifiedDate(
			new Date(
				System.currentTimeMillis() -
					(retryDelayMinutes * Time.MINUTE)));

		_objectEntryLocalService.partialUpdateObjectEntry(
			_user.getUserId(), objectEntry.getObjectEntryId(), 0,
			HashMapBuilder.<String, Serializable>put(
				"retryDelayMinutes", retryDelayMinutes
			).build(),
			serviceContext);
	}

	@Inject
	private BackgroundTaskLocalService _backgroundTaskLocalService;

	private BackgroundTask _exportBackgroundTask;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	private final List<ObjectEntry> _remoteImportProcessObjectEntries =
		new ArrayList<>();
	private ObjectEntry _remoteInstanceObjectEntry;

	@Inject(
		filter = "component.name=com.liferay.exportimport.internal.scheduler.CheckRemoteImportProcessesSchedulerJobConfiguration"
	)
	private SchedulerJobConfiguration _schedulerJobConfiguration;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserNotificationEventLocalService
		_userNotificationEventLocalService;

}