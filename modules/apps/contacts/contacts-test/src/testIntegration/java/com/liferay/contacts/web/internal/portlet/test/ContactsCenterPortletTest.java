/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.contacts.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.contacts.constants.ContactsConstants;
import com.liferay.contacts.constants.SocialRelationConstants;
import com.liferay.contacts.model.Entry;
import com.liferay.contacts.service.EntryLocalService;
import com.liferay.contacts.web.internal.constants.ContactsPortletKeys;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.test.util.DLTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.NoSuchUserException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.bridges.mvc.constants.MVCRenderConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portlet.test.MockLiferayPortletContext;
import com.liferay.social.kernel.model.SocialRequest;
import com.liferay.social.kernel.model.SocialRequestConstants;
import com.liferay.social.kernel.service.SocialRelationLocalService;
import com.liferay.social.kernel.service.SocialRequestLocalService;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.Portlet;
import jakarta.portlet.PortletException;
import jakarta.portlet.ResourceServingPortlet;

import jakarta.servlet.http.HttpServletResponse;

import java.io.ByteArrayOutputStream;

import java.util.List;
import java.util.Map;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Tancredi Covioli
 */
@RunWith(Arquillian.class)
public class ContactsCenterPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@BeforeClass
	public static void setUpClass() throws Exception {
		_company = CompanyTestUtil.addCompany();
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		_companyLocalService.deleteCompany(_company);
	}

	@Test
	public void testProcessAction() throws Exception {
		_testProcessActionAddSocialRelation();
		_testProcessActionUpdateEntry();
		_testProcessActionUpdateSocialRequest();
	}

	@Test
	public void testRender() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = _layoutLocalService.createLayout(
			RandomTestUtil.nextLong());

		layout.setGroupId(group.getGroupId());

		Assert.assertFalse(
			SessionErrors.contains(
				_render(layout, _membersPortlet, null, 0),
				PrincipalException.class));

		User user1 = UserTestUtil.addUser(group.getGroupId());

		Assert.assertFalse(
			SessionErrors.contains(
				_render(layout, _membersPortlet, null, user1.getUserId()),
				PrincipalException.class));
		Assert.assertTrue(
			SessionErrors.contains(
				_render(layout, _portlet, null, user1.getUserId()),
				PrincipalException.class));

		User user2 = UserTestUtil.addUser();

		Assert.assertTrue(
			SessionErrors.contains(
				_render(layout, _membersPortlet, null, user2.getUserId()),
				PrincipalException.class));

		layout.setGroupId(user1.getGroupId());

		Assert.assertTrue(
			SessionErrors.contains(
				_render(layout, _membersPortlet, null, user2.getUserId()),
				PrincipalException.class));

		_socialRelationLocalService.addRelation(
			user1.getUserId(), user2.getUserId(),
			SocialRelationConstants.TYPE_BI_CONNECTION);

		Assert.assertFalse(
			SessionErrors.contains(
				_render(layout, _membersPortlet, null, user2.getUserId()),
				PrincipalException.class));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, PermissionCheckerFactoryUtil.create(user1))) {

			Assert.assertFalse(
				SessionErrors.contains(
					_render(layout, _portlet, user1, user2.getUserId()),
					PrincipalException.class));

			User user3 = UserTestUtil.addUser(_company);

			Assert.assertTrue(
				SessionErrors.contains(
					_render(layout, _portlet, user1, user3.getUserId()),
					PrincipalException.class));
		}

		_userLocalService.updateStatus(
			user2.getUserId(), WorkflowConstants.STATUS_INACTIVE,
			new ServiceContext());

		Assert.assertTrue(
			SessionErrors.contains(
				_render(layout, _membersPortlet, null, user2.getUserId()),
				PrincipalException.class));
	}

	@Test
	public void testServeResource() throws Exception {
		_testServeResourceGetContact();
		_testServeResourceGetContacts();
	}

	@Test
	public void testUpdateProfile() throws Exception {
		Group group = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".png", ContentTypes.IMAGE_PNG,
			DLTestUtil.getImageBytes("png"), null, null, null, serviceContext);

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			JSONObject jsonObject = _updateProfile(fileEntry, user);

			Assert.assertFalse(jsonObject.getBoolean("success"));

			user = _userLocalService.getUser(user.getUserId());

			Assert.assertEquals(0, user.getPortraitId());
		}

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), DLFileEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(fileEntry.getFileEntryId()), role.getRoleId(),
			new String[] {ActionKeys.VIEW});

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			JSONObject jsonObject = _updateProfile(fileEntry, user);

			Assert.assertTrue(jsonObject.getBoolean("success"));

			user = _userLocalService.getUser(user.getUserId());

			Assert.assertNotEquals(0, user.getPortraitId());
		}
	}

	private ThemeDisplay _createThemeDisplay(User user) throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.fetchCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.getDefault());

		Group group = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.GUEST);

		themeDisplay.setScopeGroupId(group.getGroupId());
		themeDisplay.setSiteGroupId(group.getGroupId());

		if (user != null) {
			themeDisplay.setSignedIn(true);
			themeDisplay.setUser(user);
		}

		return themeDisplay;
	}

	private String _getContent(
			MockLiferayResourceResponse mockLiferayResourceResponse)
		throws Exception {

		ByteArrayOutputStream byteArrayOutputStream =
			(ByteArrayOutputStream)
				mockLiferayResourceResponse.getPortletOutputStream();

		return new String(byteArrayOutputStream.toByteArray());
	}

	private int _getStatus(
		MockLiferayResourceResponse mockLiferayResourceResponse) {

		MockHttpServletResponse mockHttpServletResponse =
			(MockHttpServletResponse)
				mockLiferayResourceResponse.getHttpServletResponse();

		return mockHttpServletResponse.getStatus();
	}

	private JSONObject _processAction(
			String actionName, Map<String, String> parameters, User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _createThemeDisplay(user));
		mockLiferayPortletActionRequest.setParameter(
			ActionRequest.ACTION_NAME, actionName);

		for (Map.Entry<String, String> entry : parameters.entrySet()) {
			mockLiferayPortletActionRequest.setParameter(
				entry.getKey(), entry.getValue());
		}

		MockLiferayPortletActionResponse mockLiferayPortletActionResponse =
			new MockLiferayPortletActionResponse();

		_portlet.processAction(
			mockLiferayPortletActionRequest, mockLiferayPortletActionResponse);

		MockHttpServletResponse mockHttpServletResponse =
			(MockHttpServletResponse)
				mockLiferayPortletActionResponse.getHttpServletResponse();

		return _jsonFactory.createJSONObject(
			mockHttpServletResponse.getContentAsString());
	}

	private MockLiferayPortletRenderRequest _render(
			Layout layout, Portlet portlet, User user, long userId)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX +
					"/error.jsp",
			new MockLiferayPortletContext("/error.jsp"));
		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX +
					"/view_user.jsp",
			new MockLiferayPortletContext("/view_user.jsp"));

		ThemeDisplay themeDisplay = _createThemeDisplay(user);

		themeDisplay.setLayout(layout);
		themeDisplay.setScopeGroupId(layout.getGroupId());

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletRenderRequest.setParameter(
			"mvcPath", "/view_user.jsp");
		mockLiferayPortletRenderRequest.setParameter(
			"userId", String.valueOf(userId));

		portlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		return mockLiferayPortletRenderRequest;
	}

	private MockLiferayResourceResponse _serveResource(
			Map<String, String> parameters, String resourceId, User user)
		throws Exception {

		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		mockLiferayResourceRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _createThemeDisplay(user));
		mockLiferayResourceRequest.setResourceID(resourceId);

		for (Map.Entry<String, String> entry : parameters.entrySet()) {
			mockLiferayResourceRequest.setParameter(
				entry.getKey(), entry.getValue());
		}

		MockLiferayResourceResponse mockLiferayResourceResponse =
			new MockLiferayResourceResponse();

		ResourceServingPortlet resourceServingPortlet =
			(ResourceServingPortlet)_portlet;

		resourceServingPortlet.serveResource(
			mockLiferayResourceRequest, mockLiferayResourceResponse);

		return mockLiferayResourceResponse;
	}

	private void _testProcessActionAddSocialRelation() throws Exception {
		User user1 = UserTestUtil.addUser();
		User user2 = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, PermissionCheckerFactoryUtil.create(user1))) {

			_processAction(
				"addSocialRelation",
				HashMapBuilder.put(
					"jsonFormat", Boolean.TRUE.toString()
				).put(
					"type",
					String.valueOf(SocialRelationConstants.TYPE_UNI_FOLLOWER)
				).put(
					"userId", String.valueOf(user2.getUserId())
				).build(),
				user1);

			Assert.assertTrue(
				_socialRelationLocalService.hasRelation(
					user1.getUserId(), user2.getUserId(),
					SocialRelationConstants.TYPE_UNI_FOLLOWER));

			_processAction(
				"addSocialRelation",
				HashMapBuilder.put(
					"jsonFormat", Boolean.TRUE.toString()
				).put(
					"type",
					String.valueOf(SocialRelationConstants.TYPE_BI_FRIEND)
				).put(
					"userId", String.valueOf(user2.getUserId())
				).build(),
				user1);

			Assert.assertFalse(
				_socialRelationLocalService.hasRelation(
					user1.getUserId(), user2.getUserId(),
					SocialRelationConstants.TYPE_BI_FRIEND));
			Assert.assertFalse(
				_socialRelationLocalService.hasRelation(
					user2.getUserId(), user1.getUserId(),
					SocialRelationConstants.TYPE_BI_FRIEND));
		}
	}

	private void _testProcessActionUpdateEntry() throws Exception {
		User user = UserTestUtil.addUser();

		Entry entry1 = _entryLocalService.addEntry(
			user.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + "@liferay.com",
			RandomTestUtil.randomString());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			String emailAddress =
				RandomTestUtil.randomString() + "@liferay.com";

			JSONObject jsonObject = _updateEntry(emailAddress, entry1, user);

			Assert.assertTrue(jsonObject.getBoolean("success"));

			entry1 = _entryLocalService.getEntry(entry1.getEntryId());

			Assert.assertEquals(emailAddress, entry1.getEmailAddress());
		}

		user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			JSONObject jsonObject = _updateEntry(
				RandomTestUtil.randomString() + "@liferay.com", entry1, user);

			Assert.assertFalse(jsonObject.getBoolean("success"));

			Entry entry2 = _entryLocalService.getEntry(entry1.getEntryId());

			Assert.assertEquals(
				entry1.getEmailAddress(), entry2.getEmailAddress());
		}

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(), Entry.class.getName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			ActionKeys.VIEW);

		_userLocalService.addRoleUser(role.getRoleId(), user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			JSONObject jsonObject = _updateEntry(
				RandomTestUtil.randomString() + "@liferay.com", entry1, user);

			Assert.assertTrue(jsonObject.getBoolean("success"));

			Entry entry2 = _entryLocalService.getEntry(entry1.getEntryId());

			Assert.assertEquals(
				entry1.getEmailAddress(), entry2.getEmailAddress());
		}
	}

	private void _testProcessActionUpdateSocialRequest() throws Exception {
		User user1 = UserTestUtil.addUser();
		User user2 = UserTestUtil.addUser();

		SocialRequest socialRequest = _socialRequestLocalService.addRequest(
			user1.getUserId(), 0, User.class.getName(), user1.getUserId(),
			SocialRelationConstants.TYPE_BI_CONNECTION, StringPool.BLANK,
			user2.getUserId());

		Map<String, String> parameters = HashMapBuilder.put(
			"socialRequestId", String.valueOf(socialRequest.getRequestId())
		).put(
			"status", String.valueOf(SocialRequestConstants.STATUS_CONFIRM)
		).build();

		User user3 = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user3, PermissionCheckerFactoryUtil.create(user3))) {

			JSONObject jsonObject = _processAction(
				"updateSocialRequest", parameters, user3);

			Assert.assertFalse(jsonObject.getBoolean("success"));
		}

		socialRequest = _socialRequestLocalService.getSocialRequest(
			socialRequest.getRequestId());

		Assert.assertEquals(
			SocialRequestConstants.STATUS_PENDING, socialRequest.getStatus());

		Assert.assertFalse(
			_socialRelationLocalService.hasRelation(
				user1.getUserId(), user2.getUserId(),
				SocialRelationConstants.TYPE_BI_CONNECTION));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user2, PermissionCheckerFactoryUtil.create(user2))) {

			JSONObject jsonObject = _processAction(
				"updateSocialRequest", parameters, user2);

			Assert.assertTrue(jsonObject.getBoolean("success"));
		}

		socialRequest = _socialRequestLocalService.getSocialRequest(
			socialRequest.getRequestId());

		Assert.assertEquals(
			SocialRequestConstants.STATUS_CONFIRM, socialRequest.getStatus());

		Assert.assertTrue(
			_socialRelationLocalService.hasRelation(
				user1.getUserId(), user2.getUserId(),
				SocialRelationConstants.TYPE_BI_CONNECTION));
	}

	private void _testServeResourceGetContact() throws Exception {
		User user1 = UserTestUtil.addUser();

		Map<String, String> parameters = HashMapBuilder.put(
			"userId", String.valueOf(user1.getUserId())
		).build();

		MockLiferayResourceResponse mockLiferayResourceResponse =
			_serveResource(parameters, "getContact", null);

		Assert.assertEquals("", _getContent(mockLiferayResourceResponse));
		Assert.assertEquals(
			HttpServletResponse.SC_FORBIDDEN,
			_getStatus(mockLiferayResourceResponse));

		User user2 = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user2, PermissionCheckerFactoryUtil.create(user2))) {

			JSONObject jsonObject = _jsonFactory.createJSONObject(
				_getContent(_serveResource(parameters, "getContact", user2)));

			Assert.assertTrue(jsonObject.getBoolean("success"));

			JSONObject userJSONObject = jsonObject.getJSONObject("user");

			Assert.assertEquals(
				user1.getEmailAddress(),
				userJSONObject.getString("emailAddress"));
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user2, PermissionCheckerFactoryUtil.create(user2))) {

			User user3 = UserTestUtil.addUser(_company);

			_serveResource(
				HashMapBuilder.put(
					"userId", String.valueOf(user3.getUserId())
				).build(),
				"getContact", user2);

			Assert.fail();
		}
		catch (PortletException portletException) {
			Throwable throwable = portletException.getCause();

			Assert.assertTrue(throwable instanceof NoSuchUserException);
		}
	}

	private void _testServeResourceGetContacts() throws Exception {
		Group group = GroupTestUtil.addGroupWithType(
			GroupConstants.TYPE_SITE_PRIVATE);

		User user1 = UserTestUtil.addUser(group.getGroupId());

		Map<String, String> parameters = HashMapBuilder.put(
			"end", String.valueOf(QueryUtil.ALL_POS)
		).put(
			"filterBy", ContactsConstants.FILTER_BY_GROUP + group.getGroupId()
		).put(
			"start", String.valueOf(QueryUtil.ALL_POS)
		).build();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, PermissionCheckerFactoryUtil.create(user1))) {

			JSONObject jsonObject = _jsonFactory.createJSONObject(
				_getContent(_serveResource(parameters, "getContacts", user1)));

			List<String> emailAddresses = JSONUtil.toStringList(
				jsonObject.getJSONArray("users"), "emailAddress");

			Assert.assertTrue(
				emailAddresses.contains(user1.getEmailAddress()));
		}

		User user2 = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user2, PermissionCheckerFactoryUtil.create(user2))) {

			JSONObject jsonObject = _jsonFactory.createJSONObject(
				_getContent(_serveResource(parameters, "getContacts", user2)));

			JSONArray usersJSONArray = jsonObject.getJSONArray("users");

			Assert.assertEquals(
				usersJSONArray.toString(), 0, usersJSONArray.length());

			Assert.assertEquals(0, jsonObject.getInt("count"));
		}
	}

	private JSONObject _updateEntry(String emailAddress, Entry entry, User user)
		throws Exception {

		return _processAction(
			"updateEntry",
			HashMapBuilder.put(
				"comments", RandomTestUtil.randomString()
			).put(
				"emailAddress", emailAddress
			).put(
				"entryId", String.valueOf(entry.getEntryId())
			).put(
				"fullName", RandomTestUtil.randomString()
			).put(
				"redirect", RandomTestUtil.randomString()
			).build(),
			user);
	}

	private JSONObject _updateProfile(FileEntry fileEntry, User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _createThemeDisplay(user));
		mockLiferayPortletActionRequest.setParameter(
			ActionRequest.ACTION_NAME, "updateFieldGroup");
		mockLiferayPortletActionRequest.setParameter("fieldGroup", "details");
		mockLiferayPortletActionRequest.setParameter(
			"fileEntryId", String.valueOf(fileEntry.getFileEntryId()));

		MockLiferayPortletActionResponse mockLiferayPortletActionResponse =
			new MockLiferayPortletActionResponse();

		_portlet.processAction(
			mockLiferayPortletActionRequest, mockLiferayPortletActionResponse);

		MockHttpServletResponse mockHttpServletResponse =
			(MockHttpServletResponse)
				mockLiferayPortletActionResponse.getHttpServletResponse();

		return _jsonFactory.createJSONObject(
			mockHttpServletResponse.getContentAsString());
	}

	private static Company _company;

	@Inject
	private static CompanyLocalService _companyLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private EntryLocalService _entryLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject(filter = "jakarta.portlet.name=" + ContactsPortletKeys.MEMBERS)
	private Portlet _membersPortlet;

	@Inject(
		filter = "jakarta.portlet.name=" + ContactsPortletKeys.CONTACTS_CENTER
	)
	private Portlet _portlet;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private SocialRelationLocalService _socialRelationLocalService;

	@Inject
	private SocialRequestLocalService _socialRequestLocalService;

	@Inject
	private UserLocalService _userLocalService;

}