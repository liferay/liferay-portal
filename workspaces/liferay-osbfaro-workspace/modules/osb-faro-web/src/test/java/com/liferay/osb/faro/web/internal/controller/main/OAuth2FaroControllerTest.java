/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.controller.main;

import com.liferay.expando.kernel.model.ExpandoBridge;
import com.liferay.oauth.client.LocalOAuthClient;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.model.OAuth2Authorization;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.oauth2.provider.service.OAuth2AuthorizationLocalService;
import com.liferay.osb.faro.web.internal.application.ApiApplication;
import com.liferay.osb.faro.web.internal.model.display.main.TokenDisplay;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextFactory;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Eudaldo Alonso
 */
public class OAuth2FaroControllerTest {

	@Before
	public void setUp() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());

		ReflectionTestUtil.setFieldValue(
			_oAuth2FaroController, "_jsonFactory", new JSONFactoryImpl());
		ReflectionTestUtil.setFieldValue(
			_oAuth2FaroController, "_localOAuthClient", _localOAuthClient);
		ReflectionTestUtil.setFieldValue(
			_oAuth2FaroController, "_oAuth2ApplicationLocalService",
			_oAuth2ApplicationLocalService);
		ReflectionTestUtil.setFieldValue(
			_oAuth2FaroController, "_oAuth2AuthorizationLocalService",
			_oAuth2AuthorizationLocalService);

		_setUpPermissionChecker();
	}

	@Test
	public void testNewToken() throws Exception {
		_testNewTokenWithDefaultScopes();
		_testNewTokenWithImportedAccountsType();
		_testNewTokenWithImportedAccountsTypeAndExistingToken();
		_testNewTokenWithTypeScopes();

		Mockito.when(
			_localOAuthClient.requestTokens(_mockOAuth2Application(), 100L)
		).thenReturn(
			"{\"access_token\": \"" + _ACCESS_TOKEN + "\"}"
		);

		OAuth2Authorization oAuth2Authorization = _mockOAuth2Authorization();

		Mockito.when(
			_oAuth2AuthorizationLocalService.
				fetchOAuth2AuthorizationByAccessTokenContent(_ACCESS_TOKEN)
		).thenReturn(
			oAuth2Authorization
		);

		TokenDisplay tokenDisplay = _oAuth2FaroController.newToken(
			1, null, "demandbase", null);

		Assert.assertEquals(_ACCESS_TOKEN, tokenDisplay.getToken());
	}

	@Test
	public void testNewTokenSetsAccessTokenContent() throws Exception {
		OAuth2Authorization oAuth2Authorization = _mockOAuth2Authorization();

		Mockito.when(
			_localOAuthClient.requestTokens(_mockOAuth2Application(), 100L)
		).thenReturn(
			"{\"access_token\": \"" + _ACCESS_TOKEN + "\"}"
		);

		Mockito.when(
			_oAuth2AuthorizationLocalService.
				fetchOAuth2AuthorizationByAccessTokenContent(_ACCESS_TOKEN)
		).thenReturn(
			oAuth2Authorization
		);

		_oAuth2FaroController.newToken(1, null, "demandbase", null);

		ArgumentCaptor<String> argumentCaptor = ArgumentCaptor.forClass(
			String.class);

		Mockito.verify(
			oAuth2Authorization
		).setAccessTokenContent(
			argumentCaptor.capture()
		);

		String accessTokenContent = argumentCaptor.getValue();

		Assert.assertNotEquals(_ACCESS_TOKEN, accessTokenContent);
		Assert.assertTrue(
			accessTokenContent, accessTokenContent.matches("[0-9a-f]+"));
	}

	@Test
	public void testNewTokenSetsAccessTokenExpirationDate() throws Exception {
		OAuth2Authorization oAuth2Authorization = _mockOAuth2Authorization();

		Mockito.when(
			_localOAuthClient.requestTokens(_mockOAuth2Application(), 100L)
		).thenReturn(
			"{\"access_token\": \"" + _ACCESS_TOKEN + "\"}"
		);

		Mockito.when(
			_oAuth2AuthorizationLocalService.
				fetchOAuth2AuthorizationByAccessTokenContent(_ACCESS_TOKEN)
		).thenReturn(
			oAuth2Authorization
		);

		_oAuth2FaroController.newToken(1, 2592000L, "demandbase", null);

		Mockito.verify(
			oAuth2Authorization
		).setAccessTokenExpirationDate(
			new Date(_ACCESS_TOKEN_CREATE_TIME + (2592000L * 1000))
		);

		Mockito.verify(
			_oAuth2AuthorizationLocalService
		).updateOAuth2Authorization(
			oAuth2Authorization
		);
	}

	@Test
	public void testNewTokenSetsRefreshTokenExpirationDate() throws Exception {
		OAuth2Authorization oAuth2Authorization = _mockOAuth2Authorization();

		Mockito.when(
			oAuth2Authorization.getRefreshTokenCreateDate()
		).thenReturn(
			new Date(_ACCESS_TOKEN_CREATE_TIME)
		);

		Mockito.when(
			_localOAuthClient.requestTokens(_mockOAuth2Application(), 100L)
		).thenReturn(
			"{\"access_token\": \"" + _ACCESS_TOKEN + "\"}"
		);

		Mockito.when(
			_oAuth2AuthorizationLocalService.
				fetchOAuth2AuthorizationByAccessTokenContent(_ACCESS_TOKEN)
		).thenReturn(
			oAuth2Authorization
		);

		_oAuth2FaroController.newToken(1, 2592000L, "demandbase", null);

		Mockito.verify(
			oAuth2Authorization
		).setRefreshTokenExpirationDate(
			new Date(_ACCESS_TOKEN_CREATE_TIME + (2592000L * 1000))
		);
	}

	@Test(expected = PortalException.class)
	public void testNewTokenWhenAccessTokenIsNotCreated() throws Exception {
		Mockito.when(
			_localOAuthClient.requestTokens(_mockOAuth2Application(), 100L)
		).thenReturn(
			null
		);

		_oAuth2FaroController.newToken(1, null, "demandbase", null);
	}

	@Test(expected = PortalException.class)
	public void testNewTokenWhenOAuth2AuthorizationIsNotFound()
		throws Exception {

		Mockito.when(
			_localOAuthClient.requestTokens(_mockOAuth2Application(), 100L)
		).thenReturn(
			"{\"access_token\": \"" + _ACCESS_TOKEN + "\"}"
		);

		Mockito.when(
			_oAuth2AuthorizationLocalService.
				fetchOAuth2AuthorizationByAccessTokenContent(_ACCESS_TOKEN)
		).thenReturn(
			null
		);

		_oAuth2FaroController.newToken(1, null, "demandbase", null);
	}

	@Test
	public void testRevokeToken() throws Exception {
		OAuth2Authorization oAuth2Authorization = Mockito.mock(
			OAuth2Authorization.class);

		Mockito.when(
			_oAuth2AuthorizationLocalService.
				fetchOAuth2AuthorizationByAccessTokenContent(_ACCESS_TOKEN)
		).thenReturn(
			oAuth2Authorization
		);

		_oAuth2FaroController.revokeToken(1, _ACCESS_TOKEN);

		Mockito.verify(
			_oAuth2AuthorizationLocalService
		).deleteOAuth2Authorization(
			oAuth2Authorization
		);
	}

	@Test(expected = IllegalArgumentException.class)
	public void testRevokeTokenWhenTokenIsNotFound() throws Exception {
		_oAuth2FaroController.revokeToken(1, "nonexistent");
	}

	private OAuth2Application _mockOAuth2Application() {
		OAuth2Application oAuth2Application = Mockito.mock(
			OAuth2Application.class);

		Mockito.when(
			_oAuth2ApplicationLocalService.fetchOAuth2Application(
				Mockito.anyLong(), Mockito.eq("DEMANDBASE"))
		).thenReturn(
			oAuth2Application
		);

		Mockito.when(
			oAuth2Application.getClientCredentialUserId()
		).thenReturn(
			100L
		);

		return oAuth2Application;
	}

	private OAuth2Authorization _mockOAuth2Authorization() {
		OAuth2Authorization oAuth2Authorization = Mockito.mock(
			OAuth2Authorization.class);

		Mockito.when(
			oAuth2Authorization.getAccessTokenContent()
		).thenReturn(
			_ACCESS_TOKEN
		);

		Mockito.when(
			oAuth2Authorization.getAccessTokenCreateDate()
		).thenReturn(
			new Date(_ACCESS_TOKEN_CREATE_TIME)
		);

		Mockito.when(
			oAuth2Authorization.getAccessTokenExpirationDate()
		).thenReturn(
			new Date(_ACCESS_TOKEN_CREATE_TIME)
		);

		Mockito.when(
			oAuth2Authorization.getCreateDate()
		).thenReturn(
			new Date(_ACCESS_TOKEN_CREATE_TIME)
		);

		Mockito.when(
			oAuth2Authorization.getExpandoBridge()
		).thenReturn(
			Mockito.mock(ExpandoBridge.class)
		);

		Mockito.when(
			_oAuth2AuthorizationLocalService.updateOAuth2Authorization(
				oAuth2Authorization)
		).thenReturn(
			oAuth2Authorization
		);

		return oAuth2Authorization;
	}

	private TokenDisplay _newToken(String type) throws Exception {
		try (MockedStatic<ServiceContextFactory>
				serviceContextFactoryMockedStatic = Mockito.mockStatic(
					ServiceContextFactory.class)) {

			serviceContextFactoryMockedStatic.when(
				() -> ServiceContextFactory.getInstance(
					Mockito.anyString(), Mockito.any(HttpServletRequest.class))
			).thenReturn(
				new ServiceContext()
			);

			return _oAuth2FaroController.newToken(
				RandomTestUtil.randomLong(), null, type, null);
		}
	}

	private void _setUpAddOAuth2Application() throws Exception {
		OAuth2Application oAuth2Application = Mockito.mock(
			OAuth2Application.class);

		long clientCredentialUserId = RandomTestUtil.randomLong();

		Mockito.when(
			oAuth2Application.getClientCredentialUserId()
		).thenReturn(
			clientCredentialUserId
		);

		Mockito.when(
			_oAuth2ApplicationLocalService.addOAuth2Application(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.any(),
				Mockito.anyList(), Mockito.anyString(), Mockito.anyLong(),
				Mockito.any(), Mockito.anyInt(), Mockito.anyString(),
				Mockito.anyString(), Mockito.anyList(), Mockito.anyString(),
				Mockito.anyLong(), Mockito.anyString(), Mockito.anyString(),
				Mockito.anyString(), Mockito.anyList(), Mockito.anyBoolean(),
				Mockito.anyList(), Mockito.anyBoolean(), Mockito.any())
		).thenReturn(
			oAuth2Application
		);

		Mockito.when(
			_localOAuthClient.requestTokens(
				oAuth2Application, clientCredentialUserId)
		).thenReturn(
			JSONUtil.put(
				"access_token", _ACCESS_TOKEN
			).toString()
		);

		OAuth2Authorization oAuth2Authorization = _mockOAuth2Authorization();

		Mockito.when(
			_oAuth2AuthorizationLocalService.
				fetchOAuth2AuthorizationByAccessTokenContent(_ACCESS_TOKEN)
		).thenReturn(
			oAuth2Authorization
		);
	}

	private void _setUpPermissionChecker() {
		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		Mockito.when(
			permissionChecker.getUser()
		).thenReturn(
			_user
		);

		PermissionThreadLocal.setPermissionChecker(permissionChecker);
	}

	private void _testNewTokenWithDefaultScopes() throws Exception {
		String emailAddress = RandomTestUtil.randomString();

		Mockito.when(
			_user.getEmailAddress()
		).thenReturn(
			emailAddress
		);

		_setUpAddOAuth2Application();

		TokenDisplay tokenDisplay = _newToken(null);

		Assert.assertEquals(_ACCESS_TOKEN, tokenDisplay.getToken());

		_verifyAddOAuth2Application(
			emailAddress,
			Arrays.asList(
				ApiApplication.OAuth2ScopeAliases.RECOMMENDATIONS_EVERYTHING,
				ApiApplication.OAuth2ScopeAliases.REPORTS_EVERYTHING));
	}

	private void _testNewTokenWithImportedAccountsType() throws Exception {
		_setUpAddOAuth2Application();

		TokenDisplay tokenDisplay = _newToken("imported_accounts");

		Assert.assertEquals(_ACCESS_TOKEN, tokenDisplay.getToken());

		_verifyAddOAuth2Application(
			"IMPORTED_ACCOUNTS",
			Arrays.asList(
				ApiApplication.OAuth2ScopeAliases.IMPORTEDACCOUNTS_WRITE));
	}

	private void _testNewTokenWithImportedAccountsTypeAndExistingToken()
		throws Exception {

		OAuth2Application oAuth2Application = Mockito.mock(
			OAuth2Application.class);

		OAuth2Authorization oAuth2Authorization = _mockOAuth2Authorization();

		ExpandoBridge expandoBridge = oAuth2Authorization.getExpandoBridge();

		long groupId = RandomTestUtil.randomLong();

		Mockito.when(
			expandoBridge.getAttribute("groupId", false)
		).thenReturn(
			groupId
		);

		Mockito.when(
			expandoBridge.getAttribute("type", false)
		).thenReturn(
			"imported_accounts"
		);

		long oAuth2ApplicationId = RandomTestUtil.randomLong();

		Mockito.when(
			_oAuth2AuthorizationLocalService.getOAuth2Authorizations(
				Mockito.eq(oAuth2ApplicationId), Mockito.eq(QueryUtil.ALL_POS),
				Mockito.eq(QueryUtil.ALL_POS), Mockito.isNull())
		).thenReturn(
			Collections.singletonList(oAuth2Authorization)
		);

		Mockito.when(
			oAuth2Application.getOAuth2ApplicationId()
		).thenReturn(
			oAuth2ApplicationId
		);

		Mockito.when(
			_oAuth2ApplicationLocalService.fetchOAuth2Application(
				Mockito.anyLong(), Mockito.eq("IMPORTED_ACCOUNTS"))
		).thenReturn(
			oAuth2Application
		);

		Mockito.clearInvocations(_localOAuthClient);

		TokenDisplay tokenDisplay = _oAuth2FaroController.newToken(
			groupId, null, "imported_accounts", null);

		Assert.assertEquals(_ACCESS_TOKEN, tokenDisplay.getToken());

		Mockito.verifyNoInteractions(_localOAuthClient);
	}

	private void _testNewTokenWithTypeScopes() throws Exception {
		_setUpAddOAuth2Application();

		TokenDisplay tokenDisplay = _newToken("demandbase");

		Assert.assertEquals(_ACCESS_TOKEN, tokenDisplay.getToken());

		_verifyAddOAuth2Application(
			"DEMANDBASE",
			Arrays.asList(ApiApplication.OAuth2ScopeAliases.ACCOUNTS_WRITE));
	}

	private void _verifyAddOAuth2Application(
			String clientId, List<String> scopeAliasesList)
		throws Exception {

		Mockito.verify(
			_oAuth2ApplicationLocalService
		).addOAuth2Application(
			Mockito.anyLong(), Mockito.anyLong(), Mockito.any(),
			Mockito.anyList(), Mockito.anyString(), Mockito.anyLong(),
			Mockito.eq(clientId), Mockito.anyInt(), Mockito.anyString(),
			Mockito.anyString(), Mockito.anyList(), Mockito.anyString(),
			Mockito.anyLong(), Mockito.anyString(), Mockito.anyString(),
			Mockito.anyString(), Mockito.anyList(), Mockito.anyBoolean(),
			Mockito.eq(scopeAliasesList), Mockito.anyBoolean(), Mockito.any()
		);
	}

	private static final String _ACCESS_TOKEN = RandomTestUtil.randomString();

	private static final long _ACCESS_TOKEN_CREATE_TIME = 1000000000000L;

	private final LocalOAuthClient _localOAuthClient = Mockito.mock(
		LocalOAuthClient.class);
	private final OAuth2ApplicationLocalService _oAuth2ApplicationLocalService =
		Mockito.mock(OAuth2ApplicationLocalService.class);
	private final OAuth2AuthorizationLocalService
		_oAuth2AuthorizationLocalService = Mockito.mock(
			OAuth2AuthorizationLocalService.class);
	private final OAuth2FaroController _oAuth2FaroController =
		new OAuth2FaroController();
	private final User _user = Mockito.mock(User.class);

}