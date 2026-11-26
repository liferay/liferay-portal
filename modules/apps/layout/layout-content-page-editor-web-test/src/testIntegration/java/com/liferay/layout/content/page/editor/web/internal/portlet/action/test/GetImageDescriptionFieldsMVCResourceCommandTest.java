/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.list.constants.AssetListEntryTypeConstants;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryMetadata;
import com.liferay.document.library.kernel.model.DLFileEntryType;
import com.liferay.document.library.kernel.model.DLFileEntryTypeConstants;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryTypeLocalService;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.item.selector.criteria.InfoListItemSelectorReturnType;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.constants.SegmentsEntryConstants;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alvaro Fernandez Gonzalez
 */
@RunWith(Arquillian.class)
public class GetImageDescriptionFieldsMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testGetImageDescriptionFieldsJSONArray() throws Exception {
		FileEntry fileEntry1 = _addFileEntry(
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		List<String> keys = _getKeys(
			_getImageDescriptionFieldsJSONArray(
				SetUtil.fromArray(fileEntry1.getFileEntryId())));

		Assert.assertTrue(keys.contains("FileEntry_description"));
		Assert.assertTrue(keys.contains("FileEntry_title"));

		Assert.assertEquals(
			Arrays.asList("FileEntry_description"),
			_getDefaultKeys(
				_getImageDescriptionFieldsJSONArray(
					SetUtil.fromArray(fileEntry1.getFileEntryId()))));

		FileEntry fileEntry2 = _addFileEntry(
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Assert.assertEquals(
			keys,
			_getKeys(
				_getImageDescriptionFieldsJSONArray(
					SetUtil.fromArray(
						fileEntry1.getFileEntryId(),
						fileEntry2.getFileEntryId()))));

		DLFileEntryType dlFileEntryType = _addDLFileEntryType();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAttribute(
			"fileEntryTypeId", dlFileEntryType.getFileEntryTypeId());

		FileEntry fileEntry3 = _addFileEntry(serviceContext);

		List<String> fileEntryTypeKeys = _getKeys(
			_getImageDescriptionFieldsJSONArray(
				SetUtil.fromArray(
					fileEntry1.getFileEntryId(), fileEntry3.getFileEntryId())));

		Assert.assertTrue(fileEntryTypeKeys.containsAll(keys));
		Assert.assertTrue(fileEntryTypeKeys.contains("DDMStructure_text"));

		FileEntry fileEntry4 = _addFileEntry(serviceContext);

		AssetEntry assetEntry3 = _assetEntryLocalService.fetchEntry(
			DLFileEntry.class.getName(), fileEntry3.getFileEntryId());
		AssetEntry assetEntry4 = _assetEntryLocalService.fetchEntry(
			DLFileEntry.class.getName(), fileEntry4.getFileEntryId());

		AssetListEntry assetListEntry =
			_assetListEntryLocalService.addAssetListEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(),
				AssetListEntryTypeConstants.TYPE_MANUAL, null,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assetListEntryLocalService.addAssetEntrySelections(
			assetListEntry.getAssetListEntryId(),
			new long[] {assetEntry3.getEntryId(), assetEntry4.getEntryId()},
			SegmentsEntryConstants.ID_DEFAULT,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Set<Long> collectionFileEntryIds = ReflectionTestUtil.invoke(
			_mvcResourceCommand, "_getCollectionFileEntryIds",
			new Class<?>[] {
				String.class, String.class, int.class, ThemeDisplay.class
			},
			"FileEntry_previewImage",
			JSONUtil.put(
				"classNameId",
				_portal.getClassNameId(AssetListEntry.class.getName())
			).put(
				"classPK", assetListEntry.getAssetListEntryId()
			).put(
				"itemType", DLFileEntry.class.getName()
			).put(
				"type", InfoListItemSelectorReturnType.class.getName()
			).toString(),
			20,
			ContentLayoutTestUtil.getThemeDisplay(
				_companyLocalService.fetchCompany(_group.getCompanyId()),
				_group, LayoutTestUtil.addTypeContentLayout(_group)));

		Assert.assertEquals(
			SetUtil.fromArray(
				fileEntry3.getFileEntryId(), fileEntry4.getFileEntryId()),
			collectionFileEntryIds);

		List<String> collectionKeys = _getKeys(
			_getImageDescriptionFieldsJSONArray(collectionFileEntryIds));

		Set<String> collectionKeysSet = new HashSet<>(collectionKeys);

		Assert.assertEquals(
			collectionKeysSet.toString(), collectionKeys.size(),
			collectionKeysSet.size());

		Assert.assertTrue(collectionKeys.contains("DDMStructure_text"));

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(), DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_DOCUMENT", TestPropsValues.getCompanyId());

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			depotEntry.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"file",
				() -> {
					FileEntry fileEntry = _addFileEntry(
						ServiceContextTestUtil.getServiceContext(
							_group.getGroupId()));

					return fileEntry.getFileEntryId();
				}
			).put(
				"title_i18n",
				HashMapBuilder.put(
					"en_US", RandomTestUtil.randomString()
				).build()
			).build(),
			ServiceContextTestUtil.getServiceContext());

		Map<String, Serializable> values = objectEntry.getValues();

		List<String> cmsKeys = _getKeys(
			_getImageDescriptionFieldsJSONArray(
				SetUtil.fromArray(GetterUtil.getLong(values.get("file")))));

		Assert.assertFalse(cmsKeys.contains("FileEntry_title"));
		Assert.assertTrue(cmsKeys.contains("ObjectField_title"));

		Assert.assertEquals(
			Arrays.asList("ObjectField_title"),
			_getDefaultKeys(
				_getImageDescriptionFieldsJSONArray(
					SetUtil.fromArray(
						GetterUtil.getLong(values.get("file"))))));
	}

