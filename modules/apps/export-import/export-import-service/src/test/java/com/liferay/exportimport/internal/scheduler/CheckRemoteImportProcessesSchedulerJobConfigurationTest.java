/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.scheduler;

import com.liferay.exportimport.internal.constants.RemoteInstanceConstants;
import com.liferay.exportimport.internal.notifications.RemoteImportUserNotificationUtil;
import com.liferay.exportimport.internal.util.RemoteImportHttpUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.Serializable;

import java.util.Collections;
import java.util.Date;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Adolfo Pérez
 */
public class CheckRemoteImportProcessesSchedulerJobConfigurationTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		ReflectionTestUtil.setFieldValue(
			_checkRemoteImportProcessesSchedulerJobConfiguration,
			"_filterFactory", Mockito.mock(FilterFactory.class));
		ReflectionTestUtil.setFieldValue(
			_checkRemoteImportProcessesSchedulerJobConfiguration,
			"_objectDefinitionLocalService", _objectDefinitionLocalService);
		ReflectionTestUtil.setFieldValue(
			_checkRemoteImportProcessesSchedulerJobConfiguration,
			"_objectEntryLocalService", _objectEntryLocalService);

		_featureFlagManagerUtilMockedStatic.when(
			() -> FeatureFlagManagerUtil.isEnabled(_COMPANY_ID, "LPD-71352")
		).thenReturn(
			true
		);

		Mockito.when(
			_objectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					RemoteInstanceConstants.
						OBJECT_DEFINITION_EXTERNAL_REFERENCE_CODE_REMOTE_IMPORT_PROCESS,
					_COMPANY_ID)
		).thenReturn(
			Mockito.mock(ObjectDefinition.class)
		);

		Mockito.when(
			_objectEntryLocalService.getValuesListCount(
				ArgumentMatchers.any(), ArgumentMatchers.eq(_COMPANY_ID),
				ArgumentMatchers.anyLong(), ArgumentMatchers.anyLong(),
				ArgumentMatchers.any(), ArgumentMatchers.eq(false),
				ArgumentMatchers.isNull())
		).thenReturn(
			1
		);

		Mockito.when(
			_objectEntryLocalService.getPrimaryKeys(
				ArgumentMatchers.any(), ArgumentMatchers.eq(_COMPANY_ID),
				ArgumentMatchers.anyLong(), ArgumentMatchers.anyLong(),
				ArgumentMatchers.any(), ArgumentMatchers.eq(false),
				ArgumentMatchers.isNull(), ArgumentMatchers.anyInt(),
				ArgumentMatchers.anyInt(), ArgumentMatchers.isNull())
		).thenReturn(
			Collections.singletonList(_OBJECT_ENTRY_ID_REMOTE_IMPORT_PROCESS)
		);

		ObjectEntry remoteInstanceObjectEntry = Mockito.mock(ObjectEntry.class);

		Mockito.when(
			_objectEntryLocalService.getObjectEntry(
				_OBJECT_ENTRY_ID_REMOTE_INSTANCE)
		).thenReturn(
			remoteInstanceObjectEntry
		);
	}

	@After
	public void tearDown() {
		_featureFlagManagerUtilMockedStatic.close();
		_remoteImportHttpUtilMockedStatic.close();
		_remoteImportUserNotificationUtilMockedStatic.close();
	}

	@Test
	public void testGetCompanyJobExecutorUnsafeConsumer() throws Exception {
		_testGetCompanyJobExecutorUnsafeConsumerWithCompletedStatus();
		_testGetCompanyJobExecutorUnsafeConsumerWithInProgressStatus();
		_testGetCompanyJobExecutorUnsafeConsumerWithRetryDelayMinutes();
	}

	private void _assertPartialUpdateObjectEntry(
			Map<String, Serializable> values)
		throws Exception {

		ArgumentCaptor<Map<String, Serializable>> argumentCaptor =
			ArgumentCaptor.forClass(Map.class);

		Mockito.verify(
			_objectEntryLocalService
		).partialUpdateObjectEntry(
			ArgumentMatchers.anyLong(),
			ArgumentMatchers.eq(_OBJECT_ENTRY_ID_REMOTE_IMPORT_PROCESS),
			ArgumentMatchers.anyLong(), argumentCaptor.capture(),
			ArgumentMatchers.any(ServiceContext.class)
		);

		Assert.assertEquals(values, argumentCaptor.getValue());
	}

	private void _checkRemoteImportProcesses() throws Exception {
		UnsafeConsumer<Long, Exception> unsafeConsumer =
			_checkRemoteImportProcessesSchedulerJobConfiguration.
				getCompanyJobExecutorUnsafeConsumer();

		unsafeConsumer.accept(_COMPANY_ID);
	}

	private ObjectEntry _setUpObjectEntry(
			Date modifiedDate, Map<String, Serializable> values)
		throws Exception {

		Mockito.clearInvocations(_objectEntryLocalService);
		_remoteImportHttpUtilMockedStatic.clearInvocations();
		_remoteImportUserNotificationUtilMockedStatic.clearInvocations();

		ObjectEntry objectEntry = Mockito.mock(ObjectEntry.class);

		Mockito.when(
			objectEntry.getModifiedDate()
		).thenReturn(
			modifiedDate
		);

		Mockito.when(
			objectEntry.getObjectEntryId()
		).thenReturn(
			_OBJECT_ENTRY_ID_REMOTE_IMPORT_PROCESS
		);

		Mockito.when(
			objectEntry.getValues()
		).thenReturn(
			HashMapBuilder.<String, Serializable>put(
				RemoteInstanceConstants.OBJECT_FIELD_NAME_REMOTE_INSTANCE_ID,
				_OBJECT_ENTRY_ID_REMOTE_INSTANCE
			).putAll(
				values
			).build()
		);

		Mockito.when(
			_objectEntryLocalService.getObjectEntry(
				_OBJECT_ENTRY_ID_REMOTE_IMPORT_PROCESS)
		).thenReturn(
			objectEntry
		);

		return objectEntry;
	}

	private void _setUpRemoteImportHttpUtil(int status) {
		JSONObject importProcessJSONObject = Mockito.mock(JSONObject.class);

		JSONObject statusJSONObject = Mockito.mock(JSONObject.class);

		Mockito.when(
			statusJSONObject.getInt("code")
		).thenReturn(
			status
		);

		Mockito.when(
			importProcessJSONObject.getJSONObject("status")
		).thenReturn(
			statusJSONObject
		);

		_remoteImportHttpUtilMockedStatic.when(
			() -> RemoteImportHttpUtil.fetchImportProcessJSONObject(
				ArgumentMatchers.anyLong(), ArgumentMatchers.anyLong(),
				ArgumentMatchers.any())
		).thenReturn(
			importProcessJSONObject
		);
	}

	private void _testGetCompanyJobExecutorUnsafeConsumerWithCompletedStatus()
		throws Exception {

		ObjectEntry objectEntry = _setUpObjectEntry(
			new Date(System.currentTimeMillis() - (Time.MINUTE * 5)),
			HashMapBuilder.<String, Serializable>put(
				"importStatus", BackgroundTaskConstants.STATUS_IN_PROGRESS
			).put(
				"retryDelayMinutes", 4
			).build());

		Mockito.when(
			_objectEntryLocalService.partialUpdateObjectEntry(
				ArgumentMatchers.anyLong(),
				ArgumentMatchers.eq(_OBJECT_ENTRY_ID_REMOTE_IMPORT_PROCESS),
				ArgumentMatchers.anyLong(), ArgumentMatchers.any(),
				ArgumentMatchers.any(ServiceContext.class))
		).thenReturn(
			objectEntry
		);

		_setUpRemoteImportHttpUtil(BackgroundTaskConstants.STATUS_SUCCESSFUL);

		_checkRemoteImportProcesses();

		_assertPartialUpdateObjectEntry(
			HashMapBuilder.<String, Serializable>put(
				"importStatus", BackgroundTaskConstants.STATUS_SUCCESSFUL
			).put(
				"retryDelayMinutes", 0
			).build());

		_remoteImportUserNotificationUtilMockedStatic.verify(
			() -> RemoteImportUserNotificationUtil.sendUserNotificationEvent(
				objectEntry));
	}

	private void _testGetCompanyJobExecutorUnsafeConsumerWithInProgressStatus()
		throws Exception {

		_setUpObjectEntry(
			new Date(System.currentTimeMillis() - (Time.MINUTE * 5)),
			HashMapBuilder.<String, Serializable>put(
				"importStatus", BackgroundTaskConstants.STATUS_IN_PROGRESS
			).put(
				"retryDelayMinutes", 4
			).build());

		_setUpRemoteImportHttpUtil(BackgroundTaskConstants.STATUS_IN_PROGRESS);

		_checkRemoteImportProcesses();

		_assertPartialUpdateObjectEntry(
			HashMapBuilder.<String, Serializable>put(
				"retryDelayMinutes", 0
			).build());

		_remoteImportUserNotificationUtilMockedStatic.verifyNoInteractions();
	}

	private void _testGetCompanyJobExecutorUnsafeConsumerWithRetryDelayMinutes()
		throws Exception {

		_setUpObjectEntry(
			new Date(),
			HashMapBuilder.<String, Serializable>put(
				"importStatus", BackgroundTaskConstants.STATUS_IN_PROGRESS
			).put(
				"retryDelayMinutes", 4
			).build());

		_checkRemoteImportProcesses();

		_remoteImportHttpUtilMockedStatic.verifyNoInteractions();

		Mockito.verify(
			_objectEntryLocalService, Mockito.never()
		).partialUpdateObjectEntry(
			ArgumentMatchers.anyLong(), ArgumentMatchers.anyLong(),
			ArgumentMatchers.anyLong(), ArgumentMatchers.any(),
			ArgumentMatchers.any(ServiceContext.class)
		);
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _OBJECT_ENTRY_ID_REMOTE_IMPORT_PROCESS =
		RandomTestUtil.randomLong();

	private static final long _OBJECT_ENTRY_ID_REMOTE_INSTANCE =
		RandomTestUtil.randomLong();

	private final CheckRemoteImportProcessesSchedulerJobConfiguration
		_checkRemoteImportProcessesSchedulerJobConfiguration =
			new CheckRemoteImportProcessesSchedulerJobConfiguration();
	private final MockedStatic<FeatureFlagManagerUtil>
		_featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
			FeatureFlagManagerUtil.class);
	private final ObjectDefinitionLocalService _objectDefinitionLocalService =
		Mockito.mock(ObjectDefinitionLocalService.class);
	private final ObjectEntryLocalService _objectEntryLocalService =
		Mockito.mock(ObjectEntryLocalService.class);
	private final MockedStatic<RemoteImportHttpUtil>
		_remoteImportHttpUtilMockedStatic = Mockito.mockStatic(
			RemoteImportHttpUtil.class);
	private final MockedStatic<RemoteImportUserNotificationUtil>
		_remoteImportUserNotificationUtilMockedStatic = Mockito.mockStatic(
			RemoteImportUserNotificationUtil.class);

}