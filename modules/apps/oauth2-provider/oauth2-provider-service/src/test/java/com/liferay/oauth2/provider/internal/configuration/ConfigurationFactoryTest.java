/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth2.provider.internal.configuration;

import com.liferay.oauth2.provider.constants.ClientProfile;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.scope.liferay.ScopeLocator;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.oauth2.provider.service.OAuth2ApplicationScopeAliasesLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.k8s.agent.PortalK8sConfigMapModifier;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.VirtualHostLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Consumer;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.AdditionalMatchers;
import org.mockito.Mockito;

/**
 * @author Raymond Augé
 */
public class ConfigurationFactoryTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_companyId = RandomTestUtil.randomLong();
		_externalReferenceCode = RandomTestUtil.randomString();
		_projectId = RandomTestUtil.randomString();
		_projectName = RandomTestUtil.randomString();
		_projectUid = RandomTestUtil.randomString();
		_serviceId = RandomTestUtil.randomString();
		_serviceUid = RandomTestUtil.randomString();
		_webId = RandomTestUtil.randomString();

		_company = Mockito.mock(Company.class);

		Mockito.when(
			_company.getCompanyId()
		).thenReturn(
			_companyId
		);

		Mockito.when(
			_company.getVirtualHostname()
		).thenReturn(
			_webId
		);

		Mockito.when(
			_company.getWebId()
		).thenReturn(
			_webId
		);

		_companyLocalService = Mockito.mock(CompanyLocalService.class);

		Mockito.when(
			_companyLocalService.getCompanyById(_companyId)
		).thenReturn(
			_company
		);

		_oAuth2Application = Mockito.mock(OAuth2Application.class);

		Mockito.when(
			_oAuth2Application.getClientAuthenticationMethod()
		).thenAnswer(
			invocation -> _clientAuthenticationMethod
		);

		Mockito.when(
			_oAuth2Application.getClientId()
		).thenAnswer(
			invocation -> (_clientId != null) ? _clientId : "ClientId"
		);

		Mockito.when(
			_oAuth2Application.getClientProfile()
		).thenReturn(
			ClientProfile.HEADLESS_SERVER.id()
		);

		Mockito.when(
			_oAuth2Application.getCompanyId()
		).thenReturn(
			_companyId
		);

		Mockito.when(
			_oAuth2Application.getOAuth2ApplicationId()
		).thenReturn(
			1L
		);

		Mockito.when(
			_oAuth2Application.getUserId()
		).thenReturn(
			1L
		);

		Mockito.when(
			_oAuth2Application.getUserName()
		).thenReturn(
			"UserName"
		);

		_oAuth2ApplicationLocalService = Mockito.mock(
			OAuth2ApplicationLocalService.class);

		Mockito.when(
			_oAuth2ApplicationLocalService.addOrUpdateOAuth2Application(
				Mockito.anyString(), Mockito.anyLong(), Mockito.anyString(),
				Mockito.anyList(), Mockito.anyString(), Mockito.anyLong(),
				Mockito.anyString(), Mockito.anyInt(),
				AdditionalMatchers.or(Mockito.anyString(), Mockito.isNull()),
				Mockito.anyString(), Mockito.anyList(), Mockito.anyString(),
				Mockito.anyLong(),
				AdditionalMatchers.or(Mockito.anyString(), Mockito.isNull()),
				Mockito.anyString(),
				AdditionalMatchers.or(Mockito.anyString(), Mockito.isNull()),
				Mockito.anyList(), Mockito.anyBoolean(), Mockito.anyBoolean(),
				AdditionalMatchers.or(
					Mockito.any(Consumer.class), Mockito.isNull()),
				Mockito.any())
		).thenAnswer(
			invocation -> {
				_clientAuthenticationMethod = invocation.getArgument(4);
				_clientId = invocation.getArgument(6);
				_clientSecret = invocation.getArgument(8);
				_featuresList = invocation.getArgument(10);
				_jwks = invocation.getArgument(13);

				return _oAuth2Application;
			}
		);

		Mockito.when(
			_oAuth2ApplicationLocalService.
				fetchOAuth2ApplicationByExternalReferenceCode(
					_externalReferenceCode, _companyId)
		).thenReturn(
			_oAuth2Application
		);

		Mockito.when(
			_oAuth2ApplicationLocalService.getPlaintextClientSecret(
				_oAuth2Application)
		).thenReturn(
			"ClientSecret"
		);

		Mockito.when(
			_oAuth2ApplicationLocalService.updateScopeAliases(
				Mockito.anyLong(), Mockito.anyString(), Mockito.anyLong(),
				AdditionalMatchers.or(Mockito.any(), Mockito.isNull()))
		).thenReturn(
			_oAuth2Application
		);

		_oAuth2ApplicationScopeAliasesLocalService = Mockito.mock(
			OAuth2ApplicationScopeAliasesLocalService.class);

		PortalK8sConfigMapModifier portalK8sConfigMapModifier = Mockito.mock(
			PortalK8sConfigMapModifier.class);

		Map<String, String> annotations = new TreeMap<>();
		Map<String, String> binaryData = new TreeMap<>();
		_data = new TreeMap<>();
		_labels = new TreeMap<>();

		Mockito.when(
			portalK8sConfigMapModifier.modifyConfigMap(
				Mockito.any(), Mockito.anyString())
		).then(
			answer -> {
				Consumer<PortalK8sConfigMapModifier.ConfigMapModel> consumer =
					answer.getArgument(0);

				consumer.accept(
					new PortalK8sConfigMapModifier.ConfigMapModel() {

						@Override
						public Map<String, String> annotations() {
							return annotations;
						}

						@Override
						public Map<String, String> binaryData() {
							return binaryData;
						}

						@Override
						public Map<String, String> data() {
							return _data;
						}

						@Override
						public Map<String, String> labels() {
							return _labels;
						}

					});

				return PortalK8sConfigMapModifier.Result.CREATED;
			}
		);

		_scopeLocator = Mockito.mock(ScopeLocator.class);

		Mockito.when(
			_scopeLocator.getScopeAliases(_companyId)
		).thenReturn(
			new ArrayList<>()
		);

		_snapshot = Mockito.mock(Snapshot.class);

		Mockito.when(
			_snapshot.get()
		).thenReturn(
			portalK8sConfigMapModifier
		);

		_user = Mockito.mock(User.class);

		Mockito.when(
			_user.getScreenName()
		).thenReturn(
			"ScreenName"
		);

		Mockito.when(
			_user.getUserId()
		).thenReturn(
			1L
		);

		_userLocalService = Mockito.mock(UserLocalService.class);

		Mockito.when(
			_userLocalService.getGuestUser(_companyId)
		).thenReturn(
			_user
		);

		Mockito.when(
			_userLocalService.getUserById(Mockito.anyLong(), Mockito.anyLong())
		).thenReturn(
			_user
		);

		Mockito.when(
			_userLocalService.getUserByScreenName(
				Mockito.anyLong(), Mockito.anyString())
		).thenReturn(
			_user
		);
	}

	@Test
	public void testOAuth2ProviderApplicationHeadlessServerConfigurationFactory()
		throws Exception {

		_activateHeadlessServerConfigurationFactory(
			false, _scopeLocator, new String[0]);

		Assert.assertEquals(
			_webId, _labels.get("dxp.lxc.liferay.com/virtualInstanceId"));
		Assert.assertEquals(
			_projectId, _labels.get("ext.lxc.liferay.com/projectId"));
		Assert.assertEquals(
			_projectName, _labels.get("ext.lxc.liferay.com/projectName"));
		Assert.assertEquals(
			_projectUid, _labels.get("ext.lxc.liferay.com/projectUid"));
		Assert.assertEquals(
			_serviceId, _labels.get("ext.lxc.liferay.com/serviceId"));
		Assert.assertEquals(
			_serviceUid, _labels.get("ext.lxc.liferay.com/serviceUid"));
		Assert.assertEquals(
			"ext-init", _labels.get("lxc.liferay.com/metadataType"));
		Assert.assertFalse(_featuresList.contains("upstream.token.forwarding"));

		_activateHeadlessServerConfigurationFactory(
			true, _scopeLocator, new String[0]);

		Assert.assertTrue(_featuresList.contains("upstream.token.forwarding"));

		_testActivateHeadlessServerConfigurationFactoryClientId();
		_testActivateHeadlessServerConfigurationFactoryClientSecretPost();
		_testActivateHeadlessServerConfigurationFactoryPrivateKeyJWT();
		_testActivateHeadlessServerConfigurationFactoryScopes();
		_testActivateHeadlessServerConfigurationFactoryWithWebApplicationClientProfile();
	}

	@Test
	public void testOAuth2ProviderApplicationUserAgentConfigurationFactory()
		throws Exception {

		OAuth2ProviderApplicationUserAgentConfigurationFactory
			configurationFactory =
				new OAuth2ProviderApplicationUserAgentConfigurationFactory();

		configurationFactory.companyLocalService = _companyLocalService;
		configurationFactory.oAuth2ApplicationLocalService =
			_oAuth2ApplicationLocalService;
		configurationFactory.oAuth2ApplicationScopeAliasesLocalService =
			_oAuth2ApplicationScopeAliasesLocalService;
		configurationFactory.scopeLocator = _scopeLocator;
		configurationFactory.userLocalService = _userLocalService;

		ReflectionTestUtil.setFieldValue(
			configurationFactory, "_portalK8sConfigMapModifierSnapshot",
			_snapshot);

		VirtualHostLocalService virtualHostLocalService = Mockito.mock(
			VirtualHostLocalService.class);

		Mockito.when(
			virtualHostLocalService.getVirtualHosts(_companyId)
		).thenReturn(
			new ArrayList<>()
		);

		ReflectionTestUtil.setFieldValue(
			configurationFactory, "_virtualHostLocalService",
			virtualHostLocalService);

		configurationFactory.activate(
			SystemBundleUtil.getBundleContext(),
			HashMapBuilder.<String, Object>put(
				"baseURL", "http://localhost"
			).put(
				"companyId", _companyId
			).put(
				"dxp.lxc.liferay.com/virtualInstanceId", _webId
			).put(
				"ext.lxc.liferay.com/projectId", _projectId
			).put(
				"ext.lxc.liferay.com/projectName", _projectName
			).put(
				"ext.lxc.liferay.com/projectUid", _projectUid
			).put(
				"ext.lxc.liferay.com/serviceId", _serviceId
			).put(
				"ext.lxc.liferay.com/serviceUid", _serviceUid
			).put(
				"lxc.liferay.com/metadataType", "ext-init"
			).put(
				"projectName", _projectName
			).put(
				"service.factoryPid", "foo"
			).put(
				"service.pid", "foo~" + _externalReferenceCode
			).build());

		Assert.assertEquals(
			_webId, _labels.get("dxp.lxc.liferay.com/virtualInstanceId"));
		Assert.assertEquals(
			_projectId, _labels.get("ext.lxc.liferay.com/projectId"));
		Assert.assertEquals(
			_projectName, _labels.get("ext.lxc.liferay.com/projectName"));
		Assert.assertEquals(
			_projectUid, _labels.get("ext.lxc.liferay.com/projectUid"));
		Assert.assertEquals(
			_serviceId, _labels.get("ext.lxc.liferay.com/serviceId"));
		Assert.assertEquals(
			_serviceUid, _labels.get("ext.lxc.liferay.com/serviceUid"));
		Assert.assertEquals(
			"ext-init", _labels.get("lxc.liferay.com/metadataType"));
	}

	@Test
	public void testUpdateScopes() throws Exception {
		OAuth2ProviderApplicationUserAgentConfigurationFactory
			configurationFactory =
				new OAuth2ProviderApplicationUserAgentConfigurationFactory();

		configurationFactory.oAuth2ApplicationLocalService =
			_oAuth2ApplicationLocalService;
		configurationFactory.oAuth2ApplicationScopeAliasesLocalService =
			_oAuth2ApplicationScopeAliasesLocalService;
		configurationFactory.scopeLocator = _scopeLocator;

		String scopeAlias1 = RandomTestUtil.randomString();

		List<String> currentScopeAliasesList = Arrays.asList(scopeAlias1);

		String scopeAlias2 = RandomTestUtil.randomString();

		List<String> scopeAliasesList = Arrays.asList(scopeAlias1, scopeAlias2);

		configurationFactory.updateScopes(
			currentScopeAliasesList, _oAuth2Application, scopeAliasesList);

		Mockito.verify(
			_oAuth2ApplicationLocalService, Mockito.never()
		).updateScopeAliases(
			Mockito.anyLong(), Mockito.anyString(), Mockito.anyLong(),
			Mockito.anyList()
		);

		Mockito.when(
			_scopeLocator.waitForScopeAliases(
				Mockito.eq(_companyId),
				Mockito.eq(Collections.singleton(scopeAlias2)),
				Mockito.any(Runnable.class))
		).thenReturn(
			Collections.singleton(scopeAlias2)
		);

		configurationFactory.updateScopes(
			currentScopeAliasesList, _oAuth2Application, scopeAliasesList);

		Mockito.verify(
			_oAuth2ApplicationLocalService
		).updateScopeAliases(
			1L, "UserName", 1L, scopeAliasesList
		);
	}

	private void _activateHeadlessServerConfigurationFactory(
			boolean forwardUpstreamToken, Map<String, Object> properties,
			ScopeLocator scopeLocator, String[] scopes)
		throws Exception {

		OAuth2ProviderApplicationHeadlessServerConfigurationFactory
			configurationFactory =
				new OAuth2ProviderApplicationHeadlessServerConfigurationFactory();

		configurationFactory.companyLocalService = _companyLocalService;
		configurationFactory.oAuth2ApplicationLocalService =
			_oAuth2ApplicationLocalService;
		configurationFactory.oAuth2ApplicationScopeAliasesLocalService =
			_oAuth2ApplicationScopeAliasesLocalService;
		configurationFactory.scopeLocator = scopeLocator;
		configurationFactory.userLocalService = _userLocalService;

		ReflectionTestUtil.setFieldValue(
			configurationFactory, "_portalK8sConfigMapModifierSnapshot",
			_snapshot);

		configurationFactory.activate(
			SystemBundleUtil.getBundleContext(),
			HashMapBuilder.<String, Object>put(
				"baseURL", "http://localhost"
			).put(
				"companyId", _companyId
			).put(
				"dxp.lxc.liferay.com/virtualInstanceId", _webId
			).put(
				"ext.lxc.liferay.com/projectId", _projectId
			).put(
				"ext.lxc.liferay.com/projectName", _projectName
			).put(
				"ext.lxc.liferay.com/projectUid", _projectUid
			).put(
				"ext.lxc.liferay.com/serviceId", _serviceId
			).put(
				"ext.lxc.liferay.com/serviceUid", _serviceUid
			).put(
				"forwardUpstreamToken", forwardUpstreamToken
			).put(
				"lxc.liferay.com/metadataType", "ext-init"
			).put(
				"projectName", _projectName
			).put(
				"scopes", scopes
			).put(
				"service.factoryPid", "foo"
			).put(
				"service.pid", "foo~" + _externalReferenceCode
			).putAll(
				properties
			).build());
	}

	private void _activateHeadlessServerConfigurationFactory(
			boolean forwardUpstreamToken, ScopeLocator scopeLocator,
			String[] scopes)
		throws Exception {

		_activateHeadlessServerConfigurationFactory(
			forwardUpstreamToken, new HashMap<>(), scopeLocator, scopes);
	}

	private void _activateHeadlessServerConfigurationFactory(
			Map<String, Object> properties)
		throws Exception {

		_activateHeadlessServerConfigurationFactory(
			false, properties, _scopeLocator, new String[0]);
	}

	private void _testActivateHeadlessServerConfigurationFactoryClientId()
		throws Exception {

		_activateHeadlessServerConfigurationFactory(
			HashMapBuilder.<String, Object>put(
				"clientId", "ConfiguredClientId"
			).build());

		Assert.assertEquals("ConfiguredClientId", _clientId);
		Assert.assertEquals(
			"ConfiguredClientId",
			_data.get(
				_externalReferenceCode + ".oauth2.headless.server.client.id"));

		_activateHeadlessServerConfigurationFactory(new HashMap<>());

		Assert.assertEquals("ConfiguredClientId", _clientId);

		Mockito.when(
			_oAuth2ApplicationLocalService.
				fetchOAuth2ApplicationByExternalReferenceCode(
					_externalReferenceCode, _companyId)
		).thenReturn(
			null
		);

		_activateHeadlessServerConfigurationFactory(new HashMap<>());

		Assert.assertNotNull(_clientId);
		Assert.assertNotEquals("ConfiguredClientId", _clientId);
	}

	private void _testActivateHeadlessServerConfigurationFactoryClientSecretPost()
		throws Exception {

		Mockito.when(
			_oAuth2ApplicationLocalService.
				fetchOAuth2ApplicationByExternalReferenceCode(
					_externalReferenceCode, _companyId)
		).thenReturn(
			_oAuth2Application
		);

		_activateHeadlessServerConfigurationFactory(new HashMap<>());

		Assert.assertEquals("client_secret_post", _clientAuthenticationMethod);
		Assert.assertEquals("ClientSecret", _clientSecret);
		Assert.assertEquals(
			"ClientSecret",
			_data.get(
				_externalReferenceCode +
					".oauth2.headless.server.client.secret"));
		Assert.assertNull(_jwks);

		Mockito.when(
			_oAuth2ApplicationLocalService.
				fetchOAuth2ApplicationByExternalReferenceCode(
					_externalReferenceCode, _companyId)
		).thenReturn(
			null
		);

		_activateHeadlessServerConfigurationFactory(
			HashMapBuilder.<String, Object>put(
				"jwks", RandomTestUtil.randomString()
			).build());

		Assert.assertEquals("client_secret_post", _clientAuthenticationMethod);
		Assert.assertNotNull(_clientSecret);
		Assert.assertNotEquals("ClientSecret", _clientSecret);
		Assert.assertNull(_jwks);
	}

	private void _testActivateHeadlessServerConfigurationFactoryPrivateKeyJWT()
		throws Exception {

		Mockito.when(
			_oAuth2ApplicationLocalService.
				fetchOAuth2ApplicationByExternalReferenceCode(
					_externalReferenceCode, _companyId)
		).thenReturn(
			_oAuth2Application
		);

		_clientId = null;

		_activateHeadlessServerConfigurationFactory(new HashMap<>());

		String clientSecretKey =
			_externalReferenceCode + ".oauth2.headless.server.client.secret";

		Assert.assertTrue(_data.containsKey(clientSecretKey));

		Mockito.clearInvocations(_oAuth2ApplicationLocalService);

		String jwks = "{\"keys\": []}";

		_activateHeadlessServerConfigurationFactory(
			HashMapBuilder.<String, Object>put(
				"clientAuthenticationMethod", "private_key_jwt"
			).put(
				"jwks", jwks
			).build());

		Assert.assertEquals("private_key_jwt", _clientAuthenticationMethod);
		Assert.assertEquals("ClientId", _clientId);
		Assert.assertNull(_clientSecret);
		Assert.assertEquals(
			"ClientId",
			_data.get(
				_externalReferenceCode + ".oauth2.headless.server.client.id"));
		Assert.assertFalse(_data.containsKey(clientSecretKey));
		Assert.assertEquals(jwks, _jwks);

		Mockito.verify(
			_oAuth2ApplicationLocalService, Mockito.never()
		).getPlaintextClientSecret(
			Mockito.any()
		);

		Mockito.when(
			_oAuth2ApplicationLocalService.getPlaintextClientSecret(
				_oAuth2Application)
		).thenAnswer(
			invocation -> _clientSecret
		);

		_activateHeadlessServerConfigurationFactory(new HashMap<>());

		Assert.assertEquals("client_secret_post", _clientAuthenticationMethod);
		Assert.assertNotNull(_clientSecret);
		Assert.assertEquals(_clientSecret, _data.get(clientSecretKey));
		Assert.assertNull(_jwks);
	}

	private void _testActivateHeadlessServerConfigurationFactoryScopes()
		throws Exception {

		List<String> methodNames = new ArrayList<>();
		String scopeAlias = "Liferay.Segments.Asah.REST.everything";

		ScopeLocator scopeLocator = (ScopeLocator)ProxyUtil.newProxyInstance(
			ScopeLocator.class.getClassLoader(),
			new Class<?>[] {ScopeLocator.class},
			(proxy, method, args) -> {
				methodNames.add(method.getName());

				if (Objects.equals(method.getName(), "getScopeAliases")) {
					return Arrays.asList(scopeAlias);
				}

				if (Objects.equals(method.getName(), "waitForScopeAliases")) {
					return args[1];
				}

				return null;
			});

		Mockito.when(
			_oAuth2ApplicationScopeAliasesLocalService.getScopeAliasesList(
				Mockito.anyLong())
		).thenReturn(
			Arrays.asList(scopeAlias)
		);

		String[] scopes = {"LIFERAY.SEGMENTS.ASAH.REST.EVERYTHING"};

		_activateHeadlessServerConfigurationFactory(
			false, scopeLocator, scopes);

		Assert.assertTrue(methodNames.toString(), methodNames.isEmpty());

		Mockito.verify(
			_oAuth2ApplicationLocalService, Mockito.never()
		).updateScopeAliases(
			Mockito.anyLong(), Mockito.anyString(), Mockito.anyLong(),
			Mockito.anyList()
		);

		Mockito.when(
			_oAuth2ApplicationLocalService.
				fetchOAuth2ApplicationByExternalReferenceCode(
					_externalReferenceCode, _companyId)
		).thenReturn(
			null
		);

		Mockito.when(
			_oAuth2ApplicationScopeAliasesLocalService.getScopeAliasesList(
				Mockito.anyLong())
		).thenReturn(
			Collections.emptyList()
		);

		_activateHeadlessServerConfigurationFactory(
			false, scopeLocator, scopes);

		Assert.assertEquals(
			Arrays.asList("getScopeAliases", "waitForScopeAliases"),
			methodNames);

		Mockito.verify(
			_oAuth2ApplicationLocalService
		).updateScopeAliases(
			1, "UserName", 1, Arrays.asList(scopeAlias)
		);
	}

	private void _testActivateHeadlessServerConfigurationFactoryWithWebApplicationClientProfile()
		throws Exception {

		Mockito.when(
			_oAuth2ApplicationLocalService.
				fetchOAuth2ApplicationByExternalReferenceCode(
					_externalReferenceCode, _companyId)
		).thenReturn(
			_oAuth2Application
		);

		Mockito.when(
			_oAuth2Application.getClientProfile()
		).thenReturn(
			ClientProfile.WEB_APPLICATION.id()
		);

		Mockito.clearInvocations(_oAuth2ApplicationLocalService);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				OAuth2ProviderApplicationHeadlessServerConfigurationFactory.
					class.getName(),
				LoggerTestUtil.ERROR)) {

			_activateHeadlessServerConfigurationFactory(
				false, _scopeLocator, new String[0]);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				StringBundler.concat(
					"OAuth 2 application ",
					_oAuth2Application.getOAuth2ApplicationId(),
					" with external reference code ", _externalReferenceCode,
					" is not a headless server application"),
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		Mockito.verify(
			_oAuth2ApplicationLocalService
		).fetchOAuth2ApplicationByExternalReferenceCode(
			_externalReferenceCode, _companyId
		);

		Mockito.verifyNoMoreInteractions(_oAuth2ApplicationLocalService);
	}

	private String _clientAuthenticationMethod;
	private String _clientId;
	private String _clientSecret;
	private Company _company;
	private long _companyId;
	private CompanyLocalService _companyLocalService;
	private Map<String, String> _data;
	private String _externalReferenceCode;
	private List<String> _featuresList;
	private String _jwks;
	private Map<String, String> _labels;
	private OAuth2Application _oAuth2Application;
	private OAuth2ApplicationLocalService _oAuth2ApplicationLocalService;
	private OAuth2ApplicationScopeAliasesLocalService
		_oAuth2ApplicationScopeAliasesLocalService;
	private String _projectId;
	private String _projectName;
	private String _projectUid;
	private ScopeLocator _scopeLocator;
	private String _serviceId;
	private String _serviceUid;
	private Snapshot<PortalK8sConfigMapModifier> _snapshot;
	private User _user;
	private UserLocalService _userLocalService;
	private String _webId;

}