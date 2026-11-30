/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.security.fips;

import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.security.SecureRandomUtil;
import com.liferay.portal.kernel.security.xml.SecureXMLFactoryProvider;
import com.liferay.portal.kernel.security.xml.SecureXMLFactoryProviderUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.DependenciesTestUtil;
import com.liferay.portal.kernel.test.util.FIPSModeTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.SystemProperties;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;

import java.nio.file.Files;
import java.nio.file.Path;

import java.security.Provider;
import java.security.Security;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.function.Function;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.mockito.Mockito;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * @author Caio Farias
 */
public class FIPSModeValidatorTest {

	@Before
	public void setUp() {
		SecureXMLFactoryProviderUtil secureXMLFactoryProviderUtil =
			new SecureXMLFactoryProviderUtil();

		SecureXMLFactoryProvider secureXMLFactoryProvider = Mockito.mock(
			SecureXMLFactoryProvider.class);

		Mockito.when(
			secureXMLFactoryProvider.newDocumentBuilderFactory()
		).thenAnswer(
			input -> DocumentBuilderFactory.newInstance()
		);

		secureXMLFactoryProviderUtil.setSecureXMLFactoryProvider(
			secureXMLFactoryProvider);
	}

	@Test
	public void testGetAllowedTLSCipherSuites() {
		Assert.assertArrayEquals(
			new String[] {"TLS_RSA_WITH_AES_128_CBC_SHA"},
			FIPSModeValidator.getAllowedTLSCipherSuites(
				new String[] {"TLS_RSA_WITH_AES_128_CBC_SHA"}));

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			Assert.assertArrayEquals(
				new String[] {"TLS_AES_128_GCM_SHA256"},
				FIPSModeValidator.getAllowedTLSCipherSuites(
					new String[] {
						"TLS_AES_128_GCM_SHA256", "TLS_RSA_WITH_AES_128_CBC_SHA"
					}));
		}
	}

	@Test
	public void testGetAllowedTLSProtocols() {
		Assert.assertArrayEquals(
			new String[] {"TLSv1"},
			FIPSModeValidator.getAllowedTLSProtocols(new String[] {"TLSv1"}));

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			Assert.assertArrayEquals(
				new String[] {"TLSv1.3"},
				FIPSModeValidator.getAllowedTLSProtocols(
					new String[] {"TLSv1.3", "TLSv1"}));
		}
	}

	@Test
	public void testGetPlaintextSecretProperties() {
		String obfuscatedKey1 = RandomTestUtil.randomString();
		String obfuscatedKey2 = RandomTestUtil.randomString();
		String obfuscatedKey3 = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"ADMIN_OBFUSCATED_PROPERTIES",
					new String[] {
						obfuscatedKey1, obfuscatedKey2, obfuscatedKey3
					})) {

			Properties properties = new Properties();

			properties.setProperty(
				obfuscatedKey1, RandomTestUtil.randomString());
			properties.setProperty(
				obfuscatedKey2, "${" + RandomTestUtil.randomString() + "}");
			properties.setProperty(obfuscatedKey3, StringPool.BLANK);
			properties.setProperty(
				RandomTestUtil.randomString(), RandomTestUtil.randomString());

			List<String> plaintextSecretProperties = ReflectionTestUtil.invoke(
				FIPSModeValidator.class, "_getPlaintextSecretProperties",
				new Class<?>[] {Properties.class}, properties);

			Assert.assertEquals(
				plaintextSecretProperties.toString(), 1,
				plaintextSecretProperties.size());

			Assert.assertTrue(
				plaintextSecretProperties.contains(obfuscatedKey1));
		}
	}

	@Test
	public void testIsNotAllowedPassword() {
		String password = RandomTestUtil.randomString(13);

		Assert.assertFalse(FIPSModeValidator.isNotAllowedPassword(password));

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			Assert.assertFalse(
				FIPSModeValidator.isNotAllowedPassword(
					RandomTestUtil.randomString(14)));
			Assert.assertTrue(FIPSModeValidator.isNotAllowedPassword(password));
		}
	}

	@Test
	public void testReadChannelPropertiesDocument() throws Exception {
		Document document = ReflectionTestUtil.invoke(
			FIPSModeValidator.class, "_readChannelPropertiesDocument",
			new Class<?>[] {String.class},
			String.valueOf(
				DependenciesTestUtil.getDependencyAsFile(
					FIPSModeValidatorTest.class,
					"cluster-link-channel-properties.xml")));

		NodeList nodeList = document.getElementsByTagName("AUTH");

		Assert.assertEquals(1, nodeList.getLength());

		Element authElement = (Element)nodeList.item(0);

		Assert.assertEquals(
			"org.jgroups.auth.X509Token",
			authElement.getAttribute("auth_class"));

		_assertSecurityException(
			"The cluster link channel properties " +
				"\"jgroups/secure/sym_encrypt/udp_control.xml\" must be a " +
					"file in FIPS mode",
			"_readChannelPropertiesDocument", new Class<?>[] {String.class},
			"jgroups/secure/sym_encrypt/udp_control.xml");
		_assertSecurityException(
			"Unable to parse the cluster link channel properties",
			"_readChannelPropertiesDocument", new Class<?>[] {String.class},
			String.valueOf(
				DependenciesTestUtil.getDependencyAsFile(
					FIPSModeValidatorTest.class,
					"cluster-link-channel-properties-malformed.xml")));
		_assertSecurityException(
			"must be a file in FIPS mode", "_readChannelPropertiesDocument",
			new Class<?>[] {String.class}, "\u0000");
		_assertSecurityException(
			"must be a file in FIPS mode", "_readChannelPropertiesDocument",
			new Class<?>[] {String.class},
			SystemProperties.get(SystemProperties.TMP_DIR));
	}

	@Test
	public void testValidateAlgorithm() {
		FIPSModeValidator.validateAlgorithm("MD5");
		FIPSModeValidator.validateAlgorithm(null);

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			FIPSModeValidator.validateAlgorithm("AES");
			FIPSModeValidator.validateAlgorithm("SHA-256");

			FIPSModeTestUtil.assertSecurityException(
				"is not allowed in FIPS mode",
				() -> FIPSModeValidator.validateAlgorithm("MD5"));
			FIPSModeTestUtil.assertSecurityException(
				"is not allowed in FIPS mode",
				() -> FIPSModeValidator.validateAlgorithm("SHA-2"));
			FIPSModeTestUtil.assertSecurityException(
				"is not allowed in FIPS mode",
				() -> FIPSModeValidator.validateAlgorithm(null));
		}
	}

	@Test
	public void testValidateAllowedPropertyValues() {
		ReflectionTestUtil.invoke(
			FIPSModeValidator.class, "_validateAllowedPropertyValues",
			new Class<?>[] {Function.class},
			(Function<String, String>)key -> "TLSv1.2");
		ReflectionTestUtil.invoke(
			FIPSModeValidator.class, "_validateAllowedPropertyValues",
			new Class<?>[] {Function.class},
			(Function<String, String>)key -> "TLSv1.2,");
		ReflectionTestUtil.invoke(
			FIPSModeValidator.class, "_validateAllowedPropertyValues",
			new Class<?>[] {Function.class},
			(Function<String, String>)key -> "TLSv1.2,TLSv1.3");
		ReflectionTestUtil.invoke(
			FIPSModeValidator.class, "_validateAllowedPropertyValues",
			new Class<?>[] {Function.class},
			(Function<String, String>)key -> "TLSv1.3");

		_assertSecurityException(
			"FIPS mode requires the property \"jdk.tls.client.protocols\"",
			"_validateAllowedPropertyValues", new Class<?>[] {Function.class},
			(Function<String, String>)key -> "");
		_assertSecurityException(
			"FIPS mode requires the property \"jdk.tls.client.protocols\"",
			"_validateAllowedPropertyValues", new Class<?>[] {Function.class},
			(Function<String, String>)key -> ",TLSv1.2");
		_assertSecurityException(
			"FIPS mode requires the property \"jdk.tls.client.protocols\"",
			"_validateAllowedPropertyValues", new Class<?>[] {Function.class},
			(Function<String, String>)key -> "SSLv3,TLSv1.3");
		_assertSecurityException(
			"FIPS mode requires the property \"jdk.tls.client.protocols\"",
			"_validateAllowedPropertyValues", new Class<?>[] {Function.class},
			(Function<String, String>)key -> "TLSv1");
		_assertSecurityException(
			"FIPS mode requires the property \"jdk.tls.client.protocols\"",
			"_validateAllowedPropertyValues", new Class<?>[] {Function.class},
			(Function<String, String>)key -> "TLSv1.1");
		_assertSecurityException(
			"FIPS mode requires the property \"jdk.tls.client.protocols\"",
			"_validateAllowedPropertyValues", new Class<?>[] {Function.class},
			(Function<String, String>)key -> "TLSv1.1,TLSv1.2");
		_assertSecurityException(
			"FIPS mode requires the property \"jdk.tls.client.protocols\"",
			"_validateAllowedPropertyValues", new Class<?>[] {Function.class},
			(Function<String, String>)key -> "TLSv1.11");
		_assertSecurityException(
			"FIPS mode requires the property \"jdk.tls.client.protocols\"",
			"_validateAllowedPropertyValues", new Class<?>[] {Function.class},
			(Function<String, String>)key -> "TLSv1.2,SSLv2Hello");
		_assertSecurityException(
			"FIPS mode requires the property \"jdk.tls.client.protocols\"",
			"_validateAllowedPropertyValues", new Class<?>[] {Function.class},
			(Function<String, String>)key -> "tlsv1.2");
		_assertSecurityException(
			"FIPS mode requires the property \"jdk.tls.client.protocols\"",
			"_validateAllowedPropertyValues", new Class<?>[] {Function.class},
			(Function<String, String>)key -> null);
	}

	@Test
	public void testValidateClusterLinkChannelAuthElement() throws Exception {
		ReflectionTestUtil.invoke(
			FIPSModeValidator.class, "_validateClusterLinkChannelAuthElement",
			new Class<?>[] {Element.class, String.class},
			_getElement("cluster-link-channel-properties.xml", "AUTH"),
			RandomTestUtil.randomString());

		_assertSecurityException(
			"must authenticate cluster members with " +
				"\"org.jgroups.auth.X509Token\"",
			"_validateClusterLinkChannelAuthElement",
			new Class<?>[] {Element.class, String.class},
			_getElement(
				"cluster-link-channel-properties-auth-class-missing.xml",
				"AUTH"),
			RandomTestUtil.randomString());
		_assertSecurityException(
			"must authenticate cluster members with " +
				"\"org.jgroups.auth.X509Token\"",
			"_validateClusterLinkChannelAuthElement",
			new Class<?>[] {Element.class, String.class},
			_getElement(
				"cluster-link-channel-properties-auth-class-md5-token.xml",
				"AUTH"),
			RandomTestUtil.randomString());
	}

	@Test
	public void testValidateClusterLinkChannelConfiguration() throws Exception {
		ReflectionTestUtil.invoke(
			FIPSModeValidator.class, "_validateClusterLinkChannelConfiguration",
			new Class<?>[] {String.class},
			String.valueOf(
				DependenciesTestUtil.getDependencyAsFile(
					FIPSModeValidatorTest.class,
					"cluster-link-channel-properties.xml")));

		_assertSecurityException(
			"must encrypt intracluster traffic with \"SYM_ENCRYPT\" in FIPS " +
				"mode",
			"_validateClusterLinkChannelConfiguration",
			new Class<?>[] {String.class},
			String.valueOf(
				DependenciesTestUtil.getDependencyAsFile(
					FIPSModeValidatorTest.class,
					"cluster-link-channel-properties-asym-encrypt.xml")));
		_assertSecurityException(
			"must encrypt intracluster traffic with \"SYM_ENCRYPT\" in FIPS " +
				"mode",
			"_validateClusterLinkChannelConfiguration",
			new Class<?>[] {String.class},
			String.valueOf(
				DependenciesTestUtil.getDependencyAsFile(
					FIPSModeValidatorTest.class,
					"cluster-link-channel-properties-future-encrypt.xml")));
	}

	@Test
	public void testValidateClusterLinkChannelSymEncryptElement()
		throws Exception {

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			ReflectionTestUtil.invoke(
				FIPSModeValidator.class,
				"_validateClusterLinkChannelSymEncryptElement",
				new Class<?>[] {Element.class},
				_getElement(
					"cluster-link-channel-properties.xml", "SYM_ENCRYPT"));
			ReflectionTestUtil.invoke(
				FIPSModeValidator.class,
				"_validateClusterLinkChannelSymEncryptElement",
				new Class<?>[] {Element.class},
				_getElement(
					"cluster-link-channel-properties-provider-bcfips.xml",
					"SYM_ENCRYPT"));

			_assertSecurityException(
				"Initialization vector size 0 is not allowed in FIPS mode",
				"_validateClusterLinkChannelSymEncryptElement",
				new Class<?>[] {Element.class},
				_getElement(
					"cluster-link-channel-properties-sym-iv-length-missing.xml",
					"SYM_ENCRYPT"));
			_assertSecurityException(
				"Initialization vector size 12 is not allowed in FIPS mode",
				"_validateClusterLinkChannelSymEncryptElement",
				new Class<?>[] {Element.class},
				_getElement(
					"cluster-link-channel-properties-sym-iv-length-12.xml",
					"SYM_ENCRYPT"));
			_assertSecurityException(
				"Key size 64 is not allowed in FIPS mode",
				"_validateClusterLinkChannelSymEncryptElement",
				new Class<?>[] {Element.class},
				_getElement(
					"cluster-link-channel-properties-sym-keylength-64.xml",
					"SYM_ENCRYPT"));
			_assertSecurityException(
				"Security provider \"SunJCE\" is not allowed in FIPS mode",
				"_validateClusterLinkChannelSymEncryptElement",
				new Class<?>[] {Element.class},
				_getElement(
					"cluster-link-channel-properties-provider-sun-jce.xml",
					"SYM_ENCRYPT"));
			_assertSecurityException(
				"Transformation \"\" is not allowed",
				"_validateClusterLinkChannelSymEncryptElement",
				new Class<?>[] {Element.class},
				_getElement(
					"cluster-link-channel-properties-sym-algorithm-missing.xml",
					"SYM_ENCRYPT"));
			_assertSecurityException(
				"Transformation \"AES/ECB/NoPadding\" is not allowed",
				"_validateClusterLinkChannelSymEncryptElement",
				new Class<?>[] {Element.class},
				_getElement(
					"cluster-link-channel-properties-sym-algorithm-ecb.xml",
					"SYM_ENCRYPT"));
		}
	}

	@Test
	public void testValidateClusterLinkConfiguration() throws Exception {
		try (SafeCloseable safeCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"CLUSTER_LINK_AUTH_KEYSTORE_TYPE", "PKCS12", false);
			SafeCloseable safeCloseable2 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"CLUSTER_LINK_CHANNEL_PROPERTIES_CONTROL",
					String.valueOf(
						DependenciesTestUtil.getDependencyAsFile(
							FIPSModeValidatorTest.class,
							"cluster-link-channel-properties.xml")),
					false);
			SafeCloseable safeCloseable3 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"CLUSTER_LINK_CHANNEL_PROPERTIES_TRANSPORT",
					String.valueOf(
						DependenciesTestUtil.getDependencyAsFile(
							FIPSModeValidatorTest.class,
							"cluster-link-channel-properties.xml")),
					false);
			SafeCloseable safeCloseable4 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"CLUSTER_LINK_ENABLED", true);
			SafeCloseable safeCloseable5 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			ReflectionTestUtil.invoke(
				FIPSModeValidator.class, "_validateClusterLinkConfiguration",
				new Class<?>[0]);

			_assertClusterLinkConfigurationSecurityException(
				"Key size 64 is not allowed in FIPS mode",
				"cluster-link-channel-properties-sym-keylength-64.xml",
				PropsKeys.CLUSTER_LINK_CHANNEL_PROPERTIES_TRANSPORT);
			_assertClusterLinkConfigurationSecurityException(
				"must encrypt intracluster traffic with \"SYM_ENCRYPT\" in " +
					"FIPS mode",
				"cluster-link-channel-properties-asym-encrypt.xml",
				PropsKeys.CLUSTER_LINK_CHANNEL_PROPERTIES_TRANSPORT);

			_assertClusterLinkConfigurationSecurityException(
				"must authenticate cluster members with " +
					"\"org.jgroups.auth.X509Token\"",
				"cluster-link-channel-properties-auth-class-md5-token.xml",
				PropsKeys.CLUSTER_LINK_CHANNEL_PROPERTIES_CONTROL);

			try (SafeCloseable safeCloseable6 =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"CLUSTER_LINK_AUTH_KEYSTORE_TYPE",
						RandomTestUtil.randomString(), false)) {

				_assertSecurityException(
					"\"" + PropsKeys.CLUSTER_LINK_AUTH_KEYSTORE_TYPE +
						"\" to be set to only",
					"_validateClusterLinkConfiguration", new Class<?>[0]);
			}
		}
	}

	@Test
	public void testValidateFIPSProvider() {
		_assertSecurityException(
			"FIPS provider integrity failed:", "_validateFIPSProvider",
			new Class<?>[] {Provider[].class},
			(Object)new Provider[] {
				_createProvider("AmazonCorrettoCryptoProvider")
			});

		_assertSecurityException(
			"FIPS provider integrity failed:", "_validateFIPSProvider",
			new Class<?>[] {Provider[].class},
			(Object)new Provider[] {_createProvider("BCFIPS")});
		_assertSecurityException(
			"The first security provider must be an allowed FIPS provider",
			"_validateFIPSProvider", new Class<?>[] {Provider[].class},
			(Object)new Provider[] {
				_createProvider(RandomTestUtil.randomString())
			});
		_assertSecurityException(
			"The first security provider must be an allowed FIPS provider",
			"_validateFIPSProvider", new Class<?>[] {Provider[].class},
			(Object)new Provider[] {_createProvider(null)});
		_assertSecurityException(
			"There are no security providers", "_validateFIPSProvider",
			new Class<?>[] {Provider[].class}, (Object)new Provider[0]);
	}

	@Test
	public void testValidateJWSAlgorithm() {
		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", false)) {

			FIPSModeValidator.validateJWSAlgorithm("HS256");
			FIPSModeValidator.validateJWSAlgorithm(null);

			FIPSModeValidator.validateJWSAlgorithm("HS256", new byte[1]);
			FIPSModeValidator.validateJWSAlgorithm(null, null);
		}

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			FIPSModeValidator.validateJWSAlgorithm("ES256");
			FIPSModeValidator.validateJWSAlgorithm("ES384");
			FIPSModeValidator.validateJWSAlgorithm("ES512");
			FIPSModeValidator.validateJWSAlgorithm("EdDSA");
			FIPSModeValidator.validateJWSAlgorithm("PS256");
			FIPSModeValidator.validateJWSAlgorithm("PS384");
			FIPSModeValidator.validateJWSAlgorithm("PS512");
			FIPSModeValidator.validateJWSAlgorithm("RS256");
			FIPSModeValidator.validateJWSAlgorithm("RS384");
			FIPSModeValidator.validateJWSAlgorithm("RS512");

			_assertJWSAlgorithmNotAllowed(StringPool.BLANK);
			_assertJWSAlgorithmNotAllowed("ES256K");
			_assertJWSAlgorithmNotAllowed("HS1");
			_assertJWSAlgorithmNotAllowed("HS256");
			_assertJWSAlgorithmNotAllowed("HS384");
			_assertJWSAlgorithmNotAllowed("HS512");
			_assertJWSAlgorithmNotAllowed("RS1");
			_assertJWSAlgorithmNotAllowed("RSA1_5");
			_assertJWSAlgorithmNotAllowed("garbage");
			_assertJWSAlgorithmNotAllowed("none");
			_assertJWSAlgorithmNotAllowed("rs256");
			_assertJWSAlgorithmNotAllowed(null);

			FIPSModeValidator.validateJWSAlgorithm("HS256", new byte[32]);
			FIPSModeValidator.validateJWSAlgorithm("HS384", new byte[48]);
			FIPSModeValidator.validateJWSAlgorithm("HS512", new byte[64]);

			_assertJWSAlgorithmNotAllowed("HS256", new byte[31]);
			_assertJWSAlgorithmNotAllowed("HS256", null);
			_assertJWSAlgorithmNotAllowed("HS384", new byte[47]);
			_assertJWSAlgorithmNotAllowed("HS512", new byte[63]);
			_assertJWSAlgorithmNotAllowed("RS256", new byte[64]);
			_assertJWSAlgorithmNotAllowed(null, new byte[64]);
		}
	}

	@Test
	public void testValidateKey() {
		FIPSModeValidator.validateKey("DES", 64);

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			FIPSModeValidator.validateKey("AES", 0);
			FIPSModeValidator.validateKey("AES", 128);
			FIPSModeValidator.validateKey("AES", 192);
			FIPSModeValidator.validateKey("AES", 256);

			FIPSModeTestUtil.assertSecurityException(
				"Key size 64 is not allowed in FIPS mode",
				() -> FIPSModeValidator.validateKey("AES", 64));
			FIPSModeTestUtil.assertSecurityException(
				"is not allowed in FIPS mode",
				() -> FIPSModeValidator.validateKey("DES", 128));
		}
	}

	@Test
	public void testValidatePassword() {
		String password = RandomTestUtil.randomString(13);

		FIPSModeValidator.validatePassword(password);

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			FIPSModeValidator.validatePassword(RandomTestUtil.randomString(14));

			FIPSModeTestUtil.assertSecurityException(
				"Password must be at least 14 bytes in FIPS mode",
				() -> FIPSModeValidator.validatePassword(password));
		}
	}

	@Test
	public void testValidatePasswordsEncryptionAlgorithm() {
		ReflectionTestUtil.invoke(
			FIPSModeValidator.class, "_validatePasswordsEncryptionAlgorithm",
			new Class<?>[] {String.class}, "PBKDF2WithHmacSHA256/256/1300000");

		_assertSecurityException(
			"is not allowed in FIPS mode",
			"_validatePasswordsEncryptionAlgorithm",
			new Class<?>[] {String.class}, "PBKDF2WithHmacSHA1/160/1300000");
		_assertSecurityException(
			"is not allowed in FIPS mode",
			"_validatePasswordsEncryptionAlgorithm",
			new Class<?>[] {String.class}, "bcrypt/10");
		_assertSecurityException(
			"iteration count", "_validatePasswordsEncryptionAlgorithm",
			new Class<?>[] {String.class}, "PBKDF2WithHmacSHA256/256/600000");
		_assertSecurityException(
			"output length", "_validatePasswordsEncryptionAlgorithm",
			new Class<?>[] {String.class}, "PBKDF2WithHmacSHA256/64/1300000");
	}

	@Test
	public void testValidatePasswordsMinLength() {
		try (SafeCloseable safeCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"DEFAULT_ADMIN_PASSWORD", RandomTestUtil.randomString(14));
			SafeCloseable safeCloseable2 =
				PropsValuesTestUtil.swapWithSafeCloseable("FIPS_ENABLED", true);
			SafeCloseable safeCloseable3 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PASSWORDS_DEFAULT_POLICY_MIN_LENGTH", 14)) {

			ReflectionTestUtil.invoke(
				FIPSModeValidator.class, "_validatePasswordsMinLength",
				new Class<?>[0]);

			try (SafeCloseable safeCloseable4 =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"DEFAULT_ADMIN_PASSWORD", StringPool.BLANK)) {

				ReflectionTestUtil.invoke(
					FIPSModeValidator.class, "_validatePasswordsMinLength",
					new Class<?>[0]);
			}

			try (SafeCloseable safeCloseable4 =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"DEFAULT_ADMIN_PASSWORD",
						RandomTestUtil.randomString(13))) {

				_assertSecurityException(
					"FIPS mode requires the property \"" +
						PropsKeys.DEFAULT_ADMIN_PASSWORD + "\" to be at least",
					"_validatePasswordsMinLength", new Class<?>[0]);
			}

			try (SafeCloseable safeCloseable4 =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"PASSWORDS_DEFAULT_POLICY_MIN_LENGTH", 13)) {

				_assertSecurityException(
					"FIPS mode requires the property \"" +
						PropsKeys.PASSWORDS_DEFAULT_POLICY_MIN_LENGTH +
							"\" to be at least",
					"_validatePasswordsMinLength", new Class<?>[0]);
			}
		}
	}

	@Test
	public void testValidatePortalProperties() {
		try (SafeCloseable safeCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"COMPANY_ENCRYPTION_ALGORITHM", "AES", false);
			SafeCloseable safeCloseable2 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"DEFAULT_ADMIN_PASSWORD", RandomTestUtil.randomString(14));
			SafeCloseable safeCloseable3 =
				PropsValuesTestUtil.swapWithSafeCloseable("FIPS_ENABLED", true);
			SafeCloseable safeCloseable4 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PASSWORDS_DEFAULT_POLICY_MIN_LENGTH", 14);
			SafeCloseable safeCloseable5 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PASSWORDS_ENCRYPTION_ALGORITHM",
					"PBKDF2WithHmacSHA256/256/1300000", false);
			SafeCloseable safeCloseable6 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNELING_SERVLET_ENCRYPTION_ALGORITHM", "AES")) {

			try (SafeCloseable safeCloseable7 =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"TUNNEL_UTIL_VERIFY_SSL_HOSTNAME", "true", false)) {

				ReflectionTestUtil.invoke(
					FIPSModeValidator.class, "_validatePortalProperties",
					new Class<?>[0]);
			}

			try (SafeCloseable safeCloseable7 =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"TUNNEL_UTIL_VERIFY_SSL_HOSTNAME", StringPool.BLANK,
						false)) {

				_assertSecurityException(
					"FIPS mode requires the property \"" +
						PropsKeys.TUNNEL_UTIL_VERIFY_SSL_HOSTNAME + "\"",
					"_validatePortalProperties", new Class<?>[0]);
			}

			try (SafeCloseable safeCloseable7 =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"TUNNEL_UTIL_VERIFY_SSL_HOSTNAME", "false", false)) {

				_assertSecurityException(
					"FIPS mode requires the property \"" +
						PropsKeys.TUNNEL_UTIL_VERIFY_SSL_HOSTNAME + "\"",
					"_validatePortalProperties", new Class<?>[0]);
			}
		}
	}

	@Test
	public void testValidateProviders() {
		Map<String, List<String>> allowedProviderNames =
			ReflectionTestUtil.getFieldValue(
				FIPSModeValidator.class, "_allowedProviderNames");

		for (String allowedProviderName : allowedProviderNames.keySet()) {
			_assertSecurityException(
				"are not allowed in FIPS mode for", "_validateProviders",
				new Class<?>[] {Provider[].class},
				(Object)new Provider[] {
					_createProvider(allowedProviderName),
					_createProvider(RandomTestUtil.randomString())
				});
		}
	}

	@Test
	public void testValidateRequiredPropertyValues() {
		String key = RandomTestUtil.randomString();

		ReflectionTestUtil.invoke(
			FIPSModeValidator.class, "_validateRequiredPropertyValues",
			new Class<?>[] {Function.class, Map.class},
			(Function<String, String>)curKey -> "PKIX",
			Map.of(key, new String[] {"PKIX"}));
		ReflectionTestUtil.invoke(
			FIPSModeValidator.class, "_validateRequiredPropertyValues",
			new Class<?>[] {Function.class, Map.class},
			(Function<String, String>)curKey -> "SSLv3, TLSv1",
			Map.of(key, new String[] {"TLSv1"}));
		ReflectionTestUtil.invoke(
			FIPSModeValidator.class, "_validateRequiredPropertyValues",
			new Class<?>[] {Function.class, Map.class},
			(Function<String, String>)curKey -> "TLSv1.2,TLSv1.3",
			Map.of(key, new String[] {"TLSv1.2"}));
		ReflectionTestUtil.invoke(
			FIPSModeValidator.class, "_validateRequiredPropertyValues",
			new Class<?>[] {Function.class, Map.class},
			(Function<String, String>)curKey -> "TRUE",
			Map.of(key, new String[] {"true"}));

		_assertSecurityException(
			"FIPS mode requires the property \"" + key + "\"",
			"_validateRequiredPropertyValues",
			new Class<?>[] {Function.class, Map.class},
			(Function<String, String>)curKey -> "SunPKIXFoo",
			Map.of(key, new String[] {"PKIX"}));
		_assertSecurityException(
			"FIPS mode requires the property \"" + key + "\"",
			"_validateRequiredPropertyValues",
			new Class<?>[] {Function.class, Map.class},
			(Function<String, String>)curKey -> "TLSv1.1",
			Map.of(key, new String[] {"TLSv1"}));
		_assertSecurityException(
			"FIPS mode requires the property \"" + key + "\"",
			"_validateRequiredPropertyValues",
			new Class<?>[] {Function.class, Map.class},
			(Function<String, String>)curKey -> "untrue",
			Map.of(key, new String[] {"true"}));
		_assertSecurityException(
			"FIPS mode requires the property \"" + key + "\"",
			"_validateRequiredPropertyValues",
			new Class<?>[] {Function.class, Map.class},
			(Function<String, String>)curKey -> null,
			Map.of(key, new String[] {"true"}));
		_assertSecurityException(
			"FIPS mode requires the property \"" + key +
				"\" to include \"TLSv1.3\"",
			"_validateRequiredPropertyValues",
			new Class<?>[] {Function.class, Map.class},
			(Function<String, String>)curKey -> "TLSv1.2",
			Map.of(key, new String[] {"TLSv1.2", "TLSv1.3"}));

		System.setProperty(key, "true");

		try {
			ReflectionTestUtil.invoke(
				FIPSModeValidator.class, "_validateRequiredPropertyValues",
				new Class<?>[] {Function.class, Map.class},
				(Function<String, String>)System::getProperty,
				Map.of(key, new String[] {"true"}));

			_assertSecurityException(
				"FIPS mode requires the property \"" + key + "\"",
				"_validateRequiredPropertyValues",
				new Class<?>[] {Function.class, Map.class},
				(Function<String, String>)Security::getProperty,
				Map.of(key, new String[] {"true"}));
		}
		finally {
			System.clearProperty(key);
		}
	}

	@Test
	public void testValidateSecureRandomProvider() {
		Object originalSecureRandom = ReflectionTestUtil.getFieldValue(
			SecureRandomUtil.class, "_random");

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			ReflectionTestUtil.setFieldValue(
				SecureRandomUtil.class, "_random",
				_createSecureRandom("BCFIPS"));

			ReflectionTestUtil.invoke(
				FIPSModeValidator.class, "_validateSecureRandomProvider",
				new Class<?>[0]);

			String providerName = RandomTestUtil.randomString();

			ReflectionTestUtil.setFieldValue(
				SecureRandomUtil.class, "_random",
				_createSecureRandom(providerName));

			_assertSecurityException(
				"The secure random provider \"" + providerName +
					"\" is not allowed in FIPS mode",
				"_validateSecureRandomProvider", new Class<?>[0]);
		}
		finally {
			ReflectionTestUtil.setFieldValue(
				SecureRandomUtil.class, "_random", originalSecureRandom);
		}
	}

	@Test
	public void testValidateSessionTimeout() {
		FIPSModeValidator.validateSessionTimeout(RandomTestUtil.randomInt());

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			FIPSModeValidator.validateSessionTimeout(720);

			FIPSModeTestUtil.assertSecurityException(
				"Session timeout must not be greater than 12 hours",
				() -> FIPSModeValidator.validateSessionTimeout(721));
		}
	}

	@Test
	public void testValidateURL() {
		FIPSModeValidator.validateURL(
			"ldap://" + RandomTestUtil.randomString());
		FIPSModeValidator.validateURL(
			"ldaps://" + RandomTestUtil.randomString());
		FIPSModeValidator.validateURL(null);

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			FIPSModeValidator.validateURL(
				"ldaps://" + RandomTestUtil.randomString());

			FIPSModeTestUtil.assertSecurityException(
				"protocol scheme", () -> FIPSModeValidator.validateURL(""));
			FIPSModeTestUtil.assertSecurityException(
				"protocol scheme",
				() -> FIPSModeValidator.validateURL(
					"ldap://" + RandomTestUtil.randomString()));
			FIPSModeTestUtil.assertSecurityException(
				"protocol scheme", () -> FIPSModeValidator.validateURL(null));
		}
	}

	@Test
	public void testWarnPlaintextSecrets() throws Exception {
		String obfuscatedKey = RandomTestUtil.randomString();
		Path path = Files.createTempFile(null, ".properties");

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"ADMIN_OBFUSCATED_PROPERTIES",
					new String[] {obfuscatedKey});
			LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				FIPSModeValidator.class.getName(), LoggerTestUtil.WARN)) {

			Files.write(
				path,
				Collections.singletonList(
					StringBundler.concat(
						obfuscatedKey, StringPool.EQUAL,
						RandomTestUtil.randomString())));

			ReflectionTestUtil.invoke(
				FIPSModeValidator.class, "_warnPlaintextSecrets",
				new Class<?>[] {List.class},
				Collections.singletonList(String.valueOf(path.toUri())));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				StringBundler.concat(
					"A value for property \"", obfuscatedKey, "\" in \"",
					path.getFileName(), "\" is stored in plaintext"),
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
		finally {
			Files.delete(path);
		}
	}

	private void _assertClusterLinkConfigurationSecurityException(
			String expectedMessage, String fileName, String key)
		throws Exception {

		PropsUtil.set(
			key,
			String.valueOf(
				DependenciesTestUtil.getDependencyAsFile(
					FIPSModeValidatorTest.class, fileName)));

		_assertSecurityException(
			expectedMessage, "_validateClusterLinkConfiguration",
			new Class<?>[0]);
	}

	private void _assertJWSAlgorithmNotAllowed(String algorithm) {
		FIPSModeTestUtil.assertSecurityException(
			"is not allowed in FIPS mode",
			() -> FIPSModeValidator.validateJWSAlgorithm(algorithm));
	}

	private void _assertJWSAlgorithmNotAllowed(String algorithm, byte[] key) {
		FIPSModeTestUtil.assertSecurityException(
			"is not allowed in FIPS mode",
			() -> FIPSModeValidator.validateJWSAlgorithm(algorithm, key));
	}

	private void _assertSecurityException(
		String expectedMessage, String methodName, Class<?>[] parameterTypes,
		Object... parameterValues) {

		FIPSModeTestUtil.assertSecurityException(
			expectedMessage,
			() -> ReflectionTestUtil.invoke(
				FIPSModeValidator.class, methodName, parameterTypes,
				parameterValues));
	}

	private Provider _createProvider(String name) {
		return new Provider(
			name, RandomTestUtil.randomString(),
			RandomTestUtil.randomString()) {
		};
	}

	private Random _createSecureRandom(String providerName) {
		Provider provider = _createProvider(providerName);

		return new Random() {

			public Provider getProvider() {
				return provider;
			}

		};
	}

	private Element _getElement(String fileName, String tagName)
		throws Exception {

		Document document = ReflectionTestUtil.invoke(
			FIPSModeValidator.class, "_readChannelPropertiesDocument",
			new Class<?>[] {String.class},
			String.valueOf(
				DependenciesTestUtil.getDependencyAsFile(
					FIPSModeValidatorTest.class, fileName)));

		NodeList nodeList = document.getElementsByTagName(tagName);

		return (Element)nodeList.item(0);
	}

}