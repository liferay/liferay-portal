/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.content.page.editor.constants.ContentPageEditorPortletKeys;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.Portlet;
import jakarta.portlet.PortletException;
import jakarta.portlet.ResourceServingPortlet;

import java.io.ByteArrayOutputStream;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Víctor Galán
 */
@RunWith(Arquillian.class)
public class ContentPageEditorPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		_group = GroupTestUtil.addGroup();

		_journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_layout = LayoutTestUtil.addTypeContentLayout(_group);

		_draftLayout = _layout.fetchDraftLayout();
	}

	@Test
	@TestInfo("LPD-117790")
	public void testServeResource() throws Exception {
		_testServeResourceWithControlPanelLayout();
		_testServeResourceWithLayoutContentModelResourcePermission();
		_testServeResourceWithLayoutUpdatePermission();
		_testServeResourceWithPublishedLayout();
		_testServeResourceWithoutLayoutUpdatePermission();
	}

	private User _addUser(String actionId) throws Exception {
		return _addUser(Layout.class.getName(), _layout.getPlid(), actionId);
	}

	private User _addUser(String resourceName, long primKey, String actionId)
		throws Exception {

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			role.getCompanyId(), resourceName,
			ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(primKey),
			role.getRoleId(), new String[] {actionId});

		User user = UserTestUtil.addUser();

		_roleLocalService.addUserRole(user.getUserId(), role);

		return user;
	}

	private void _assertServeResource(
			boolean permitted, Layout layout, long plid, User user)
		throws Exception {

		MockLiferayResourceResponse mockLiferayResourceResponse =
			new MockLiferayResourceResponse();

		ResourceServingPortlet resourceServingPortlet =
			(ResourceServingPortlet)_portlet;

		try {
			resourceServingPortlet.serveResource(
				_getMockLiferayResourceRequest(layout, plid, user),
				mockLiferayResourceResponse);

			Assert.assertTrue(permitted);
		}
		catch (PortletException portletException) {
			Assert.assertFalse(permitted);
			Assert.assertTrue(
				portletException.getCause() instanceof
					PrincipalException.MustHavePermission);

			return;
		}

		ByteArrayOutputStream byteArrayOutputStream =
			(ByteArrayOutputStream)
				mockLiferayResourceResponse.getPortletOutputStream();

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			byteArrayOutputStream.toString());

		Assert.assertEquals(
			_journalArticle.getTitle(), jsonObject.getString("fieldValue"));
	}

	private void _assertServeResource(
			boolean permitted, Layout layout, User user)
		throws Exception {

		_assertServeResource(permitted, layout, 0, user);
	}

	private MockLiferayResourceRequest _getMockLiferayResourceRequest(
			Layout layout, long plid, User user)
		throws Exception {

		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		mockLiferayResourceRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(layout, user));
		mockLiferayResourceRequest.setParameter(
			"classNameId",
			String.valueOf(_portal.getClassNameId(JournalArticle.class)));
		mockLiferayResourceRequest.setParameter(
			"classPK", String.valueOf(_journalArticle.getResourcePrimKey()));
		mockLiferayResourceRequest.setParameter("fieldId", "title");
		mockLiferayResourceRequest.setParameter("plid", String.valueOf(plid));
		mockLiferayResourceRequest.setResourceID(
			"/layout_content_page_editor/get_info_item_field_value");

		return mockLiferayResourceRequest;
	}

	private ThemeDisplay _getThemeDisplay(Layout layout, User user)
		throws Exception {

		ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
			_company, _group, layout);

		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setRealUser(user);
		themeDisplay.setUser(user);

		return themeDisplay;
	}

	private void _testServeResourceWithControlPanelLayout() throws Exception {
		Layout controlPanelLayout = _layoutLocalService.getLayout(
			_portal.getControlPanelPlid(_company.getCompanyId()));
		User user = _addUser(ActionKeys.UPDATE);

		_assertServeResource(false, controlPanelLayout, 0, user);
		_assertServeResource(
			true, controlPanelLayout, _draftLayout.getPlid(), user);

		_assertServeResource(
			false, controlPanelLayout, _draftLayout.getPlid(),
			_addUser(ActionKeys.VIEW));
	}

	private void _testServeResourceWithLayoutContentModelResourcePermission()
		throws Exception {

		User user = _addUser(
			JournalArticle.class.getName(),
			_journalArticle.getResourcePrimKey(), ActionKeys.UPDATE);

		_assertServeResource(false, _draftLayout, user);

		_layoutClassedModelUsageLocalService.addLayoutClassedModelUsage(
			_group.getGroupId(), _journalArticle.getExternalReferenceCode(),
			_portal.getClassNameId(JournalArticle.class),
			_journalArticle.getResourcePrimKey(), RandomTestUtil.randomString(),
			_portal.getClassNameId(FragmentEntryLink.class),
			_draftLayout.getPlid(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assertServeResource(true, _draftLayout, user);
	}

	private void _testServeResourceWithLayoutUpdatePermission()
		throws Exception {

		_assertServeResource(true, _draftLayout, _addUser(ActionKeys.UPDATE));
		_assertServeResource(
			true, _draftLayout, _addUser(ActionKeys.UPDATE_LAYOUT_BASIC));
		_assertServeResource(
			true, _draftLayout, _addUser(ActionKeys.UPDATE_LAYOUT_CONTENT));
		_assertServeResource(
			true, _draftLayout, _addUser(ActionKeys.UPDATE_LAYOUT_LIMITED));
	}

	private void _testServeResourceWithPublishedLayout() throws Exception {
		_assertServeResource(true, _layout, _addUser(ActionKeys.UPDATE));
		_assertServeResource(
			true, _layout, _addUser(ActionKeys.UPDATE_LAYOUT_BASIC));
		_assertServeResource(
			true, _layout, _addUser(ActionKeys.UPDATE_LAYOUT_CONTENT));
		_assertServeResource(
			true, _layout, _addUser(ActionKeys.UPDATE_LAYOUT_LIMITED));
	}

	private void _testServeResourceWithoutLayoutUpdatePermission()
		throws Exception {

		User user = _addUser(ActionKeys.VIEW);

		_assertServeResource(false, _draftLayout, user);
		_assertServeResource(false, _layout, user);
	}

	private Company _company;

	@Inject
	private CompanyLocalService _companyLocalService;

	private Layout _draftLayout;
	private Group _group;
	private JournalArticle _journalArticle;
	private Layout _layout;

	@Inject
	private LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private Portal _portal;

	@Inject(
		filter = "jakarta.portlet.name=" + ContentPageEditorPortletKeys.CONTENT_PAGE_EDITOR_PORTLET
	)
	private Portlet _portlet;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

}