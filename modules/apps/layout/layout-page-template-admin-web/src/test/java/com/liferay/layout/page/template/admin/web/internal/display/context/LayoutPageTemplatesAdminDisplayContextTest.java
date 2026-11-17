/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.admin.web.internal.display.context;

import com.liferay.design.library.util.DesignLibraryUtil;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.NavigationItem;
import com.liferay.layout.page.template.constants.LayoutPageTemplateConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryServiceUtil;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portlet.LiferayPortletRequest;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletURL;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.PortletDisplay;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.staging.StagingGroupHelper;
import com.liferay.staging.StagingGroupHelperUtil;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Eudaldo Alonso
 */
public class LayoutPageTemplatesAdminDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_setUpLanguageUtil();
		_setUpPortalUtil();
		_setUpPortletURLBuilder();
		_setUpThemeDisplay();
	}

	@After
	public void tearDown() {
		_designLibraryUtilMockedStatic.close();
		_portletURLBuilderMockedStatic.close();
		_stagingGroupHelperUtilMockedStatic.close();
	}

	@Test
	@TestInfo("LPD-116061")
	public void testGetAIAssistantProps() {
		_setUpGroup(false);

		String portletNamespace = RandomTestUtil.randomString();

		Mockito.when(
			_liferayPortletResponse.getNamespace()
		).thenReturn(
			portletNamespace
		);

		String siteExternalReferenceCode = RandomTestUtil.randomString();

		Mockito.when(
			_group.getExternalReferenceCode()
		).thenReturn(
			siteExternalReferenceCode
		);

		LayoutPageTemplatesAdminDisplayContext
			layoutPageTemplatesAdminDisplayContext =
				new LayoutPageTemplatesAdminDisplayContext(
					_liferayPortletRequest, _liferayPortletResponse);

		Map<String, Object> aiAssistantProps =
			layoutPageTemplatesAdminDisplayContext.getAIAssistantProps();

		Assert.assertEquals(
			portletNamespace, aiAssistantProps.get("portletNamespace"));
		Assert.assertEquals(
			siteExternalReferenceCode,
			aiAssistantProps.get("siteExternalReferenceCode"));
		Assert.assertEquals("master-layouts", aiAssistantProps.get("tabs1"));
	}

	@Test
	public void testGetNavigationItems() {
		_setUpGroup(false);
		_setUpStagingGroupHelper(false, false);

		LayoutPageTemplatesAdminDisplayContext
			layoutPageTemplatesAdminDisplayContext =
				new LayoutPageTemplatesAdminDisplayContext(
					_liferayPortletRequest, _liferayPortletResponse);

		List<NavigationItem> navigationItems =
			layoutPageTemplatesAdminDisplayContext.getNavigationItems();

		NavigationItem navigationItem = navigationItems.get(0);

		Assert.assertEquals("Masters", navigationItem.get("label"));

		navigationItem = navigationItems.get(1);

		Assert.assertEquals("Page Templates", navigationItem.get("label"));

		navigationItem = navigationItems.get(2);

		Assert.assertEquals(
			"Display Page Templates", navigationItem.get("label"));

		Assert.assertEquals(
			navigationItems.toString(), 3, navigationItems.size());
	}

	@Test
	public void testGetNavigationItemsInCompanyGroup() {
		_setUpGroup(true);
		_setUpStagingGroupHelper(false, false);

		LayoutPageTemplatesAdminDisplayContext
			layoutPageTemplatesAdminDisplayContext =
				new LayoutPageTemplatesAdminDisplayContext(
					_liferayPortletRequest, _liferayPortletResponse);

		Assert.assertTrue(
			ListUtil.isEmpty(
				layoutPageTemplatesAdminDisplayContext.getNavigationItems()));
	}

	@Test
	@TestInfo("LPD-104842")
	public void testGetNavigationItemsInDesignLibraryGroup() {
		_setUpDesignLibraryScope(true);
		_setUpGroup(false);
		_setUpStagingGroupHelper(false, false);

		LayoutPageTemplatesAdminDisplayContext
			layoutPageTemplatesAdminDisplayContext =
				new LayoutPageTemplatesAdminDisplayContext(
					_liferayPortletRequest, _liferayPortletResponse);

		Assert.assertTrue(
			ListUtil.isEmpty(
				layoutPageTemplatesAdminDisplayContext.getNavigationItems()));
	}

	@Test
	public void testGetNavigationItemsInLocalLiveStagingGroup() {
		_setUpGroup(false);
		_setUpStagingGroupHelper(true, false);

		LayoutPageTemplatesAdminDisplayContext
			layoutPageTemplatesAdminDisplayContext =
				new LayoutPageTemplatesAdminDisplayContext(
					_liferayPortletRequest, _liferayPortletResponse);

		List<NavigationItem> navigationItems =
			layoutPageTemplatesAdminDisplayContext.getNavigationItems();

		Assert.assertEquals(
			navigationItems.toString(), 0, navigationItems.size());
	}

	@Test
	public void testGetNavigationItemsInRemoteLiveStagingGroup() {
		_setUpGroup(false);
		_setUpStagingGroupHelper(false, true);

		LayoutPageTemplatesAdminDisplayContext
			layoutPageTemplatesAdminDisplayContext =
				new LayoutPageTemplatesAdminDisplayContext(
					_liferayPortletRequest, _liferayPortletResponse);

		List<NavigationItem> navigationItems =
			layoutPageTemplatesAdminDisplayContext.getNavigationItems();

		Assert.assertEquals(
			navigationItems.toString(), 0, navigationItems.size());
	}

	@Test
	@TestInfo("LPD-108335")
	public void testGetTabs1() {
		_setUpGroup(false);

		Assert.assertEquals("master-layouts", _getTabs1());
	}

	@Test
	@TestInfo("LPD-108335")
	public void testGetTabs1InCompanyGroup() {
		_setUpGroup(true);

		Assert.assertEquals("page-templates", _getTabs1());
	}

	@Test
	@TestInfo({"LPD-104842", "LPD-108335"})
	public void testGetTabs1InDesignLibraryGroup() {
		_setUpDesignLibraryScope(true);
		_setUpGroup(false);

		Assert.assertEquals("page-templates", _getTabs1());

		_setUpTabs1("display-page-templates");

		Assert.assertEquals("display-page-templates", _getTabs1());

		_setUpTabs1("master-layouts");

		Assert.assertEquals("page-templates", _getTabs1());
	}

	@Test
	public void testIsShowPageTemplates() {
		_testIsShowPageTemplates(false, 0, false);
		_testIsShowPageTemplates(false, RandomTestUtil.randomInt(), true);
		_testIsShowPageTemplates(true, RandomTestUtil.randomInt(), true);
	}

	private String _getTabs1() {
		LayoutPageTemplatesAdminDisplayContext
			layoutPageTemplatesAdminDisplayContext =
				new LayoutPageTemplatesAdminDisplayContext(
					_liferayPortletRequest, _liferayPortletResponse);

		return layoutPageTemplatesAdminDisplayContext.getTabs1();
	}

	private void _setUpDesignLibraryScope(boolean designLibraryScope) {
		_designLibraryUtilMockedStatic.when(
			() -> DesignLibraryUtil.isDesignLibraryScope(_group)
		).thenReturn(
			designLibraryScope
		);
	}

	private void _setUpGroup(boolean company) {
		Mockito.when(
			_group.isCompany()
		).thenReturn(
			company
		);
	}

	private void _setUpLanguageUtil() {
		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(Mockito.mock(Language.class));

		Mockito.when(
			languageUtil.get(_httpServletRequest, "display-page-templates")
		).thenReturn(
			"Display Page Templates"
		);

		Mockito.when(
			languageUtil.get(_httpServletRequest, "masters")
		).thenReturn(
			"Masters"
		);

		Mockito.when(
			languageUtil.get(_httpServletRequest, "page-templates")
		).thenReturn(
			"Page Templates"
		);
	}

	private void _setUpPortalUtil() {
		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(Mockito.mock(Portal.class));

		Mockito.when(
			portalUtil.getHttpServletRequest(_liferayPortletRequest)
		).thenReturn(
			_httpServletRequest
		);
	}

	private void _setUpPortletURLBuilder() {
		Mockito.when(
			PortletURLBuilder.createRenderURL(_liferayPortletResponse)
		).thenReturn(
			new PortletURLBuilder.PortletURLStep(new MockLiferayPortletURL())
		);
	}

	private void _setUpStagingGroupHelper(
		boolean localLiveGroup, boolean removeLiveGroup) {

		StagingGroupHelper stagingGroupHelper = Mockito.mock(
			StagingGroupHelper.class);

		Mockito.when(
			StagingGroupHelperUtil.getStagingGroupHelper()
		).thenReturn(
			stagingGroupHelper
		);

		Mockito.when(
			stagingGroupHelper.isLocalLiveGroup(_group)
		).thenReturn(
			localLiveGroup
		);

		Mockito.when(
			stagingGroupHelper.isRemoteLiveGroup(_group)
		).thenReturn(
			removeLiveGroup
		);
	}

	private void _setUpTabs1(String tabs1) {
		Mockito.when(
			_liferayPortletRequest.getParameter("tabs1")
		).thenReturn(
			tabs1
		);
	}

	private void _setUpThemeDisplay() {
		ThemeDisplay themeDisplay = Mockito.mock(ThemeDisplay.class);

		Mockito.when(
			_liferayPortletRequest.getAttribute(WebKeys.THEME_DISPLAY)
		).thenReturn(
			themeDisplay
		);

		Mockito.when(
			themeDisplay.getPortletDisplay()
		).thenReturn(
			Mockito.mock(PortletDisplay.class)
		);

		Mockito.when(
			themeDisplay.getScopeGroup()
		).thenReturn(
			_group
		);
	}

	private void _testIsShowPageTemplates(
		boolean featureFlagEnabled, int layoutPageTemplateEntriesCountByType,
		boolean showPageTemplates) {

		try (MockedStatic<FeatureFlagManagerUtil>
				featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
					FeatureFlagManagerUtil.class);
			MockedStatic<LayoutPageTemplateEntryServiceUtil>
				layoutPageTemplateEntryServiceUtilMockedStatic =
					Mockito.mockStatic(
						LayoutPageTemplateEntryServiceUtil.class)) {

			featureFlagManagerUtilMockedStatic.when(
				() -> FeatureFlagManagerUtil.isEnabled(
					Mockito.anyLong(), Mockito.eq("LPD-76864"))
			).thenReturn(
				featureFlagEnabled
			);

			layoutPageTemplateEntryServiceUtilMockedStatic.when(
				() ->
					LayoutPageTemplateEntryServiceUtil.
						getLayoutPageTemplateEntriesCountByType(
							Mockito.anyLong(),
							Mockito.eq(
								LayoutPageTemplateConstants.
									PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT),
							Mockito.eq(
								LayoutPageTemplateEntryTypeConstants.
									WIDGET_PAGE))
			).thenReturn(
				layoutPageTemplateEntriesCountByType
			);

			LayoutPageTemplatesAdminDisplayContext
				layoutPageTemplatesAdminDisplayContext =
					new LayoutPageTemplatesAdminDisplayContext(
						_liferayPortletRequest, _liferayPortletResponse);

			Assert.assertEquals(
				showPageTemplates,
				layoutPageTemplatesAdminDisplayContext.isShowPageTemplates());
		}
	}

	private final MockedStatic<DesignLibraryUtil>
		_designLibraryUtilMockedStatic = Mockito.mockStatic(
			DesignLibraryUtil.class);
	private final Group _group = Mockito.mock(Group.class);
	private final HttpServletRequest _httpServletRequest = Mockito.mock(
		HttpServletRequest.class);
	private final LiferayPortletRequest _liferayPortletRequest = Mockito.mock(
		LiferayPortletRequest.class);
	private final LiferayPortletResponse _liferayPortletResponse = Mockito.mock(
		LiferayPortletResponse.class);
	private final MockedStatic<PortletURLBuilder>
		_portletURLBuilderMockedStatic = Mockito.mockStatic(
			PortletURLBuilder.class);
	private final MockedStatic<StagingGroupHelperUtil>
		_stagingGroupHelperUtilMockedStatic = Mockito.mockStatic(
			StagingGroupHelperUtil.class);

}