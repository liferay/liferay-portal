/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth2.provider.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.oauth2.provider.configuration.OAuth2ProviderApplicationHeadlessServerConfiguration;
import com.liferay.oauth2.provider.constants.GrantType;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.pwd.PasswordEncryptorUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.BundleContextTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.security.key.KeyReference;
import com.liferay.portal.security.key.KeyReferenceUtil;
import com.liferay.portal.security.key.secret.Secret;
import com.liferay.portal.security.key.secret.exception.SecretException;
import com.liferay.portal.security.key.spi.ProviderStatus;
import com.liferay.portal.security.key.spi.secret.SecretProvider;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Christopher Kian
 */
@RunWith(Arquillian.class)
public class OAuth2ApplicationLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		BundleContext bundleContext = BundleContextTestUtil.getBundleContext(
			OAuth2ApplicationLocalServiceTest.class);

		_serviceRegistration = bundleContext.registerService(
			SecretProvider.class, _testSecretProvider,
			HashMapDictionaryBuilder.<String, Object>put(
				"secret.provider.id", _PROVIDER_ID
			).build());

		ConfigurationTestUtil.saveConfiguration(
			_KEY_MANAGER_CUSTOM_PROFILE_CONFIGURATION_PID,
			HashMapDictionaryBuilder.<String, Object>put(
				"companySecretProviderId", _PROVIDER_ID
			).put(
				"systemSecretProviderId", RandomTestUtil.randomString()
			).build());

		_user = UserTestUtil.addUser();
	}

	@After
	public void tearDown() throws Exception {
		ConfigurationTestUtil.deleteConfiguration(
			_KEY_MANAGER_CUSTOM_PROFILE_CONFIGURATION_PID);

		_serviceRegistration.unregister();
	}

	@Test
	public void testGetPlaintextClientSecret() throws Exception {
		_testGetPlaintextClientSecret();
		_testGetPlaintextClientSecretWhenDisabled();
		_testGetPlaintextClientSecretWhenSecretProviderIsNotConfigured();
	}

	@Test
	public void testUpdateOAuth2Application() throws Exception {
		String clientSecret = RandomTestUtil.randomString();

		OAuth2Application oAuth2Application = _addOAuth2Application(
			"client_secret_post", clientSecret);

		oAuth2Application =
			_oAuth2ApplicationLocalService.updateOAuth2Application(
				oAuth2Application.getOAuth2ApplicationId(),
				oAuth2Application.getOAuth2ApplicationScopeAliasesId(),
				oAuth2Application.getAllowedGrantTypesList(),
				oAuth2Application.getClientAuthenticationMethod(),
				oAuth2Application.getClientCredentialUserId(),
				oAuth2Application.getClientId(),
				oAuth2Application.getClientProfile(), null,
				oAuth2Application.getDescription(),
				oAuth2Application.getFeaturesList(),
				oAuth2Application.getHomePageURL(),
				oAuth2Application.getIconFileEntryId(),
				oAuth2Application.getJwks(), oAuth2Application.getName(),
				oAuth2Application.getPrivacyPolicyURL(),
				oAuth2Application.getRedirectURIsList(),
				oAuth2Application.isRememberDevice(),
				oAuth2Application.isTrustedApplication());

		Assert.assertEquals(
			clientSecret,
			_oAuth2ApplicationLocalService.getPlaintextClientSecret(
				oAuth2Application));

		_oAuth2ApplicationLocalService.deleteOAuth2Application(
			oAuth2Application);
	}

	@Test
	public void testVerifyClientSecret() throws Exception {
		_testVerifyClientSecret();
		_testVerifyClientSecretWithAnalyticsCloud();
		_testVerifyClientSecretWithBlankClientSecret();
		_testVerifyClientSecretWithClientSecretJWT();
		_testVerifyClientSecretWithHeadlessServerClientExtension();
		_testVerifyClientSecretWithPlaintextClientSecret();
		_testVerifyClientSecretWithSecretProviderClientSecret();
		_testVerifyClientSecretWithShortClientSecret();
	}

	private OAuth2Application _addOAuth2Application(
			String clientAuthenticationMethod, String clientSecret)
		throws Exception {

		return _oAuth2ApplicationLocalService.addOAuth2Application(
			TestPropsValues.getCompanyId(), _user.getUserId(),
			_user.getFullName(),
			ListUtil.fromArray(GrantType.CLIENT_CREDENTIALS),
			clientAuthenticationMethod, _user.getUserId(), null, 0,
			clientSecret, null, null, null, 0, null,
			RandomTestUtil.randomString(), null, null, false, null, false,
			new ServiceContext());
	}

	private void _assertVerifyClientSecretKeepsPlaintext(
			String clientSecret, OAuth2Application oAuth2Application)
		throws Exception {

		Assert.assertTrue(
			_oAuth2ApplicationLocalService.verifyClientSecret(
				oAuth2Application.getCompanyId(),
				oAuth2Application.getClientId(), clientSecret));

		oAuth2Application = _oAuth2ApplicationLocalService.getOAuth2Application(
			oAuth2Application.getOAuth2ApplicationId());

		Assert.assertEquals(
			clientSecret,
			_oAuth2ApplicationLocalService.getPlaintextClientSecret(
				oAuth2Application));
	}

	private OAuth2Application _fetchOAuth2Application(
			String externalReferenceCode)
		throws Exception {

		for (int i = 0; i < 100; i++) {
			OAuth2Application oAuth2Application =
				_oAuth2ApplicationLocalService.
					fetchOAuth2ApplicationByExternalReferenceCode(
						externalReferenceCode, TestPropsValues.getCompanyId());

			if (oAuth2Application != null) {
				return oAuth2Application;
			}

			TimeUnit.MILLISECONDS.sleep(100);
		}

		return null;
	}

	private void _testGetPlaintextClientSecret() throws Exception {
		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PropsValues.class, "FIPS_ENABLED", true)) {

			String clientSecret = RandomTestUtil.randomString(14);

			OAuth2Application oAuth2Application = _addOAuth2Application(
				"client_secret_jwt", clientSecret);

			Assert.assertEquals(
				clientSecret,
				_oAuth2ApplicationLocalService.getPlaintextClientSecret(
					oAuth2Application));

			Assert.assertTrue(
				oAuth2Application.getClientSecret(),
				KeyReferenceUtil.isKeyReference(
					oAuth2Application.getClientSecret()));

			_oAuth2ApplicationLocalService.deleteOAuth2Application(
				oAuth2Application);
		}
	}

	private void _testGetPlaintextClientSecretWhenDisabled() throws Exception {
		String clientSecret = RandomTestUtil.randomString();

		OAuth2Application oAuth2Application = _addOAuth2Application(
			"client_secret_post", clientSecret);

		Assert.assertEquals(clientSecret, oAuth2Application.getClientSecret());
		Assert.assertEquals(
			clientSecret,
			_oAuth2ApplicationLocalService.getPlaintextClientSecret(
				oAuth2Application));

		_oAuth2ApplicationLocalService.deleteOAuth2Application(
			oAuth2Application);
	}

	private void _testGetPlaintextClientSecretWhenSecretProviderIsNotConfigured()
		throws Exception {

		ConfigurationTestUtil.deleteConfiguration(
			_KEY_MANAGER_CUSTOM_PROFILE_CONFIGURATION_PID);

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PropsValues.class, "FIPS_ENABLED", true);
			LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.security.key.internal.secret." +
					"SecretResolverImpl",
				LoggerTestUtil.WARN)) {

			String clientSecret = RandomTestUtil.randomString(14);

			OAuth2Application oAuth2Application = _addOAuth2Application(
				"client_secret_jwt", clientSecret);

			Assert.assertEquals(
				clientSecret, oAuth2Application.getClientSecret());
			Assert.assertEquals(
				clientSecret,
				_oAuth2ApplicationLocalService.getPlaintextClientSecret(
					oAuth2Application));

			_oAuth2ApplicationLocalService.deleteOAuth2Application(
				oAuth2Application);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				StringBundler.concat(
					oAuth2Application.getOAuth2ApplicationId(),
					" was stored in plaintext because no secret provider is ",
					"configured for company ",
					oAuth2Application.getCompanyId()),
				logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.WARN, logEntry.getPriority());
			Assert.assertNull(logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	private void _testVerifyClientSecret() throws Exception {
		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PropsValues.class, "FIPS_ENABLED", true)) {

			String clientSecret = RandomTestUtil.randomString(14);

			OAuth2Application oAuth2Application = _addOAuth2Application(
				"client_secret_post", clientSecret);

			Assert.assertEquals(
				"PBKDF2WithHmacSHA256/256/600000",
				PasswordEncryptorUtil.getEncryptedPasswordAlgorithmSettings(
					oAuth2Application.getClientSecret()));
			Assert.assertNull(
				_oAuth2ApplicationLocalService.getPlaintextClientSecret(
					oAuth2Application));
			Assert.assertFalse(
				_oAuth2ApplicationLocalService.verifyClientSecret(
					oAuth2Application.getCompanyId(),
					oAuth2Application.getClientId(),
					RandomTestUtil.randomString()));
			Assert.assertTrue(
				_oAuth2ApplicationLocalService.verifyClientSecret(
					oAuth2Application.getCompanyId(),
					oAuth2Application.getClientId(), clientSecret));

			_oAuth2ApplicationLocalService.deleteOAuth2Application(
				oAuth2Application);
		}
	}

	private void _testVerifyClientSecretWithAnalyticsCloud() throws Exception {
		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PropsValues.class, "FIPS_ENABLED", true)) {

			String clientSecret = RandomTestUtil.randomString(14);

			OAuth2Application oAuth2Application =
				_oAuth2ApplicationLocalService.addOrUpdateOAuth2Application(
					"ANALYTICS-CLOUD", _user.getUserId(), _user.getFullName(),
					ListUtil.fromArray(GrantType.CLIENT_CREDENTIALS),
					"client_secret_post", _user.getUserId(), null, 0,
					clientSecret, null, null, null, 0, null,
					RandomTestUtil.randomString(), null, null, false, null,
					false, new ServiceContext());

			_assertVerifyClientSecretKeepsPlaintext(
				clientSecret, oAuth2Application);

			_oAuth2ApplicationLocalService.deleteOAuth2Application(
				oAuth2Application.getOAuth2ApplicationId());
		}
	}

	private void _testVerifyClientSecretWithBlankClientSecret()
		throws Exception {

		OAuth2Application oAuth2Application = _addOAuth2Application(
			"client_secret_post", RandomTestUtil.randomString());

		oAuth2Application.setClientSecret(StringPool.BLANK);

		oAuth2Application =
			_oAuth2ApplicationLocalService.updateOAuth2Application(
				oAuth2Application);

		Assert.assertFalse(
			_oAuth2ApplicationLocalService.verifyClientSecret(
				oAuth2Application.getCompanyId(),
				oAuth2Application.getClientId(), StringPool.BLANK));

		_oAuth2ApplicationLocalService.deleteOAuth2Application(
			oAuth2Application);
	}

	private void _testVerifyClientSecretWithClientSecretJWT() throws Exception {
		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PropsValues.class, "FIPS_ENABLED", true)) {

			String clientSecret = RandomTestUtil.randomString(14);

			OAuth2Application oAuth2Application = _addOAuth2Application(
				"client_secret_jwt", clientSecret);

			_assertVerifyClientSecretKeepsPlaintext(
				clientSecret, oAuth2Application);

			_oAuth2ApplicationLocalService.deleteOAuth2Application(
				oAuth2Application.getOAuth2ApplicationId());
		}
	}

	private void _testVerifyClientSecretWithHeadlessServerClientExtension()
		throws Exception {

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PropsValues.class, "FIPS_ENABLED", true)) {

			String externalReferenceCode = RandomTestUtil.randomString();

			Configuration configuration =
				_configurationAdmin.getFactoryConfiguration(
					OAuth2ProviderApplicationHeadlessServerConfiguration.class.
						getName(),
					externalReferenceCode, StringPool.QUESTION);

			ConfigurationTestUtil.saveConfiguration(
				configuration,
				HashMapDictionaryBuilder.<String, Object>put(
					"_portalK8sConfigMapModifier.cardinality.minimum", 0
				).put(
					"baseURL", "http://" + RandomTestUtil.randomString()
				).put(
					"companyId", TestPropsValues.getCompanyId()
				).build());

			try {
				OAuth2Application oAuth2Application = _fetchOAuth2Application(
					externalReferenceCode);

				_assertVerifyClientSecretKeepsPlaintext(
					_oAuth2ApplicationLocalService.getPlaintextClientSecret(
						oAuth2Application),
					oAuth2Application);
			}
			finally {
				ConfigurationTestUtil.deleteConfiguration(configuration);
			}
		}
	}

	private void _testVerifyClientSecretWithPlaintextClientSecret()
		throws Exception {

		String clientSecret = RandomTestUtil.randomString(14);

		OAuth2Application oAuth2Application = _addOAuth2Application(
			"client_secret_post", clientSecret);

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PropsValues.class, "FIPS_ENABLED", true)) {

			Assert.assertFalse(
				_oAuth2ApplicationLocalService.verifyClientSecret(
					oAuth2Application.getCompanyId(),
					oAuth2Application.getClientId(),
					RandomTestUtil.randomString()));

			oAuth2Application =
				_oAuth2ApplicationLocalService.getOAuth2Application(
					oAuth2Application.getOAuth2ApplicationId());

			Assert.assertEquals(
				clientSecret, oAuth2Application.getClientSecret());
			Assert.assertTrue(
				_oAuth2ApplicationLocalService.verifyClientSecret(
					oAuth2Application.getCompanyId(),
					oAuth2Application.getClientId(), clientSecret));

			oAuth2Application =
				_oAuth2ApplicationLocalService.getOAuth2Application(
					oAuth2Application.getOAuth2ApplicationId());

			Assert.assertEquals(
				"PBKDF2WithHmacSHA256/256/600000",
				PasswordEncryptorUtil.getEncryptedPasswordAlgorithmSettings(
					oAuth2Application.getClientSecret()));
			Assert.assertTrue(
				_oAuth2ApplicationLocalService.verifyClientSecret(
					oAuth2Application.getCompanyId(),
					oAuth2Application.getClientId(), clientSecret));
		}

		_oAuth2ApplicationLocalService.deleteOAuth2Application(
			oAuth2Application);
	}

	private void _testVerifyClientSecretWithSecretProviderClientSecret()
		throws Exception {

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PropsValues.class, "FIPS_ENABLED", true)) {

			String clientSecret = RandomTestUtil.randomString(14);

			OAuth2Application oAuth2Application = _addOAuth2Application(
				"client_secret_jwt", clientSecret);

			KeyReference keyReference = KeyReferenceUtil.toKeyReference(
				oAuth2Application.getClientSecret());

			oAuth2Application =
				_oAuth2ApplicationLocalService.updateOAuth2Application(
					oAuth2Application.getOAuth2ApplicationId(),
					oAuth2Application.getOAuth2ApplicationScopeAliasesId(),
					oAuth2Application.getAllowedGrantTypesList(),
					"client_secret_post",
					oAuth2Application.getClientCredentialUserId(),
					oAuth2Application.getClientId(),
					oAuth2Application.getClientProfile(), null,
					oAuth2Application.getDescription(),
					oAuth2Application.getFeaturesList(),
					oAuth2Application.getHomePageURL(),
					oAuth2Application.getIconFileEntryId(),
					oAuth2Application.getJwks(), oAuth2Application.getName(),
					oAuth2Application.getPrivacyPolicyURL(),
					oAuth2Application.getRedirectURIsList(),
					oAuth2Application.isRememberDevice(),
					oAuth2Application.isTrustedApplication());

			List<String> secretIdentifiers =
				_testSecretProvider.getSecretIdentifiers(
					oAuth2Application.getCompanyId());

			Assert.assertTrue(
				secretIdentifiers.contains(keyReference.getIdentifier()));

			Assert.assertTrue(
				_oAuth2ApplicationLocalService.verifyClientSecret(
					oAuth2Application.getCompanyId(),
					oAuth2Application.getClientId(), clientSecret));

			secretIdentifiers = _testSecretProvider.getSecretIdentifiers(
				oAuth2Application.getCompanyId());

			Assert.assertFalse(
				secretIdentifiers.contains(keyReference.getIdentifier()));

			_oAuth2ApplicationLocalService.deleteOAuth2Application(
				oAuth2Application.getOAuth2ApplicationId());
		}
	}

	private void _testVerifyClientSecretWithShortClientSecret()
		throws Exception {

		String clientSecret = RandomTestUtil.randomString(13);

		OAuth2Application oAuth2Application = _addOAuth2Application(
			"client_secret_post", clientSecret);

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PropsValues.class, "FIPS_ENABLED", true)) {

			try {
				_addOAuth2Application("client_secret_post", clientSecret);

				Assert.fail();
			}
			catch (PortalException portalException) {
				Assert.assertEquals(
					"Client secret must be at least 14 bytes in FIPS mode",
					portalException.getMessage());
			}

			try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
					"com.liferay.oauth2.provider.service.impl." +
						"OAuth2ApplicationLocalServiceImpl",
					LoggerTestUtil.WARN)) {

				_assertVerifyClientSecretKeepsPlaintext(
					clientSecret, oAuth2Application);

				List<LogEntry> logEntries = logCapture.getLogEntries();

				LogEntry logEntry = logEntries.get(0);

				Assert.assertEquals(
					StringBundler.concat(
						"Client secret of OAuth 2 application ",
						oAuth2Application.getOAuth2ApplicationId(),
						" is shorter than 14 bytes and will not be encrypted"),
					logEntry.getMessage());
				Assert.assertEquals(
					LoggerTestUtil.WARN, logEntry.getPriority());
				Assert.assertNull(logEntry.getThrowable());

				Assert.assertEquals(
					logEntries.toString(), 1, logEntries.size());
			}
		}

		_oAuth2ApplicationLocalService.deleteOAuth2Application(
			oAuth2Application);
	}

	private static final String _KEY_MANAGER_CUSTOM_PROFILE_CONFIGURATION_PID =
		"com.liferay.portal.security.key.internal.profile.configuration." +
			"KeyManagerCustomProfileConfiguration";

	private static final String _PROVIDER_ID = "test-oauth2-secret";

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	@Inject
	private OAuth2ApplicationLocalService _oAuth2ApplicationLocalService;

	private ServiceRegistration<SecretProvider> _serviceRegistration;
	private final TestSecretProvider _testSecretProvider =
		new TestSecretProvider();

	@DeleteAfterTestRun
	private User _user;

	private static class TestSecretProvider implements SecretProvider {

		@Override
		public void deleteSecret(long companyId, String secretIdentifier) {
			_secrets.remove(_key(companyId, secretIdentifier));
		}

		@Override
		public ProviderStatus getProviderStatus() {
			return ProviderStatus.OPERATIONAL;
		}

		@Override
		public Secret getSecret(long companyId, String secretIdentifier)
			throws SecretException {

			String value = _secrets.get(_key(companyId, secretIdentifier));

			if (value == null) {
				throw new SecretException(
					"No secret found for identifier " + secretIdentifier);
			}

			return new Secret(
				new KeyReference(
					secretIdentifier, _PROVIDER_ID, KeyReference.Type.SECRET),
				value);
		}

		@Override
		public List<String> getSecretIdentifiers(long companyId) {
			List<String> secretIdentifiers = new ArrayList<>();

			String prefix = companyId + StringPool.SLASH;

			for (String key : _secrets.keySet()) {
				if (!key.startsWith(prefix)) {
					continue;
				}

				secretIdentifiers.add(key.substring(prefix.length()));
			}

			return secretIdentifiers;
		}

		@Override
		public boolean isAllowedCompany(long companyId) {
			return true;
		}

		@Override
		public void putSecret(long companyId, Secret secret) {
			KeyReference keyReference = secret.getKeyReference();

			_secrets.put(
				_key(companyId, keyReference.getIdentifier()),
				new String(secret.getChars()));
		}

		private String _key(long companyId, String secretIdentifier) {
			return companyId + StringPool.SLASH + secretIdentifier;
		}

		private final Map<String, String> _secrets = new ConcurrentHashMap<>();

	}

}