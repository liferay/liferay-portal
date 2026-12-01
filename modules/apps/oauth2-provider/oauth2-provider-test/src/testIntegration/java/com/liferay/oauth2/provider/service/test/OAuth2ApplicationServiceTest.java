/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth2.provider.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.oauth2.provider.constants.GrantType;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.oauth2.provider.service.OAuth2ApplicationService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ListUtil;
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
public class OAuth2ApplicationServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testGetOAuth2Application() throws Exception {
		String clientSecret = RandomTestUtil.randomString();
		User user = TestPropsValues.getUser();

		OAuth2Application oAuth2Application =
			_oAuth2ApplicationLocalService.addOAuth2Application(
				user.getCompanyId(), user.getUserId(), user.getFullName(),
				ListUtil.fromArray(GrantType.CLIENT_CREDENTIALS),
				"client_secret_post", user.getUserId(), null, 0, clientSecret,
				null, null, null, 0, null, RandomTestUtil.randomString(), null,
				null, false, null, false, new ServiceContext());

		OAuth2Application serviceOAuth2Application =
			_oAuth2ApplicationService.getOAuth2Application(
				oAuth2Application.getOAuth2ApplicationId());

		Assert.assertEquals(
			clientSecret, serviceOAuth2Application.getClientSecret());

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			serviceOAuth2Application =
				_oAuth2ApplicationService.getOAuth2Application(
					oAuth2Application.getOAuth2ApplicationId());

			Assert.assertEquals(
				StringPool.BLANK, serviceOAuth2Application.getClientSecret());
		}

		oAuth2Application = _oAuth2ApplicationLocalService.getOAuth2Application(
			oAuth2Application.getOAuth2ApplicationId());

		Assert.assertEquals(clientSecret, oAuth2Application.getClientSecret());

		_oAuth2ApplicationLocalService.deleteOAuth2Application(
			oAuth2Application);
	}

	@Inject
	private OAuth2ApplicationLocalService _oAuth2ApplicationLocalService;

	@Inject
	private OAuth2ApplicationService _oAuth2ApplicationService;

}