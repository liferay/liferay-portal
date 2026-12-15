/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.fragment.renderer.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererContext;
import com.liferay.info.constants.InfoDisplayWebKeys;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.URLCodec;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.site.cms.site.initializer.test.util.CMSDefaultValueTestUtil;
import com.liferay.site.cms.site.initializer.util.CMSDefaultValueUtil;

import jakarta.servlet.http.HttpServletRequest;

import java.io.Serializable;

import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Stefano Motta
 */
@FeatureFlag("LPD-112761")
@RunWith(Arquillian.class)
public class EditFolderComponentSectionFragmentRendererTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		CMSDefaultValueTestUtil.processBatchEngineUnits(
			EditFolderComponentSectionFragmentRendererTest.class);

		_depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());

		_group = _depotEntry.getGroup();

		ObjectEntryFolder rootObjectEntryFolder =
			_objectEntryFolderLocalService.
				getObjectEntryFolderByExternalReferenceCode(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
					_group.getGroupId(), _group.getCompanyId());

		_parentObjectEntryFolder = _addObjectEntryFolder(
			_group, rootObjectEntryFolder.getObjectEntryFolderId());

		_objectEntryFolder = _addObjectEntryFolder(
			_group, _parentObjectEntryFolder.getObjectEntryFolderId());
	}

	@Test
	public void testGetComponentName() throws Exception {
		Assert.assertEquals(
			"EditFolderDefaultValues",
			ReflectionTestUtil.invoke(
				_fragmentRenderer, "getComponentName", new Class<?>[0]));

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-112761")) {

			Assert.assertEquals(
				"EditFolder",
				ReflectionTestUtil.invoke(
					_fragmentRenderer, "getComponentName", new Class<?>[0]));
		}
	}

	@Test
	public void testGetProps() throws Exception {
		Map<String, Object> props = _getProps(
			"default-values", null, TestPropsValues.getUser());

		Assert.assertNull(props.get("defaultValues"));
		Assert.assertNull(props.get("folderId"));
		Assert.assertEquals("default-values", props.get("navigation"));

		props = _getProps(
			StringPool.BLANK, _objectEntryFolder, UserTestUtil.addUser());

		Assert.assertNull(props.get("defaultValues"));
		Assert.assertEquals(
			_objectEntryFolder.getObjectEntryFolderId(), props.get("folderId"));

		CMSDefaultValueUtil.addOrUpdateObjectEntry(
			JSONUtil.put(
				JSONUtil.put(
					"name", "title"
				).put(
					"type", "Text"
				).put(
					"value", "Title 1"
				)),
			_depotEntry, _filterFactory, TestPropsValues.getUserId());

		props = _getProps(
			StringPool.BLANK, _parentObjectEntryFolder,
			TestPropsValues.getUser());

		JSONObject defaultValuesJSONObject = (JSONObject)props.get(
			"defaultValues");

		JSONArray inheritedItemsJSONArray =
			defaultValuesJSONObject.getJSONArray("inheritedItems");

		JSONObject inheritedItemJSONObject =
			inheritedItemsJSONArray.getJSONObject(0);

		Assert.assertEquals("title", inheritedItemJSONObject.getString("name"));
		Assert.assertEquals(
			"Title 1", inheritedItemJSONObject.getString("value"));

		JSONObject sourceJSONObject = inheritedItemJSONObject.getJSONObject(
			"source");

		Assert.assertEquals(
			DepotEntry.class.getName(),
			sourceJSONObject.getString("className"));
		Assert.assertFalse(sourceJSONObject.has("editFolderURL"));
		Assert.assertEquals(
			_group.getName(LocaleUtil.getDefault()),
			sourceJSONObject.getString("name"));

		Assert.assertEquals(1, inheritedItemsJSONArray.length());

		props = _getProps(
			StringPool.BLANK, _objectEntryFolder, TestPropsValues.getUser());

		Assert.assertEquals(
			_objectEntryFolder.getObjectEntryFolderId(), props.get("folderId"));
		Assert.assertEquals(StringPool.BLANK, props.get("navigation"));

		defaultValuesJSONObject = (JSONObject)props.get("defaultValues");

		Assert.assertTrue(
			defaultValuesJSONObject.isNull("externalReferenceCode"));
		Assert.assertEquals(
			_objectEntryFolder.getExternalReferenceCode(),
			defaultValuesJSONObject.getString("folderExternalReferenceCode"));
		Assert.assertEquals(
			_group.getGroupId(), defaultValuesJSONObject.getLong("groupId"));

		inheritedItemsJSONArray = defaultValuesJSONObject.getJSONArray(
			"inheritedItems");

		Assert.assertEquals(1, inheritedItemsJSONArray.length());

		JSONArray itemsJSONArray = defaultValuesJSONObject.getJSONArray(
			"items");

		Assert.assertEquals(0, itemsJSONArray.length());

		CMSDefaultValueUtil.addOrUpdateObjectEntry(
			JSONUtil.putAll(
				JSONUtil.put(
					"name", "description"
				).put(
					"type", "RichText"
				).put(
					"value", RandomTestUtil.randomString()
				),
				JSONUtil.put(
					"name", "title"
				).put(
					"type", "Text"
				).put(
					"value", "Title 1"
				)),
			_depotEntry, _filterFactory, TestPropsValues.getUserId());
		CMSDefaultValueUtil.addOrUpdateObjectEntry(
			JSONUtil.put(
				JSONUtil.put(
					"name", "description"
				).put(
					"type", "RichText"
				).put(
					"value", "Description 2"
				)),
			_filterFactory, _parentObjectEntryFolder,
			TestPropsValues.getUserId());

		ObjectEntry objectEntry = CMSDefaultValueUtil.addOrUpdateObjectEntry(
			JSONUtil.put(
				JSONUtil.put(
					"name", "title"
				).put(
					"type", "Text"
				).put(
					"value", "Title 3"
				)),
			_filterFactory, _objectEntryFolder, TestPropsValues.getUserId());

		props = _getProps(
			StringPool.BLANK, _objectEntryFolder, TestPropsValues.getUser());

		defaultValuesJSONObject = (JSONObject)props.get("defaultValues");

		Assert.assertEquals(
			objectEntry.getExternalReferenceCode(),
			defaultValuesJSONObject.getString("externalReferenceCode"));

		itemsJSONArray = defaultValuesJSONObject.getJSONArray("items");

		JSONObject itemJSONObject = itemsJSONArray.getJSONObject(0);

		Assert.assertEquals("title", itemJSONObject.getString("name"));
		Assert.assertEquals("Title 3", itemJSONObject.getString("value"));

		Assert.assertEquals(1, itemsJSONArray.length());

		inheritedItemsJSONArray = defaultValuesJSONObject.getJSONArray(
			"inheritedItems");

		inheritedItemJSONObject = inheritedItemsJSONArray.getJSONObject(0);

		Assert.assertEquals(
			"description", inheritedItemJSONObject.getString("name"));
		Assert.assertEquals(
			"Description 2", inheritedItemJSONObject.getString("value"));

		sourceJSONObject = inheritedItemJSONObject.getJSONObject("source");

		Assert.assertEquals(
			ObjectEntryFolder.class.getName(),
			sourceJSONObject.getString("className"));
		Assert.assertEquals(
			StringBundler.concat(
				_portal.getPathFriendlyURLPublic(),
				GroupConstants.CMS_FRIENDLY_URL, "/e/edit-folder/",
				_portal.getClassNameId(ObjectEntryFolder.class), "/",
				_parentObjectEntryFolder.getObjectEntryFolderId(),
				"?navigation=default-values&redirect=",
				URLCodec.encodeURL(
					_URL_CURRENT + "&navigation=default-values")),
			sourceJSONObject.getString("editFolderURL"));
		Assert.assertEquals(
			_parentObjectEntryFolder.getExternalReferenceCode(),
			sourceJSONObject.getString("externalReferenceCode"));
		Assert.assertEquals(
			_parentObjectEntryFolder.getLabel(LocaleUtil.getDefault()),
			sourceJSONObject.getString("name"));

		inheritedItemJSONObject = inheritedItemsJSONArray.getJSONObject(1);

		Assert.assertEquals("title", inheritedItemJSONObject.getString("name"));
		Assert.assertEquals(
			"Title 1", inheritedItemJSONObject.getString("value"));

		sourceJSONObject = inheritedItemJSONObject.getJSONObject("source");

		Assert.assertEquals(
			DepotEntry.class.getName(),
			sourceJSONObject.getString("className"));

		Assert.assertEquals(2, inheritedItemsJSONArray.length());

		_addObjectEntry(_objectEntryFolder);
		_addObjectEntry(_parentObjectEntryFolder);

		ObjectEntryFolder childObjectEntryFolder1 = _addObjectEntryFolder(
			_group, _objectEntryFolder.getObjectEntryFolderId());

		_addObjectEntry(childObjectEntryFolder1);

		ObjectEntryFolder grandchildObjectEntryFolder = _addObjectEntryFolder(
			_group, childObjectEntryFolder1.getObjectEntryFolderId());

		_addObjectEntry(grandchildObjectEntryFolder);

		ObjectEntryFolder childObjectEntryFolder2 = _addObjectEntryFolder(
			_group, _objectEntryFolder.getObjectEntryFolderId());

		_addObjectEntry(childObjectEntryFolder2);

		_objectEntryFolderLocalService.moveObjectEntryFolderToTrash(
			TestPropsValues.getUserId(), childObjectEntryFolder2,
			ServiceContextTestUtil.getServiceContext());

		objectEntry = _addObjectEntry(_objectEntryFolder);

		_objectEntryLocalService.moveObjectEntryToTrash(
			TestPropsValues.getUserId(), objectEntry,
			ServiceContextTestUtil.getServiceContext());

		props = _getProps(
			StringPool.BLANK, _objectEntryFolder, TestPropsValues.getUser());

		defaultValuesJSONObject = (JSONObject)props.get("defaultValues");

		Assert.assertEquals(3, defaultValuesJSONObject.getInt("entriesCount"));
		Assert.assertEquals(
			2, defaultValuesJSONObject.getInt("subfoldersCount"));

		props = _getProps(
			StringPool.BLANK, grandchildObjectEntryFolder,
			TestPropsValues.getUser());

		defaultValuesJSONObject = (JSONObject)props.get("defaultValues");

		Assert.assertEquals(1, defaultValuesJSONObject.getInt("entriesCount"));
		Assert.assertEquals(
			0, defaultValuesJSONObject.getInt("subfoldersCount"));
	}

	private ObjectEntry _addObjectEntry(ObjectEntryFolder objectEntryFolder)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_WEB_CONTENT", _group.getCompanyId());

		return _objectEntryLocalService.addObjectEntry(
			_group.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			objectEntryFolder.getObjectEntryFolderId(),
			LocaleUtil.toLanguageId(LocaleUtil.US),
			HashMapBuilder.<String, Serializable>put(
				"title_i18n",
				HashMapBuilder.put(
					"en_US", RandomTestUtil.randomString()
				).build()
			).build(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private ObjectEntryFolder _addObjectEntryFolder(
			Group group, long parentObjectEntryFolderId)
		throws Exception {

		return _objectEntryFolderLocalService.addObjectEntryFolder(
			RandomTestUtil.randomString(), group.getGroupId(),
			group.getCreatorUserId(), parentObjectEntryFolderId,
			StringPool.BLANK,
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext());
	}

	private Map<String, Object> _getProps(
			String navigation, ObjectEntryFolder objectEntryFolder, User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		if (objectEntryFolder != null) {
			mockHttpServletRequest.setAttribute(
				InfoDisplayWebKeys.INFO_ITEM, objectEntryFolder);
		}

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPathFriendlyURLPublic(
			_portal.getPathFriendlyURLPublic());
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setURLCurrent(_URL_CURRENT);
		themeDisplay.setUser(user);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockHttpServletRequest.setParameter("navigation", navigation);

		return ReflectionTestUtil.invoke(
			_fragmentRenderer, "getProps",
			new Class<?>[] {
				FragmentRendererContext.class, HttpServletRequest.class
			},
			null, mockHttpServletRequest);
	}

	private static final String _URL_CURRENT =
		"/web/cms/e/edit-folder/1/2?redirect=/web/cms";

	@Inject
	private CompanyLocalService _companyLocalService;

	private DepotEntry _depotEntry;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject(
		filter = "filter.factory.key=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT
	)
	private FilterFactory<Predicate> _filterFactory;

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.fragment.renderer.EditFolderComponentSectionFragmentRenderer"
	)
	private FragmentRenderer _fragmentRenderer;

	private Group _group;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	private ObjectEntryFolder _objectEntryFolder;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	private ObjectEntryFolder _parentObjectEntryFolder;

	@Inject
	private Portal _portal;

}