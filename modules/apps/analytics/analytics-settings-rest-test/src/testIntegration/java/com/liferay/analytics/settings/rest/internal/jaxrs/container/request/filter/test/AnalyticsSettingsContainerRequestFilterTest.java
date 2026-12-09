/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.settings.rest.internal.jaxrs.container.request.filter.test;

import com.liferay.analytics.settings.rest.client.http.HttpInvoker;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.JAXRSWhiteboardTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Rachael Koestartyo
 */
@RunWith(Arquillian.class)
public class AnalyticsSettingsContainerRequestFilterTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@BeforeClass
	public static void setUpClass() throws Exception {
		JAXRSWhiteboardTestUtil.ensureReady();
	}

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_company = CompanyLocalServiceUtil.getCompany(_group.getCompanyId());

		_analyticsAdminUser = UserTestUtil.addUser(_company, _PASSWORD);
		_companyAdminUser = UserTestUtil.getAdminUser(_company.getCompanyId());
		_user = UserTestUtil.addUser(_company, _PASSWORD);

		Role role = RoleLocalServiceUtil.getRole(
			_company.getCompanyId(), RoleConstants.ANALYTICS_ADMINISTRATOR);

		UserLocalServiceUtil.addRoleUser(role.getRoleId(), _analyticsAdminUser);
	}

	@After
	public void tearDown() throws Exception {
		GroupTestUtil.deleteGroup(_group);

		UserLocalServiceUtil.deleteUser(_analyticsAdminUser);
		UserLocalServiceUtil.deleteUser(_user);
	}

	@Test
	public void testAnalyticsSettingsGraphQLRequiresAdministratorRole()
		throws Exception {

		_assertGraphQLForbidden("mutation { deleteDataSource }");
		_assertGraphQLForbidden("{ contactConfiguration { syncAllContacts } }");
		_assertGraphQLForbidden(
			"{ fieldsPeople(page: 1, pageSize: 1) { totalCount } }");
		_assertGraphQLReadsAreAllowed(
			_analyticsAdminUser.getEmailAddress(), _PASSWORD,
			"{ contactConfiguration { syncAllContacts } }");
		_assertGraphQLReadsAreAllowed(
			_analyticsAdminUser.getEmailAddress(), _PASSWORD,
			"{ fieldsPeople(page: 1, pageSize: 1) { totalCount } }");
		_assertGraphQLReadsAreAllowed(
			_companyAdminUser.getEmailAddress(),
			PropsValues.DEFAULT_ADMIN_PASSWORD,
			"{ contactConfiguration { syncAllContacts } }");
		_assertGraphQLReadsAreAllowed(
			_companyAdminUser.getEmailAddress(),
			PropsValues.DEFAULT_ADMIN_PASSWORD,
			"{ fieldsPeople(page: 1, pageSize: 1) { totalCount } }");
	}

	@Test
	public void testAnalyticsSettingsRESTRequiresAdministratorRole()
		throws Exception {

		_assertRESTForbidden(
			HttpInvoker.HttpMethod.DELETE, "/data-sources", null);
		_assertRESTForbidden(HttpInvoker.HttpMethod.GET, "/channels", null);
		_assertRESTForbidden(
			HttpInvoker.HttpMethod.GET, "/contacts/account-groups", null);
		_assertRESTForbidden(
			HttpInvoker.HttpMethod.GET, "/contacts/configuration", null);
		_assertRESTForbidden(
			HttpInvoker.HttpMethod.GET, "/contacts/organizations", null);
		_assertRESTForbidden(
			HttpInvoker.HttpMethod.GET, "/contacts/user-groups", null);
		_assertRESTForbidden(HttpInvoker.HttpMethod.GET, "/fields", null);
		_assertRESTForbidden(
			HttpInvoker.HttpMethod.GET, "/fields/accounts", null);
		_assertRESTForbidden(
			HttpInvoker.HttpMethod.GET, "/fields/people", null);
		_assertRESTForbidden(
			HttpInvoker.HttpMethod.GET, "/recommendation/configuration", null);
		_assertRESTForbidden(HttpInvoker.HttpMethod.GET, "/sites", null);
		_assertRESTForbidden(HttpInvoker.HttpMethod.PATCH, "/channels", "{}");
		_assertRESTForbidden(
			HttpInvoker.HttpMethod.PATCH, "/fields/accounts", "[]");
		_assertRESTForbidden(
			HttpInvoker.HttpMethod.PATCH, "/fields/people", "[]");
		_assertRESTForbidden(HttpInvoker.HttpMethod.POST, "/channels", "{}");
		_assertRESTForbidden(
			HttpInvoker.HttpMethod.POST, "/configuration/wizard-mode", null);
		_assertRESTForbidden(
			HttpInvoker.HttpMethod.POST, "/data-sources", "{}");
		_assertRESTForbidden(
			HttpInvoker.HttpMethod.PUT, "/contacts/configuration", "{}");
		_assertRESTForbidden(
			HttpInvoker.HttpMethod.PUT, "/recommendation/configuration", "{}");
		_assertRESTReadsAreAllowed(
			_analyticsAdminUser.getEmailAddress(), _PASSWORD,
			"/contacts/account-groups");
		_assertRESTReadsAreAllowed(
			_analyticsAdminUser.getEmailAddress(), _PASSWORD,
			"/contacts/configuration");
		_assertRESTReadsAreAllowed(
			_analyticsAdminUser.getEmailAddress(), _PASSWORD,
			"/contacts/organizations");
		_assertRESTReadsAreAllowed(
			_analyticsAdminUser.getEmailAddress(), _PASSWORD,
			"/contacts/user-groups");
		_assertRESTReadsAreAllowed(
			_analyticsAdminUser.getEmailAddress(), _PASSWORD, "/fields");
		_assertRESTReadsAreAllowed(
			_analyticsAdminUser.getEmailAddress(), _PASSWORD,
			"/fields/accounts");
		_assertRESTReadsAreAllowed(
			_analyticsAdminUser.getEmailAddress(), _PASSWORD, "/fields/people");
		_assertRESTReadsAreAllowed(
			_companyAdminUser.getEmailAddress(),
			PropsValues.DEFAULT_ADMIN_PASSWORD, "/contacts/account-groups");
		_assertRESTReadsAreAllowed(
			_companyAdminUser.getEmailAddress(),
			PropsValues.DEFAULT_ADMIN_PASSWORD, "/contacts/configuration");
		_assertRESTReadsAreAllowed(
			_companyAdminUser.getEmailAddress(),
			PropsValues.DEFAULT_ADMIN_PASSWORD, "/contacts/organizations");
		_assertRESTReadsAreAllowed(
			_companyAdminUser.getEmailAddress(),
			PropsValues.DEFAULT_ADMIN_PASSWORD, "/contacts/user-groups");
		_assertRESTReadsAreAllowed(
			_companyAdminUser.getEmailAddress(),
			PropsValues.DEFAULT_ADMIN_PASSWORD, "/fields");
		_assertRESTReadsAreAllowed(
			_companyAdminUser.getEmailAddress(),
			PropsValues.DEFAULT_ADMIN_PASSWORD, "/fields/accounts");
		_assertRESTReadsAreAllowed(
			_companyAdminUser.getEmailAddress(),
			PropsValues.DEFAULT_ADMIN_PASSWORD, "/fields/people");
	}

	private void _assertGraphQLForbidden(String query) throws Exception {
		JSONObject jsonObject = _invokeGraphQL(
			_user.getEmailAddress(), _PASSWORD, query);

		Assert.assertEquals(
			StringBundler.concat(
				query, " must be denied for a user who is neither a company ",
				"administrator nor an analytics administrator"),
			"Forbidden",
			JSONUtil.getValueAsString(
				jsonObject, "JSONArray/errors", "Object/0",
				"JSONObject/extensions", "Object/code"));
	}

	private void _assertGraphQLReadsAreAllowed(
			String emailAddress, String password, String query)
		throws Exception {

		JSONObject jsonObject = _invokeGraphQL(emailAddress, password, query);

		Assert.assertFalse(jsonObject.has("errors"));
	}

	private void _assertRESTForbidden(
			HttpInvoker.HttpMethod httpMethod, String path, String body)
		throws Exception {

		HttpInvoker.HttpResponse httpResponse = _invokeREST(
			body, _user.getEmailAddress(), httpMethod, path, _PASSWORD);

		Assert.assertEquals(
			StringBundler.concat(
				httpMethod, " ", path,
				" must be denied for a user who is neither a company ",
				"administrator nor an analytics administrator"),
			403, httpResponse.getStatusCode());
	}

	private void _assertRESTReadsAreAllowed(
			String emailAddress, String password, String path)
		throws Exception {

		HttpInvoker.HttpResponse httpResponse = _invokeREST(
			null, emailAddress, HttpInvoker.HttpMethod.GET, path, password);

		Assert.assertEquals(
			StringBundler.concat(
				"GET ", path, " must stay readable by ", emailAddress),
			200, httpResponse.getStatusCode());
	}

	private JSONObject _invokeGraphQL(
			String login, String password, String query)
		throws Exception {

		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		JSONObject jsonObject = JSONUtil.put("query", query);

		httpInvoker.body(jsonObject.toString(), "application/json");

		httpInvoker.httpMethod(HttpInvoker.HttpMethod.POST);
		httpInvoker.path(
			StringBundler.concat(
				"http://", _company.getVirtualHostname(), ":",
				PortalUtil.getPortalServerPort(false), "/o/graphql"));
		httpInvoker.userNameAndPassword(login + ":" + password);

		HttpInvoker.HttpResponse httpResponse = httpInvoker.invoke();

		return JSONFactoryUtil.createJSONObject(httpResponse.getContent());
	}

	private HttpInvoker.HttpResponse _invokeREST(
			String body, String login, HttpInvoker.HttpMethod httpMethod,
			String path, String password)
		throws Exception {

		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		if (body != null) {
			httpInvoker.body(body, "application/json");
		}

		httpInvoker.httpMethod(httpMethod);
		httpInvoker.path(
			StringBundler.concat(
				"http://", _company.getVirtualHostname(), ":",
				PortalUtil.getPortalServerPort(false),
				"/o/analytics-settings-rest/v1.0", path));
		httpInvoker.userNameAndPassword(login + ":" + password);

		return httpInvoker.invoke();
	}

	private static final String _PASSWORD = "test";

	private User _analyticsAdminUser;
	private Company _company;
	private User _companyAdminUser;
	private Group _group;
	private User _user;

}