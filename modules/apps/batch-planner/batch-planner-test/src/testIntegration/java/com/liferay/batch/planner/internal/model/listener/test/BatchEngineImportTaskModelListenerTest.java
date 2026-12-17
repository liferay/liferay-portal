/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.planner.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.batch.engine.BatchEngineTaskExecuteStatus;
import com.liferay.batch.engine.BatchEngineTaskOperation;
import com.liferay.batch.engine.constants.BatchEngineImportTaskConstants;
import com.liferay.batch.engine.model.BatchEngineImportTask;
import com.liferay.batch.engine.service.BatchEngineImportTaskLocalService;
import com.liferay.batch.planner.constants.BatchPlannerPlanConstants;
import com.liferay.batch.planner.model.BatchPlannerPlan;
import com.liferay.batch.planner.service.BatchPlannerPlanLocalService;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.UserNotificationEventLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Carlos Correa
 */
@RunWith(Arquillian.class)
public class BatchEngineImportTaskModelListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_user1 = UserTestUtil.addUser();
		_user2 = UserTestUtil.addUser();
	}

	@Test
	public void testOnAfterRemove() throws Exception {
		_testOnAfterRemove(_user1, _user1, false);
		_testOnAfterRemove(_user1, _user2, true);
		_testOnAfterRemove(_user2, _user1, true);
	}

	@Test
	public void testOnAfterUpdate() throws Exception {
		_testOnAfterUpdate(
			_user1, _user1, BatchPlannerPlanConstants.STATUS_COMPLETED, 1);
		_testOnAfterUpdate(
			_user1, _user2, BatchPlannerPlanConstants.STATUS_INACTIVE, 0);
		_testOnAfterUpdate(
			_user2, _user1, BatchPlannerPlanConstants.STATUS_INACTIVE, 0);
	}

	private BatchEngineImportTask _addBatchEngineImportTask(
			BatchPlannerPlan batchPlannerPlan, User user)
		throws Exception {

		return _batchEngineImportTaskLocalService.addBatchEngineImportTask(
			String.valueOf(batchPlannerPlan.getBatchPlannerPlanId()),
			user.getCompanyId(), user.getUserId(), RandomTestUtil.randomInt(),
			null, "com.liferay.headless.admin.taxonomy.dto.v1_0.Keyword",
			new byte[0], "JSON", BatchEngineTaskExecuteStatus.INITIAL.name(),
			null, BatchEngineImportTaskConstants.IMPORT_STRATEGY_ON_ERROR_FAIL,
			BatchEngineTaskOperation.CREATE.name(), new HashMap<>(), null);
	}

	private BatchPlannerPlan _addBatchPlannerPlan(User user) throws Exception {
		BatchPlannerPlan batchPlannerPlan =
			_batchPlannerPlanLocalService.addBatchPlannerPlan(
				user.getUserId(), false,
				BatchPlannerPlanConstants.EXTERNAL_TYPE_JSON,
				"file:///" + RandomTestUtil.randomString() + ".json",
				"com.liferay.headless.admin.taxonomy.dto.v1_0.Keyword",
				RandomTestUtil.randomString(), 0, null, false);

		_batchPlannerPlans.add(batchPlannerPlan);

		return batchPlannerPlan;
	}

	private void _testOnAfterRemove(
			User batchEngineImportTaskUser, User batchPlannerPlanUser,
			boolean expectedActive)
		throws Exception {

		BatchPlannerPlan batchPlannerPlan = _addBatchPlannerPlan(
			batchPlannerPlanUser);

		_batchEngineImportTaskLocalService.deleteBatchEngineImportTask(
			_addBatchEngineImportTask(
				batchPlannerPlan, batchEngineImportTaskUser));

		batchPlannerPlan = _batchPlannerPlanLocalService.getBatchPlannerPlan(
			batchPlannerPlan.getBatchPlannerPlanId());

		Assert.assertEquals(expectedActive, batchPlannerPlan.isActive());
	}

	private void _testOnAfterUpdate(
			User batchEngineImportTaskUser, User batchPlannerPlanUser,
			int expectedStatus, int expectedUserNotificationEventsCount)
		throws Exception {

		BatchPlannerPlan batchPlannerPlan = _addBatchPlannerPlan(
			batchPlannerPlanUser);

		BatchEngineImportTask batchEngineImportTask = _addBatchEngineImportTask(
			batchPlannerPlan, batchEngineImportTaskUser);

		int initialUserNotificationEventsCount =
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				batchPlannerPlanUser.getUserId());

		batchEngineImportTask.setExecuteStatus(
			BatchEngineTaskExecuteStatus.COMPLETED.name());

		batchEngineImportTask =
			_batchEngineImportTaskLocalService.updateBatchEngineImportTask(
				batchEngineImportTask);

		batchPlannerPlan = _batchPlannerPlanLocalService.getBatchPlannerPlan(
			batchPlannerPlan.getBatchPlannerPlanId());

		Assert.assertEquals(expectedStatus, batchPlannerPlan.getStatus());

		Assert.assertEquals(
			initialUserNotificationEventsCount +
				expectedUserNotificationEventsCount,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				batchPlannerPlanUser.getUserId()));

		_batchEngineImportTaskLocalService.deleteBatchEngineImportTask(
			batchEngineImportTask);
	}

	@Inject
	private BatchEngineImportTaskLocalService
		_batchEngineImportTaskLocalService;

	@Inject
	private BatchPlannerPlanLocalService _batchPlannerPlanLocalService;

	@DeleteAfterTestRun
	private final List<BatchPlannerPlan> _batchPlannerPlans = new ArrayList<>();

	@DeleteAfterTestRun
	private User _user1;

	@DeleteAfterTestRun
	private User _user2;

	@Inject
	private UserNotificationEventLocalService
		_userNotificationEventLocalService;

}