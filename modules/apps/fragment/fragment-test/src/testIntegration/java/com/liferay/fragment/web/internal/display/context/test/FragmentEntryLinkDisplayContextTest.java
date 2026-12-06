/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.test.util.FragmentEntryTestUtil;
import com.liferay.fragment.test.util.FragmentTestUtil;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.search.SearchContainer;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.module.util.BundleUtil;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletURL;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.RenderRequest;
import jakarta.portlet.RenderResponse;

import jakarta.servlet.http.HttpServletRequest;

import java.lang.reflect.Constructor;

import java.util.List;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Lourdes Fernández Besada
 */
@RunWith(Arquillian.class)
public class FragmentEntryLinkDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@BeforeClass
	public static void setUpClass() throws Exception {
		_group = GroupTestUtil.addGroup();

		FragmentCollection fragmentCollection =
			FragmentTestUtil.addFragmentCollection(_group.getGroupId());

		_fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			fragmentCollection.getFragmentCollectionId());

		Group group = GroupTestUtil.addGroup();

		_displayPageTemplateFragmentEntryLink =
			_addFragmentEntryLinkToLayoutPageTemplateEntry(
				group, LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE);
		_layoutFragmentEntryLink1 = _addFragmentEntryLinkToLayout(group);
		_masterPageFragmentEntryLink =
			_addFragmentEntryLinkToLayoutPageTemplateEntry(
				group, LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT);
		_pageTemplateFragmentEntryLink =
			_addFragmentEntryLinkToLayoutPageTemplateEntry(
				group, LayoutPageTemplateEntryTypeConstants.BASIC);

		_layoutFragmentEntryLink2 = _addFragmentEntryLinkToLayout(
			GroupTestUtil.addGroup());
	}

	@Test
	@TestInfo("LPD-104425")
	public void testGetAllUsageCount() throws Exception {
		Assert.assertEquals(5, _getUsageCount("getAllUsageCount"));
	}

	@Test
	@TestInfo("LPD-104425")
	public void testGetDisplayPagesUsageCount() throws Exception {
		Assert.assertEquals(1, _getUsageCount("getDisplayPagesUsageCount"));
	}

	@Test
	@TestInfo({"LPD-99652", "LPD-112319", "LPD-119189"})
	public void testGetFragmentEntryLinkName() throws Exception {
		FragmentEntry fragmentEntry = _addFragmentEntry();

		Object fragmentEntryLinkDisplayContext =
			_getFragmentEntryLinkDisplayContext(
				fragmentEntry.getFragmentEntryId(), "all");

		_testGetFragmentEntryLinkName(
			FragmentTestUtil.addFragmentEntryLink(
				fragmentEntry, RandomTestUtil.randomLong()),
			fragmentEntryLinkDisplayContext, null);

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		_testGetFragmentEntryLinkName(
			FragmentTestUtil.addFragmentEntryLink(
				fragmentEntry, layout.getPlid()),
			fragmentEntryLinkDisplayContext, layout);

		Layout privateLayout = LayoutTestUtil.addTypePortletLayout(
			_group, true);

		FragmentEntryLink layoutFragmentEntryLink =
			FragmentTestUtil.addFragmentEntryLink(
				fragmentEntry, privateLayout.getPlid());

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group.getGroupId(), LayoutPageTemplateEntryTypeConstants.BASIC,
				WorkflowConstants.STATUS_APPROVED);

		FragmentEntryLink layoutPageTemplateFragmentEntryLink =
			FragmentTestUtil.addFragmentEntryLink(
				fragmentEntry, layoutPageTemplateEntry.getPlid());

		_testGetFragmentEntryLinkName(
			layoutFragmentEntryLink, fragmentEntryLinkDisplayContext,
			privateLayout);

		Assert.assertEquals(
			layoutPageTemplateEntry.getName(),
			ReflectionTestUtil.invoke(
				fragmentEntryLinkDisplayContext, "getFragmentEntryLinkName",
				new Class<?>[] {FragmentEntryLink.class},
				layoutPageTemplateFragmentEntryLink));

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		_user = UserTestUtil.addUser();

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(_user));

		fragmentEntryLinkDisplayContext = _getFragmentEntryLinkDisplayContext(
			fragmentEntry.getFragmentEntryId(), "all");

		String restrictedPageLabel = StringBundler.concat(
			StringPool.OPEN_BRACKET,
			LanguageUtil.get(LocaleUtil.getDefault(), "restricted"),
			StringPool.CLOSE_BRACKET);

		Assert.assertEquals(
			restrictedPageLabel,
			ReflectionTestUtil.invoke(
				fragmentEntryLinkDisplayContext, "getFragmentEntryLinkName",
				new Class<?>[] {FragmentEntryLink.class},
				layoutFragmentEntryLink));
		Assert.assertEquals(
			restrictedPageLabel,
			ReflectionTestUtil.invoke(
				fragmentEntryLinkDisplayContext, "getFragmentEntryLinkName",
				new Class<?>[] {FragmentEntryLink.class},
				layoutPageTemplateFragmentEntryLink));

		_userLocalService.addGroupUser(_group.getGroupId(), _user.getUserId());

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(_user));

		fragmentEntryLinkDisplayContext = _getFragmentEntryLinkDisplayContext(
			fragmentEntry.getFragmentEntryId(), "all");

		Assert.assertEquals(
			layoutPageTemplateEntry.getName(),
			ReflectionTestUtil.invoke(
				fragmentEntryLinkDisplayContext, "getFragmentEntryLinkName",
				new Class<?>[] {FragmentEntryLink.class},
				layoutPageTemplateFragmentEntryLink));

		PermissionThreadLocal.setPermissionChecker(permissionChecker);
	}

	@Test
	@TestInfo({"LPD-114647", "LPD-117986"})
	public void testGetFragmentEntryLinkPreviewURL() throws Exception {
		FragmentEntry fragmentEntry = _addFragmentEntry();

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		FragmentEntryLink layoutFragmentEntryLink =
			FragmentTestUtil.addFragmentEntryLink(
				fragmentEntry, layout.getPlid());

		Layout draftLayout = layout.fetchDraftLayout();

		FragmentEntryLink draftLayoutFragmentEntryLink =
			FragmentTestUtil.addFragmentEntryLink(
				fragmentEntry, draftLayout.getPlid());

		Layout privateLayout = LayoutTestUtil.addTypePortletLayout(
			_group, true);

		FragmentEntryLink privateLayoutFragmentEntryLink =
			FragmentTestUtil.addFragmentEntryLink(
				fragmentEntry, privateLayout.getPlid());

		Object fragmentEntryLinkDisplayContext =
			_getFragmentEntryLinkDisplayContext(
				fragmentEntry.getFragmentEntryId(), "all");

		_assertNullPreviewURL(
			_displayPageTemplateFragmentEntryLink,
			fragmentEntryLinkDisplayContext);
		_assertPreviewURL(
			_masterPageFragmentEntryLink, fragmentEntryLinkDisplayContext);
		_assertPreviewURL(
			_pageTemplateFragmentEntryLink, fragmentEntryLinkDisplayContext);
		_assertPreviewURL(
			draftLayoutFragmentEntryLink, fragmentEntryLinkDisplayContext);
		_assertPreviewURL(
			layoutFragmentEntryLink, fragmentEntryLinkDisplayContext);
		_assertPreviewURL(
			privateLayoutFragmentEntryLink, fragmentEntryLinkDisplayContext);

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		_user = UserTestUtil.addUser();

		try {
			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(_user));

			fragmentEntryLinkDisplayContext =
				_getFragmentEntryLinkDisplayContext(
					fragmentEntry.getFragmentEntryId(), "all");

			_assertNullPreviewURL(
				privateLayoutFragmentEntryLink,
				fragmentEntryLinkDisplayContext);

			_userLocalService.addGroupUser(
				_group.getGroupId(), _user.getUserId());

			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(_user));

			fragmentEntryLinkDisplayContext =
				_getFragmentEntryLinkDisplayContext(
					fragmentEntry.getFragmentEntryId(), "all");

			_assertNullPreviewURL(
				draftLayoutFragmentEntryLink, fragmentEntryLinkDisplayContext);
			_assertPreviewURL(
				layoutFragmentEntryLink, fragmentEntryLinkDisplayContext);
			_assertPreviewURL(
				privateLayoutFragmentEntryLink,
				fragmentEntryLinkDisplayContext);
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(permissionChecker);
		}
	}

	@Test
	@TestInfo("LPD-99652")
	public void testGetFragmentEntryLinkTypeLabel() throws Exception {
		FragmentEntry fragmentEntry = _addFragmentEntry();

		Object fragmentEntryLinkDisplayContext =
			_getFragmentEntryLinkDisplayContext(
				fragmentEntry.getFragmentEntryId(), "all");

		_testGetFragmentEntryLinkTypeLabel(
			FragmentTestUtil.addFragmentEntryLink(
				fragmentEntry, RandomTestUtil.randomLong()),
			fragmentEntryLinkDisplayContext, null);

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		_testGetFragmentEntryLinkTypeLabel(
			FragmentTestUtil.addFragmentEntryLink(
				fragmentEntry, layout.getPlid()),
			fragmentEntryLinkDisplayContext, layout);
	}

	@Test
	@TestInfo("LPD-114647")
	public void testGetGroupName() throws Exception {
		Assert.assertEquals(
			_group.getDescriptiveName(LocaleUtil.getDefault()),
			ReflectionTestUtil.invoke(
				_getFragmentEntryLinkDisplayContext(
					_fragmentEntry.getFragmentEntryId(), _group.getGroupId(),
					"all"),
				"getGroupName", new Class<?>[0]));
	}

	@Test
	@TestInfo("LPD-104425")
	public void testGetMasterPagesUsageCount() throws Exception {
		Assert.assertEquals(1, _getUsageCount("getMasterPagesUsageCount"));
	}

	@Test
	@TestInfo("LPD-119249")
	public void testGetNavigation() throws Exception {
		Assert.assertEquals(
			"all",
			ReflectionTestUtil.invoke(
				_getFragmentEntryLinkDisplayContext(
					_fragmentEntry.getFragmentEntryId(),
					RandomTestUtil.randomString()),
				"getNavigation", new Class<?>[0]));
		Assert.assertEquals(
			"pages",
			ReflectionTestUtil.invoke(
				_getFragmentEntryLinkDisplayContext(
					_fragmentEntry.getFragmentEntryId(), "pages"),
				"getNavigation", new Class<?>[0]));
	}

	@Test
	@TestInfo("LPD-104425")
	public void testGetPageTemplatesUsageCount() throws Exception {
		Assert.assertEquals(1, _getUsageCount("getPageTemplatesUsageCount"));
	}

	@Test
	@TestInfo("LPD-104425")
	public void testGetPagesUsageCount() throws Exception {
		Assert.assertEquals(2, _getUsageCount("getPagesUsageCount"));
	}

	@Test
	@TestInfo("LPD-104425")
	public void testGetSearchContainer() throws Exception {
		_testGetSearchContainer(
			"all", _layoutFragmentEntryLink1, _layoutFragmentEntryLink2,
			_pageTemplateFragmentEntryLink,
			_displayPageTemplateFragmentEntryLink,
			_masterPageFragmentEntryLink);
		_testGetSearchContainer(
			"display-page-templates", _displayPageTemplateFragmentEntryLink);
		_testGetSearchContainer("master-pages", _masterPageFragmentEntryLink);
		_testGetSearchContainer(
			"page-templates", _pageTemplateFragmentEntryLink);
		_testGetSearchContainer(
			"pages", _layoutFragmentEntryLink1, _layoutFragmentEntryLink2);
	}

	@Test
	@TestInfo("LPD-114647")
	public void testGetSearchContainerWithGroupId() throws Exception {
		long groupId = _layoutFragmentEntryLink1.getGroupId();

		SearchContainer<FragmentEntryLink> searchContainer =
			_testGetSearchContainer(
				groupId, "all", _layoutFragmentEntryLink1,
				_pageTemplateFragmentEntryLink,
				_displayPageTemplateFragmentEntryLink,
				_masterPageFragmentEntryLink);

		Assert.assertNull(searchContainer.getRowChecker());

		_testGetSearchContainer(
			_layoutFragmentEntryLink2.getGroupId(), "all",
			_layoutFragmentEntryLink2);
		_testGetSearchContainer(
			groupId, "display-page-templates",
			_displayPageTemplateFragmentEntryLink);
		_testGetSearchContainer(
			groupId, "master-pages", _masterPageFragmentEntryLink);
		_testGetSearchContainer(
			groupId, "page-templates", _pageTemplateFragmentEntryLink);
		_testGetSearchContainer(groupId, "pages", _layoutFragmentEntryLink1);

		searchContainer = _testGetSearchContainer(
			0, "all", _layoutFragmentEntryLink1, _layoutFragmentEntryLink2,
			_pageTemplateFragmentEntryLink,
			_displayPageTemplateFragmentEntryLink,
			_masterPageFragmentEntryLink);

		Assert.assertNotNull(searchContainer.getRowChecker());
	}

	@Test
	@TestInfo("LPD-114647")
	public void testIsGroupUsages() throws Exception {
		Assert.assertFalse(
			ReflectionTestUtil.invoke(
				_getFragmentEntryLinkDisplayContext(
					_fragmentEntry.getFragmentEntryId(), "all"),
				"isGroupUsages", new Class<?>[0]));
		Assert.assertTrue(
			ReflectionTestUtil.invoke(
				_getFragmentEntryLinkDisplayContext(
					_fragmentEntry.getFragmentEntryId(), _group.getGroupId(),
					"all"),
				"isGroupUsages", new Class<?>[0]));
	}

	private static FragmentEntryLink _addFragmentEntryLinkToLayout(Group group)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		return FragmentTestUtil.addFragmentEntryLink(
			_fragmentEntry, group, layout.getPlid());
	}

	private static FragmentEntryLink
			_addFragmentEntryLinkToLayoutPageTemplateEntry(
				Group group, int type)
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(), type, WorkflowConstants.STATUS_APPROVED);

		return FragmentTestUtil.addFragmentEntryLink(
			_fragmentEntry, group, layoutPageTemplateEntry.getPlid());
	}

	private FragmentEntry _addFragmentEntry() throws Exception {
		FragmentCollection fragmentCollection =
			FragmentTestUtil.addFragmentCollection(_group.getGroupId());

		return FragmentEntryTestUtil.addFragmentEntry(
			fragmentCollection.getFragmentCollectionId());
	}

	private void _assertNullPreviewURL(
		FragmentEntryLink fragmentEntryLink,
		Object fragmentEntryLinkDisplayContext) {

		Assert.assertNull(
			ReflectionTestUtil.invoke(
				fragmentEntryLinkDisplayContext,
				"getFragmentEntryLinkPreviewURL",
				new Class<?>[] {FragmentEntryLink.class}, fragmentEntryLink));
	}

	private void _assertPreviewURL(
		FragmentEntryLink fragmentEntryLink,
		Object fragmentEntryLinkDisplayContext) {

		String previewURL = ReflectionTestUtil.invoke(
			fragmentEntryLinkDisplayContext, "getFragmentEntryLinkPreviewURL",
			new Class<?>[] {FragmentEntryLink.class}, fragmentEntryLink);

		Assert.assertFalse(previewURL.contains("p_l_mode"));
		Assert.assertTrue(
			previewURL.contains(
				"segmentsExperienceId=" +
					fragmentEntryLink.getSegmentsExperienceId()));
	}

	private void _assertWarnMessages(
			FragmentEntryLink fragmentEntryLink,
			Object fragmentEntryLinkDisplayContext, String methodName,
			UnsafeConsumer<String, Exception> unsafeConsumer,
			String... warnMessages)
		throws Exception {

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				_CLASS_NAME, LoggerTestUtil.WARN)) {

			unsafeConsumer.accept(
				ReflectionTestUtil.invoke(
					fragmentEntryLinkDisplayContext, methodName,
					new Class<?>[] {FragmentEntryLink.class},
					fragmentEntryLink));

			List<String> logMessages = TransformUtil.transform(
				logCapture.getLogEntries(), LogEntry::getMessage);

			for (String warnMessage : warnMessages) {
				Assert.assertTrue(
					logMessages.toString(), logMessages.remove(warnMessage));
			}

			Assert.assertTrue(logMessages.toString(), logMessages.isEmpty());
		}
	}

	private String[] _getExpectedWarnMessages(
		FragmentEntryLink fragmentEntryLink, Layout layout) {

		if (layout != null) {
			return new String[0];
		}

		return new String[] {
			StringBundler.concat(
				"Unable to find layout with PLID ", fragmentEntryLink.getPlid(),
				" for fragment entry link ",
				fragmentEntryLink.getFragmentEntryLinkId())
		};
	}

	private Object _getFragmentEntryLinkDisplayContext(
			long fragmentEntryId, long groupId, String navigation)
		throws Exception {

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(_group.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);
		mockHttpServletRequest.setParameter(
			"fragmentEntryId", String.valueOf(fragmentEntryId));
		mockHttpServletRequest.setParameter("groupId", String.valueOf(groupId));
		mockHttpServletRequest.setParameter("navigation", navigation);

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest(mockHttpServletRequest);

		mockLiferayPortletRenderRequest.setAttribute(
			StringBundler.concat(
				mockLiferayPortletRenderRequest.getPortletName(),
				StringPool.DASH, WebKeys.CURRENT_PORTLET_URL),
			new MockLiferayPortletURL());

		Bundle bundle = FrameworkUtil.getBundle(getClass());

		bundle = BundleUtil.getBundle(
			bundle.getBundleContext(), "com.liferay.fragment.web");

		Class<?> clazz = bundle.loadClass(_CLASS_NAME);

		Constructor<?> constructor = clazz.getConstructor(
			HttpServletRequest.class, RenderRequest.class,
			RenderResponse.class);

		return constructor.newInstance(
			mockHttpServletRequest, mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());
	}

	private Object _getFragmentEntryLinkDisplayContext(
			long fragmentEntryId, String navigation)
		throws Exception {

		return _getFragmentEntryLinkDisplayContext(
			fragmentEntryId, 0, navigation);
	}

	private int _getUsageCount(String methodName) throws Exception {
		return ReflectionTestUtil.invoke(
			_getFragmentEntryLinkDisplayContext(
				_fragmentEntry.getFragmentEntryId(), "all"),
			methodName, new Class<?>[0]);
	}

	private void _testGetFragmentEntryLinkName(
			FragmentEntryLink fragmentEntryLink,
			Object fragmentEntryLinkDisplayContext, Layout layout)
		throws Exception {

		_assertWarnMessages(
			fragmentEntryLink, fragmentEntryLinkDisplayContext,
			"getFragmentEntryLinkName",
			name -> Assert.assertEquals(
				(layout == null) ? StringPool.BLANK :
					layout.getName(LocaleUtil.getDefault()),
				name),
			_getExpectedWarnMessages(fragmentEntryLink, layout));
	}

	private void _testGetFragmentEntryLinkTypeLabel(
			FragmentEntryLink fragmentEntryLink,
			Object fragmentEntryLinkDisplayContext, Layout layout)
		throws Exception {

		_assertWarnMessages(
			fragmentEntryLink, fragmentEntryLinkDisplayContext,
			"getFragmentEntryLinkTypeLabel",
			typeLabel -> Assert.assertEquals(
				(layout == null) ? StringPool.BLANK : "page", typeLabel),
			_getExpectedWarnMessages(fragmentEntryLink, layout));
	}

	private SearchContainer<FragmentEntryLink> _testGetSearchContainer(
			long groupId, String navigation,
			FragmentEntryLink... fragmentEntryLinks)
		throws Exception {

		SearchContainer<FragmentEntryLink> searchContainer =
			ReflectionTestUtil.invoke(
				_getFragmentEntryLinkDisplayContext(
					_fragmentEntry.getFragmentEntryId(), groupId, navigation),
				"getSearchContainer", new Class<?>[0]);

		List<FragmentEntryLink> results = searchContainer.getResults();

		Assert.assertEquals(
			results.toString(), fragmentEntryLinks.length,
			searchContainer.getTotal());

		for (FragmentEntryLink fragmentEntryLink : fragmentEntryLinks) {
			Assert.assertTrue(
				results.toString(), results.contains(fragmentEntryLink));
		}

		return searchContainer;
	}

	private void _testGetSearchContainer(
			String navigation, FragmentEntryLink... fragmentEntryLinks)
		throws Exception {

		_testGetSearchContainer(0, navigation, fragmentEntryLinks);
	}

	private static final String _CLASS_NAME =
		"com.liferay.fragment.web.internal.display.context." +
			"FragmentEntryLinkDisplayContext";

	private static FragmentEntryLink _displayPageTemplateFragmentEntryLink;
	private static FragmentEntry _fragmentEntry;
	private static Group _group;
	private static FragmentEntryLink _layoutFragmentEntryLink1;
	private static FragmentEntryLink _layoutFragmentEntryLink2;
	private static FragmentEntryLink _masterPageFragmentEntryLink;
	private static FragmentEntryLink _pageTemplateFragmentEntryLink;

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}