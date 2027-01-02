/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.invitation.invite.members.web.internal.portlet.test;

import com.liferay.application.list.PanelAppRegistry;
import com.liferay.application.list.constants.PanelCategoryKeys;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.invitation.invite.members.constants.InviteMembersPortletKeys;
import com.liferay.invitation.invite.members.service.MemberRequestLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.servlet.SessionMessages;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.ActionRequest;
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
 * @author Akhash Ramprakash
 */
@RunWith(Arquillian.class)
public class InviteMembersPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
		_user = UserTestUtil.addUser();

		_panelAppRegistry.getPanelApps(PanelCategoryKeys.USER_MY_ACCOUNT);
	}

	@Test
	public void testGetAvailableUsers() throws Exception {
		_testGetAvailableUsersWithPermission();
		_testGetAvailableUsersWithoutPermission();
	}

	@Test
	public void testSendInvites() throws Exception {
		_testSendInvitesWithoutSiteMembership();
		_testSendInvitesWithSiteMembership();
	}

	private MockLiferayPortletActionRequest
			_getMockLiferayPortletActionRequest()
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			ContentLayoutTestUtil.getMockLiferayPortletActionRequest(
				_companyLocalService.getCompany(TestPropsValues.getCompanyId()),
				_group, LayoutTestUtil.addTypePortletLayout(_group));

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.CURRENT_URL, "/" + RandomTestUtil.randomString());
		mockLiferayPortletActionRequest.setParameter(
			ActionRequest.ACTION_NAME, "sendInvites");
		mockLiferayPortletActionRequest.setParameter(
			"groupId", String.valueOf(_group.getGroupId()));
		mockLiferayPortletActionRequest.setParameter(
			"receiverEmailAddresses", StringPool.BLANK);
		mockLiferayPortletActionRequest.setParameter(
			"receiverUserIds", String.valueOf(_user.getUserId()));

		return mockLiferayPortletActionRequest;
	}

	private MockLiferayResourceRequest _getMockLiferayResourceRequest(User user)
		throws Exception {

		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setUser(user);

		mockLiferayResourceRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayResourceRequest.setParameter("end", "1");
		mockLiferayResourceRequest.setParameter(
			"keywords", _user.getScreenName());
		mockLiferayResourceRequest.setParameter("start", "0");
		mockLiferayResourceRequest.setResourceID("getAvailableUsers");

		return mockLiferayResourceRequest;
	}

	private void _testGetAvailableUsersWithPermission() throws Exception {
		MockLiferayResourceResponse mockLiferayResourceResponse =
			new MockLiferayResourceResponse();

		ResourceServingPortlet resourceServingPortlet =
			(ResourceServingPortlet)_portlet;

		resourceServingPortlet.serveResource(
			_getMockLiferayResourceRequest(TestPropsValues.getUser()),
			mockLiferayResourceResponse);

		ByteArrayOutputStream byteArrayOutputStream =
			(ByteArrayOutputStream)
				mockLiferayResourceResponse.getPortletOutputStream();

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			byteArrayOutputStream.toString());

		JSONArray jsonArray = jsonObject.getJSONArray("users");

		JSONObject userJSONObject = jsonArray.getJSONObject(0);

		Assert.assertEquals(
			_user.getUserId(), userJSONObject.getLong("userId"));

		Assert.assertEquals(1, jsonArray.length());
	}

	private void _testGetAvailableUsersWithoutPermission() throws Exception {
		MockLiferayResourceResponse mockLiferayResourceResponse =
			new MockLiferayResourceResponse();

		ResourceServingPortlet resourceServingPortlet =
			(ResourceServingPortlet)_portlet;

		try {
			resourceServingPortlet.serveResource(
				_getMockLiferayResourceRequest(_user),
				mockLiferayResourceResponse);

			Assert.fail();
		}
		catch (PortletException portletException) {
			Assert.assertTrue(
				portletException.getCause() instanceof
					PrincipalException.MustHavePermission);
		}

		ByteArrayOutputStream byteArrayOutputStream =
			(ByteArrayOutputStream)
				mockLiferayResourceResponse.getPortletOutputStream();

		Assert.assertEquals(0, byteArrayOutputStream.size());
	}

	private void _testSendInvitesWithSiteMembership() throws Exception {
		_userLocalService.addGroupUser(
			_group.getGroupId(), TestPropsValues.getUserId());

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest();

		_portlet.processAction(
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());

		Assert.assertTrue(
			SessionErrors.isEmpty(mockLiferayPortletActionRequest));
		Assert.assertTrue(
			SessionMessages.contains(
				mockLiferayPortletActionRequest, "requestProcessed"));

		Assert.assertTrue(
			_memberRequestLocalService.hasPendingMemberRequest(
				_group.getGroupId(), _user.getUserId()));
	}

	private void _testSendInvitesWithoutSiteMembership() throws Exception {
		_userLocalService.deleteGroupUser(
			_group.getGroupId(), TestPropsValues.getUserId());

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.invitation.invite.members.web.internal.portlet." +
					"InviteMembersPortlet",
				LoggerTestUtil.OFF)) {

			_portlet.processAction(
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse());
		}

		Assert.assertTrue(
			SessionErrors.contains(
				mockLiferayPortletActionRequest, PrincipalException.class));
		Assert.assertFalse(
			SessionMessages.contains(
				mockLiferayPortletActionRequest, "requestProcessed"));
		Assert.assertFalse(
			_memberRequestLocalService.hasPendingMemberRequest(
				_group.getGroupId(), _user.getUserId()));
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private MemberRequestLocalService _memberRequestLocalService;

	@Inject
	private PanelAppRegistry _panelAppRegistry;

	@Inject(
		filter = "jakarta.portlet.name=" + InviteMembersPortletKeys.INVITE_MEMBERS,
		type = Portlet.class
	)
	private Portlet _portlet;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}