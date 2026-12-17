/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth.client.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.oauth.client.LocalOAuthClient;
import com.liferay.oauth2.provider.constants.GrantType;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.model.OAuth2Authorization;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.oauth2.provider.service.OAuth2AuthorizationLocalService;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Arthur Chan
 */
@RunWith(Arquillian.class)
public class LocalOAuthClientTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void test() throws Exception {
		User user = UserTestUtil.getAdminUser(TestPropsValues.getCompanyId());

		OAuth2Application oAuth2Application =
			_oAuth2ApplicationLocalService.addOAuth2Application(
				user.getCompanyId(), user.getUserId(), user.getLogin(),
				Arrays.asList(GrantType.RESOURCE_OWNER_PASSWORD),
				"client_secret_post", user.getUserId(), "testClient", 0,
				"testClientSecret", "test oauth client",
				Collections.singletonList("token.introspection"),
				"http://client/homepage", 0, null, "test application",
				"http://client/privacypolicy",
				Collections.singletonList("http://client/redirect"), false,
				Collections.singletonList("everything"), false,
				new ServiceContext());

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			_localOAuthClient.requestTokens(
				oAuth2Application, user.getUserId()));

		Assert.assertTrue(
			Validator.isNotNull(jsonObject.getString("access_token")));
		_assertAudiencesList(
			Collections.singletonList("http://client/homepage"), jsonObject);

		List<String> audiencesList = Arrays.asList(
			"http://client/homepage", "http://client/o/mcp");

		_assertAudiencesList(
			audiencesList,
			JSONFactoryUtil.createJSONObject(
				_localOAuthClient.requestTokens(
					audiencesList, oAuth2Application, user.getUserId())));

		_oAuth2ApplicationLocalService.deleteOAuth2Application(
			oAuth2Application);
	}

	private void _assertAudiencesList(
			List<String> expectedAudiencesList, JSONObject jsonObject)
		throws Exception {

		OAuth2Authorization oAuth2Authorization =
			_oAuth2AuthorizationLocalService.
				getOAuth2AuthorizationByAccessTokenContent(
					jsonObject.getString("access_token"));

		Assert.assertEquals(
			expectedAudiencesList, oAuth2Authorization.getAudiencesList());
	}

	@Inject
	private LocalOAuthClient _localOAuthClient;

	@Inject
	private OAuth2ApplicationLocalService _oAuth2ApplicationLocalService;

	@Inject
	private OAuth2AuthorizationLocalService _oAuth2AuthorizationLocalService;

}