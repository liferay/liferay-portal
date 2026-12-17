/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.rest.internal.authorization;

import com.liferay.ai.hub.cell.configuration.AIHubCellConfiguration;
import com.liferay.ai.hub.cell.rest.internal.web.cache.AIHubCellAccessTokenWebCacheItem;
import com.liferay.ai.hub.cell.rest.internal.web.cache.AIHubCellUserTokenWebCacheItem;
import com.liferay.oauth.client.LocalOAuthClient;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.oauth2.provider.service.OAuth2ApplicationScopeAliasesLocalService;
import com.liferay.oauth2.provider.service.OAuth2AuthorizationLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.VirtualHost;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.VirtualHostLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Rafael Uen
 */
public class AIHubCellAuthorizationTokenProviderImplTest {

	@ClassRule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_aiHubCellConfiguration.serviceURL()
		).thenReturn(
			_SERVICE_URL
		);

		CompanyLocalService companyLocalService = Mockito.mock(
			CompanyLocalService.class);

		Mockito.when(
			companyLocalService.getCompany(_COMPANY_ID)
		).thenReturn(
			_company
		);

		Mockito.when(
			_company.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			_company.getVirtualHostname()
		).thenReturn(
			_VIRTUAL_HOSTNAME
		);

		ConfigurationProvider configurationProvider = Mockito.mock(
			ConfigurationProvider.class);

		Mockito.when(
			configurationProvider.getCompanyConfiguration(
				AIHubCellConfiguration.class, _COMPANY_ID)
		).thenReturn(
			_aiHubCellConfiguration
		);

		OAuth2ApplicationLocalService oAuth2ApplicationLocalService =
			Mockito.mock(OAuth2ApplicationLocalService.class);

		Mockito.when(
			oAuth2ApplicationLocalService.
				getOAuth2ApplicationByExternalReferenceCode(
					"AI-HUB-CELL", _COMPANY_ID)
		).thenReturn(
			_oAuth2Application
		);

		Mockito.when(
			_oAuth2Application.getHomePageURL()
		).thenReturn(
			_HOME_PAGE_URL
		);

		Mockito.when(
			_oAuth2Application.getOAuth2ApplicationScopeAliasesId()
		).thenReturn(
			_SCOPE_ALIASES_ID
		);

		OAuth2ApplicationScopeAliasesLocalService
			oAuth2ApplicationScopeAliasesLocalService = Mockito.mock(
				OAuth2ApplicationScopeAliasesLocalService.class);

		Mockito.when(
			oAuth2ApplicationScopeAliasesLocalService.getScopeAliasesList(
				_SCOPE_ALIASES_ID)
		).thenReturn(
			_scopeAliases
		);

		Mockito.when(
			_portal.getPathContext()
		).thenReturn(
			StringPool.BLANK
		);

		Mockito.when(
			_portal.getPortalServerPort(false)
		).thenReturn(
			_PORTAL_SERVER_PORT
		);

		Mockito.when(
			_portal.getPortalServerPort(true)
		).thenReturn(
			_PORTAL_SERVER_PORT_SECURE
		);

		Mockito.when(
			_portal.getPortalURL(_VIRTUAL_HOSTNAME, _PORTAL_SERVER_PORT, false)
		).thenReturn(
			_PORTAL_URL
		);

		Mockito.when(
			_portal.getPortalURL(
				_VIRTUAL_HOSTNAME, _PORTAL_SERVER_PORT_SECURE, true)
		).thenReturn(
			_PORTAL_URL_SECURE
		);

		ReflectionTestUtil.setFieldValue(
			_aiHubCellAuthorizationTokenProviderImpl, "_companyLocalService",
			companyLocalService);
		ReflectionTestUtil.setFieldValue(
			_aiHubCellAuthorizationTokenProviderImpl, "_configurationProvider",
			configurationProvider);
		ReflectionTestUtil.setFieldValue(
			_aiHubCellAuthorizationTokenProviderImpl, "_localOAuthClient",
			_localOAuthClient);
		ReflectionTestUtil.setFieldValue(
			_aiHubCellAuthorizationTokenProviderImpl,
			"_oAuth2ApplicationLocalService", oAuth2ApplicationLocalService);
		ReflectionTestUtil.setFieldValue(
			_aiHubCellAuthorizationTokenProviderImpl,
			"_oAuth2ApplicationScopeAliasesLocalService",
			oAuth2ApplicationScopeAliasesLocalService);
		ReflectionTestUtil.setFieldValue(
			_aiHubCellAuthorizationTokenProviderImpl,
			"_oAuth2AuthorizationLocalService",
			_oAuth2AuthorizationLocalService);
		ReflectionTestUtil.setFieldValue(
			_aiHubCellAuthorizationTokenProviderImpl, "_portal", _portal);
		ReflectionTestUtil.setFieldValue(
			_aiHubCellAuthorizationTokenProviderImpl,
			"_virtualHostLocalService", _virtualHostLocalService);
	}

	@After
	public void tearDown() {
		_featureFlagManagerUtilMockedStatic.close();
	}

	@Test
	public void testGetAuthorizationTokenJSONObject() throws Exception {
		_featureFlagManagerUtilMockedStatic.when(
			() -> FeatureFlagManagerUtil.isEnabled(_COMPANY_ID, "LPD-63311")
		).thenReturn(
			true
		);

		String accessToken = RandomTestUtil.randomString();
		String scope = RandomTestUtil.randomString();
		String userToken = RandomTestUtil.randomString();

		try (MockedStatic<AIHubCellAccessTokenWebCacheItem>
				aiHubCellAccessTokenWebCacheItemMockedStatic =
					Mockito.mockStatic(AIHubCellAccessTokenWebCacheItem.class);
			MockedStatic<AIHubCellUserTokenWebCacheItem>
				aiHubCellUserTokenWebCacheItemMockedStatic = Mockito.mockStatic(
					AIHubCellUserTokenWebCacheItem.class)) {

			aiHubCellAccessTokenWebCacheItemMockedStatic.when(
				() -> AIHubCellAccessTokenWebCacheItem.get(
					_aiHubCellConfiguration, _COMPANY_ID)
			).thenReturn(
				JSONUtil.put(
					"access_token", accessToken
				).put(
					"scope", scope
				)
			);

			aiHubCellUserTokenWebCacheItemMockedStatic.when(
				() -> AIHubCellUserTokenWebCacheItem.get(
					Collections.singletonList(_HOME_PAGE_URL),
					_localOAuthClient, _oAuth2Application,
					_oAuth2AuthorizationLocalService, _USER_ID)
			).thenReturn(
				userToken
			);

			JSONObject jsonObject =
				_aiHubCellAuthorizationTokenProviderImpl.
					getAuthorizationTokenJSONObject(_COMPANY_ID, _USER_ID);

			Assert.assertEquals(
				accessToken, jsonObject.getString("accessToken"));
			Assert.assertEquals(scope, jsonObject.getString("scope"));
			Assert.assertEquals(
				_SERVICE_URL, jsonObject.getString("serviceURL"));
			Assert.assertEquals(userToken, jsonObject.getString("userToken"));
		}
	}

	@Test
	public void testGetAuthorizationTokenJSONObjectForAnotherHost()
		throws Exception {

		String serviceURL = StringBundler.concat(
			"http://", RandomTestUtil.randomString(), ".", _VIRTUAL_HOSTNAME);

		Mockito.when(
			_aiHubCellConfiguration.serviceURL()
		).thenReturn(
			serviceURL
		);

		String accessToken = RandomTestUtil.randomString();
		String scope = RandomTestUtil.randomString();
		String userToken = RandomTestUtil.randomString();

		try (MockedStatic<AIHubCellAccessTokenWebCacheItem>
				aiHubCellAccessTokenWebCacheItemMockedStatic =
					Mockito.mockStatic(AIHubCellAccessTokenWebCacheItem.class);
			MockedStatic<AIHubCellUserTokenWebCacheItem>
				aiHubCellUserTokenWebCacheItemMockedStatic = Mockito.mockStatic(
					AIHubCellUserTokenWebCacheItem.class)) {

			aiHubCellAccessTokenWebCacheItemMockedStatic.when(
				() -> AIHubCellAccessTokenWebCacheItem.get(
					_aiHubCellConfiguration, _COMPANY_ID)
			).thenReturn(
				JSONUtil.put(
					"access_token", accessToken
				).put(
					"scope", scope
				)
			);

			aiHubCellUserTokenWebCacheItemMockedStatic.when(
				() -> AIHubCellUserTokenWebCacheItem.get(
					Collections.singletonList(_HOME_PAGE_URL),
					_localOAuthClient, _oAuth2Application,
					_oAuth2AuthorizationLocalService, _USER_ID)
			).thenReturn(
				userToken
			);

			JSONObject jsonObject =
				_aiHubCellAuthorizationTokenProviderImpl.
					getAuthorizationTokenJSONObject(_COMPANY_ID, _USER_ID);

			Assert.assertEquals(
				accessToken, jsonObject.getString("accessToken"));
			Assert.assertEquals(scope, jsonObject.getString("scope"));
			Assert.assertEquals(serviceURL, jsonObject.getString("serviceURL"));
			Assert.assertEquals(userToken, jsonObject.getString("userToken"));
		}
	}

	@Test
	public void testGetAuthorizationTokenJSONObjectForLocalHost()
		throws Exception {

		String serviceURL = StringBundler.concat(
			"http://", StringUtil.toUpperCase(_VIRTUAL_HOSTNAME), ":",
			RandomTestUtil.randomInt());

		Mockito.when(
			_aiHubCellConfiguration.serviceURL()
		).thenReturn(
			serviceURL
		);

		String userToken = RandomTestUtil.randomString();

		try (MockedStatic<AIHubCellAccessTokenWebCacheItem>
				aiHubCellAccessTokenWebCacheItemMockedStatic =
					Mockito.mockStatic(AIHubCellAccessTokenWebCacheItem.class);
			MockedStatic<AIHubCellUserTokenWebCacheItem>
				aiHubCellUserTokenWebCacheItemMockedStatic = Mockito.mockStatic(
					AIHubCellUserTokenWebCacheItem.class)) {

			aiHubCellUserTokenWebCacheItemMockedStatic.when(
				() -> AIHubCellUserTokenWebCacheItem.get(
					Collections.singletonList(_HOME_PAGE_URL),
					_localOAuthClient, _oAuth2Application,
					_oAuth2AuthorizationLocalService, _USER_ID)
			).thenReturn(
				userToken
			);

			JSONObject jsonObject =
				_aiHubCellAuthorizationTokenProviderImpl.
					getAuthorizationTokenJSONObject(_COMPANY_ID, _USER_ID);

			Assert.assertEquals(userToken, jsonObject.getString("accessToken"));
			Assert.assertEquals(
				StringUtil.merge(_scopeAliases, StringPool.SPACE),
				jsonObject.getString("scope"));
			Assert.assertEquals(serviceURL, jsonObject.getString("serviceURL"));
			Assert.assertEquals(userToken, jsonObject.getString("userToken"));

			aiHubCellAccessTokenWebCacheItemMockedStatic.verifyNoInteractions();
		}
	}

	@Test(expected = PortalException.class)
	public void testGetAuthorizationTokenJSONObjectForLocalHostWhenUserTokenIsMissing()
		throws Exception {

		Mockito.when(
			_aiHubCellConfiguration.serviceURL()
		).thenReturn(
			StringBundler.concat(
				"http://", _VIRTUAL_HOSTNAME, ":", RandomTestUtil.randomInt())
		);

		try (MockedStatic<AIHubCellUserTokenWebCacheItem>
				aiHubCellUserTokenWebCacheItemMockedStatic = Mockito.mockStatic(
					AIHubCellUserTokenWebCacheItem.class)) {

			aiHubCellUserTokenWebCacheItemMockedStatic.when(
				() -> AIHubCellUserTokenWebCacheItem.get(
					Collections.singletonList(_HOME_PAGE_URL),
					_localOAuthClient, _oAuth2Application,
					_oAuth2AuthorizationLocalService, _USER_ID)
			).thenReturn(
				null
			);

			_aiHubCellAuthorizationTokenProviderImpl.
				getAuthorizationTokenJSONObject(_COMPANY_ID, _USER_ID);
		}
	}

	@Test(expected = PortalException.class)
	public void testGetAuthorizationTokenJSONObjectWhenAccessTokenIsMissing()
		throws Exception {

		try (MockedStatic<AIHubCellAccessTokenWebCacheItem>
				aiHubCellAccessTokenWebCacheItemMockedStatic =
					Mockito.mockStatic(
						AIHubCellAccessTokenWebCacheItem.class)) {

			aiHubCellAccessTokenWebCacheItemMockedStatic.when(
				() -> AIHubCellAccessTokenWebCacheItem.get(
					_aiHubCellConfiguration, _COMPANY_ID)
			).thenReturn(
				null
			);

			_aiHubCellAuthorizationTokenProviderImpl.
				getAuthorizationTokenJSONObject(_COMPANY_ID, _USER_ID);
		}
	}

	@Test
	public void testGetMCPAuthorizationTokenJSONObject() throws Exception {
		VirtualHost virtualHost = _mockVirtualHost(_COMPANY_ID);

		String localServiceURL = StringBundler.concat(
			"http://", _VIRTUAL_HOSTNAME, ":", RandomTestUtil.randomInt());
		String portalURL = _mockPortalURL(
			virtualHost.getHostname(), "http://" + virtualHost.getHostname(),
			-1);

		_testGetMCPAuthorizationTokenJSONObject(
			false, Collections.singletonList(_HOME_PAGE_URL), portalURL,
			localServiceURL);
		_testGetMCPAuthorizationTokenJSONObject(
			true,
			Arrays.asList(
				_HOME_PAGE_URL, _PORTAL_URL_SECURE + "/o/mcp",
				_PORTAL_URL + "/o/mcp", portalURL + "/o/mcp"),
			portalURL, "http://" + RandomTestUtil.randomString() + ".com");
		_testGetMCPAuthorizationTokenJSONObject(
			true,
			Arrays.asList(
				_HOME_PAGE_URL, _PORTAL_URL_SECURE + "/o/mcp",
				_PORTAL_URL + "/o/mcp", portalURL + "/o/mcp"),
			portalURL, localServiceURL);

		_testGetMCPAuthorizationTokenJSONObject(
			true,
			Arrays.asList(
				_HOME_PAGE_URL, _PORTAL_URL_SECURE + "/o/mcp",
				_PORTAL_URL + "/o/mcp"),
			StringBundler.concat(
				"http://", RandomTestUtil.randomString(), ".com"),
			localServiceURL);
		_testGetMCPAuthorizationTokenJSONObject(
			true,
			Arrays.asList(
				_HOME_PAGE_URL, _PORTAL_URL_SECURE + "/o/mcp",
				_PORTAL_URL + "/o/mcp"),
			StringPool.BLANK, localServiceURL);
		_testGetMCPAuthorizationTokenJSONObject(
			true,
			Arrays.asList(
				_HOME_PAGE_URL, _PORTAL_URL_SECURE + "/o/mcp",
				_PORTAL_URL + "/o/mcp"),
			_PORTAL_URL, localServiceURL);
		_testGetMCPAuthorizationTokenJSONObject(
			true,
			Arrays.asList(
				_HOME_PAGE_URL, _PORTAL_URL_SECURE + "/o/mcp",
				_PORTAL_URL + "/o/mcp"),
			null, localServiceURL);

		_testGetMCPAuthorizationTokenJSONObjectWithPortalInstanceProtocol();
		_testGetMCPAuthorizationTokenJSONObjectWithPortalURLOfAnotherCompany();
		_testGetMCPAuthorizationTokenJSONObjectWithPortalURLOfAnotherPort();
		_testGetMCPAuthorizationTokenJSONObjectWithPortalURLOfIDNHostname();
		_testGetMCPAuthorizationTokenJSONObjectWithPortalURLOfPortalServerPort();
		_testGetMCPAuthorizationTokenJSONObjectWithPortalURLOfUpperCaseHostname();
		_testGetMCPAuthorizationTokenJSONObjectWithPortalURLOfWebServerPort();
		_testGetMCPAuthorizationTokenJSONObjectWithSecurePortalURL();
		_testGetMCPAuthorizationTokenJSONObjectWithWebServerProtocol();
	}

	private String _mockPortalURL(
		String hostname, String portalURL, int serverPort) {

		Mockito.when(
			_portal.getPortalURL(
				hostname, serverPort, portalURL.startsWith("https://"))
		).thenReturn(
			portalURL
		);

		return portalURL;
	}

	private VirtualHost _mockVirtualHost(long companyId) {
		VirtualHost virtualHost = Mockito.mock(VirtualHost.class);

		Mockito.when(
			virtualHost.getCompanyId()
		).thenReturn(
			companyId
		);

		String hostname =
			StringUtil.toLowerCase(RandomTestUtil.randomString()) + ".com";

		Mockito.when(
			virtualHost.getHostname()
		).thenReturn(
			hostname
		);

		Mockito.when(
			_virtualHostLocalService.fetchVirtualHost(
				Mockito.argThat(
					virtualHostname -> StringUtil.equalsIgnoreCase(
						hostname, virtualHostname)))
		).thenReturn(
			virtualHost
		);

		return virtualHost;
	}

	private void _testGetMCPAuthorizationTokenJSONObject(
			boolean enabled, List<String> expectedAudiencesList,
			String portalURL, String serviceURL)
		throws Exception {

		Mockito.when(
			_aiHubCellConfiguration.serviceURL()
		).thenReturn(
			serviceURL
		);

		_featureFlagManagerUtilMockedStatic.when(
			() -> FeatureFlagManagerUtil.isEnabled(_COMPANY_ID, "LPD-63311")
		).thenReturn(
			enabled
		);

		try (MockedStatic<AIHubCellAccessTokenWebCacheItem>
				aiHubCellAccessTokenWebCacheItemMockedStatic =
					Mockito.mockStatic(AIHubCellAccessTokenWebCacheItem.class);
			MockedStatic<AIHubCellUserTokenWebCacheItem>
				aiHubCellUserTokenWebCacheItemMockedStatic = Mockito.mockStatic(
					AIHubCellUserTokenWebCacheItem.class)) {

			JSONObject accessTokenJSONObject = JSONUtil.put(
				"access_token", RandomTestUtil.randomString());

			aiHubCellAccessTokenWebCacheItemMockedStatic.when(
				() -> AIHubCellAccessTokenWebCacheItem.get(
					_aiHubCellConfiguration, _COMPANY_ID)
			).thenReturn(
				accessTokenJSONObject
			);

			String userToken = RandomTestUtil.randomString();

			aiHubCellUserTokenWebCacheItemMockedStatic.when(
				() -> AIHubCellUserTokenWebCacheItem.get(
					expectedAudiencesList, _localOAuthClient,
					_oAuth2Application, _oAuth2AuthorizationLocalService,
					_USER_ID)
			).thenReturn(
				userToken
			);

			JSONObject jsonObject =
				_aiHubCellAuthorizationTokenProviderImpl.
					getMCPAuthorizationTokenJSONObject(
						_COMPANY_ID, portalURL, _USER_ID);

			Assert.assertEquals(userToken, jsonObject.getString("userToken"));
		}
	}

	private void _testGetMCPAuthorizationTokenJSONObjectWithPortalInstanceProtocol()
		throws Exception {

		PropsUtil.set(PropsKeys.PORTAL_INSTANCE_PROTOCOL, Http.HTTPS);

		try {
			_testGetMCPAuthorizationTokenJSONObject(
				true,
				Arrays.asList(
					_HOME_PAGE_URL, _PORTAL_URL_SECURE + "/o/mcp",
					_PORTAL_URL + "/o/mcp"),
				null,
				StringBundler.concat(
					"http://", _VIRTUAL_HOSTNAME, ":",
					RandomTestUtil.randomInt()));
		}
		finally {
			PropsUtil.set(PropsKeys.PORTAL_INSTANCE_PROTOCOL, null);
		}
	}

	private void _testGetMCPAuthorizationTokenJSONObjectWithPortalURL(
			String expectedPortalURL, String portalURL)
		throws Exception {

		_testGetMCPAuthorizationTokenJSONObject(
			true,
			Arrays.asList(
				_HOME_PAGE_URL, _PORTAL_URL_SECURE + "/o/mcp",
				_PORTAL_URL + "/o/mcp", expectedPortalURL + "/o/mcp"),
			portalURL,
			StringBundler.concat(
				"http://", _VIRTUAL_HOSTNAME, ":", RandomTestUtil.randomInt()));
	}

	private void _testGetMCPAuthorizationTokenJSONObjectWithPortalURLOfAnotherCompany()
		throws Exception {

		VirtualHost virtualHost = _mockVirtualHost(RandomTestUtil.randomLong());

		_testGetMCPAuthorizationTokenJSONObjectWithoutPortalURL(
			_mockPortalURL(
				virtualHost.getHostname(),
				"http://" + virtualHost.getHostname(), -1));
	}

	private void _testGetMCPAuthorizationTokenJSONObjectWithPortalURLOfAnotherPort()
		throws Exception {

		VirtualHost virtualHost = _mockVirtualHost(_COMPANY_ID);

		String portalURL = _mockPortalURL(
			virtualHost.getHostname(), "http://" + virtualHost.getHostname(),
			-1);

		_testGetMCPAuthorizationTokenJSONObjectWithPortalURL(
			portalURL, portalURL);

		_testGetMCPAuthorizationTokenJSONObjectWithoutPortalURL(
			portalURL + ":" + RandomTestUtil.randomInt());
	}

	private void _testGetMCPAuthorizationTokenJSONObjectWithPortalURLOfIDNHostname()
		throws Exception {

		VirtualHost virtualHost = Mockito.mock(VirtualHost.class);

		Mockito.when(
			virtualHost.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		String hostname =
			"xn--" + StringUtil.toLowerCase(RandomTestUtil.randomString());

		Mockito.when(
			_virtualHostLocalService.fetchVirtualHost(hostname)
		).thenReturn(
			virtualHost
		);

		String portalURL = _mockPortalURL(hostname, "http://" + hostname, -1);

		_testGetMCPAuthorizationTokenJSONObjectWithPortalURL(
			portalURL, portalURL);
	}

	private void _testGetMCPAuthorizationTokenJSONObjectWithPortalURLOfPortalServerPort()
		throws Exception {

		VirtualHost virtualHost = _mockVirtualHost(_COMPANY_ID);

		String portalURL = _mockPortalURL(
			virtualHost.getHostname(),
			StringBundler.concat(
				"http://", virtualHost.getHostname(), ":", _PORTAL_SERVER_PORT),
			_PORTAL_SERVER_PORT);

		_testGetMCPAuthorizationTokenJSONObjectWithPortalURL(
			portalURL, portalURL);
	}

	private void _testGetMCPAuthorizationTokenJSONObjectWithPortalURLOfUpperCaseHostname()
		throws Exception {

		VirtualHost virtualHost = _mockVirtualHost(_COMPANY_ID);

		_testGetMCPAuthorizationTokenJSONObjectWithPortalURL(
			_mockPortalURL(
				virtualHost.getHostname(),
				"http://" + virtualHost.getHostname(), -1),
			"http://" + StringUtil.toUpperCase(virtualHost.getHostname()));
	}

	private void _testGetMCPAuthorizationTokenJSONObjectWithPortalURLOfWebServerPort()
		throws Exception {

		VirtualHost virtualHost = _mockVirtualHost(_COMPANY_ID);

		String portalURL = StringBundler.concat(
			"http://", virtualHost.getHostname(), ":",
			RandomTestUtil.randomInt());

		_mockPortalURL(virtualHost.getHostname(), portalURL, -1);
		_mockPortalURL(
			virtualHost.getHostname(), portalURL, _PORTAL_SERVER_PORT);

		_testGetMCPAuthorizationTokenJSONObjectWithPortalURL(
			portalURL, portalURL);

		_testGetMCPAuthorizationTokenJSONObjectWithoutPortalURL(
			"http://" + virtualHost.getHostname());
	}

	private void _testGetMCPAuthorizationTokenJSONObjectWithSecurePortalURL()
		throws Exception {

		VirtualHost virtualHost = _mockVirtualHost(_COMPANY_ID);

		String portalURL = _mockPortalURL(
			virtualHost.getHostname(), "https://" + virtualHost.getHostname(),
			-1);

		_testGetMCPAuthorizationTokenJSONObjectWithPortalURL(
			portalURL, portalURL);

		_testGetMCPAuthorizationTokenJSONObjectWithoutPortalURL(
			portalURL + ":" + RandomTestUtil.randomInt());
	}

	private void _testGetMCPAuthorizationTokenJSONObjectWithWebServerProtocol()
		throws Exception {

		PropsUtil.set(PropsKeys.WEB_SERVER_PROTOCOL, Http.HTTPS);

		try {
			_testGetMCPAuthorizationTokenJSONObject(
				true,
				Arrays.asList(_HOME_PAGE_URL, _PORTAL_URL_SECURE + "/o/mcp"),
				null,
				StringBundler.concat(
					"http://", _VIRTUAL_HOSTNAME, ":",
					RandomTestUtil.randomInt()));
		}
		finally {
			PropsUtil.set(PropsKeys.WEB_SERVER_PROTOCOL, null);
		}
	}

	private void _testGetMCPAuthorizationTokenJSONObjectWithoutPortalURL(
			String portalURL)
		throws Exception {

		_testGetMCPAuthorizationTokenJSONObject(
			true,
			Arrays.asList(
				_HOME_PAGE_URL, _PORTAL_URL_SECURE + "/o/mcp",
				_PORTAL_URL + "/o/mcp"),
			portalURL,
			StringBundler.concat(
				"http://", _VIRTUAL_HOSTNAME, ":", RandomTestUtil.randomInt()));
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final String _HOME_PAGE_URL =
		"http://" + RandomTestUtil.randomString();

	private static final int _PORTAL_SERVER_PORT = RandomTestUtil.randomInt();

	private static final int _PORTAL_SERVER_PORT_SECURE =
		RandomTestUtil.randomInt();

	private static final String _PORTAL_URL =
		"http://" + RandomTestUtil.randomString();

	private static final String _PORTAL_URL_SECURE =
		"https://" + RandomTestUtil.randomString();

	private static final long _SCOPE_ALIASES_ID = RandomTestUtil.randomLong();

	private static final String _SERVICE_URL = RandomTestUtil.randomString();

	private static final long _USER_ID = RandomTestUtil.randomLong();

	private static final String _VIRTUAL_HOSTNAME =
		StringUtil.toLowerCase(RandomTestUtil.randomString()) + ".com";

	private static final List<String> _scopeAliases = Arrays.asList(
		RandomTestUtil.randomString(), RandomTestUtil.randomString());

	private final AIHubCellAuthorizationTokenProviderImpl
		_aiHubCellAuthorizationTokenProviderImpl =
			new AIHubCellAuthorizationTokenProviderImpl();
	private final AIHubCellConfiguration _aiHubCellConfiguration = Mockito.mock(
		AIHubCellConfiguration.class);
	private final Company _company = Mockito.mock(Company.class);
	private final MockedStatic<FeatureFlagManagerUtil>
		_featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
			FeatureFlagManagerUtil.class);
	private final LocalOAuthClient _localOAuthClient = Mockito.mock(
		LocalOAuthClient.class);
	private final OAuth2Application _oAuth2Application = Mockito.mock(
		OAuth2Application.class);
	private final OAuth2AuthorizationLocalService
		_oAuth2AuthorizationLocalService = Mockito.mock(
			OAuth2AuthorizationLocalService.class);
	private final Portal _portal = Mockito.mock(Portal.class);
	private final VirtualHostLocalService _virtualHostLocalService =
		Mockito.mock(VirtualHostLocalService.class);

}