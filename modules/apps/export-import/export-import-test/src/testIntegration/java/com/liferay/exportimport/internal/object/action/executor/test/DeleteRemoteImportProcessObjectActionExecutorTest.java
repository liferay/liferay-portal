/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.object.action.executor.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.internal.test.util.RemoteImportProcessTestUtil;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.portal.background.task.model.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Date;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alberto Moreno
 */
@FeatureFlag("LPD-71352")
@RunWith(Arquillian.class)
public class DeleteRemoteImportProcessObjectActionExecutorTest {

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
	public void testExecute() throws Exception {
		ObjectEntry objectEntry1 =
			RemoteImportProcessTestUtil.addRemoteImportProcessObjectEntry(
				_exportBackgroundTask,
				BackgroundTaskConstants.STATUS_SUCCESSFUL,
				_remoteInstanceObjectEntry, TestPropsValues.getUserId());

		objectEntry1.setExpirationDate(
			new Date(System.currentTimeMillis() - Time.MINUTE));

		objectEntry1 = _objectEntryLocalService.updateObjectEntry(objectEntry1);

		ObjectEntry objectEntry2 =
			RemoteImportProcessTestUtil.addRemoteImportProcessObjectEntry(
				_exportBackgroundTask,
				BackgroundTaskConstants.STATUS_SUCCESSFUL,
				_remoteInstanceObjectEntry, TestPropsValues.getUserId());

		_objectEntryLocalService.checkObjectEntries(
			TestPropsValues.getCompanyId());

		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(
				objectEntry1.getObjectEntryId()));
		Assert.assertNotNull(
			_objectEntryLocalService.fetchObjectEntry(
				objectEntry2.getObjectEntryId()));
	}

	@DeleteAfterTestRun
	private BackgroundTask _exportBackgroundTask;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@DeleteAfterTestRun
	private ObjectEntry _remoteInstanceObjectEntry;

}