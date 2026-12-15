/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.bulk.selection.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.bulk.selection.BulkSelection;
import com.liferay.bulk.selection.BulkSelectionAction;
import com.liferay.bulk.selection.BulkSelectionFactory;
import com.liferay.bulk.selection.constants.BulkSelectionActionStatusConstants;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectDefinitionSettingLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.test.util.ObjectEntryFolderTestUtil;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.site.cms.site.initializer.test.util.CMSDefaultValueTestUtil;
import com.liferay.site.cms.site.initializer.util.CMSDefaultValueUtil;

import java.io.Serializable;

import java.util.Collections;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Stefano Motta
 */
@FeatureFlag("LPD-112761")
@RunWith(Arquillian.class)
public class ApplyDefaultValuesObjectBulkSelectionActionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testExecute() throws Exception {
		CMSDefaultValueTestUtil.processBatchEngineUnits(
			ApplyDefaultValuesObjectBulkSelectionActionTest.class);

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				"A" + RandomTestUtil.randomString(),
				ListUtil.fromArray(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, "code"),
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_INTEGER,
						ObjectFieldConstants.DB_TYPE_INTEGER, "count"),
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, "text")),
				ObjectDefinitionConstants.SCOPE_DEPOT,
				TestPropsValues.getUserId());

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			objectDefinition.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS,
			StringPool.TRUE);

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());

		Group group = depotEntry.getGroup();

		ObjectEntryFolder rootObjectEntryFolder =
			_objectEntryFolderLocalService.
				getObjectEntryFolderByExternalReferenceCode(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
					group.getGroupId(), group.getCompanyId());

		ObjectEntry objectEntry1 = _addObjectEntry(
			group, objectDefinition, rootObjectEntryFolder,
			HashMapBuilder.<String, Serializable>put(
				"text", "Old"
			).build());

		ObjectEntryFolder objectEntryFolder =
			ObjectEntryFolderTestUtil.addObjectEntryFolder(
				group.getGroupId(),
				rootObjectEntryFolder.getObjectEntryFolderId());

		ObjectEntry objectEntry2 = _addObjectEntry(
			group, objectDefinition, objectEntryFolder,
			HashMapBuilder.<String, Serializable>put(
				"count", 5
			).put(
				"text", "Old"
			).build());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		ObjectDefinition basicWebContentObjectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_WEB_CONTENT", group.getCompanyId());

		ObjectEntry objectEntry3 = _objectEntryLocalService.addObjectEntry(
			group.getGroupId(), TestPropsValues.getUserId(),
			basicWebContentObjectDefinition.getObjectDefinitionId(),
			objectEntryFolder.getObjectEntryFolderId(),
			LocaleUtil.toLanguageId(LocaleUtil.US),
			HashMapBuilder.<String, Serializable>put(
				"title_i18n",
				HashMapBuilder.put(
					"en_US", "Old title"
				).build()
			).build(),
			serviceContext);

		ObjectEntryFolder childObjectEntryFolder1 =
			ObjectEntryFolderTestUtil.addObjectEntryFolder(
				group.getGroupId(), objectEntryFolder.getObjectEntryFolderId());

		CMSDefaultValueUtil.addOrUpdateObjectEntry(
			JSONUtil.putAll(
				_createJSONObject(
					"text", "Text", RandomTestUtil.randomString())),
			_filterFactory, childObjectEntryFolder1,
			TestPropsValues.getUserId());

		ObjectEntry objectEntry4 = _addObjectEntry(
			group, objectDefinition, childObjectEntryFolder1,
			HashMapBuilder.<String, Serializable>put(
				"text", "Old"
			).build());

		ObjectEntryFolder childObjectEntryFolder2 =
			ObjectEntryFolderTestUtil.addObjectEntryFolder(
				group.getGroupId(), objectEntryFolder.getObjectEntryFolderId());

		ObjectEntry objectEntry5 = _addObjectEntry(
			group, objectDefinition, childObjectEntryFolder2,
			HashMapBuilder.<String, Serializable>put(
				"code", "Custom"
			).put(
				"text", "Custom"
			).build());

		ObjectEntryFolder childObjectEntryFolder3 =
			ObjectEntryFolderTestUtil.addObjectEntryFolder(
				group.getGroupId(), objectEntryFolder.getObjectEntryFolderId());

		ObjectEntry objectEntry6 = _addObjectEntry(
			group, objectDefinition, childObjectEntryFolder3,
			HashMapBuilder.<String, Serializable>put(
				"text", "Old"
			).build());

		_objectEntryFolderLocalService.moveObjectEntryFolderToTrash(
			TestPropsValues.getUserId(), childObjectEntryFolder3,
			ServiceContextTestUtil.getServiceContext());

		CMSDefaultValueUtil.addOrUpdateObjectEntry(
			JSONUtil.putAll(
				_createJSONObject("code", "Text", "New code"),
				_createJSONObject("count", "Integer", 7),
				_createJSONObject("text", "Text", "New"),
				_createJSONObject(
					"title", "Text", JSONUtil.put("en_US", "New title"))),
			_filterFactory, objectEntryFolder, TestPropsValues.getUserId());

		Map<String, Serializable> values = _execute(
			objectEntryFolder, false,
			JSONUtil.putAll(
				_createJSONObject("text", "Text", "Old"),
				_createJSONObject(
					"title", "Text", JSONUtil.put("en_US", "Old title"))),
			TestPropsValues.getUser());

		Assert.assertEquals(
			0, GetterUtil.getInteger(values.get("numberOfFailedItems")));
		Assert.assertEquals(
			4, GetterUtil.getInteger(values.get("numberOfItems")));
		Assert.assertEquals(
			4, GetterUtil.getInteger(values.get("numberOfSuccessfulItems")));

		_assertValue("text", objectEntry1, "Old");
		_assertValue("code", objectEntry2, "New code");
		_assertValue("count", objectEntry2, 5);
		_assertValue("text", objectEntry2, "New");
		_assertValue("title", objectEntry3, "New title");
		_assertValue("code", objectEntry4, "New code");
		_assertValue("text", objectEntry4, "Old");
		_assertValue("code", objectEntry5, "Custom");
		_assertValue("text", objectEntry5, "Custom");
		_assertValue("text", objectEntry6, "Old");

		objectEntry3 = _objectEntryLocalService.getObjectEntry(
			objectEntry3.getObjectEntryId());

		Assert.assertTrue(objectEntry3.isDraft());

		values = _execute(
			objectEntryFolder, true,
			CMSDefaultValueUtil.getDefaultValuesJSONArray(
				objectEntryFolder.getExternalReferenceCode(),
				ObjectEntryFolder.class.getName(), group.getCompanyId(),
				_filterFactory, group.getGroupId()),
			TestPropsValues.getUser());

		Assert.assertEquals(
			0, GetterUtil.getInteger(values.get("numberOfFailedItems")));
		Assert.assertEquals(
			4, GetterUtil.getInteger(values.get("numberOfSuccessfulItems")));

		_assertValue("count", objectEntry2, 7);
		_assertValue("text", objectEntry4, "Old");
		_assertValue("code", objectEntry5, "New code");
		_assertValue("text", objectEntry5, "New");

		String text = RandomTestUtil.randomString();

		_objectEntryLocalService.partialUpdateObjectEntry(
			TestPropsValues.getUserId(), objectEntry2.getObjectEntryId(),
			objectEntry2.getObjectEntryFolderId(),
			HashMapBuilder.<String, Serializable>put(
				"text", text
			).build(),
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			values = _execute(objectEntryFolder, true, JSONUtil.putAll(), user);
		}

		_assertValue("text", objectEntry2, text);

		Assert.assertEquals(
			0, GetterUtil.getInteger(values.get("numberOfFailedItems")));
		Assert.assertEquals(
			0, GetterUtil.getInteger(values.get("numberOfSuccessfulItems")));

		CMSDefaultValueUtil.addOrUpdateObjectEntry(
			JSONUtil.putAll(_createJSONObject("text", "Text", "Space")),
			depotEntry, _filterFactory, TestPropsValues.getUserId());

		values = _execute(
			depotEntry, true, JSONUtil.putAll(), TestPropsValues.getUser());

		Assert.assertEquals(
			BulkSelectionActionStatusConstants.COMPLETED,
			values.get("executionStatus"));

		_assertValue("text", objectEntry1, "Space");
		_assertValue("text", objectEntry4, "Old");
		_assertValue("text", objectEntry5, "New");
	}

	private ObjectEntry _addObjectEntry(
			Group group, ObjectDefinition objectDefinition,
			ObjectEntryFolder objectEntryFolder,
			Map<String, Serializable> values)
		throws Exception {

		return _objectEntryLocalService.addObjectEntry(
			group.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			objectEntryFolder.getObjectEntryFolderId(),
			LocaleUtil.toLanguageId(LocaleUtil.US), values,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private void _assertValue(
			String name, ObjectEntry objectEntry, Object value)
		throws Exception {

		objectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		Assert.assertEquals(
			String.valueOf(value),
			MapUtil.getString(objectEntry.getValues(), name));
	}

	private JSONObject _createJSONObject(
		String name, String type, Object value) {

		return JSONUtil.put(
			"name", name
		).put(
			"type", type
		).put(
			"value", value
		);
	}

	private Map<String, Serializable> _execute(
			Object object, boolean overrideAll,
			JSONArray previousDefaultValuesJSONArray, User user)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BULK_ACTION_TASK", TestPropsValues.getCompanyId());

		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setCompanyId(TestPropsValues.getCompanyId());
		serviceContext.setUserId(TestPropsValues.getUserId());

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			LocaleUtil.toLanguageId(LocaleUtil.US),
			HashMapBuilder.<String, Serializable>put(
				"actionName", "ApplyDefaultValuesObjectBulkSelectionAction"
			).put(
				"executionStatus", BulkSelectionActionStatusConstants.INITIAL
			).put(
				"numberOfItems", 1
			).put(
				"type", "ApplyDefaultValuesObjectBulkSelectionAction"
			).build(),
			serviceContext);

		_applyDefaultValuesObjectBulkSelectionAction.execute(
			user, new TestBulkSelection(object),
			HashMapBuilder.<String, Serializable>put(
				"bulkActionTaskId", objectEntry.getObjectEntryId()
			).put(
				"overrideAll", overrideAll
			).put(
				"previousDefaultValues",
				previousDefaultValuesJSONArray.toString()
			).build());

		objectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		return objectEntry.getValues();
	}

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.bulk.selection.ApplyDefaultValuesObjectBulkSelectionAction"
	)
	private BulkSelectionAction<Object>
		_applyDefaultValuesObjectBulkSelectionAction;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject(
		filter = "filter.factory.key=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT
	)
	private FilterFactory<Predicate> _filterFactory;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectDefinitionSettingLocalService
		_objectDefinitionSettingLocalService;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	private static class TestBulkSelection implements BulkSelection<Object> {

		@Override
		public <E extends PortalException> void forEach(
				UnsafeConsumer<Object, E> unsafeConsumer)
			throws PortalException {

			unsafeConsumer.accept(_object);
		}

		@Override
		public Class<? extends BulkSelectionFactory>
			getBulkSelectionFactoryClass() {

			return null;
		}

		@Override
		public Map<String, String[]> getParameterMap() {
			return Collections.emptyMap();
		}

		@Override
		public long getSize() {
			return 1;
		}

		@Override
		public Serializable serialize() {
			return null;
		}

		@Override
		public BulkSelection<AssetEntry> toAssetEntryBulkSelection() {
			return null;
		}

		private TestBulkSelection(Object object) {
			_object = object;
		}

		private final Object _object;

	}

}