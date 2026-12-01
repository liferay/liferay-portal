/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth2.provider.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.oauth2.provider.constants.ClientProfile;
import com.liferay.oauth2.provider.constants.GrantType;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.servlet.SessionMessages;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Christopher Kian
 */
@RunWith(Arquillian.class)
public class UpdateOAuth2ApplicationMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testProcessAction() throws Exception {
		_testProcessAction();
		_testProcessActionWhenClientSecretIsBlank();
		_testProcessActionWhenFIPSIsEnabled();
	}

	private OAuth2Application _addOAuth2Application() throws Exception {
		User user = TestPropsValues.getUser();

		return _oAuth2ApplicationLocalService.addOAuth2Application(
			user.getCompanyId(), user.getUserId(), user.getFullName(),
			ListUtil.fromArray(GrantType.CLIENT_CREDENTIALS),
			"client_secret_post", user.getUserId(), null,
			ClientProfile.HEADLESS_SERVER.id(), RandomTestUtil.randomString(14),
			null, null, null, 0, null, RandomTestUtil.randomString(), null,
			null, false, null, false, new ServiceContext());
	}

	private MockLiferayPortletActionRequest _processAction(
			String clientSecret, OAuth2Application oAuth2Application)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter(
			"clientAuthenticationMethod",
			oAuth2Application.getClientAuthenticationMethod());
		mockLiferayPortletActionRequest.addParameter(
			"clientId", oAuth2Application.getClientId());
		mockLiferayPortletActionRequest.addParameter(
			"clientProfile",
			String.valueOf(oAuth2Application.getClientProfile()));
		mockLiferayPortletActionRequest.addParameter(
			"clientSecret", clientSecret);
		mockLiferayPortletActionRequest.addParameter(
			"grant-" + GrantType.CLIENT_CREDENTIALS.name(),
			Boolean.TRUE.toString());
		mockLiferayPortletActionRequest.addParameter(
			"name", oAuth2Application.getName());
		mockLiferayPortletActionRequest.addParameter(
			"oAuth2ApplicationId",
			String.valueOf(oAuth2Application.getOAuth2ApplicationId()));

		ThemeDisplay themeDisplay = new ThemeDisplay();

		User user = TestPropsValues.getUser();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setUser(user);

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		_mvcActionCommand.processAction(
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());

		Assert.assertTrue(
			SessionErrors.isEmpty(mockLiferayPortletActionRequest));

		return mockLiferayPortletActionRequest;
	}

	private void _testProcessAction() throws Exception {
		OAuth2Application oAuth2Application = _addOAuth2Application();

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_processAction(RandomTestUtil.randomString(), oAuth2Application);

		Assert.assertNull(
			SessionMessages.get(
				mockLiferayPortletActionRequest, "clientSecret"));

		_oAuth2ApplicationLocalService.deleteOAuth2Application(
			oAuth2Application.getOAuth2ApplicationId());
	}

	private void _testProcessActionWhenClientSecretIsBlank() throws Exception {
		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			OAuth2Application oAuth2Application = _addOAuth2Application();

			String originalClientSecret = oAuth2Application.getClientSecret();

			MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
				_processAction(StringPool.BLANK, oAuth2Application);

			Assert.assertNull(
				SessionMessages.get(
					mockLiferayPortletActionRequest, "clientSecret"));

			oAuth2Application =
				_oAuth2ApplicationLocalService.getOAuth2Application(
					oAuth2Application.getOAuth2ApplicationId());

			Assert.assertEquals(
				originalClientSecret, oAuth2Application.getClientSecret());

			_oAuth2ApplicationLocalService.deleteOAuth2Application(
				oAuth2Application);
		}
	}

	private void _testProcessActionWhenFIPSIsEnabled() throws Exception {
		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			OAuth2Application oAuth2Application = _addOAuth2Application();

			String originalClientSecret = oAuth2Application.getClientSecret();

			String clientSecret = RandomTestUtil.randomString(14);

			MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
				_processAction(clientSecret, oAuth2Application);

			Assert.assertEquals(
				clientSecret,
				SessionMessages.get(
					mockLiferayPortletActionRequest, "clientSecret"));

			oAuth2Application =
				_oAuth2ApplicationLocalService.getOAuth2Application(
					oAuth2Application.getOAuth2ApplicationId());

			Assert.assertNotEquals(
				originalClientSecret, oAuth2Application.getClientSecret());

			_oAuth2ApplicationLocalService.deleteOAuth2Application(
				oAuth2Application);
		}
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject(
		filter = "mvc.command.name=/oauth2_provider/update_oauth2_application",
		type = MVCActionCommand.class
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private OAuth2ApplicationLocalService _oAuth2ApplicationLocalService;

}