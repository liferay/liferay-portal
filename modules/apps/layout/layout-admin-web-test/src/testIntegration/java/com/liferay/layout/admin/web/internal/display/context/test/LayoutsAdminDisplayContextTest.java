/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutSetPrototype;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCPortlet;
import com.liferay.portal.kernel.portlet.bridges.mvc.constants.MVCRenderConstants;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portlet.test.MockLiferayPortletContext;
import com.liferay.sites.kernel.util.Sites;

import jakarta.portlet.Portlet;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class LayoutsAdminDisplayContextTest {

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
	public void testAvailableActions() throws Exception {
		Company company = CompanyTestUtil.addCompany();

		Group group = _groupLocalService.getGroup(
			company.getCompanyId(), GroupConstants.GUEST);

		_layoutLocalService.deleteLayouts(
			group.getGroupId(), false,
			ServiceContextTestUtil.getServiceContext(
				_group, TestPropsValues.getUserId()));

		Layout layout1 = LayoutTestUtil.addTypePortletLayout(group);

		Layout layout2 = LayoutTestUtil.addTypeContentLayout(group);

		List<String> availableActions = _getAvailableActions(group, layout2);

		Assert.assertTrue(availableActions.contains("changePermissions"));
		Assert.assertFalse(availableActions.contains("convertSelectedPages"));
		Assert.assertTrue(availableActions.contains("deleteSelectedPages"));
		Assert.assertTrue(availableActions.contains("exportTranslation"));

		_layoutLocalService.deleteLayout(layout2);

		availableActions = _getAvailableActions(group, layout1);

		Assert.assertTrue(availableActions.contains("changePermissions"));
		Assert.assertTrue(availableActions.contains("convertSelectedPages"));
		Assert.assertFalse(availableActions.contains("deleteSelectedPages"));
		Assert.assertFalse(availableActions.contains("exportTranslation"));
	}

	@Test
	public void testGetEditOrViewLayoutURLInLiveGroup() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		GroupTestUtil.enableLocalStaging(_group);

		String editOrViewLayoutURL = _getEditOrViewLayoutURL(_group, layout);

		Assert.assertFalse(editOrViewLayoutURL.contains(Constants.EDIT));
	}

	@Test
	public void testGetEditOrViewLayoutURLInStagingGroup() throws Exception {
		GroupTestUtil.enableLocalStaging(_group);

		Group stagingGroup = _group.getStagingGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(stagingGroup);

		String editOrViewLayoutURL = _getEditOrViewLayoutURL(
			stagingGroup, layout);

		Assert.assertTrue(editOrViewLayoutURL.contains(Constants.EDIT));
	}

	@Test
	public void testGetEditOrViewLayoutURLWithContentLayout() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		String editOrViewLayoutURL = _getEditOrViewLayoutURL(_group, layout);

		Assert.assertTrue(editOrViewLayoutURL.contains(Constants.EDIT));
	}

	@Test
	public void testGetEditOrViewLayoutURLWithPortletLayout() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String editOrViewLayoutURL = _getEditOrViewLayoutURL(_group, layout);

		Assert.assertFalse(editOrViewLayoutURL.contains(Constants.EDIT));
	}

	@Test
	public void testGetEditOrViewLayoutURLWithoutEditPermission()
		throws Exception {

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			User user = UserTestUtil.addGroupUser(
				_group, RoleConstants.SITE_MEMBER);

			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(user));

			Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

			String editOrViewLayoutURL = _getEditOrViewLayoutURL(
				_group, layout);

			Assert.assertFalse(editOrViewLayoutURL.contains(Constants.EDIT));
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
		}
	}

	@FeatureFlag("LPS-174417")
	@Test
	public void testGetFriendlyURLWarningMessage() throws Exception {
		LayoutSetPrototype layoutSetPrototype =
			LayoutTestUtil.addLayoutSetPrototype(RandomTestUtil.randomString());

		_updateLayoutSetPrototypesLinks(_group, layoutSetPrototype);

		Group group = GroupTestUtil.addGroup();

		_updateLayoutSetPrototypesLinks(group, layoutSetPrototype);

		String name = RandomTestUtil.randomString();

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), name, false);

		LayoutTestUtil.addTypePortletLayout(group.getGroupId(), name, false);

		Layout layoutSetPrototypeLayout = LayoutTestUtil.addTypePortletLayout(
			layoutSetPrototype.getGroupId(), name, true);

		String friendlyURLWarningMessage = _getFriendlyURLWarningMessage(
			layout);

		Assert.assertTrue(friendlyURLWarningMessage.contains("alert-link"));
		Assert.assertTrue(
			friendlyURLWarningMessage.contains(
				layoutSetPrototypeLayout.getName(LocaleUtil.getDefault())));
		Assert.assertTrue(
			friendlyURLWarningMessage.startsWith(
				"The friendly URL of this page is conflicting with a " +
					"friendly URL of a page in the site template, from which " +
						"this site was created:"));

		friendlyURLWarningMessage = _getFriendlyURLWarningMessage(
			layoutSetPrototypeLayout);

		Assert.assertEquals(
			friendlyURLWarningMessage, 2,
			StringUtil.count(friendlyURLWarningMessage, "<li>"));
		Assert.assertTrue(friendlyURLWarningMessage.contains("alert-link"));
		Assert.assertTrue(
			friendlyURLWarningMessage.contains(
				_group.getName(LocaleUtil.getDefault())));
		Assert.assertTrue(
			friendlyURLWarningMessage.contains(
				group.getName(LocaleUtil.getDefault())));
		Assert.assertTrue(
			friendlyURLWarningMessage.contains(
				layout.getName(LocaleUtil.getDefault())));
		Assert.assertTrue(
			friendlyURLWarningMessage.startsWith(
				"The site template page friendly URL is conflicting with the " +
					"page friendly URL in some of the sites created from " +
						"this template."));
	}

	@FeatureFlag("LPS-174417")
	@Test
	public void testGetFriendlyURLWarningMessageWithChildLayouts()
		throws Exception {

		LayoutSetPrototype layoutSetPrototype =
			LayoutTestUtil.addLayoutSetPrototype(RandomTestUtil.randomString());

		_updateLayoutSetPrototypesLinks(_group, layoutSetPrototype);

		Layout parentLayout = LayoutTestUtil.addTypePortletLayout(_group);

		String name = RandomTestUtil.randomString();

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), name, parentLayout.getPlid());

		Layout layoutSetPrototypeParentLayout =
			LayoutTestUtil.addTypePortletLayout(
				layoutSetPrototype.getGroupId(), RandomTestUtil.randomString(),
				true);

		Layout layoutSetPrototypeLayout = LayoutTestUtil.addTypePortletLayout(
			layoutSetPrototype.getGroupId(), name, true);

		layoutSetPrototypeLayout = _layoutLocalService.updateParentLayoutId(
			layoutSetPrototypeLayout.getPlid(),
			layoutSetPrototypeParentLayout.getPlid());

		String friendlyURLWarningMessage = _getFriendlyURLWarningMessage(
			layout);

		Assert.assertTrue(
			friendlyURLWarningMessage.contains(
				layoutSetPrototypeLayout.getName(LocaleUtil.getDefault())));

		friendlyURLWarningMessage = _getFriendlyURLWarningMessage(
			layoutSetPrototypeLayout);

		Assert.assertTrue(
			friendlyURLWarningMessage.contains(
				layout.getName(LocaleUtil.getDefault())));
	}

	@FeatureFlag("LPS-174417")
	@Test
	public void testGetFriendlyURLWarningMessageWithoutUpdatePermission()
		throws Exception {

		LayoutSetPrototype layoutSetPrototype =
			LayoutTestUtil.addLayoutSetPrototype(RandomTestUtil.randomString());

		_updateLayoutSetPrototypesLinks(_group, layoutSetPrototype);

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			String name = RandomTestUtil.randomString();

			Layout layout = LayoutTestUtil.addTypePortletLayout(
				_group.getGroupId(), name, false);

			Layout layoutSetPrototypeLayout =
				LayoutTestUtil.addTypePortletLayout(
					layoutSetPrototype.getGroupId(), name, true);

			User user = UserTestUtil.addGroupUser(
				_group, RoleConstants.SITE_MEMBER);

			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(user));

			_assertFriendlyURLWarningMessageWithoutLink(layout);
			_assertFriendlyURLWarningMessageWithoutLink(
				layoutSetPrototypeLayout);
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
		}
	}

	@Test
	public void testIsPrivateLayoutWithDisplayPageTemplateInLayoutSetPrototype()
		throws Exception {

		LayoutSetPrototype layoutSetPrototype =
			LayoutTestUtil.addLayoutSetPrototype(RandomTestUtil.randomString());

		Group group = layoutSetPrototype.getGroup();

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), group.getGroupId(), 0, null,
				RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		Assert.assertFalse(
			_isPrivateLayout(group, layoutPageTemplateEntry.getPlid()));
	}

	private void _assertFriendlyURLWarningMessageWithoutLink(Layout layout)
		throws Exception {

		String friendlyURLWarningMessage = _getFriendlyURLWarningMessage(
			layout);

		Assert.assertTrue(
			friendlyURLWarningMessage.contains(
				"(Please contact the administrator to resolve this friendly " +
					"URL conflict.)"));
		Assert.assertFalse(friendlyURLWarningMessage.contains("alert-link"));
	}

	private List<String> _getAvailableActions(Group group, Layout layout)
		throws Exception {

		MVCPortlet mvcPortlet = (MVCPortlet)_portlet;

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(group);

		mvcPortlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		return ReflectionTestUtil.invoke(
			mockLiferayPortletRenderRequest.getAttribute(
				"LAYOUT_PAGE_LAYOUT_ADMIN_DISPLAY_CONTEXT"),
			"getAvailableActions", new Class<?>[] {Layout.class}, layout);
	}

	private String _getEditOrViewLayoutURL(Group group, Layout layout)
		throws Exception {

		MVCPortlet mvcPortlet = (MVCPortlet)_portlet;

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(group);

		mvcPortlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		return ReflectionTestUtil.invoke(
			mockLiferayPortletRenderRequest.getAttribute(
				"LAYOUT_PAGE_LAYOUT_ADMIN_DISPLAY_CONTEXT"),
			"getEditOrViewLayoutURL", new Class<?>[] {Layout.class}, layout);
	}

	private String _getFriendlyURLWarningMessage(Layout layout)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(layout.getGroup());

		mockLiferayPortletRenderRequest.addParameter(
			"selPlid", String.valueOf(layout.getPlid()));

		MVCPortlet mvcPortlet = (MVCPortlet)_portlet;

		mvcPortlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		return ReflectionTestUtil.invoke(
			mockLiferayPortletRenderRequest.getAttribute(
				"LAYOUT_PAGE_LAYOUT_ADMIN_DISPLAY_CONTEXT"),
			"getFriendlyURLWarningMessage", new Class<?>[0]);
	}

	private MockLiferayPortletRenderRequest _getMockLiferayPortletRenderRequest(
			Group group)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		String path = "/view.jsp";

		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX + path,
			new MockLiferayPortletContext(path));

		mockLiferayPortletRenderRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG, null);
		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.COMPANY_ID, group.getCompanyId());

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(group.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setScopeGroupId(group.getGroupId());
		themeDisplay.setSiteGroupId(group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockLiferayPortletRenderRequest;
	}

	private boolean _isPrivateLayout(Group group, long plid) throws Exception {
		MVCPortlet mvcPortlet = (MVCPortlet)_portlet;

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(group);

		mockLiferayPortletRenderRequest.addParameter(
			"selPlid", String.valueOf(plid));

		mvcPortlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		return ReflectionTestUtil.invoke(
			mockLiferayPortletRenderRequest.getAttribute(
				"LAYOUT_PAGE_LAYOUT_ADMIN_DISPLAY_CONTEXT"),
			"isPrivateLayout", new Class<?>[0]);
	}

	private void _updateLayoutSetPrototypesLinks(
			Group group, LayoutSetPrototype layoutSetPrototype)
		throws Exception {

		_sites.updateLayoutSetPrototypesLinks(
			group, false, layoutSetPrototype.getLayoutSetPrototypeId(), 0, true,
			false);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject(
		filter = "component.name=com.liferay.layout.admin.web.internal.portlet.GroupPagesPortlet"
	)
	private Portlet _portlet;

	@Inject
	private Sites _sites;

}