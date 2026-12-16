/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.headless.asset.library.resource.v1_0.AssetLibraryResource;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.SessionClicks;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.site.navigation.menu.item.layout.constants.SiteNavigationMenuItemTypeConstants;
import com.liferay.site.navigation.model.SiteNavigationMenu;
import com.liferay.site.navigation.model.SiteNavigationMenuItem;
import com.liferay.site.navigation.service.SiteNavigationMenuItemLocalService;
import com.liferay.site.navigation.service.SiteNavigationMenuLocalService;

import jakarta.servlet.http.HttpServletRequest;

import java.lang.reflect.Constructor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Mario Leandro
 */
@RunWith(Arquillian.class)
public class CMSSidebarDisplayContextTest extends BaseDisplayContextTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_user = UserTestUtil.addUser();

		mockHttpServletRequest = getMockHttpServletRequest(_user);
	}

	@FeatureFlag("LPD-88120")
	@Test
	public void testGetProps() throws Exception {
		SessionClicks.put(
			mockHttpServletRequest, "com.liferay.application.list_sidebarState",
			"open");
		SessionClicks.put(
			mockHttpServletRequest,
			"com.liferay.site.cms.site.initializer_sidebarExpandedKeys",
			"primary-1,spaces");

		String primaryNavigationSource = _getNavigationSource(
			"CMSPRIMARYNAVIGATION");
		String secondaryNavigationSource = _getNavigationSource(
			"CMSSECONDARYNAVIGATION");

		Map<String, Object> props = _getProps(
			primaryNavigationSource, secondaryNavigationSource, true);

		Assert.assertEquals(
			Arrays.asList("primary-1", "spaces"), props.get("expandedKeys"));
		Assert.assertNotNull(props.get("personalMenu"));
		Assert.assertTrue((Boolean)props.get("visible"));

		_assertSectionKeys(
			Arrays.asList("primary", "spaces", "secondary"), props);

		List<Map<String, Object>> sections =
			(List<Map<String, Object>>)props.get("sections");

		_assertNavItems(sections.get(0));
		_assertNavItems(sections.get(2));

		_assertSectionKeys(
			Arrays.asList("primary", "secondary"),
			_getProps(
				primaryNavigationSource, secondaryNavigationSource, false));
		_assertSectionKeys(
			Arrays.asList("primary", "spaces"),
			_getProps(primaryNavigationSource, StringPool.BLANK, true));
		_assertSectionKeys(
			Arrays.asList("spaces", "secondary"),
			_getProps(StringPool.BLANK, secondaryNavigationSource, true));
	}

	@Test
	public void testGetPropsWithNavigationMenu() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				group.getGroupId(), TestPropsValues.getUserId());

		_siteNavigationMenu =
			_siteNavigationMenuLocalService.addSiteNavigationMenu(
				null, TestPropsValues.getUserId(), group.getGroupId(),
				RandomTestUtil.randomString(), serviceContext);

		Layout layout1 = LayoutTestUtil.addTypeContentLayout(group);

		_addLayoutSiteNavigationMenuItem(layout1, 0, serviceContext);

		Layout hiddenLayout = LayoutTestUtil.addTypeContentLayout(group);

		hiddenLayout.setHidden(true);

		hiddenLayout = _layoutLocalService.updateLayout(hiddenLayout);

		_addLayoutSiteNavigationMenuItem(hiddenLayout, 0, serviceContext);

		SiteNavigationMenuItem emptySiteNavigationMenuItem =
			_addNodeSiteNavigationMenuItem(
				RandomTestUtil.randomString(), 0, serviceContext);

		_addLayoutSiteNavigationMenuItem(
			hiddenLayout,
			emptySiteNavigationMenuItem.getSiteNavigationMenuItemId(),
			serviceContext);

		String name = RandomTestUtil.randomString();

		SiteNavigationMenuItem siteNavigationMenuItem =
			_addNodeSiteNavigationMenuItem(name, 0, serviceContext);

		Layout layout2 = LayoutTestUtil.addTypeContentLayout(group);

		_addLayoutSiteNavigationMenuItem(
			layout2, siteNavigationMenuItem.getSiteNavigationMenuItemId(),
			serviceContext);

		SiteNavigationMenuItem nestedSiteNavigationMenuItem =
			_addNodeSiteNavigationMenuItem(
				RandomTestUtil.randomString(),
				siteNavigationMenuItem.getSiteNavigationMenuItemId(),
				serviceContext);

		Layout layout3 = LayoutTestUtil.addTypeContentLayout(group);

		_addLayoutSiteNavigationMenuItem(
			layout3, nestedSiteNavigationMenuItem.getSiteNavigationMenuItemId(),
			serviceContext);

		ThemeDisplay themeDisplay =
			(ThemeDisplay)mockHttpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		themeDisplay.setLayout(layout2);
		themeDisplay.setTilesSelectable(true);

		Map<String, Object> props = _getProps(
			_getNavigationSource(
				_siteNavigationMenu.getExternalReferenceCode()),
			StringPool.BLANK, false);

		List<Map<String, Object>> sections =
			(List<Map<String, Object>>)props.get("sections");

		Map<String, Object> section = sections.get(0);

		Map<String, Object> sectionProps = (Map<String, Object>)section.get(
			"props");

		JSONArray navItemsJSONArray = (JSONArray)sectionProps.get("navItems");

		JSONObject navItemJSONObject = navItemsJSONArray.getJSONObject(0);

		Assert.assertEquals(
			layout1.getName(LocaleUtil.getDefault()),
			navItemJSONObject.getString("label"));

		navItemJSONObject = navItemsJSONArray.getJSONObject(1);

		Assert.assertEquals(name, navItemJSONObject.getString("label"));

		JSONArray itemsJSONArray = navItemJSONObject.getJSONArray("items");

		JSONObject itemJSONObject = itemsJSONArray.getJSONObject(0);

		Assert.assertEquals(
			itemJSONObject.getString("id"), sectionProps.get("active"));
		Assert.assertEquals(
			layout2.getName(LocaleUtil.getDefault()),
			itemJSONObject.getString("label"));

		Assert.assertEquals(
			itemsJSONArray.toString(), 1, itemsJSONArray.length());

		Assert.assertEquals(
			Arrays.asList(navItemJSONObject.getString("id")),
			sectionProps.get("expandedKeys"));
		Assert.assertEquals(
			navItemsJSONArray.toString(), 2, navItemsJSONArray.length());
	}

	private void _addLayoutSiteNavigationMenuItem(
			Layout layout, long parentSiteNavigationMenuItemId,
			ServiceContext serviceContext)
		throws Exception {

		_siteNavigationMenuItemLocalService.addSiteNavigationMenuItem(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			_siteNavigationMenu.getSiteNavigationMenuId(),
			parentSiteNavigationMenuItemId,
			SiteNavigationMenuItemTypeConstants.LAYOUT,
			UnicodePropertiesBuilder.put(
				"externalReferenceCode", layout.getExternalReferenceCode()
			).put(
				"privateLayout", String.valueOf(layout.isPrivateLayout())
			).buildString(),
			serviceContext);
	}

	private SiteNavigationMenuItem _addNodeSiteNavigationMenuItem(
			String name, long parentSiteNavigationMenuItemId,
			ServiceContext serviceContext)
		throws Exception {

		return _siteNavigationMenuItemLocalService.addSiteNavigationMenuItem(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			_siteNavigationMenu.getSiteNavigationMenuId(),
			parentSiteNavigationMenuItemId,
			SiteNavigationMenuItemTypeConstants.NODE,
			UnicodePropertiesBuilder.put(
				"defaultLanguageId",
				LocaleUtil.toLanguageId(LocaleUtil.getDefault())
			).put(
				"name_" + LocaleUtil.toLanguageId(LocaleUtil.getDefault()), name
			).buildString(),
			serviceContext);
	}

	private void _assertNavItems(Map<String, Object> section) {
		Map<String, Object> sectionProps = (Map<String, Object>)section.get(
			"props");

		JSONArray navItemsJSONArray = (JSONArray)sectionProps.get("navItems");

		Assert.assertTrue(navItemsJSONArray.length() > 0);
	}

	private void _assertSectionKeys(
		List<String> expectedKeys, Map<String, Object> props) {

		Assert.assertEquals(
			expectedKeys,
			TransformUtil.transform(
				(List<Map<String, Object>>)props.get("sections"),
				section -> (String)section.get("key")));
	}

	private Object _getCMSSidebarDisplayContext(
			String primaryNavigationSource, String secondaryNavigationSource,
			boolean showSpaces)
		throws Exception {

		Class<?> clazz = _fragmentRenderer.getClass();

		ClassLoader classLoader = clazz.getClassLoader();

		Class<?> cmsSidebarDisplayContextClass = classLoader.loadClass(
			"com.liferay.site.cms.site.initializer.internal.display.context." +
				"CMSSidebarDisplayContext");

		Constructor<?> constructor =
			cmsSidebarDisplayContextClass.getConstructor(
				AssetLibraryResource.Factory.class, HttpServletRequest.class,
				JSONFactory.class, PortletResourcePermission.class,
				boolean.class, String.class, String.class, boolean.class,
				boolean.class);

		return constructor.newInstance(
			_assetLibraryResourceFactory, mockHttpServletRequest, _jsonFactory,
			_portletResourcePermission, false, primaryNavigationSource,
			secondaryNavigationSource, true, showSpaces);
	}

	private String _getNavigationSource(
		String siteNavigationMenuExternalReferenceCode) {

		return JSONUtil.put(
			"parentSiteNavigationMenuItemId", "0"
		).put(
			"privateLayout", "false"
		).put(
			"siteNavigationMenuExternalReferenceCode",
			siteNavigationMenuExternalReferenceCode
		).put(
			"type",
			"class com.liferay.site.navigation.item.selector." +
				"SiteNavigationMenuItemSelectorReturnType"
		).toString();
	}

	private Map<String, Object> _getProps(
			String primaryNavigationSource, String secondaryNavigationSource,
			boolean showSpaces)
		throws Exception {

		return ReflectionTestUtil.invoke(
			_getCMSSidebarDisplayContext(
				primaryNavigationSource, secondaryNavigationSource, showSpaces),
			"getProps", new Class<?>[0]);
	}

	@Inject
	private AssetLibraryResource.Factory _assetLibraryResourceFactory;

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.fragment.renderer.CMSSidebarFragmentRenderer"
	)
	private FragmentRenderer _fragmentRenderer;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject(filter = "resource.name=" + DepotConstants.RESOURCE_NAME)
	private PortletResourcePermission _portletResourcePermission;

	private SiteNavigationMenu _siteNavigationMenu;

	@Inject
	private SiteNavigationMenuItemLocalService
		_siteNavigationMenuItemLocalService;

	@Inject
	private SiteNavigationMenuLocalService _siteNavigationMenuLocalService;

	@DeleteAfterTestRun
	private User _user;

}