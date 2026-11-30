/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.internal.test.util.RemoteImportProcessTestUtil;
import com.liferay.object.exception.ObjectEntryValuesException;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.portal.background.task.model.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.Serializable;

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
		_exportBackgroundTask =
			RemoteImportProcessTestUtil.addExportBackgroundTask();
		_remoteInstanceObjectEntry =
			RemoteImportProcessTestUtil.addRemoteInstanceObjectEntry();
	}

	@After
	public void tearDown() throws Exception {
		ObjectEntry remoteImportProcessObjectEntry =
			_objectEntryLocalService.fetchObjectEntry(
				_remoteImportProcessObjectEntry.getObjectEntryId());

		if (remoteImportProcessObjectEntry != null) {

			// The remote instance cannot be deleted while it has remote imports
			// in progress

			_updateImportStatus(BackgroundTaskConstants.STATUS_FAILED);
		}

		RemoteImportProcessTestUtil.deleteRemoteImportBackgroundTasks();
	}

	@Test
	public void testOnBeforeRemove() throws Exception {
		_remoteImportProcessObjectEntry =
			RemoteImportProcessTestUtil.addRemoteImportProcessObjectEntry(
				_exportBackgroundTask,
				BackgroundTaskConstants.STATUS_IN_PROGRESS,
				_remoteInstanceObjectEntry, TestPropsValues.getUserId());

		_testOnBeforeRemoveWithRemoteImportProcessInProgress();
		_testOnBeforeRemoveWithoutRemoteImportProcessInProgress();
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

		_updateImportStatus(BackgroundTaskConstants.STATUS_SUCCESSFUL);

		_objectEntryLocalService.deleteObjectEntry(
			_remoteInstanceObjectEntry.getObjectEntryId());

		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(
				_remoteImportProcessObjectEntry.getObjectEntryId()));
		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(
				_remoteInstanceObjectEntry.getObjectEntryId()));
	}

	private void _updateImportStatus(int importStatus) throws Exception {
		_objectEntryLocalService.partialUpdateObjectEntry(
			TestPropsValues.getUserId(),
			_remoteImportProcessObjectEntry.getObjectEntryId(), 0,
			HashMapBuilder.<String, Serializable>put(
				"importStatus", importStatus
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	@DeleteAfterTestRun
	private BackgroundTask _exportBackgroundTask;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	private ObjectEntry _remoteImportProcessObjectEntry;

	@DeleteAfterTestRun
	private ObjectEntry _remoteInstanceObjectEntry;

}