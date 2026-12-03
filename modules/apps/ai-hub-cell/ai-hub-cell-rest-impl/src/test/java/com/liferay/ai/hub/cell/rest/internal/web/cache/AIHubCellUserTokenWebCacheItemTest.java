/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.rest.internal.web.cache;

import com.liferay.oauth.client.LocalOAuthClient;
import com.liferay.oauth2.provider.constants.OAuth2AuthorizationConstants;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.model.OAuth2Authorization;
import com.liferay.oauth2.provider.service.OAuth2AuthorizationLocalService;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.webcache.WebCacheItem;
import com.liferay.portal.kernel.webcache.WebCachePoolUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Joao Victor
 */
public class AIHubCellUserTokenWebCacheItemTest {

	@ClassRule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_webCachePoolUtilMockedStatic = Mockito.mockStatic(
			WebCachePoolUtil.class);
	}

	@After
	public void tearDown() {
		_webCachePoolUtilMockedStatic.close();
	}

	@Test
	public void testGet() throws Exception {
		ArgumentCaptor<String> argumentCaptor = ArgumentCaptor.forClass(
			String.class);

		_webCachePoolUtilMockedStatic.when(
			() -> WebCachePoolUtil.get(
				argumentCaptor.capture(), Mockito.any(WebCacheItem.class))
		).thenReturn(
			_createAccessToken(System.currentTimeMillis() + Time.HOUR)
		);

		List<String> audiencesList = Collections.singletonList(
			RandomTestUtil.randomString());
		LocalOAuthClient localOAuthClient = Mockito.mock(
			LocalOAuthClient.class);

		OAuth2AuthorizationLocalService oAuth2AuthorizationLocalService =
			Mockito.mock(OAuth2AuthorizationLocalService.class);

		OAuth2Authorization oAuth2Authorization = Mockito.mock(
			OAuth2Authorization.class);

		Mockito.when(
			oAuth2AuthorizationLocalService.
				fetchOAuth2AuthorizationByAccessTokenContent(
					Mockito.anyString())
		).thenReturn(
			oAuth2Authorization
		);

		long userId = RandomTestUtil.randomLong();

		AIHubCellUserTokenWebCacheItem.get(
			Arrays.asList(audiencesList.get(0), RandomTestUtil.randomString()),
			localOAuthClient, _createOAuth2Application(1),
			oAuth2AuthorizationLocalService, userId);
		AIHubCellUserTokenWebCacheItem.get(
			audiencesList, localOAuthClient, _createOAuth2Application(1),
			oAuth2AuthorizationLocalService, userId);
		AIHubCellUserTokenWebCacheItem.get(
			audiencesList, localOAuthClient, _createOAuth2Application(1),
			oAuth2AuthorizationLocalService, userId);
		AIHubCellUserTokenWebCacheItem.get(
			audiencesList, localOAuthClient, _createOAuth2Application(2),
			oAuth2AuthorizationLocalService, userId);

		List<String> keys = argumentCaptor.getAllValues();

		Assert.assertNotEquals(keys.get(0), keys.get(1));
		Assert.assertEquals(keys.get(1), keys.get(2));
		Assert.assertNotEquals(keys.get(1), keys.get(3));
		Assert.assertEquals(keys.toString(), 4, keys.size());

		_webCachePoolUtilMockedStatic.verify(
			() -> WebCachePoolUtil.remove(Mockito.anyString()),
			Mockito.never());

		Mockito.when(
			oAuth2Authorization.getAccessTokenContent()
		).thenReturn(
			OAuth2AuthorizationConstants.ACCESS_TOKEN_CONTENT_EXPIRED_TOKEN
		);

		_testGetWithRevokedUserToken(null);
		_testGetWithRevokedUserToken(oAuth2Authorization);
	}

	private String _createAccessToken(long expirationTime) throws Exception {
		SignedJWT signedJWT = new SignedJWT(
			new JWSHeader(JWSAlgorithm.HS256),
			new JWTClaimsSet.Builder(
			).expirationTime(
				new Date(expirationTime)
			).build());

		signedJWT.sign(new MACSigner(new byte[32]));

		return signedJWT.serialize();
	}

	private OAuth2Application _createOAuth2Application(
		long oAuth2ApplicationScopeAliasesId) {

		OAuth2Application oAuth2Application = Mockito.mock(
			OAuth2Application.class);

		Mockito.when(
			oAuth2Application.getOAuth2ApplicationScopeAliasesId()
		).thenReturn(
			oAuth2ApplicationScopeAliasesId
		);

		return oAuth2Application;
	}

	private void _testGetWithRevokedUserToken(
			OAuth2Authorization oAuth2Authorization)
		throws Exception {

		_webCachePoolUtilMockedStatic.clearInvocations();

		String accessToken = _createAccessToken(
			System.currentTimeMillis() + (2 * Time.HOUR));
		String revokedAccessToken = _createAccessToken(
			System.currentTimeMillis() + Time.HOUR);

		_webCachePoolUtilMockedStatic.when(
			() -> WebCachePoolUtil.get(
				Mockito.anyString(), Mockito.any(WebCacheItem.class))
		).thenReturn(
			revokedAccessToken, accessToken
		);

		OAuth2AuthorizationLocalService oAuth2AuthorizationLocalService =
			Mockito.mock(OAuth2AuthorizationLocalService.class);

		Mockito.when(
			oAuth2AuthorizationLocalService.
				fetchOAuth2AuthorizationByAccessTokenContent(revokedAccessToken)
		).thenReturn(
			oAuth2Authorization
		);

		Assert.assertEquals(
			accessToken,
			AIHubCellUserTokenWebCacheItem.get(
				Collections.singletonList(RandomTestUtil.randomString()),
				Mockito.mock(LocalOAuthClient.class),
				_createOAuth2Application(1), oAuth2AuthorizationLocalService,
				RandomTestUtil.randomLong()));

		_webCachePoolUtilMockedStatic.verify(
			() -> WebCachePoolUtil.remove(Mockito.anyString()));
	}

	private MockedStatic<WebCachePoolUtil> _webCachePoolUtilMockedStatic;

}