/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.field.builder.AttachmentObjectFieldBuilder;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.field.setting.builder.ObjectFieldSettingBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.related.models.test.util.ObjectEntryTestUtil;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryVersionLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.service.test.util.ObjectFieldTestUtil;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.test.util.ObjectRelationshipTestUtil;
import com.liferay.object.test.util.TreeTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowTask;
import com.liferay.portal.kernel.workflow.WorkflowTaskManager;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.io.Serializable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Pedro Leite
 */
@RunWith(Arquillian.class)
public class ObjectEntryVersionModelListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@BeforeClass
	public static void setUpClass() throws Exception {
		_originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(TestPropsValues.getUser()));

		_objectDefinition = ObjectDefinitionTestUtil.publishObjectDefinition(
			true, false, true,
			Arrays.asList(
				new AttachmentObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).localized(
					true
				).name(
					"attachmentObjectFieldName"
				).objectFieldSettings(
					Arrays.asList(
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.
								NAME_ACCEPTED_FILE_EXTENSIONS
						).value(
							"txt"
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_FILE_SOURCE
						).value(
							ObjectFieldSettingConstants.
								VALUE_USER_COMPUTER_TO_DOCS_AND_MEDIA
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
						).value(
							"100"
						).build())
				).build(),
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build()),
			ObjectDefinitionConstants.SCOPE_COMPANY);
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		PermissionThreadLocal.setPermissionChecker(_originalPermissionChecker);
	}

	@Before
	public void setUp() throws Exception {
		_objectEntry = ObjectEntryTestUtil.addObjectEntry(
			0, _objectDefinition.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build());
	}

	@Test
	public void testOnAfterCreate() throws Exception {
		_assertNullLatestApprovedObjectEntry(_objectEntry.getObjectEntryId());

		Map<String, Serializable> values = _objectEntry.getValues();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		_objectEntry = _updateObjectEntry(_objectEntry, serviceContext);

		_assertLatestApprovedObjectEntry(
			values, 1, _objectEntry.getObjectEntryId());

		_objectEntry = _updateObjectEntry(
			_objectEntry, ServiceContextTestUtil.getServiceContext());

		_assertNullLatestApprovedObjectEntry(_objectEntry.getObjectEntryId());

		_objectEntry = _updateObjectEntry(
			_objectEntry,
			HashMapBuilder.<String, Serializable>put(
				"attachmentObjectFieldName_i18n",
				(Serializable)HashMapBuilder.<String, Object>put(
					"en_US",
					ObjectFieldTestUtil.addTempFileEntry(
						RandomTestUtil.randomString() + ".txt",
						_objectDefinition
					).getFileEntryId()
				).put(
					"pt_BR",
					ObjectFieldTestUtil.addTempFileEntry(
						RandomTestUtil.randomString() + ".txt",
						_objectDefinition
					).getFileEntryId()
				).build()
			).put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext());

		ObjectEntry headObjectEntry = _objectEntryLocalService.getObjectEntry(
			_objectEntry.getObjectEntryId());

		Map<String, Serializable> headValues = headObjectEntry.getValues();

		_objectEntry = _updateObjectEntry(_objectEntry, serviceContext);

		_assertLatestApprovedObjectEntry(
			headValues, 3, "attachmentObjectFieldName_i18n",
			_objectEntry.getObjectEntryId());
	}

	@Test
	public void testOnAfterRemove() throws Exception {
		Map<String, Serializable> values1 = _objectEntry.getValues();

		_objectEntry = _updateObjectEntry(
			_objectEntry, ServiceContextTestUtil.getServiceContext());

		Map<String, Serializable> values2 = _objectEntry.getValues();

		_objectEntry = _updateObjectEntry(
			_objectEntry, ServiceContextTestUtil.getServiceContext());

		_objectEntry = _objectEntryLocalService.expireObjectEntry(
			TestPropsValues.getUserId(), _objectEntry.getObjectEntryId(),
			ServiceContextTestUtil.getServiceContext());

		_assertLatestApprovedObjectEntry(
			values2, 2, _objectEntry.getObjectEntryId());

		_objectEntryVersionLocalService.deleteObjectEntryVersion(
			_objectEntry.getObjectEntryId(), 2);

		_assertLatestApprovedObjectEntry(
			values1, 1, _objectEntry.getObjectEntryId());

		_objectEntryVersionLocalService.deleteObjectEntryVersion(
			_objectEntry.getObjectEntryId(), 1);

		_assertNullLatestApprovedObjectEntry(_objectEntry.getObjectEntryId());
	}

	@FeatureFlag("LPD-116183")
	@Test
	public void testOnAfterRemoveWithHierarchy() throws Exception {
		List<ObjectField> objectFields = Collections.singletonList(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"textObjectFieldName"
			).build());

		ObjectDefinition objectDefinitionA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				true, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);
		ObjectDefinition objectDefinitionAA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				true, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);
		ObjectDefinition objectDefinitionAAA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				true, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);

		TreeTestUtil.bind(
			_objectRelationshipLocalService,
			Arrays.asList(
				ObjectRelationshipTestUtil.addObjectRelationship(
					_objectRelationshipLocalService, objectDefinitionA,
					objectDefinitionAA,
					ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
					"objectRelationship1"),
				ObjectRelationshipTestUtil.addObjectRelationship(
					_objectRelationshipLocalService, objectDefinitionAA,
					objectDefinitionAAA,
					ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
					"objectRelationship2")));

		ObjectEntry objectEntryA1 = ObjectEntryTestUtil.addObjectEntry(
			0, objectDefinitionA.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build());

		ObjectEntry objectEntryAA1 = ObjectEntryTestUtil.addObjectEntry(
			0, objectDefinitionAA.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				"r_objectRelationship1_" +
					objectDefinitionA.getPKObjectFieldName(),
				objectEntryA1.getObjectEntryId()
			).put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build());

		ObjectEntry objectEntryAAA1 = ObjectEntryTestUtil.addObjectEntry(
			0, objectDefinitionAAA.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				"r_objectRelationship2_" +
					objectDefinitionAA.getPKObjectFieldName(),
				objectEntryAA1.getObjectEntryId()
			).put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build());

		Map<String, Serializable> values1 = objectEntryA1.getValues();
		Map<String, Serializable> values2 = objectEntryAA1.getValues();
		Map<String, Serializable> values3 = objectEntryAAA1.getValues();

		objectEntryAAA1 = _updateObjectEntry(
			objectEntryAAA1,
			HashMapBuilder.<String, Serializable>put(
				"r_objectRelationship2_" +
					objectDefinitionAA.getPKObjectFieldName(),
				objectEntryAA1.getObjectEntryId()
			).put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext());

		Map<String, Serializable> values4 = objectEntryAAA1.getValues();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		_updateObjectEntry(
			objectEntryAA1,
			HashMapBuilder.<String, Serializable>put(
				"r_objectRelationship1_" +
					objectDefinitionA.getPKObjectFieldName(),
				objectEntryA1.getObjectEntryId()
			).put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build(),
			serviceContext);

		_assertLatestApprovedObjectEntry(
			values1, 4, objectEntryA1.getObjectEntryId());
		_assertLatestApprovedObjectEntry(
			values2, 4, objectEntryAA1.getObjectEntryId());
		_assertLatestApprovedObjectEntry(
			values4, 4, objectEntryAAA1.getObjectEntryId());

		_objectEntryVersionLocalService.deleteObjectEntryVersion(
			objectEntryA1.getObjectEntryId(), 4);

		_assertLatestApprovedObjectEntry(
			values1, 3, objectEntryA1.getObjectEntryId());
		_assertLatestApprovedObjectEntry(
			values2, 3, objectEntryAA1.getObjectEntryId());
		_assertLatestApprovedObjectEntry(
			values3, 3, objectEntryAAA1.getObjectEntryId());

		_objectEntryVersionLocalService.deleteObjectEntryVersion(
			objectEntryA1.getObjectEntryId(), 1);
		_objectEntryVersionLocalService.deleteObjectEntryVersion(
			objectEntryA1.getObjectEntryId(), 2);
		_objectEntryVersionLocalService.deleteObjectEntryVersion(
			objectEntryA1.getObjectEntryId(), 3);

		_assertNullLatestApprovedObjectEntry(objectEntryA1.getObjectEntryId());
		_assertNullLatestApprovedObjectEntry(objectEntryAA1.getObjectEntryId());
		_assertNullLatestApprovedObjectEntry(
			objectEntryAAA1.getObjectEntryId());

		_updateObjectEntry(
			objectEntryA1, ServiceContextTestUtil.getServiceContext());

		_updateObjectEntry(
			objectEntryAA1,
			HashMapBuilder.<String, Serializable>put(
				"r_objectRelationship1_" +
					objectDefinitionA.getPKObjectFieldName(),
				objectEntryA1.getObjectEntryId()
			).put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build(),
			serviceContext);

		_objectEntryLocalService.deleteObjectEntry(
			objectEntryAAA1.getObjectEntryId());

		_assertLatestApprovedObjectEntry(
			values4, 5, objectEntryAAA1.getObjectEntryId());

		_objectEntryLocalService.deleteObjectEntry(
			objectEntryA1.getObjectEntryId());

		_assertNullLatestApprovedObjectEntry(objectEntryA1.getObjectEntryId());
		_assertNullLatestApprovedObjectEntry(objectEntryAA1.getObjectEntryId());
		_assertNullLatestApprovedObjectEntry(
			objectEntryAAA1.getObjectEntryId());

		TreeTestUtil.deleteObjectDefinitionHierarchy(
			_objectDefinitionLocalService,
			new String[] {
				objectDefinitionA.getName(), objectDefinitionAA.getName(),
				objectDefinitionAAA.getName()
			},
			_objectEntryLocalService, _objectRelationshipLocalService);
	}

	@Test
	public void testOnAfterUpdate() throws Exception {

		// Approved object entry

		_assertNullLatestApprovedObjectEntry(_objectEntry.getObjectEntryId());

		Map<String, Serializable> values1 = _objectEntry.getValues();

		_objectEntry = _updateObjectEntry(
			_objectEntry, ServiceContextTestUtil.getServiceContext());

		_assertNullLatestApprovedObjectEntry(_objectEntry.getObjectEntryId());

		Map<String, Serializable> values2 = _objectEntry.getValues();

		_objectEntry = _updateObjectEntry(
			_objectEntry, ServiceContextTestUtil.getServiceContext());

		_assertNullLatestApprovedObjectEntry(_objectEntry.getObjectEntryId());

		// Expired object entry

		_objectEntry = _objectEntryLocalService.expireObjectEntry(
			TestPropsValues.getUserId(), _objectEntry.getObjectEntryId(),
			ServiceContextTestUtil.getServiceContext());

		_assertLatestApprovedObjectEntry(
			values2, 2, _objectEntry.getObjectEntryId());

		_objectEntryVersionLocalService.expireObjectEntryVersion(
			TestPropsValues.getUserId(), _objectEntry, 2,
			ServiceContextTestUtil.getServiceContext());

		_assertLatestApprovedObjectEntry(
			values1, 1, _objectEntry.getObjectEntryId());

		_objectEntry = _updateObjectEntry(
			_objectEntry, ServiceContextTestUtil.getServiceContext());

		_assertNullLatestApprovedObjectEntry(_objectEntry.getObjectEntryId());

		Map<String, Serializable> values3 = _objectEntry.getValues();

		// Pending object entry

		_workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
			TestPropsValues.getUserId(), TestPropsValues.getCompanyId(), 0,
			_objectDefinition.getClassName(), 0, 0, "Single Approver", 1);

		_objectEntry = _updateObjectEntry(
			_objectEntry, ServiceContextTestUtil.getServiceContext());

		_assertLatestApprovedObjectEntry(
			values3, 4, _objectEntry.getObjectEntryId());

		List<WorkflowTask> workflowTasks =
			_workflowTaskManager.getWorkflowTasksBySubmittingUser(
				TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
				false, 0, 1, null);

		WorkflowTask workflowTask = workflowTasks.get(0);

		_workflowTaskManager.assignWorkflowTaskToUser(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			workflowTask.getWorkflowTaskId(), TestPropsValues.getUserId(),
			StringPool.BLANK, null, null);

		_workflowTaskManager.completeWorkflowTask(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			workflowTask.getWorkflowTaskId(), Constants.APPROVE,
			StringPool.BLANK, null);

		_assertNullLatestApprovedObjectEntry(_objectEntry.getObjectEntryId());
	}

	@FeatureFlag("LPD-116183")
	@Test
	public void testOnAfterUpdateWithHierarchy() throws Exception {
		List<ObjectField> objectFields = Collections.singletonList(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"textObjectFieldName"
			).build());

		ObjectDefinition objectDefinitionA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				true, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);
		ObjectDefinition objectDefinitionAA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				true, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);
		ObjectDefinition objectDefinitionAAA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				true, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);

		TreeTestUtil.bind(
			_objectRelationshipLocalService,
			Arrays.asList(
				ObjectRelationshipTestUtil.addObjectRelationship(
					_objectRelationshipLocalService, objectDefinitionA,
					objectDefinitionAA,
					ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
					"objectRelationship1"),
				ObjectRelationshipTestUtil.addObjectRelationship(
					_objectRelationshipLocalService, objectDefinitionAA,
					objectDefinitionAAA,
					ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
					"objectRelationship2")));

		ObjectEntry objectEntryA1 = ObjectEntryTestUtil.addObjectEntry(
			0, objectDefinitionA.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build());

		ObjectEntry objectEntryAA1 = ObjectEntryTestUtil.addObjectEntry(
			0, objectDefinitionAA.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				"r_objectRelationship1_" +
					objectDefinitionA.getPKObjectFieldName(),
				objectEntryA1.getObjectEntryId()
			).put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build());

		ObjectEntry objectEntryAAA1 = ObjectEntryTestUtil.addObjectEntry(
			0, objectDefinitionAAA.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				"r_objectRelationship2_" +
					objectDefinitionAA.getPKObjectFieldName(),
				objectEntryAA1.getObjectEntryId()
			).put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build());

		_assertNullLatestApprovedObjectEntry(objectEntryA1.getObjectEntryId());
		_assertNullLatestApprovedObjectEntry(objectEntryAA1.getObjectEntryId());
		_assertNullLatestApprovedObjectEntry(
			objectEntryAAA1.getObjectEntryId());

		Map<String, Serializable> values1 = objectEntryA1.getValues();
		Map<String, Serializable> values2 = objectEntryAA1.getValues();
		Map<String, Serializable> values3 = objectEntryAAA1.getValues();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		_updateObjectEntry(
			objectEntryAA1,
			HashMapBuilder.<String, Serializable>put(
				"r_objectRelationship1_" +
					objectDefinitionA.getPKObjectFieldName(),
				objectEntryA1.getObjectEntryId()
			).put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build(),
			serviceContext);

		_assertLatestApprovedObjectEntry(
			values1, 3, objectEntryA1.getObjectEntryId());
		_assertLatestApprovedObjectEntry(
			values2, 3, objectEntryAA1.getObjectEntryId());
		_assertLatestApprovedObjectEntry(
			values3, 3, objectEntryAAA1.getObjectEntryId());

		_objectEntryLocalService.deleteObjectEntry(
			objectEntryAAA1.getObjectEntryId());

		_assertLatestApprovedObjectEntry(
			values1, 3, objectEntryA1.getObjectEntryId());
		_assertLatestApprovedObjectEntry(
			values2, 3, objectEntryAA1.getObjectEntryId());
		_assertLatestApprovedObjectEntry(
			values3, 3, objectEntryAAA1.getObjectEntryId());

		_updateObjectEntry(
			objectEntryA1, ServiceContextTestUtil.getServiceContext());

		_assertNullLatestApprovedObjectEntry(objectEntryA1.getObjectEntryId());
		_assertNullLatestApprovedObjectEntry(objectEntryAA1.getObjectEntryId());
		_assertNullLatestApprovedObjectEntry(
			objectEntryAAA1.getObjectEntryId());

		TreeTestUtil.deleteObjectDefinitionHierarchy(
			_objectDefinitionLocalService,
			new String[] {
				objectDefinitionA.getName(), objectDefinitionAA.getName(),
				objectDefinitionAAA.getName()
			},
			_objectEntryLocalService, _objectRelationshipLocalService);
	}

	private void _assertLatestApprovedObjectEntry(
		Map<String, Serializable> expectedValues, int expectedVersion,
		long objectEntryId) {

		_assertLatestApprovedObjectEntry(
			expectedValues, expectedVersion, null, objectEntryId);
	}

	private void _assertLatestApprovedObjectEntry(
		Map<String, Serializable> expectedValues, int expectedVersion,
		String localizedObjectFieldName, long objectEntryId) {

		ObjectEntry objectEntry =
			_objectEntryLocalService.fetchObjectEntryByHeadObjectEntryId(
				objectEntryId);

		Assert.assertEquals(
			ObjectEntryConstants.TYPE_LATEST_APPROVED, objectEntry.getType());
		Assert.assertEquals(expectedVersion, objectEntry.getVersion());

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertEquals(
			MapUtil.getString(expectedValues, "textObjectFieldName"),
			MapUtil.getString(values, "textObjectFieldName"));

		if (localizedObjectFieldName != null) {
			Map<String, Object> expectedLocalizedValues =
				(Map<String, Object>)expectedValues.get(
					localizedObjectFieldName);

			Map<String, Object> localizedValues =
				(Map<String, Object>)values.get(localizedObjectFieldName);

			Assert.assertNotNull(localizedValues);

			for (String languageId : expectedLocalizedValues.keySet()) {
				long expectedFileEntryId = MapUtil.getLong(
					expectedLocalizedValues, languageId);

				Assert.assertNotEquals(0, expectedFileEntryId);
				Assert.assertEquals(
					expectedFileEntryId,
					MapUtil.getLong(localizedValues, languageId));
			}
		}
	}

	private void _assertNullLatestApprovedObjectEntry(long objectEntryId) {
		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntryByHeadObjectEntryId(
				objectEntryId));
	}

	private ObjectEntry _updateObjectEntry(
			ObjectEntry objectEntry, Map<String, Serializable> values,
			ServiceContext serviceContext)
		throws Exception {

		return _objectEntryLocalService.updateObjectEntry(
			objectEntry.getUserId(), objectEntry.getObjectEntryId(),
			objectEntry.getObjectEntryFolderId(), values, serviceContext);
	}

	private ObjectEntry _updateObjectEntry(
			ObjectEntry objectEntry, ServiceContext serviceContext)
		throws Exception {

		return _updateObjectEntry(
			objectEntry,
			HashMapBuilder.<String, Serializable>put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build(),
			serviceContext);
	}

	private static ObjectDefinition _objectDefinition;
	private static PermissionChecker _originalPermissionChecker;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	private ObjectEntry _objectEntry;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectEntryVersionLocalService _objectEntryVersionLocalService;

	@Inject
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

	@Inject
	private WorkflowTaskManager _workflowTaskManager;

}