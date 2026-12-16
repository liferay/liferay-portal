/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth2.provider.client.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.url.provider.DLFileVersionURLProvider;
import com.liferay.oauth2.provider.constants.GrantType;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.model.OAuth2Authorization;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.oauth2.provider.service.OAuth2ScopeGrantLocalService;
import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.image.ImageToolUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileVersion;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.Invocation;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;

import java.awt.image.BufferedImage;

import java.net.URI;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.BundleActivator;
import org.osgi.framework.ServiceRegistration;

import org.skyscreamer.jsonassert.JSONAssert;

/**
 * @author Stian Sigvartsen
 */
@RunWith(Arquillian.class)
public class SecurityTest extends BaseClientTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testEscapeOAuth2ApplicationName() {
		_assertInjectedScriptIsEscaped(
			_getAuthorizationPageBodyString(
				webTarget -> webTarget.queryParam(
					"client_id", _CLIENT_ID_UNESCAPED_NAME
				).queryParam(
					"response_type", "code"
				)));
	}

	@Test
	public void testEscapeOAuth2ApplicationThumbnailURL() throws Exception {
		_assertThumbnailURLIsEscaped(
			_getAuthorizationPageBodyString(
				webTarget -> webTarget.queryParam(
					"client_id", _CLIENT_ID_THUMBNAIL_URL
				).queryParam(
					"response_type", "code"
				)));
		_assertThumbnailURLIsEscaped(_getConnectedApplicationPageBodyString());
	}

	@Test
	public void testEscapeOAuth2ScopeDescription() throws Exception {
		_assertInjectedScriptIsEscaped(_getAssignScopesPageBodyString());
		_assertInjectedScriptIsEscaped(
			_getAuthorizationPageBodyString(
				webTarget -> webTarget.queryParam(
					"client_id", _CLIENT_ID_UNESCAPED_SCOPE
				).queryParam(
					"response_type", "code"
				).queryParam(
					"scope", "Liferay.Captcha.REST.everything.read"
				)));
	}

	@Test
	public void testGetApplication() throws Exception {
		_testGetApplication(
			_CLIENT_ID_CLIENT_CREDENTIALS,
			getAuthenticatedCookie(
				_user.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD,
				null),
			_EXTERNAL_REFERENCE_CODE_CLIENT_CREDENTIALS);
		_testGetApplication(
			_CLIENT_ID_CODE_PKCE_1, null, _EXTERNAL_REFERENCE_CODE_CODE_PKCE);
		_testGetApplication(
			_CLIENT_ID_CODE_PKCE_2, null, _generatedExternalReferenceCode);

		Response response1 = _getApplicationResponse(
			_EXTERNAL_REFERENCE_CODE_CLIENT_CREDENTIALS, null);
		Response response2 = _getApplicationResponse(
			RandomTestUtil.randomString(), null);

		Assert.assertEquals(400, getStatus(response1));
		Assert.assertEquals(
			getBodyAsString(response2), getBodyAsString(response1));
		Assert.assertEquals(getStatus(response2), getStatus(response1));
	}

	@Test
	public void testGuestOwnerCreateTokenPermission() {
		Assert.assertEquals(
			"invalid_grant",
			getToken(
				_CLIENT_ID_DEFAULT_USER, null,
				this::getClientCredentialsResponse, this::parseError));
	}

	/**
	 * OAUTH2-96
	 */
	@Test
	public void testPreventCSRF() {
		String authorizationCode = parseAuthorizationCodeString(
			getCodeResponse(
				_user.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD,
				null,
				getCodeFunction(
					webTarget -> webTarget.queryParam(
						"client_id", _CLIENT_ID_CODE_PKCE_1
					).queryParam(
						"code_challenge", "correctCodeChallenge"
					).queryParam(
						"response_type", "code"
					))));

		Assert.assertNotNull(authorizationCode);

		Assert.assertEquals(
			"invalid_grant",
			getToken(
				_CLIENT_ID_CODE_PKCE_1, null,
				getExchangeAuthorizationCodePKCEBiFunction(
					authorizationCode, "wrongCodeVerifier", null),
				this::parseError));

		String state = "csrf_token";

		Assert.assertEquals(
			state,
			parseStateString(
				getCodeResponse(
					_user.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD,
					null,
					getCodeFunction(
						webTarget -> webTarget.queryParam(
							"client_id", _CLIENT_ID_CODE
						).queryParam(
							"response_type", "code"
						).queryParam(
							"state", state
						)))));
	}

	/**
	 * OAUTH2-96
	 */
	@Ignore
	@Test
	public void testPreventCSRFUsingMandatoryStateParam() {
		Assert.assertEquals(
			"invalid_request",
			parseErrorParameter(
				getCodeResponse(
					_user.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD,
					null,
					getCodeFunction(
						webTarget -> webTarget.queryParam(
							"client_id", _CLIENT_ID_CODE
						).queryParam(
							"response_type", "code"
						)))));
	}

	/**
	 * OAUTH2-99
	 */
	@Test
	public void testPreventClickJacking() {
		Assert.assertEquals(
			"SAMEORIGIN",
			parseXFrameOptionsHeader(
				getCodeResponse(
					_user.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD,
					null,
					getCodeFunction(
						webTarget -> webTarget.queryParam(
							"client_id", _CLIENT_ID_CODE
						).queryParam(
							"response_type", "code"
						)))));
	}

	/**
	 * OAUTH2-97
	 */
	@Test
	public void testPreventOpenRedirect() throws Exception {
		Response response = getCodeResponse(
			_user.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD, null,
			getCodeFunction(
				webTarget -> webTarget.queryParam(
					"client_id", _CLIENT_ID_CODE
				).queryParam(
					"redirect_uri",
					"http://invalid:" + PortalUtil.getPortalServerPort(false)
				).queryParam(
					"response_type", "code"
				)));

		Assert.assertEquals(400, getStatus(response));

		JSONAssert.assertEquals(
			JSONUtil.put(
				"error", "invalid_request"
			).put(
				"error_description", "Client Redirect Uri is invalid"
			).toString(),
			getBodyAsString(response), true);

		_testPreventOpenRedirectReplyTo();
	}

	@Test
	public void testRedirectUriMustMatch() {
		String authorizationCode = parseAuthorizationCodeString(
			getCodeResponse(
				_user.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD,
				null,
				getCodeFunction(
					webTarget -> webTarget.queryParam(
						"client_id", _CLIENT_ID_CODE
					).queryParam(
						"redirect_uri",
						"http://redirecturi:" +
							PortalUtil.getPortalServerPort(false)
					).queryParam(
						"response_type", "code"
					))));

		Assert.assertNotNull(authorizationCode);

		Assert.assertEquals(
			"invalid_grant",
			getToken(
				_CLIENT_ID_CODE, null,
				getExchangeAuthorizationCodeBiFunction(
					authorizationCode,
					"http://invalid:" + PortalUtil.getPortalServerPort(false)),
				this::parseError));
	}

	@Test
	public void testUnregisteredClientIdIsRejected() {
		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.oauth2.provider.rest.internal.endpoint.liferay." +
					"LiferayOAuthDataProvider",
				LoggerTestUtil.WARN)) {

			_testUnregisteredClientIdIsRejected(getIntrospectWebTarget());
			_testUnregisteredClientIdIsRejected(getTokenWebTarget());
		}
	}

	protected String getBodyAsString(Response response) {
		return response.readEntity(String.class);
	}

	@Override
	protected BundleActivator getBundleActivator() {
		return new SecurityTestPreparatorBundleActivator();
	}

	protected int getStatus(Response response) {
		return response.getStatus();
	}

	protected String parseStateString(Response response) {
		URI uri = response.getLocation();

		if (uri == null) {
			throw new IllegalArgumentException(
				"Authorization service response missing \"Location\" header " +
					"from which state is extracted");
		}

		Map<String, String[]> parameterMap = HttpComponentsUtil.getParameterMap(
			uri.getQuery());

		if (!parameterMap.containsKey("state")) {
			return null;
		}

		return parameterMap.get("state")[0];
	}

	protected String parseXFrameOptionsHeader(Response response) {
		return response.getHeaderString("x-frame-options");
	}

	private void _assertInjectedScriptIsEscaped(String bodyString) {
		Assert.assertFalse(bodyString.contains(_INJECTED_SCRIPT));
		Assert.assertTrue(
			bodyString.contains(HtmlUtil.escape(_INJECTED_SCRIPT)));
	}

	private void _assertThumbnailURLIsEscaped(String bodyString) {
		Assert.assertTrue(
			bodyString.contains(
				"src=\"http://localhost/documents/1/2/icon.png?version=1.0" +
					"&amp;t=1&amp;imageThumbnail=1&#39;\""));
	}

	private Response _getApplicationResponse(
		String externalReferenceCode, Cookie cookie) {

		Invocation.Builder invocationBuilder = getOAuth2WebTarget(
		).path(
			"application"
		).queryParam(
			"externalReferenceCode", externalReferenceCode
		).request();

		if (cookie != null) {
			invocationBuilder = invocationBuilder.cookie(cookie);
		}

		return invocationBuilder.get();
	}

	private String _getAssignScopesPageBodyString() throws Exception {
		URI uri = new URI(
			PortalUtil.getControlPanelFullURL(
				TestPropsValues.getGroupId(), _PORTLET_ID_OAUTH2_ADMIN,
				HashMapBuilder.put(
					"_" + _PORTLET_ID_OAUTH2_ADMIN + "_mvcRenderCommandName",
					new String[] {"/oauth2_provider/assign_scopes"}
				).put(
					"_" + _PORTLET_ID_OAUTH2_ADMIN + "_navigation",
					new String[] {"assign_scopes"}
				).put(
					"_" + _PORTLET_ID_OAUTH2_ADMIN + "_oAuth2ApplicationId",
					new String[] {
						String.valueOf(_regularUserOAuth2ApplicationId)
					}
				).build()));

		return _getPageBodyString(
			getAuthenticatedInvocationBuilderFunction(
				_regularUser.getEmailAddress(), _PASSWORD, null),
			uri);
	}

	private String _getAuthorizationPageBodyString(
		Function<WebTarget, WebTarget> authorizeRequestFunction) {

		Function<WebTarget, Invocation.Builder> invocationBuilderFunction =
			getAuthenticatedInvocationBuilderFunction(
				_user.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD,
				null);

		return _getPageBodyString(
			invocationBuilderFunction,
			_getAuthorizationPageURI(
				authorizeRequestFunction, invocationBuilderFunction));
	}

	private URI _getAuthorizationPageURI(
		Function<WebTarget, WebTarget> authorizeRequestFunction,
		Function<WebTarget, Invocation.Builder> invocationBuilderFunction) {

		Function<Function<WebTarget, Invocation.Builder>, Response>
			codeFunction = getCodeFunction(authorizeRequestFunction, true);

		Response response = codeFunction.apply(invocationBuilderFunction);

		URI uri = response.getLocation();

		if (uri == null) {
			throw new IllegalArgumentException(
				"Authorization service response missing \"Location\" header " +
					"from which the authorization page URL is extracted");
		}

		return uri;
	}

	private String _getConnectedApplicationPageBodyString() throws Exception {
		URI uri = new URI(
			PortalUtil.getControlPanelFullURL(
				TestPropsValues.getGroupId(),
				_PORTLET_ID_OAUTH2_CONNECTED_APPLICATIONS,
				HashMapBuilder.put(
					"_" + _PORTLET_ID_OAUTH2_CONNECTED_APPLICATIONS +
						"_mvcRenderCommandName",
					new String[] {
						"/oauth2_provider/view_connected_applications"
					}
				).put(
					"_" + _PORTLET_ID_OAUTH2_CONNECTED_APPLICATIONS +
						"_oAuth2ApplicationId",
					new String[] {String.valueOf(_oAuth2ApplicationId)}
				).put(
					"_" + _PORTLET_ID_OAUTH2_CONNECTED_APPLICATIONS +
						"_oAuth2AuthorizationId",
					new String[] {String.valueOf(_oAuth2AuthorizationId)}
				).build()));

		return _getPageBodyString(
			getAuthenticatedInvocationBuilderFunction(
				_user.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD,
				null),
			uri);
	}

	private String _getFormAction(
			URI authorizationPageURI,
			Function<WebTarget, Invocation.Builder> invocationBuilderFunction,
			String replyTo)
		throws Exception {

		Matcher matcher = _formActionPattern.matcher(
			_getPageBodyString(
				invocationBuilderFunction,
				new URI(
					HttpComponentsUtil.setParameter(
						authorizationPageURI.toString(), "oauth2_reply_to",
						replyTo))));

		Assert.assertTrue(matcher.find());

		return matcher.group(1);
	}

	private String _getPageBodyString(
		Function<WebTarget, Invocation.Builder> invocationBuilderFunction,
		URI uri) {

		WebTarget portalWebTarget = getWebTarget();

		Response response = _getPageResponse(
			invocationBuilderFunction, portalWebTarget, uri);

		int count = 0;

		while ((count < 3) &&
			   (Response.Status.Family.familyOf(getStatus(response)) ==
				   Response.Status.Family.REDIRECTION)) {

			URI location = response.getLocation();

			if (location == null) {
				break;
			}

			response = _getPageResponse(
				invocationBuilderFunction, portalWebTarget, location);

			count++;
		}

		Assert.assertEquals(200, getStatus(response));

		return getBodyAsString(response);
	}

	private Response _getPageResponse(
		Function<WebTarget, Invocation.Builder> invocationBuilderFunction,
		WebTarget portalWebTarget, URI uri) {

		WebTarget webTarget = portalWebTarget.path(uri.getPath());

		Map<String, String[]> parameterMap = HttpComponentsUtil.getParameterMap(
			uri.getRawQuery());

		for (Map.Entry<String, String[]> entry : parameterMap.entrySet()) {
			webTarget = webTarget.queryParam(
				entry.getKey(), (Object[])entry.getValue());
		}

		Invocation.Builder invocationBuilder = invocationBuilderFunction.apply(
			webTarget);

		return invocationBuilder.get();
	}

	private Response _getPublicClientResponse(
		String clientId, WebTarget webTarget) {

		MultivaluedMap<String, String> formData = new MultivaluedHashMap<>();

		formData.add("client_id", clientId);
		formData.add("grant_type", "client_credentials");

		return webTarget.request(
		).post(
			Entity.form(formData)
		);
	}

	private void _testGetApplication(
			String clientId, Cookie cookie, String externalReferenceCode)
		throws Exception {

		Response response = _getApplicationResponse(
			externalReferenceCode, cookie);

		Assert.assertEquals(200, getStatus(response));

		JSONAssert.assertEquals(
			JSONUtil.put(
				"client_id", clientId
			).put(
				"homePageURL",
				"http://localhost:" + PortalUtil.getPortalServerPort(false)
			).toString(),
			getBodyAsString(response), true);
	}

	private void _testPreventOpenRedirectReplyTo() throws Exception {
		Function<WebTarget, Invocation.Builder> invocationBuilderFunction =
			getAuthenticatedInvocationBuilderFunction(
				_user.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD,
				null);

		URI authorizationPageURI = _getAuthorizationPageURI(
			webTarget -> webTarget.queryParam(
				"client_id", _CLIENT_ID_CODE
			).queryParam(
				"response_type", "code"
			),
			invocationBuilderFunction);

		WebTarget authorizeDecisionWebTarget = getAuthorizeDecisionWebTarget();

		URI authorizeDecisionURI = authorizeDecisionWebTarget.getUri();

		Assert.assertEquals(
			authorizeDecisionURI.toString(),
			_getFormAction(
				authorizationPageURI, invocationBuilderFunction,
				authorizeDecisionURI.toString()));

		WebTarget portalWebTarget = getWebTarget();

		URI portalURI = portalWebTarget.getUri();

		Assert.assertEquals(
			StringPool.BLANK,
			_getFormAction(
				authorizationPageURI, invocationBuilderFunction,
				portalURI + ".example.invalid"));
		Assert.assertEquals(
			StringPool.BLANK,
			_getFormAction(
				authorizationPageURI, invocationBuilderFunction,
				portalURI + "@example.invalid"));
	}

	private void _testUnregisteredClientIdIsRejected(WebTarget webTarget) {
		Response response1 = _getPublicClientResponse(
			_CLIENT_ID_CLIENT_CREDENTIALS, webTarget);
		Response response2 = _getPublicClientResponse(
			RandomTestUtil.randomString(), webTarget);

		Assert.assertEquals(401, getStatus(response1));
		Assert.assertEquals(401, getStatus(response2));
		Assert.assertEquals(
			getBodyAsString(response1), getBodyAsString(response2));
	}

	private static final String _CLIENT_ID_CLIENT_CREDENTIALS =
		RandomTestUtil.randomString();

	private static final String _CLIENT_ID_CODE = RandomTestUtil.randomString();

	private static final String _CLIENT_ID_CODE_PKCE_1 =
		RandomTestUtil.randomString();

	private static final String _CLIENT_ID_CODE_PKCE_2 =
		RandomTestUtil.randomString();

	private static final String _CLIENT_ID_DEFAULT_USER =
		RandomTestUtil.randomString();

	private static final String _CLIENT_ID_THUMBNAIL_URL =
		RandomTestUtil.randomString();

	private static final String _CLIENT_ID_UNESCAPED_NAME =
		RandomTestUtil.randomString();

	private static final String _CLIENT_ID_UNESCAPED_SCOPE =
		RandomTestUtil.randomString();

	private static final String _EXTERNAL_REFERENCE_CODE_CLIENT_CREDENTIALS =
		RandomTestUtil.randomString();

	private static final String _EXTERNAL_REFERENCE_CODE_CODE_PKCE =
		RandomTestUtil.randomString();

	private static final String _INJECTED_SCRIPT = "<script>alert(1)</script>";

	private static final String _PASSWORD = RandomTestUtil.randomString();

	private static final String _PORTLET_ID_OAUTH2_ADMIN =
		"com_liferay_oauth2_provider_web_internal_portlet_OAuth2AdminPortlet";

	private static final String _PORTLET_ID_OAUTH2_CONNECTED_APPLICATIONS =
		"com_liferay_oauth2_provider_web_internal_portlet_" +
			"OAuth2ConnectedApplicationsPortlet";

	private static final Pattern _formActionPattern = Pattern.compile(
		"<form action=\"([^\"]*)\"[^>]*?OAuth2AuthorizePortlet_fm\"");

	private String _generatedExternalReferenceCode;
	private long _oAuth2ApplicationId;

	@Inject
	private OAuth2ApplicationLocalService _oAuth2ApplicationLocalService;

	private long _oAuth2AuthorizationId;

	@Inject
	private OAuth2ScopeGrantLocalService _oAuth2ScopeGrantLocalService;

	private User _regularUser;
	private long _regularUserOAuth2ApplicationId;
	private User _user;

	private class SecurityTestPreparatorBundleActivator
		extends BaseTestPreparatorBundleActivator {

		@Override
		protected void prepareTest() throws Exception {
			long companyId = TestPropsValues.getCompanyId();

			_user = UserTestUtil.getAdminUser(companyId);

			boolean agreedToTermsOfUse = _user.isAgreedToTermsOfUse();
			String reminderQueryAnswer = _user.getReminderQueryAnswer();
			String reminderQueryQuestion = _user.getReminderQueryQuestion();

			autoCloseables.add(
				() -> {
					User user = UserLocalServiceUtil.getUser(_user.getUserId());

					user.setReminderQueryQuestion(reminderQueryQuestion);
					user.setReminderQueryAnswer(reminderQueryAnswer);
					user.setAgreedToTermsOfUse(agreedToTermsOfUse);

					UserLocalServiceUtil.updateUser(user);
				});

			_user.setReminderQueryQuestion(RandomTestUtil.randomString());
			_user.setReminderQueryAnswer(RandomTestUtil.randomString());
			_user.setAgreedToTermsOfUse(true);

			_user = UserLocalServiceUtil.updateUser(_user);

			_oAuth2ApplicationLocalService.updateExternalReferenceCode(
				createOAuth2Application(
					companyId, _user, _CLIENT_ID_CLIENT_CREDENTIALS),
				_EXTERNAL_REFERENCE_CODE_CLIENT_CREDENTIALS);

			createOAuth2Application(
				companyId, _user, _CLIENT_ID_CODE,
				Collections.singletonList(GrantType.AUTHORIZATION_CODE),
				Collections.singletonList("everything"));

			_oAuth2ApplicationLocalService.updateExternalReferenceCode(
				createOAuth2ApplicationWithNone(
					companyId, _user, _CLIENT_ID_CODE_PKCE_1,
					Collections.singletonList(
						GrantType.AUTHORIZATION_CODE_PKCE),
					Collections.singletonList(
						"http://redirecturi:" +
							PortalUtil.getPortalServerPort(false)),
					false, Collections.singletonList("everything"), false),
				_EXTERNAL_REFERENCE_CODE_CODE_PKCE);

			OAuth2Application oAuth2Application1 =
				createOAuth2ApplicationWithNone(
					companyId, _user, _CLIENT_ID_CODE_PKCE_2,
					Collections.singletonList(
						GrantType.AUTHORIZATION_CODE_PKCE),
					Collections.singletonList(
						"http://redirecturi:" +
							PortalUtil.getPortalServerPort(false)),
					false, Collections.singletonList("everything"), false);

			_generatedExternalReferenceCode =
				oAuth2Application1.getExternalReferenceCode();

			Company company = CompanyLocalServiceUtil.getCompany(companyId);

			createOAuth2Application(
				companyId, company.getGuestUser(), _CLIENT_ID_DEFAULT_USER);

			_createRegularUserOAuth2Application(company);

			_createThumbnailURLOAuth2Application(companyId);

			createOAuth2Application(
				companyId, _user, _CLIENT_ID_UNESCAPED_NAME,
				Collections.singletonList(GrantType.AUTHORIZATION_CODE),
				_INJECTED_SCRIPT, Collections.singletonList("everything"));

			OAuth2Application oAuth2Application2 = createOAuth2Application(
				companyId, _user, _CLIENT_ID_UNESCAPED_SCOPE,
				Collections.singletonList(GrantType.AUTHORIZATION_CODE),
				Collections.singletonList(
					"Liferay.Captcha.REST.everything.read"));

			_oAuth2ScopeGrantLocalService.createOAuth2ScopeGrant(
				companyId,
				oAuth2Application2.getOAuth2ApplicationScopeAliasesId(),
				"Liferay.Captcha.REST", "com.liferay.captcha.rest.impl", "GET",
				Collections.singletonList(
					"Liferay.Captcha.REST.everything.read"));

			registerScopeDescriptor(
				(scope, locale) -> _INJECTED_SCRIPT,
				HashMapDictionaryBuilder.<String, Object>put(
					"osgi.jaxrs.name", "Liferay.Captcha.REST"
				).put(
					"service.ranking", Integer.MAX_VALUE
				).build());
		}

		private void _createRegularUserOAuth2Application(Company company)
			throws Exception {

			Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

			autoCloseables.add(
				() -> RoleLocalServiceUtil.deleteRole(role.getRoleId()));

			RoleTestUtil.addResourcePermission(
				role, _PORTLET_ID_OAUTH2_ADMIN, ResourceConstants.SCOPE_COMPANY,
				String.valueOf(company.getCompanyId()),
				ActionKeys.ACCESS_IN_CONTROL_PANEL);

			User user = UserTestUtil.addUser(company, _PASSWORD);

			autoCloseables.add(
				() -> UserLocalServiceUtil.deleteUser(user.getUserId()));

			user.setReminderQueryQuestion(RandomTestUtil.randomString());
			user.setReminderQueryAnswer(RandomTestUtil.randomString());
			user.setAgreedToTermsOfUse(true);

			_regularUser = UserLocalServiceUtil.updateUser(user);

			UserLocalServiceUtil.addRoleUser(role.getRoleId(), _regularUser);

			OAuth2Application oAuth2Application = createOAuth2Application(
				company.getCompanyId(), _regularUser,
				RandomTestUtil.randomString());

			_regularUserOAuth2ApplicationId =
				oAuth2Application.getOAuth2ApplicationId();
		}

		private void _createThumbnailURLOAuth2Application(long companyId)
			throws Exception {

			OAuth2Application oAuth2Application = createOAuth2Application(
				companyId, _user, _CLIENT_ID_THUMBNAIL_URL,
				Collections.singletonList(GrantType.AUTHORIZATION_CODE),
				Collections.singletonList("everything"));

			_oAuth2ApplicationLocalService.updateIcon(
				oAuth2Application.getOAuth2ApplicationId(),
				new UnsyncByteArrayInputStream(
					ImageToolUtil.getBytes(
						new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB),
						"png")));

			ServiceRegistration<DLFileVersionURLProvider> serviceRegistration =
				bundleContext.registerService(
					DLFileVersionURLProvider.class,
					new DLFileVersionURLProvider() {

						@Override
						public List<Type> getTypes() {
							return Collections.singletonList(Type.THUMBNAIL);
						}

						@Override
						public String getURL(
							FileVersion fileVersion,
							ThemeDisplay themeDisplay) {

							return "http://localhost/documents/1/2/icon.png?" +
								"version=1.0&t=1&imageThumbnail=1'";
						}

					},
					HashMapDictionaryBuilder.<String, Object>put(
						"service.ranking", Integer.MAX_VALUE
					).build());

			autoCloseables.add(serviceRegistration::unregister);

			OAuth2Authorization oAuth2Authorization = addOAuth2Authorization(
				companyId, _user, oAuth2Application,
				RandomTestUtil.randomString(), new Date(),
				new Date(System.currentTimeMillis() + Time.HOUR));

			_oAuth2ApplicationId = oAuth2Application.getOAuth2ApplicationId();
			_oAuth2AuthorizationId =
				oAuth2Authorization.getOAuth2AuthorizationId();
		}

	}

}