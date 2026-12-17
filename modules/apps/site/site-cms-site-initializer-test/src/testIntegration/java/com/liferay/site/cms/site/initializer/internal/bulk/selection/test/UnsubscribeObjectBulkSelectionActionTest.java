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
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryFolderService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.object.test.util.ObjectEntryFolderTestUtil;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.subscription.service.SubscriptionLocalService;

import java.io.Serializable;

import java.util.Collections;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jan Brychta
 */
@FeatureFlag("LPD-103654")
@RunWith(Arquillian.class)
public class UnsubscribeObjectBulkSelectionActionTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@ClassRule
	@Rule
	public static final PermissionCheckerMethodTestRule
		permissionCheckerMethodTestRule =
			PermissionCheckerMethodTestRule.INSTANCE;

	@Test
	public void testExecute() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntryFolder objectEntryFolder1 = _addObjectEntryFolder(
			depotEntry.getGroupId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT);

		ObjectEntryFolder objectEntryFolder2 = _addObjectEntryFolder(
			depotEntry.getGroupId(),
			objectEntryFolder1.getObjectEntryFolderId());

		ObjectEntryFolder objectEntryFolder3 = _addObjectEntryFolder(
			depotEntry.getGroupId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT);

		ObjectEntry objectEntry = _addContentObjectEntry(depotEntry);

		_objectEntryFolderService.subscribeObjectEntryFolder(
			depotEntry.getGroupId(),
			objectEntryFolder2.getObjectEntryFolderId());
		_objectEntryFolderService.subscribeObjectEntryFolder(
			depotEntry.getGroupId(),
			objectEntryFolder1.getObjectEntryFolderId());
		_objectEntryService.subscribeObjectEntry(
			depotEntry.getGroupId(), objectEntry.getObjectEntryId());

		ObjectEntry bulkActionTaskObjectEntry = _addBulkActionTaskObjectEntry(
			depotEntry);

		_unsubscribeObjectBulkSelectionAction.execute(
			TestPropsValues.getUser(),
			new TestBulkSelection(
				objectEntry, objectEntryFolder1, objectEntryFolder2,
				objectEntryFolder3, depotEntry),
			HashMapBuilder.<String, Serializable>put(
				"bulkActionTaskId", bulkActionTaskObjectEntry.getObjectEntryId()
			).build());

		Assert.assertFalse(
			_isSubscribed(
				objectEntry.getModelClassName(),
				objectEntry.getObjectEntryId()));
		Assert.assertFalse(
			_isSubscribed(
				ObjectEntryFolder.class.getName(),
				objectEntryFolder1.getObjectEntryFolderId()));
		Assert.assertFalse(
			_isSubscribed(
				ObjectEntryFolder.class.getName(),
				objectEntryFolder2.getObjectEntryFolderId()));

		Map<String, Serializable> values = _getValues(
			bulkActionTaskObjectEntry);

		Assert.assertEquals(
			1, GetterUtil.getInteger(values.get("numberOfFailedItems")));
		Assert.assertEquals(
			4, GetterUtil.getInteger(values.get("numberOfSuccessfulItems")));
	}

	@FeatureFlag(enable = false, value = "LPD-103654")
	@Test
	public void testExecuteWithFeatureFlagDisabled() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntryFolder objectEntryFolder = _addObjectEntryFolder(
			depotEntry.getGroupId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT);

		_objectEntryFolderService.subscribeObjectEntryFolder(
			depotEntry.getGroupId(),
			objectEntryFolder.getObjectEntryFolderId());

		_unsubscribeObjectBulkSelectionAction.execute(
			TestPropsValues.getUser(), new TestBulkSelection(objectEntryFolder),
			HashMapBuilder.<String, Serializable>put(
				"bulkActionTaskId",
				() -> {
					ObjectEntry bulkActionTaskObjectEntry =
						_addBulkActionTaskObjectEntry(depotEntry);

					return bulkActionTaskObjectEntry.getObjectEntryId();
				}
			).build());

		Assert.assertTrue(
			_isSubscribed(
				ObjectEntryFolder.class.getName(),
				objectEntryFolder.getObjectEntryFolderId()));
	}

	private ObjectEntry _addBulkActionTaskObjectEntry(DepotEntry depotEntry)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BULK_ACTION_TASK", depotEntry.getCompanyId());

		return _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			LocaleUtil.toLanguageId(LocaleUtil.getDefault()),
			HashMapBuilder.<String, Serializable>put(
				"actionName", "UnsubscribeObjectBulkSelectionAction"
			).put(
				"executionStatus", BulkSelectionActionStatusConstants.INITIAL
			).put(
				"numberOfItems", 1
			).put(
				"type", "UnsubscribeObjectBulkSelectionAction"
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	private ObjectEntry _addContentObjectEntry(DepotEntry depotEntry)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_WEB_CONTENT", depotEntry.getCompanyId());
		ObjectEntryFolder contentsObjectEntryFolder =
			_objectEntryFolderLocalService.
				getObjectEntryFolderByExternalReferenceCode(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
					depotEntry.getGroupId(), depotEntry.getCompanyId());

		return _objectEntryLocalService.addObjectEntry(
			depotEntry.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			contentsObjectEntryFolder.getObjectEntryFolderId(),
			LocaleUtil.toLanguageId(LocaleUtil.getDefault()),
			HashMapBuilder.<String, Serializable>put(
				"content_i18n",
				HashMapBuilder.put(
					LocaleUtil.toLanguageId(LocaleUtil.getDefault()),
					RandomTestUtil.randomString()
				).build()
			).put(
				"title_i18n",
				HashMapBuilder.put(
					LocaleUtil.toLanguageId(LocaleUtil.getDefault()),
					RandomTestUtil.randomString()
				).build()
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	private DepotEntry _addDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			null, DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());
	}

	private ObjectEntryFolder _addObjectEntryFolder(
			long groupId, long parentObjectEntryFolderId)
		throws Exception {

		return ObjectEntryFolderTestUtil.addObjectEntryFolder(
			groupId, TestPropsValues.getUserId(), parentObjectEntryFolderId);
	}

	private Map<String, Serializable> _getValues(ObjectEntry objectEntry)
		throws Exception {

		objectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		return objectEntry.getValues();
	}

	private boolean _isSubscribed(String className, long classPK)
		throws Exception {

		return _subscriptionLocalService.isSubscribed(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			className, classPK);
	}

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryFolderService _objectEntryFolderService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectEntryService _objectEntryService;

	@Inject
	private SubscriptionLocalService _subscriptionLocalService;

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.bulk.selection.UnsubscribeObjectBulkSelectionAction"
	)
	private BulkSelectionAction<Object> _unsubscribeObjectBulkSelectionAction;

	private static class TestBulkSelection implements BulkSelection<Object> {

		@Override
		public <E extends PortalException> void forEach(
				UnsafeConsumer<Object, E> unsafeConsumer)
			throws PortalException {

			for (Object object : _objects) {
				unsafeConsumer.accept(object);
			}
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
			return _objects.length;
		}

		@Override
		public Serializable serialize() {
			return null;
		}

		@Override
		public BulkSelection<AssetEntry> toAssetEntryBulkSelection() {
			return null;
		}

		private TestBulkSelection(Object... objects) {
			_objects = objects;
		}

		private final Object[] _objects;

	}

}