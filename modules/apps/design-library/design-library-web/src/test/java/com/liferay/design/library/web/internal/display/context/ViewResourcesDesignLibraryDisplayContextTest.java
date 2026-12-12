/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.design.library.web.internal.display.context;

import com.liferay.depot.model.DepotEntry;
import com.liferay.design.library.resource.type.DesignLibraryResourceCreationItem;
import com.liferay.design.library.resource.type.DesignLibraryResourceTypeContributor;
import com.liferay.design.library.resource.type.DesignLibraryResourceTypeContributorRegistry;
import com.liferay.design.library.web.internal.constants.DesignLibraryWebKeys;
import com.liferay.frontend.data.set.model.FDSActionDropdownItem;
import com.liferay.frontend.js.loader.modules.extender.esm.ESImportUtil;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItem;
import com.liferay.petra.function.UnsafeSupplier;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.LiferayPortletURL;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.permission.GroupPermissionUtil;
import com.liferay.portal.kernel.servlet.taglib.aui.ESImport;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.url.builder.AbsolutePortalURLBuilder;
import com.liferay.portal.url.builder.AbsolutePortalURLBuilderFactory;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Gabriel Prates
 * @author Lourdes Fernández Besada
 * @author Thiago Buarque
 */
public class ViewResourcesDesignLibraryDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_setUpDepotEntry();
		_setUpJSONFactoryUtil();
		_setUpViewResourcesDesignLibraryDisplayContext();
	}

	@After
	public void tearDown() {
		_languageUtilMockedStatic.close();
		_portalUtilMockedStatic.close();
	}

	@Test
	public void testGetAPIURL() throws Exception {
		_setUpClassNameIds();

		_testGetAPIURL();
		_testGetAPIURLNarrowsByClassNameId();
		_testGetAPIURLNarrowsByType();
	}

	@Test
	public void testGetBreadcrumbPropsActionItemsWithAssignMembersPermission()
		throws Exception {

		List<String> labels = _getBreadcrumbPropsActionItemsLabels(
			true, false, false);

		Assert.assertFalse(labels.toString(), labels.contains("view-members"));
		Assert.assertTrue(labels.toString(), labels.contains("manage-members"));
	}

	@Test
	public void testGetBreadcrumbPropsActionItemsWithDeletePermission()
		throws Exception {

		List<String> labels = _getBreadcrumbPropsActionItemsLabels(
			false, true, false);

		Assert.assertFalse(labels.toString(), labels.contains("export"));
		Assert.assertFalse(labels.toString(), labels.contains("import"));
		Assert.assertFalse(labels.toString(), labels.contains("settings"));
		Assert.assertTrue(labels.toString(), labels.contains("delete"));
	}

	@Test
	public void testGetBreadcrumbPropsActionItemsWithNoPermissions()
		throws Exception {

		List<String> labels = _getBreadcrumbPropsActionItemsLabels(
			false, false, false);

		Assert.assertFalse(labels.toString(), labels.contains("delete"));
		Assert.assertFalse(labels.toString(), labels.contains("export"));
		Assert.assertFalse(labels.toString(), labels.contains("import"));
		Assert.assertFalse(
			labels.toString(), labels.contains("manage-members"));
		Assert.assertFalse(labels.toString(), labels.contains("settings"));
		Assert.assertTrue(
			labels.toString(), labels.contains("connected-sites"));
		Assert.assertTrue(labels.toString(), labels.contains("view-members"));
	}

	@Test
	public void testGetBreadcrumbPropsActionItemsWithUpdateAndDeletePermission()
		throws Exception {

		List<String> labels = _getBreadcrumbPropsActionItemsLabels(
			true, true, true);

		Assert.assertTrue(
			labels.toString(), labels.contains("connected-sites"));
		Assert.assertTrue(labels.toString(), labels.contains("delete"));
		Assert.assertTrue(labels.toString(), labels.contains("export"));
		Assert.assertTrue(labels.toString(), labels.contains("import"));
		Assert.assertTrue(labels.toString(), labels.contains("manage-members"));
		Assert.assertTrue(labels.toString(), labels.contains("settings"));
	}

	@Test
	public void testGetBreadcrumbPropsActionItemsWithUpdatePermission()
		throws Exception {

		List<String> labels = _getBreadcrumbPropsActionItemsLabels(
			false, false, true);

		Assert.assertFalse(labels.toString(), labels.contains("delete"));
		Assert.assertTrue(labels.toString(), labels.contains("export"));
		Assert.assertTrue(labels.toString(), labels.contains("import"));
		Assert.assertTrue(labels.toString(), labels.contains("settings"));
	}

	@Test
	public void testGetBulkActionDropdownItems() {
		_setUpLanguageUtil();

		List<DropdownItem> bulkActionDropdownItems =
			_viewResourcesDesignLibraryDisplayContext.
				getBulkActionDropdownItems();

		DropdownItem dropdownItem = bulkActionDropdownItems.get(0);

		Assert.assertEquals("trash", dropdownItem.get("icon"));
		Assert.assertEquals("delete", dropdownItem.get("label"));

		Map<String, Object> data = (Map<String, Object>)dropdownItem.get(
			"data");

		Assert.assertEquals("delete", data.get("id"));
		Assert.assertNull(data.get("method"));

		Assert.assertEquals(
			bulkActionDropdownItems.toString(), 1,
			bulkActionDropdownItems.size());
	}

	@Test
	@TestInfo("LPD-114990")
	public void testGetFDSActionDropdownItems() throws Exception {
		_setUpLanguageUtil();
		_setUpPortletURLMocks();

		_setUpRegistry(
			_mockContributor(
				false, _CLASS_NAME_1, "fragment", Collections.emptyMap(),
				null));

		List<FDSActionDropdownItem> fdsActionDropdownItems =
			_viewResourcesDesignLibraryDisplayContext.
				getFDSActionDropdownItems();

		Map<String, Object> visibilityFilters = _getVisibilityFilters(
			fdsActionDropdownItems.get(0));

		Assert.assertEquals(
			_CLASS_NAME_1, visibilityFilters.get("entryClassName"));
		Assert.assertFalse(
			visibilityFilters.toString(),
			visibilityFilters.containsKey("type"));

		FDSActionDropdownItem deleteFDSActionDropdownItem =
			fdsActionDropdownItems.get(1);

		Assert.assertNull(deleteFDSActionDropdownItem.get("href"));
		Assert.assertEquals("trash", deleteFDSActionDropdownItem.get("icon"));
		Assert.assertEquals("delete", deleteFDSActionDropdownItem.get("label"));
		Assert.assertNull(deleteFDSActionDropdownItem.get("target"));

		Map<String, Object> data =
			(Map<String, Object>)deleteFDSActionDropdownItem.get("data");

		Assert.assertEquals("delete", data.get("id"));
		Assert.assertEquals("delete", data.get("method"));
		Assert.assertEquals("delete", data.get("permissionKey"));
		Assert.assertNull(data.get("visibilityFilters"));

		Assert.assertEquals(
			fdsActionDropdownItems.toString(), 2,
			fdsActionDropdownItems.size());

		_testGetFDSActionDropdownItemsWithModule();
	}

	@Test
	public void testGetFDSActionDropdownItemsStampsTheTypeDiscriminator()
		throws Exception {

		_setUpPortletURLMocks();

		_setUpRegistry(
			_mockContributor(
				false, _CLASS_NAME_2, "master", Collections.emptyMap(), "3"));

		List<FDSActionDropdownItem> fdsActionDropdownItems =
			_viewResourcesDesignLibraryDisplayContext.
				getFDSActionDropdownItems();

		Map<String, Object> visibilityFilters = _getVisibilityFilters(
			fdsActionDropdownItems.get(0));

		Assert.assertEquals(
			_CLASS_NAME_2, visibilityFilters.get("entryClassName"));
		Assert.assertEquals("3", visibilityFilters.get("type"));
	}

	@Test(expected = PortalException.class)
	@TestInfo("LPD-119210")
	public void testGetFDSActionDropdownItemsWithDeleteAction()
		throws Exception {

		_setUpPortletURLMocks();

		DesignLibraryResourceTypeContributor
			designLibraryResourceTypeContributor = _mockContributor(
				false, _CLASS_NAME_1, "fragment", Collections.emptyMap(), null);

		Mockito.when(
			designLibraryResourceTypeContributor.getFDSActionDropdownItems(
				Mockito.any(), Mockito.any(), Mockito.any())
		).thenReturn(
			Collections.singletonList(
				new FDSActionDropdownItem(
					null, RandomTestUtil.randomString(), "delete",
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(), null))
		);

		_setUpRegistry(designLibraryResourceTypeContributor);

		_viewResourcesDesignLibraryDisplayContext.getFDSActionDropdownItems();
	}

	@Test
	@TestInfo("LPD-108834")
	public void testGetFDSAdditionalProps() throws Exception {
		_setUpPortletURLMocks();

		DesignLibraryResourceTypeContributor
			designLibraryResourceTypeContributor = _mockContributor(
				false, _CLASS_NAME_3, "style-book", Collections.emptyMap(),
				null);

		Map<Integer, String> deleteErrorMessages = HashMapBuilder.put(
			HttpServletResponse.SC_CONFLICT, RandomTestUtil.randomString()
		).build();

		Mockito.when(
			designLibraryResourceTypeContributor.getDeleteErrorMessages(
				Mockito.any(Locale.class))
		).thenReturn(
			deleteErrorMessages
		);

		_setUpRegistry(designLibraryResourceTypeContributor);

		List<Map<String, Object>> resourceTypes = _getResourceTypes();

		Map<String, Object> resourceType = resourceTypes.get(0);

		Assert.assertEquals("style-book-color", resourceType.get("color"));
		Assert.assertNull(resourceType.get("creationItems"));
		Assert.assertNull(resourceType.get("creationItemsCategoryKey"));
		Assert.assertNull(resourceType.get("creationItemsSubmenuLabel"));
		Assert.assertEquals("edit", resourceType.get("defaultActionId"));
		Assert.assertEquals(
			deleteErrorMessages, resourceType.get("deleteErrorMessages"));
		Assert.assertEquals(_CLASS_NAME_3, resourceType.get("entryClassName"));
		Assert.assertEquals("style-book", resourceType.get("key"));
		Assert.assertEquals("style-book-label", resourceType.get("label"));
		Assert.assertEquals("style-book-icon", resourceType.get("symbol"));
		Assert.assertNull(resourceType.get("type"));

		Assert.assertEquals(resourceTypes.toString(), 1, resourceTypes.size());
	}

	@Test
	@TestInfo({"LPD-108834", "LPD-109440"})
	public void testGetFDSAdditionalPropsAddsCreationItemsWithAddPermission()
		throws Exception {

		_setUpPortletURLMocks();

		String backURL = RandomTestUtil.randomString();

		_setUpRegistry(
			_mockContributor(
				true, _CLASS_NAME_3, "style-book",
				Collections.singletonMap("backURL", backURL), null));

		List<Map<String, Object>> resourceTypes = _executeWithESImport(
			new ESImport("/o/style-book-web/index.js", "Modal"),
			"{Modal} from style-book-web", this::_getResourceTypes);

		Map<String, Object> resourceType = resourceTypes.get(0);

		List<Map<String, Object>> creationItems =
			(List<Map<String, Object>>)resourceType.get("creationItems");

		Map<String, Object> creationItem1 = creationItems.get(0);

		Assert.assertFalse(creationItem1.containsKey("href"));
		Assert.assertEquals("style-book-add", creationItem1.get("id"));
		Assert.assertEquals("style-book-add-label", creationItem1.get("label"));
		Assert.assertEquals(
			"{Modal} from /o/style-book-web/index.js",
			creationItem1.get("module"));
		Assert.assertEquals(
			Collections.singletonMap("backURL", backURL),
			creationItem1.get("moduleProps"));

		Map<String, Object> creationItem2 = creationItems.get(1);

		Assert.assertEquals("/style-book", creationItem2.get("href"));
		Assert.assertEquals("style-book-select", creationItem2.get("id"));
		Assert.assertEquals(
			"style-book-select-label", creationItem2.get("label"));
		Assert.assertFalse(creationItem2.containsKey("module"));
		Assert.assertFalse(creationItem2.containsKey("moduleProps"));

		Assert.assertEquals(creationItems.toString(), 2, creationItems.size());

		Assert.assertEquals(
			"style-book-creation-items-category-key",
			resourceType.get("creationItemsCategoryKey"));
		Assert.assertEquals(
			"style-book-creation-items-submenu-label",
			resourceType.get("creationItemsSubmenuLabel"));
	}

	@Test
	@TestInfo("LPD-96528")
	public void testHasContentAccess() throws Exception {
		_setUpRegistry();

		Assert.assertFalse(
			_viewResourcesDesignLibraryDisplayContext.hasContentAccess());

		_setUpRegistry(
			_mockContributor(
				false, _CLASS_NAME_3, "style-book", Collections.emptyMap(),
				null));

		Assert.assertTrue(
			_viewResourcesDesignLibraryDisplayContext.hasContentAccess());
	}

	private FDSActionDropdownItem _createFDSActionDropdownItem(String key) {
		return new FDSActionDropdownItem(
			"/" + key, null, "edit", key + "-edit", "get", null, "link");
	}

	private <T> T _executeWithESImport(
			ESImport esImport, String module,
			UnsafeSupplier<T, Exception> unsafeSupplier)
		throws Exception {

		AbsolutePortalURLBuilderFactory absolutePortalURLBuilderFactory =
			Mockito.mock(AbsolutePortalURLBuilderFactory.class);
		AbsolutePortalURLBuilder absolutePortalURLBuilder = Mockito.mock(
			AbsolutePortalURLBuilder.class);

		Mockito.when(
			absolutePortalURLBuilderFactory.getAbsolutePortalURLBuilder(
				_mockHttpServletRequest)
		).thenReturn(
			absolutePortalURLBuilder
		);

		Snapshot<AbsolutePortalURLBuilderFactory>
			absolutePortalURLBuilderFactorySnapshot =
				ReflectionTestUtil.getFieldValue(
					ViewResourcesDesignLibraryDisplayContext.class,
					"_absolutePortalURLBuilderFactorySnapshot");

		ReflectionTestUtil.setFieldValue(
			ViewResourcesDesignLibraryDisplayContext.class,
			"_absolutePortalURLBuilderFactorySnapshot",
			new Snapshot<AbsolutePortalURLBuilderFactory>(
				ViewResourcesDesignLibraryDisplayContext.class,
				AbsolutePortalURLBuilderFactory.class) {

				@Override
				public AbsolutePortalURLBuilderFactory get() {
					return absolutePortalURLBuilderFactory;
				}

			});

		try (MockedStatic<ESImportUtil> esImportUtilMockedStatic =
				Mockito.mockStatic(ESImportUtil.class)) {

			esImportUtilMockedStatic.when(
				() -> ESImportUtil.getESImport(absolutePortalURLBuilder, module)
			).thenReturn(
				esImport
			);

			return unsafeSupplier.get();
		}
		finally {
			ReflectionTestUtil.setFieldValue(
				ViewResourcesDesignLibraryDisplayContext.class,
				"_absolutePortalURLBuilderFactorySnapshot",
				absolutePortalURLBuilderFactorySnapshot);
		}
	}

	private List<String> _getBreadcrumbPropsActionItemsLabels(
			boolean hasAssignMembersPermission, boolean hasDeletePermission,
			boolean hasUpdatePermission)
		throws Exception {

		try (MockedStatic<GroupPermissionUtil> groupPermissionUtilMockedStatic =
				Mockito.mockStatic(GroupPermissionUtil.class);
			MockedStatic<PortletURLBuilder> portletURLBuilderMockedStatic =
				Mockito.mockStatic(PortletURLBuilder.class)) {

			groupPermissionUtilMockedStatic.when(
				() -> GroupPermissionUtil.contains(
					Mockito.any(PermissionChecker.class), Mockito.anyLong(),
					Mockito.eq(ActionKeys.ASSIGN_MEMBERS))
			).thenReturn(
				hasAssignMembersPermission
			);

			PortletURLBuilder.PortletURLStep portletURLStep = Mockito.mock(
				PortletURLBuilder.PortletURLStep.class, Mockito.RETURNS_SELF);

			portletURLBuilderMockedStatic.when(
				() -> PortletURLBuilder.createActionURL(
					Mockito.any(LiferayPortletResponse.class))
			).thenReturn(
				portletURLStep
			);

			portletURLBuilderMockedStatic.when(
				() -> PortletURLBuilder.create(Mockito.any())
			).thenReturn(
				portletURLStep
			);

			PermissionChecker permissionChecker = Mockito.mock(
				PermissionChecker.class);

			Mockito.when(
				permissionChecker.hasPermission(
					Mockito.any(Group.class),
					Mockito.eq(DepotEntry.class.getName()), Mockito.anyLong(),
					Mockito.eq(ActionKeys.DELETE))
			).thenReturn(
				hasDeletePermission
			);

			Mockito.when(
				permissionChecker.hasPermission(
					Mockito.any(Group.class),
					Mockito.eq(DepotEntry.class.getName()), Mockito.anyLong(),
					Mockito.eq(ActionKeys.UPDATE))
			).thenReturn(
				hasUpdatePermission
			);

			Group group = Mockito.mock(Group.class);

			Mockito.when(
				group.getClassPK()
			).thenReturn(
				_DEPOT_ENTRY_ID
			);

			Mockito.when(
				group.getName(Mockito.any(Locale.class))
			).thenReturn(
				"design-library-name"
			);

			DepotEntry depotEntry = Mockito.mock(DepotEntry.class);

			Mockito.when(
				depotEntry.getDepotEntryId()
			).thenReturn(
				_DEPOT_ENTRY_ID
			);

			Mockito.when(
				depotEntry.getGroup()
			).thenReturn(
				group
			);

			_setUpLanguageUtil();

			HttpServletRequest httpServletRequest = Mockito.mock(
				HttpServletRequest.class);

			Mockito.when(
				httpServletRequest.getAttribute(
					DesignLibraryWebKeys.DESIGN_LIBRARY_ENTRY)
			).thenReturn(
				depotEntry
			);

			ThemeDisplay themeDisplay = new ThemeDisplay();

			themeDisplay.setPermissionChecker(permissionChecker);

			Mockito.when(
				httpServletRequest.getAttribute(WebKeys.THEME_DISPLAY)
			).thenReturn(
				themeDisplay
			);

			Mockito.when(
				httpServletRequest.getLocale()
			).thenReturn(
				LocaleUtil.US
			);

			ViewResourcesDesignLibraryDisplayContext
				viewResourcesDesignLibraryDisplayContext =
					new ViewResourcesDesignLibraryDisplayContext(
						httpServletRequest,
						Mockito.mock(LiferayPortletResponse.class));

			List<String> labels = new ArrayList<>();

			Map<String, Object> breadcrumbProps =
				viewResourcesDesignLibraryDisplayContext.getBreadcrumbProps();

			JSONArray jsonArray = (JSONArray)breadcrumbProps.get("actionItems");

			for (int i = 0; i < jsonArray.length(); i++) {
				JSONObject jsonObject = jsonArray.getJSONObject(i);

				labels.add(jsonObject.getString("label"));
			}

			return labels;
		}
	}

	private List<Map<String, Object>> _getResourceTypes() throws Exception {
		Map<String, Object> fdsAdditionalProps =
			_viewResourcesDesignLibraryDisplayContext.getFDSAdditionalProps();

		return (List<Map<String, Object>>)fdsAdditionalProps.get(
			"resourceTypes");
	}

	private Map<String, Object> _getVisibilityFilters(
		FDSActionDropdownItem fdsActionDropdownItem) {

		Map<String, Object> data =
			(Map<String, Object>)fdsActionDropdownItem.get("data");

		return (Map<String, Object>)data.get("visibilityFilters");
	}

	private DesignLibraryResourceTypeContributor _mockContributor(
			boolean addPermission, String entryClassName, String key,
			Map<String, Object> moduleProps, String type)
		throws Exception {

		DesignLibraryResourceTypeContributor
			designLibraryResourceTypeContributor = Mockito.mock(
				DesignLibraryResourceTypeContributor.class);

		Mockito.when(
			designLibraryResourceTypeContributor.getColor()
		).thenReturn(
			key + "-color"
		);

		Mockito.when(
			designLibraryResourceTypeContributor.getCreationItems(
				Mockito.any(), Mockito.any(), Mockito.any())
		).thenReturn(
			Arrays.asList(
				new DesignLibraryResourceCreationItem(
					key + "-add", key + "-add-label",
					"{Modal} from " + key + "-web", moduleProps),
				new DesignLibraryResourceCreationItem(
					"/" + key, key + "-select", key + "-select-label"))
		);

		Mockito.when(
			designLibraryResourceTypeContributor.getCreationItemsCategoryKey()
		).thenReturn(
			key + "-creation-items-category-key"
		);

		Mockito.when(
			designLibraryResourceTypeContributor.getCreationItemsSubmenuLabel(
				Mockito.any(Locale.class))
		).thenReturn(
			key + "-creation-items-submenu-label"
		);

		Mockito.when(
			designLibraryResourceTypeContributor.getDefaultActionId()
		).thenReturn(
			"edit"
		);

		Mockito.when(
			designLibraryResourceTypeContributor.getEntryClassName()
		).thenReturn(
			entryClassName
		);

		FDSActionDropdownItem fdsActionDropdownItem =
			_createFDSActionDropdownItem(key);

		Mockito.when(
			designLibraryResourceTypeContributor.getFDSActionDropdownItems(
				Mockito.any(), Mockito.any(), Mockito.any())
		).thenReturn(
			Collections.singletonList(fdsActionDropdownItem)
		);

		Mockito.when(
			designLibraryResourceTypeContributor.getIcon()
		).thenReturn(
			key + "-icon"
		);

		Mockito.when(
			designLibraryResourceTypeContributor.getKey()
		).thenReturn(
			key
		);

		Mockito.when(
			designLibraryResourceTypeContributor.getLabel(
				Mockito.any(Locale.class))
		).thenReturn(
			key + "-label"
		);

		Mockito.when(
			designLibraryResourceTypeContributor.getType()
		).thenReturn(
			type
		);

		Mockito.when(
			designLibraryResourceTypeContributor.hasAddPermission(
				Mockito.any(), Mockito.any())
		).thenReturn(
			addPermission
		);

		return designLibraryResourceTypeContributor;
	}

	private void _setUpClassNameIds() {
		_portalUtilMockedStatic.when(
			() -> PortalUtil.getClassNameId(_CLASS_NAME_1)
		).thenReturn(
			_CLASS_NAME_ID_1
		);

		_portalUtilMockedStatic.when(
			() -> PortalUtil.getClassNameId(_CLASS_NAME_2)
		).thenReturn(
			_CLASS_NAME_ID_2
		);

		_portalUtilMockedStatic.when(
			() -> PortalUtil.getClassNameId(_CLASS_NAME_3)
		).thenReturn(
			_CLASS_NAME_ID_3
		);
	}

	private void _setUpDepotEntry() throws Exception {
		Mockito.when(
			_depotEntry.getGroup()
		).thenReturn(
			_group
		);

		long groupId = RandomTestUtil.randomLong();

		Mockito.when(
			_depotEntry.getGroupId()
		).thenReturn(
			groupId
		);

		Mockito.when(
			_group.getGroupId()
		).thenReturn(
			groupId
		);
	}

	private void _setUpJSONFactoryUtil() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	private void _setUpLanguageUtil() {
		_languageUtilMockedStatic.when(
			() -> LanguageUtil.get(
				Mockito.any(HttpServletRequest.class), Mockito.anyString())
		).thenAnswer(
			invocation -> invocation.getArgument(1)
		);
	}

	private void _setUpPortletURLMocks() {
		Mockito.when(
			_liferayPortletResponse.createRenderURL()
		).thenReturn(
			_liferayPortletURL
		);

		_portalUtilMockedStatic.when(
			() -> PortalUtil.getControlPanelPortletURL(
				Mockito.eq(_mockHttpServletRequest), Mockito.eq(_group),
				Mockito.anyString(), Mockito.anyLong(), Mockito.anyLong(),
				Mockito.anyString())
		).thenReturn(
			_liferayPortletURL
		);
	}

	private void _setUpRegistry(
		DesignLibraryResourceTypeContributor...
			designLibraryResourceTypeContributors) {

		List<DesignLibraryResourceTypeContributor> contributors = Arrays.asList(
			designLibraryResourceTypeContributors);

		DesignLibraryResourceTypeContributorRegistry
			designLibraryResourceTypeContributorRegistry = Mockito.mock(
				DesignLibraryResourceTypeContributorRegistry.class);

		Mockito.when(
			designLibraryResourceTypeContributorRegistry.
				getDesignLibraryResourceTypeContributors(
					Mockito.any(PermissionChecker.class),
					Mockito.any(DepotEntry.class))
		).thenReturn(
			contributors
		);

		ReflectionTestUtil.setFieldValue(
			ViewResourcesDesignLibraryDisplayContext.class,
			"_designLibraryResourceTypeContributorRegistrySnapshot",
			new Snapshot<DesignLibraryResourceTypeContributorRegistry>(
				ViewResourcesDesignLibraryDisplayContext.class,
				DesignLibraryResourceTypeContributorRegistry.class) {

				@Override
				public DesignLibraryResourceTypeContributorRegistry get() {
					return designLibraryResourceTypeContributorRegistry;
				}

			});

		_setUpViewResourcesDesignLibraryDisplayContext();
	}

	private void _setUpViewResourcesDesignLibraryDisplayContext() {
		Mockito.when(
			_themeDisplay.getPermissionChecker()
		).thenReturn(
			_permissionChecker
		);

		Mockito.when(
			_themeDisplay.getLocale()
		).thenReturn(
			LocaleUtil.US
		);

		_mockHttpServletRequest.setAttribute(
			DesignLibraryWebKeys.DESIGN_LIBRARY_ENTRY, _depotEntry);
		_mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _themeDisplay);

		_viewResourcesDesignLibraryDisplayContext =
			new ViewResourcesDesignLibraryDisplayContext(
				_mockHttpServletRequest, _liferayPortletResponse);
	}

	private void _testGetAPIURL() throws Exception {
		_setUpRegistry(
			_mockContributor(
				false, _CLASS_NAME_1, "fragment", Collections.emptyMap(), null),
			_mockContributor(
				false, _CLASS_NAME_3, "style-book", Collections.emptyMap(),
				null));

		String url = _viewResourcesDesignLibraryDisplayContext.getAPIURL();

		Assert.assertTrue(
			url,
			url.contains(
				StringBundler.concat(
					"entryClassNames=", _CLASS_NAME_1, ",", _CLASS_NAME_3)));
		Assert.assertTrue(
			url,
			url.contains(
				"filter=groupIds/any(g:g eq " + _depotEntry.getGroupId() +
					")"));
	}

	private void _testGetAPIURLNarrowsByClassNameId() throws Exception {
		_setUpRegistry(
			_mockContributor(
				false, _CLASS_NAME_1, "fragment", Collections.emptyMap(), null),
			_mockContributor(
				false, _CLASS_NAME_3, "style-book", Collections.emptyMap(),
				null));

		String url = _viewResourcesDesignLibraryDisplayContext.getAPIURL();

		Assert.assertTrue(
			url,
			url.contains(
				StringBundler.concat(
					"(classNameId eq ", _CLASS_NAME_ID_1, " or classNameId eq ",
					_CLASS_NAME_ID_3, ")")));
	}

	private void _testGetAPIURLNarrowsByType() throws Exception {
		_setUpRegistry(
			_mockContributor(
				false, _CLASS_NAME_2, "master", Collections.emptyMap(), "3"),
			_mockContributor(
				false, _CLASS_NAME_2, "display-page", Collections.emptyMap(),
				"1"));

		String url = _viewResourcesDesignLibraryDisplayContext.getAPIURL();

		Assert.assertTrue(
			url,
			url.contains(
				StringBundler.concat(
					"((classNameId eq ", _CLASS_NAME_ID_2,
					" and type eq '3') or (classNameId eq ", _CLASS_NAME_ID_2,
					" and type eq '1'))")));
	}

	private void _testGetFDSActionDropdownItemsWithModule() throws Exception {
		DesignLibraryResourceTypeContributor
			designLibraryResourceTypeContributor = _mockContributor(
				false, _CLASS_NAME_2, "master", Collections.emptyMap(), "3");

		FDSActionDropdownItem renameFDSActionDropdownItem =
			_createFDSActionDropdownItem("master");

		renameFDSActionDropdownItem.putData(
			"module", "{RenameModal} from layout-page-template-admin-web");

		Mockito.when(
			designLibraryResourceTypeContributor.getFDSActionDropdownItems(
				Mockito.any(), Mockito.any(), Mockito.any())
		).thenReturn(
			Collections.singletonList(renameFDSActionDropdownItem)
		);

		_setUpRegistry(designLibraryResourceTypeContributor);

		List<FDSActionDropdownItem> fdsActionDropdownItems =
			_executeWithESImport(
				new ESImport(
					"/o/layout-page-template-admin-web/index.js",
					"RenameModal"),
				"{RenameModal} from layout-page-template-admin-web",
				_viewResourcesDesignLibraryDisplayContext::
					getFDSActionDropdownItems);

		FDSActionDropdownItem fdsActionDropdownItem =
			fdsActionDropdownItems.get(0);

		Map<String, Object> data =
			(Map<String, Object>)fdsActionDropdownItem.get("data");

		Assert.assertEquals(
			"{RenameModal} from /o/layout-page-template-admin-web/index.js",
			data.get("module"));
	}

	private static final String _CLASS_NAME_1 =
		"com.liferay.fragment.model.FragmentCollection";

	private static final String _CLASS_NAME_2 =
		"com.liferay.layout.page.template.model.LayoutPageTemplateEntry";

	private static final String _CLASS_NAME_3 =
		"com.liferay.style.book.model.StyleBookEntry";

	private static final long _CLASS_NAME_ID_1 = 101;

	private static final long _CLASS_NAME_ID_2 = 102;

	private static final long _CLASS_NAME_ID_3 = 103;

	private static final long _DEPOT_ENTRY_ID = 12345;

	private final DepotEntry _depotEntry = Mockito.mock(DepotEntry.class);
	private final Group _group = Mockito.mock(Group.class);
	private final MockedStatic<LanguageUtil> _languageUtilMockedStatic =
		Mockito.mockStatic(LanguageUtil.class);
	private final LiferayPortletResponse _liferayPortletResponse = Mockito.mock(
		LiferayPortletResponse.class);
	private final LiferayPortletURL _liferayPortletURL = Mockito.mock(
		LiferayPortletURL.class);
	private final MockHttpServletRequest _mockHttpServletRequest =
		new MockHttpServletRequest();
	private final PermissionChecker _permissionChecker = Mockito.mock(
		PermissionChecker.class);
	private final MockedStatic<PortalUtil> _portalUtilMockedStatic =
		Mockito.mockStatic(PortalUtil.class);
	private final ThemeDisplay _themeDisplay = Mockito.mock(ThemeDisplay.class);
	private ViewResourcesDesignLibraryDisplayContext
		_viewResourcesDesignLibraryDisplayContext;

}