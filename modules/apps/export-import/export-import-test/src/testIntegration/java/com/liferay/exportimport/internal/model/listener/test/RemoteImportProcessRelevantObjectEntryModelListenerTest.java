/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.internal.test.util.RemoteImportProcessTestUtil;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.portal.background.task.model.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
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
		ObjectEntry objectEntry =
			RemoteImportProcessTestUtil.addRemoteImportProcessObjectEntry(
				_exportBackgroundTask,
				BackgroundTaskConstants.STATUS_SUCCESSFUL,
				_remoteInstanceObjectEntry);

		Date expirationDate = objectEntry.getExpirationDate();

		long delta =
			expirationDate.getTime() - System.currentTimeMillis() - Time.DAY;

		Assert.assertTrue(Math.abs(delta) < Time.MINUTE);
	}

	@DeleteAfterTestRun
	private BackgroundTask _exportBackgroundTask;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@DeleteAfterTestRun
	private ObjectEntry _remoteInstanceObjectEntry;

}