	@Test
	public void testGetSiteImageDescriptionFieldsJSONArray() throws Exception {
		_addDLFileEntryType();

		List<String> keys = _getKeys(
			ReflectionTestUtil.invoke(
				_mvcResourceCommand, "_getImageDescriptionFieldsJSONArray",
				new Class<?>[] {Map.class, long.class, Locale.class},
				ReflectionTestUtil.invoke(
					_mvcResourceCommand, "_getSiteFormVariationKeysMap",
					new Class<?>[] {long.class, long.class},
					TestPropsValues.getCompanyId(), _group.getGroupId()),
				_group.getGroupId(), LocaleUtil.US));

		Assert.assertFalse(keys.contains("DDMStructure_EMBEDDABLE_URL"));
		Assert.assertFalse(keys.contains("DDMStructure_THUMBNAIL_URL"));
		Assert.assertTrue(keys.contains("DDMStructure_text"));
		Assert.assertTrue(keys.contains("FileEntry_description"));
		Assert.assertTrue(keys.contains("FileEntry_title"));
		Assert.assertTrue(keys.contains("ObjectField_title"));
	}

	private DLFileEntryType _addDLFileEntryType() throws Exception {
		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), DLFileEntryMetadata.class.getName(),
			DDMStructureTestUtil.getSampleDDMForm(
				"text", "string", "text", false, "text",
				new Locale[] {LocaleUtil.US}, LocaleUtil.US));

		DLFileEntryType dlFileEntryType =
			_dlFileEntryTypeLocalService.addFileEntryType(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				ddmStructure.getStructureId(), null,
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				DLFileEntryTypeConstants.FILE_ENTRY_TYPE_SCOPE_DEFAULT,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_dlFileEntryTypeLocalService.addDDMStructureLinks(
			dlFileEntryType.getFileEntryTypeId(),
			SetUtil.fromArray(ddmStructure.getStructureId()));

		return dlFileEntryType;
	}

	private FileEntry _addFileEntry(ServiceContext serviceContext)
		throws Exception {

		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".jpg", ContentTypes.IMAGE_JPEG,
			RandomTestUtil.randomBytes(), null, null, null, serviceContext);
	}

	private List<String> _getDefaultKeys(JSONArray jsonArray) {
		List<String> keys = new ArrayList<>();

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject jsonObject = jsonArray.getJSONObject(i);

			if (jsonObject.has("fields")) {
				keys.addAll(_getDefaultKeys(jsonObject.getJSONArray("fields")));
			}
			else if (jsonObject.getBoolean("default")) {
				keys.add(jsonObject.getString("key"));
			}
		}

		return keys;
	}

	private JSONArray _getImageDescriptionFieldsJSONArray(
		Set<Long> fileEntryIds) {

		return ReflectionTestUtil.invoke(
			_mvcResourceCommand, "_getImageDescriptionFieldsJSONArray",
			new Class<?>[] {Map.class, long.class, Locale.class},
			ReflectionTestUtil.invoke(
				_mvcResourceCommand, "_getFileEntriesFormVariationKeysMap",
				new Class<?>[] {Set.class}, fileEntryIds),
			_group.getGroupId(), LocaleUtil.US);
	}

	private List<String> _getKeys(JSONArray jsonArray) {
		List<String> keys = new ArrayList<>();

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject jsonObject = jsonArray.getJSONObject(i);

			if (!jsonObject.has("fields")) {
				Assert.assertEquals("text", jsonObject.getString("type"));

				keys.add(jsonObject.getString("key"));

				continue;
			}

			keys.addAll(_getKeys(jsonObject.getJSONArray("fields")));
		}

		return keys;
	}

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private AssetListEntryLocalService _assetListEntryLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private DLFileEntryTypeLocalService _dlFileEntryTypeLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject(
		filter = "mvc.command.name=/layout_content_page_editor/get_image_description_fields"
	)
	private MVCResourceCommand _mvcResourceCommand;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private Portal _portal;

}