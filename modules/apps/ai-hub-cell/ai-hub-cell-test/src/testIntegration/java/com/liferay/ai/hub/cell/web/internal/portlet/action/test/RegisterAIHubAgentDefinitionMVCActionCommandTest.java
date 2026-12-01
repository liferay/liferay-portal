/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.web.internal.portlet.action.test;

import com.liferay.ai.hub.cell.client.AIHubCellClient;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.exception.NoSuchModelException;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserConstants;
import com.liferay.portal.kernel.portlet.PortletConfigFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockPortletSession;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.users.admin.constants.UsersAdminPortletKeys;

import java.util.List;
import java.util.Objects;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Stefano Motta
 */
@FeatureFlags(
	featureFlags = {@FeatureFlag("LPD-62272"), @FeatureFlag("LPD-108682")}
)
@RunWith(Arquillian.class)
public class RegisterAIHubAgentDefinitionMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_autoCloseable = ReflectionTestUtil.setFieldValueWithAutoCloseable(
			_mvcActionCommand, "_aiHubCellClient", _getAIHubCellClient());
		_externalReferenceCode = RandomTestUtil.randomString();
		_name = RandomTestUtil.randomString();
	}

	@After
	public void tearDown() throws Exception {
		_autoCloseable.close();
	}

	@Test
	public void testProcessAction() throws Exception {
		_mvcActionCommand.processAction(
			_getMockLiferayPortletActionRequest(
				_externalReferenceCode, TestPropsValues.getUser()),
			new MockLiferayPortletActionResponse());

		User user = _userLocalService.fetchUserByExternalReferenceCode(
			"AI_HUB_AGENT_DEFINITION_" + _externalReferenceCode,
			TestPropsValues.getCompanyId());

		Assert.assertEquals(_name, user.getFirstName());
		Assert.assertEquals("Service Account", user.getLastName());
		Assert.assertEquals(UserConstants.TYPE_SERVICE_ACCOUNT, user.getType());
		Assert.assertTrue(user.isEmailAddressVerified());

		MockLiferayPortletActionResponse mockLiferayPortletActionResponse =
			new MockLiferayPortletActionResponse();

		_mvcActionCommand.processAction(
			_getMockLiferayPortletActionRequest(
				_externalReferenceCode, TestPropsValues.getUser()),
			mockLiferayPortletActionResponse);

		Assert.assertEquals(
			user,
			_userLocalService.fetchUserByExternalReferenceCode(
				"AI_HUB_AGENT_DEFINITION_" + _externalReferenceCode,
				TestPropsValues.getCompanyId()));

		MockHttpServletResponse mockHttpServletResponse =
			(MockHttpServletResponse)
				mockLiferayPortletActionResponse.getHttpServletResponse();

		Assert.assertEquals(
			JSONUtil.put(
				"errorMessage", "This agent is already registered."
			).toString(),
			mockHttpServletResponse.getContentAsString());

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.ai.hub.cell.web.internal.portlet.action." +
					"RegisterAIHubAgentDefinitionMVCActionCommand",
				LoggerTestUtil.ERROR)) {

			String externalReferenceCode = RandomTestUtil.randomString();

			_mvcActionCommand.processAction(
				_getMockLiferayPortletActionRequest(
					externalReferenceCode, TestPropsValues.getUser()),
				new MockLiferayPortletActionResponse());

			Assert.assertNull(
				_userLocalService.fetchUserByExternalReferenceCode(
					"AI_HUB_AGENT_DEFINITION_" + externalReferenceCode,
					TestPropsValues.getCompanyId()));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(externalReferenceCode, logEntry.getMessage());

			_externalReferenceCode = RandomTestUtil.randomString();

			_mvcActionCommand.processAction(
				_getMockLiferayPortletActionRequest(
					_externalReferenceCode, UserTestUtil.addUser()),
				new MockLiferayPortletActionResponse());

			Assert.assertNull(
				_userLocalService.fetchUserByExternalReferenceCode(
					"AI_HUB_AGENT_DEFINITION_" + _externalReferenceCode,
					TestPropsValues.getCompanyId()));

			logEntry = logEntries.get(1);

			Assert.assertTrue(
				logEntry.getThrowable() instanceof
					PrincipalException.MustHavePermission);

			try (SafeCloseable safeCloseable =
					FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
						false, "LPD-62272")) {

				_mvcActionCommand.processAction(
					_getMockLiferayPortletActionRequest(
						_externalReferenceCode, TestPropsValues.getUser()),
					new MockLiferayPortletActionResponse());
			}

			Assert.assertNull(
				_userLocalService.fetchUserByExternalReferenceCode(
					"AI_HUB_AGENT_DEFINITION_" + _externalReferenceCode,
					TestPropsValues.getCompanyId()));

			logEntry = logEntries.get(2);

			Assert.assertEquals(
				"AI Hub agent definition registration is not available",
				logEntry.getMessage());

			try (SafeCloseable safeCloseable =
					FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
						false, "LPD-108682")) {

				_mvcActionCommand.processAction(
					_getMockLiferayPortletActionRequest(
						_externalReferenceCode, TestPropsValues.getUser()),
					new MockLiferayPortletActionResponse());
			}

			Assert.assertNull(
				_userLocalService.fetchUserByExternalReferenceCode(
					"AI_HUB_AGENT_DEFINITION_" + _externalReferenceCode,
					TestPropsValues.getCompanyId()));

			logEntry = logEntries.get(3);

			Assert.assertEquals(
				"AI Hub agent definition registration is not available",
				logEntry.getMessage());

			try (AutoCloseable autoCloseable =
					ReflectionTestUtil.setFieldValueWithAutoCloseable(
						_mvcActionCommand, "_aiHubCellClient",
						ProxyUtil.newProxyInstance(
							AIHubCellClient.class.getClassLoader(),
							new Class<?>[] {AIHubCellClient.class},
							(proxy, method, args) -> false))) {

				_mvcActionCommand.processAction(
					_getMockLiferayPortletActionRequest(
						_externalReferenceCode, TestPropsValues.getUser()),
					new MockLiferayPortletActionResponse());
			}

			Assert.assertNull(
				_userLocalService.fetchUserByExternalReferenceCode(
					"AI_HUB_AGENT_DEFINITION_" + _externalReferenceCode,
					TestPropsValues.getCompanyId()));

			logEntry = logEntries.get(4);

			Assert.assertEquals(
				"AI Hub agent definition registration is not available",
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 5, logEntries.size());
		}
	}

	private AIHubCellClient _getAIHubCellClient() {
		return (AIHubCellClient)ProxyUtil.newProxyInstance(
			AIHubCellClient.class.getClassLoader(),
			new Class<?>[] {AIHubCellClient.class},
			(proxy, method, args) -> {
				if (Objects.equals(method.getName(), "isAIHubCellConfigured")) {
					return true;
				}

				if (Objects.equals(
						method.getName(),
						"getAIHubAgentDefinitionJSONObject") &&
					Objects.equals(args[1], _externalReferenceCode)) {

					return JSONUtil.put(
						"externalReferenceCode", _externalReferenceCode
					).put(
						"title", _name
					);
				}

				throw new NoSuchModelException(String.valueOf(args[1]));
			});
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
			String externalReferenceCode, User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG,
			PortletConfigFactoryUtil.create(
				_portletLocalService.getPortletById(
					UsersAdminPortletKeys.SERVICE_ACCOUNTS),
				null));
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.PORTLET_ID, UsersAdminPortletKeys.SERVICE_ACCOUNTS);

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLanguageId(LocaleUtil.toLanguageId(LocaleUtil.US));
		themeDisplay.setLocale(LocaleUtil.US);
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setUser(user);

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletActionRequest.setParameter(
			"agentDefinitionExternalReferenceCode", externalReferenceCode);
		mockLiferayPortletActionRequest.setPortletSession(
			new MockPortletSession());

		return mockLiferayPortletActionRequest;
	}

	private AutoCloseable _autoCloseable;

	@Inject
	private CompanyLocalService _companyLocalService;

	private String _externalReferenceCode;

	@Inject(
		filter = "mvc.command.name=/ai_hub_cell/register_ai_hub_agent_definition"
	)
	private MVCActionCommand _mvcActionCommand;

	private String _name;

	@Inject
	private PortletLocalService _portletLocalService;

	@Inject
	private UserLocalService _userLocalService;

}