/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.security.fips;

import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.encryptor.CompanyKeyResolver;
import com.liferay.portal.kernel.encryptor.EncryptorUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.security.SecureRandomUtil;
import com.liferay.portal.kernel.security.fips.FIPSModeValidationException.ValidationError;
import com.liferay.portal.kernel.security.fips.FIPSModeValidationException.ValidationErrorType;
import com.liferay.portal.kernel.security.pwd.PasswordEncryptor;
import com.liferay.portal.kernel.security.xml.SecureXMLFactoryProviderUtil;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.PropertiesUtil;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.TreeMapBuilder;
import com.liferay.portal.kernel.util.Validator;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import java.net.URL;

import java.nio.charset.StandardCharsets;

import java.security.Key;
import java.security.Provider;
import java.security.Security;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import org.xml.sax.InputSource;

/**
 * @author Caio Farias
 */
public class FIPSModeValidator {

	public static final int PASSWORDS_MIN_LENGTH = 14;

	public static Provider fetchProvider() {
		Provider[] providers = Security.getProviders();

		if (ArrayUtil.isEmpty(providers)) {
			return null;
		}

		return providers[0];
	}

	public static String[] getAllowedTLSCipherSuites(String[] tlsCipherSuites) {
		if (!PropsValues.FIPS_ENABLED) {
			return tlsCipherSuites;
		}

		return ArrayUtil.toStringArray(
			SetUtil.intersect(
				_allowedTLSCipherSuites, SetUtil.fromArray(tlsCipherSuites)));
	}

	public static String[] getAllowedTLSProtocols(String[] tlsProtocols) {
		if (!PropsValues.FIPS_ENABLED) {
			return tlsProtocols;
		}

		return ArrayUtil.toStringArray(
			SetUtil.intersect(
				_allowedTLSProtocols, SetUtil.fromArray(tlsProtocols)));
	}

	public static boolean isNotAllowedAlgorithm(String algorithm) {
		if (!PropsValues.FIPS_ENABLED) {
			return false;
		}

		return _isNotAllowedAlgorithm(algorithm);
	}

	public static boolean isNotAllowedEncryptedPassword(
		String encryptedPassword) {

		if (!PropsValues.FIPS_ENABLED || Validator.isNull(encryptedPassword)) {
			return false;
		}

		String algorithm = null;

		if (encryptedPassword.charAt(0) == CharPool.OPEN_CURLY_BRACE) {
			int index = encryptedPassword.indexOf(CharPool.CLOSE_CURLY_BRACE);

			if (index > 0) {
				algorithm = encryptedPassword.substring(1, index);
			}
		}
		else {
			algorithm = PropsUtil.get(
				PropsKeys.PASSWORDS_ENCRYPTION_ALGORITHM_LEGACY);
		}

		if (Validator.isNull(algorithm) ||
			!algorithm.startsWith(PasswordEncryptor.TYPE_PBKDF2) ||
			!algorithm.contains("SHA")) {

			return true;
		}

		return false;
	}

	public static boolean isNotAllowedPassword(String password) {
		if (!PropsValues.FIPS_ENABLED) {
			return false;
		}

		return _isNotAllowedPassword(password);
	}

	public static void validate() {
		List<ValidationError> validationErrors = new ArrayList<>();

		_validateAllowedPropertyValues(System::getProperty, validationErrors);
		_validateClusterLinkConfiguration(validationErrors);
		_validatePortalProperties(validationErrors);
		_validateRequiredPropertyValues(
			Security::getProperty, _requiredSecurityProperties,
			validationErrors);
		_validateRequiredPropertyValues(
			System::getProperty, _requiredSystemProperties, validationErrors);
		_validateSecurityProviders(validationErrors);

		_throwFIPSModeValidationException(validationErrors);
	}

	public static void validateAlgorithm(String algorithm) {
		if (!PropsValues.FIPS_ENABLED) {
			return;
		}

		_validateAlgorithm(algorithm);
	}

	public static void validateJWSAlgorithm(String algorithm) {
		if (!PropsValues.FIPS_ENABLED) {
			return;
		}

		if ((algorithm == null) || !_allowedJWSAlgorithms.contains(algorithm)) {
			throw new SecurityException(
				"JWS algorithm \"" + algorithm +
					"\" is not allowed in FIPS mode");
		}
	}

	public static void validateJWSAlgorithm(String algorithm, byte[] key) {
		if (!PropsValues.FIPS_ENABLED) {
			return;
		}

		if ((algorithm == null) ||
			!_allowedJWSHMACAlgorithmKeyLengths.containsKey(algorithm)) {

			throw new SecurityException(
				"JWS algorithm \"" + algorithm +
					"\" with a symmetric key is not allowed in FIPS mode");
		}

		int keyLength = _allowedJWSHMACAlgorithmKeyLengths.get(algorithm);

		if ((key == null) || (key.length < keyLength)) {
			throw new SecurityException(
				StringBundler.concat(
					"JWS algorithm \"", algorithm,
					"\" with a key shorter than ", keyLength,
					" bytes is not allowed in FIPS mode"));
		}
	}

	public static void validateKey(String algorithm, int keySize) {
		if (!PropsValues.FIPS_ENABLED) {
			return;
		}

		_validateKey(algorithm, keySize);
	}

	public static void validateKeyEncryptionKeys() {
		List<ValidationError> validationErrors = new ArrayList<>();

		_validateKeyEncryptionKeys(validationErrors);

		_throwFIPSModeValidationException(validationErrors);
	}

	public static void validatePassword(String password) {
		if (isNotAllowedPassword(password)) {
			throw new SecurityException(
				"Password must be at least " + PASSWORDS_MIN_LENGTH +
					" bytes in FIPS mode");
		}
	}

	public static void validatePasswordsEncryptionAlgorithm(String algorithm) {
		String upperCaseAlgorithm = StringUtil.toUpperCase(
			GetterUtil.getString(algorithm));

		if (!upperCaseAlgorithm.startsWith(PasswordEncryptor.TYPE_PBKDF2) ||
			!upperCaseAlgorithm.contains("SHA256")) {

			throw new SecurityException(
				"Algorithm \"" + algorithm + "\" is not allowed in FIPS mode");
		}

		Matcher matcher = _pbkdf2Pattern.matcher(upperCaseAlgorithm);

		if (!matcher.matches()) {
			throw new SecurityException(
				StringBundler.concat(
					"Algorithm \"", algorithm,
					"\" must include the output length and iteration count in ",
					"FIPS mode"));
		}

		int keySize = GetterUtil.getInteger(matcher.group(1));

		if (keySize < _PASSWORDS_ENCRYPTION_ALGORITHM_KEY_SIZE_MIN) {
			throw new SecurityException(
				StringBundler.concat(
					"PBKDF2 output length ", keySize,
					" bits is below the minimum allowed value of ",
					_PASSWORDS_ENCRYPTION_ALGORITHM_KEY_SIZE_MIN, " bits"));
		}

		int rounds = GetterUtil.getInteger(matcher.group(2));

		if (rounds < _PASSWORDS_ENCRYPTION_ALGORITHM_ROUNDS_MIN) {
			throw new SecurityException(
				StringBundler.concat(
					"PBKDF2 iteration count ", rounds,
					" is below the minimum allowed value of ",
					_PASSWORDS_ENCRYPTION_ALGORITHM_ROUNDS_MIN));
		}
	}

	public static void validatePortalConfiguration() {
		List<ValidationError> validationErrors = new ArrayList<>();

		_validateClusterLinkConfiguration(validationErrors);
		_validateKeyEncryptionKeys(validationErrors);
		_validatePortalProperties(validationErrors);

		_throwFIPSModeValidationException(validationErrors);
	}

	public static void validateSessionTimeout(int sessionTimeout) {
		if (!PropsValues.FIPS_ENABLED) {
			return;
		}

		_validateSessionTimeout(sessionTimeout);
	}

	public static void validateURL(String url) {
		if (!PropsValues.FIPS_ENABLED ||
			(Validator.isNotNull(url) &&
			 StringUtil.startsWith(url, "ldaps://"))) {

			return;
		}

		throw new SecurityException(
			"URL protocol scheme is not allowed in FIPS mode");
	}

	private static List<String> _getPlaintextSecretProperties(
		Properties properties) {

		List<String> plaintextSecretProperties = new ArrayList<>();

		for (String key : PropsValues.ADMIN_OBFUSCATED_PROPERTIES) {
			String value = properties.getProperty(key);

			if (Validator.isNull(value)) {
				continue;
			}

			value = value.trim();

			if (value.startsWith("${") && value.endsWith("}")) {
				continue;
			}

			plaintextSecretProperties.add(key);
		}

		return plaintextSecretProperties;
	}

	private static boolean _isNotAllowedAlgorithm(String algorithm) {
		if (Validator.isNull(algorithm)) {
			return true;
		}

		for (String allowedAlgorithm : _allowedAlgorithms) {
			if (StringUtil.startsWith(algorithm, allowedAlgorithm)) {
				return false;
			}
		}

		return true;
	}

	private static boolean _isNotAllowedPassword(String password) {
		byte[] bytes = password.getBytes(StandardCharsets.UTF_8);

		if (bytes.length >= PASSWORDS_MIN_LENGTH) {
			return false;
		}

		return true;
	}

	private static Document _readChannelPropertiesDocument(
		String channelPropertiesLocation) {

		File file = new File(channelPropertiesLocation);

		if (!file.isFile()) {
			throw new SecurityException(
				"The cluster link channel properties \"" +
					channelPropertiesLocation +
						"\" must be a file in FIPS mode");
		}

		try (InputStream inputStream = new FileInputStream(file)) {
			DocumentBuilderFactory documentBuilderFactory =
				SecureXMLFactoryProviderUtil.newDocumentBuilderFactory();

			DocumentBuilder documentBuilder =
				documentBuilderFactory.newDocumentBuilder();

			documentBuilder.setEntityResolver(
				(publicId, systemId) -> new InputSource(
					new StringReader(StringPool.BLANK)));

			return documentBuilder.parse(
				new InputSource(
					new StringReader(StringUtil.read(inputStream))));
		}
		catch (IOException ioException) {
			throw new SecurityException(
				"Unable to read the cluster link channel properties \"" +
					channelPropertiesLocation + "\" in FIPS mode",
				ioException);
		}
		catch (Exception exception) {
			throw new SecurityException(
				"Unable to parse the cluster link channel properties \"" +
					channelPropertiesLocation + "\" in FIPS mode",
				exception);
		}
	}

	private static void _throwFIPSModeValidationException(
		List<ValidationError> validationErrors) {

		if (validationErrors.isEmpty()) {
			return;
		}

		FIPSModeValidationException fipsModeValidationException =
			new FIPSModeValidationException();

		fipsModeValidationException.setValidationErrors(validationErrors);

		for (ValidationError validationError : validationErrors) {
			fipsModeValidationException.addSuppressed(
				validationError.getSecurityException());
		}

		throw fipsModeValidationException;
	}

	private static void _validate(
		Runnable runnable, List<ValidationError> validationErrors,
		ValidationErrorType validationErrorType) {

		try {
			runnable.run();
		}
		catch (SecurityException securityException) {
			validationErrors.add(
				new ValidationError(securityException, validationErrorType));
		}
	}

	private static void _validateAlgorithm(String algorithm) {
		if (_isNotAllowedAlgorithm(algorithm)) {
			throw new SecurityException(
				"Algorithm \"" + algorithm + "\" is not allowed in FIPS mode");
		}
	}

	private static void _validateAllowedPropertyValues(
		Function<String, String> function,
		List<ValidationError> validationErrors) {

		for (Map.Entry<String, String[]> entry :
				_allowedSystemProperties.entrySet()) {

			_validate(
				() -> _validateAllowedPropertyValues(
					entry.getValue(), entry.getKey(),
					StringUtil.removeChar(
						function.apply(entry.getKey()), CharPool.SPACE)),
				validationErrors,
				ValidationErrorType.TLS_AND_CERTIFICATE_REVOCATION);
		}
	}

	private static void _validateAllowedPropertyValues(
		String[] allowedValues, String key, String value) {

		if (ArrayUtil.containsAll(
				allowedValues, StringUtil.split(value, CharPool.COMMA))) {

			return;
		}

		throw new SecurityException(
			StringBundler.concat(
				"FIPS mode requires the property \"", key,
				"\" to be set to only ", Arrays.toString(allowedValues)));
	}

	private static void _validateClusterLinkChannelAuthElement(
		Element authElement, String channelPropertiesLocation) {

		String authClass = authElement.getAttribute("auth_class");

		if (authClass.equals("org.jgroups.auth.X509Token")) {
			return;
		}

		throw new SecurityException(
			StringBundler.concat(
				"The cluster link channel properties \"",
				channelPropertiesLocation,
				"\" must authenticate cluster members with ",
				"\"org.jgroups.auth.X509Token\" in FIPS mode"));
	}

	private static void _validateClusterLinkChannelConfiguration(
		String channelPropertiesLocation) {

		Document document = _readChannelPropertiesDocument(
			channelPropertiesLocation);

		NodeList nodeList = document.getElementsByTagName(StringPool.STAR);

		for (int i = 0; i < nodeList.getLength(); i++) {
			Element element = (Element)nodeList.item(i);

			String tagName = element.getTagName();

			if (!(tagName.equals("AUTH") || tagName.contains("ENCRYPT"))) {
				continue;
			}

			if (tagName.equals("AUTH")) {
				_validateClusterLinkChannelAuthElement(
					element, channelPropertiesLocation);
			}
			else if (tagName.equals("SYM_ENCRYPT")) {
				_validateClusterLinkChannelSymEncryptElement(element);
			}
			else {
				throw new SecurityException(
					StringBundler.concat(
						"The cluster link channel properties \"",
						channelPropertiesLocation,
						"\" must encrypt intracluster traffic with ",
						"\"SYM_ENCRYPT\" in FIPS mode"));
			}
		}
	}

	private static void _validateClusterLinkChannelSymEncryptElement(
		Element symEncryptElement) {

		String symAlgorithm = symEncryptElement.getAttribute("sym_algorithm");

		if (!Objects.equals(symAlgorithm, "AES/CBC/PKCS5Padding")) {
			throw new SecurityException(
				"Transformation \"" + symAlgorithm +
					"\" is not allowed in FIPS mode");
		}

		String[] symAlgorithmParts = StringUtil.split(
			symAlgorithm, CharPool.SLASH);

		_validateKey(
			symAlgorithmParts[0],
			GetterUtil.getInteger(
				symEncryptElement.getAttribute("sym_keylength")));

		int symIVLength = GetterUtil.getInteger(
			symEncryptElement.getAttribute("sym_iv_length"));

		if (symIVLength != 16) {
			throw new SecurityException(
				"Initialization vector size " + symIVLength +
					" is not allowed in FIPS mode");
		}

		String providerName = symEncryptElement.getAttribute("provider");

		if (Validator.isNotNull(providerName) &&
			!_allowedProviderNames.containsKey(providerName)) {

			throw new SecurityException(
				"Security provider \"" + providerName +
					"\" is not allowed in FIPS mode");
		}
	}

	private static void _validateClusterLinkConfiguration(
		List<ValidationError> validationErrors) {

		if (!PropsValues.CLUSTER_LINK_ENABLED) {
			return;
		}

		_validate(
			() -> _validateAllowedPropertyValues(
				new String[] {"BCFKS"},
				PropsKeys.CLUSTER_LINK_AUTH_KEYSTORE_TYPE,
				StringUtil.toUpperCase(
					PropsUtil.get(PropsKeys.CLUSTER_LINK_AUTH_KEYSTORE_TYPE))),
			validationErrors, ValidationErrorType.CLUSTER_LINK);
		_validate(
			() -> _validateClusterLinkChannelConfiguration(
				GetterUtil.getString(
					PropsUtil.get(
						PropsKeys.CLUSTER_LINK_CHANNEL_PROPERTIES_CONTROL))),
			validationErrors, ValidationErrorType.CLUSTER_LINK);

		Properties properties = PropsUtil.getProperties(
			PropsKeys.CLUSTER_LINK_CHANNEL_PROPERTIES_TRANSPORT, true);

		for (Object channelPropertiesLocation : properties.values()) {
			_validate(
				() -> _validateClusterLinkChannelConfiguration(
					GetterUtil.getString(channelPropertiesLocation)),
				validationErrors, ValidationErrorType.CLUSTER_LINK);
		}
	}

	private static void _validateDefaultAdminPassword(
		String defaultAdminPassword) {

		if (Validator.isNotNull(defaultAdminPassword) &&
			_isNotAllowedPassword(defaultAdminPassword)) {

			throw new SecurityException(
				StringBundler.concat(
					"FIPS mode requires the property \"",
					PropsKeys.DEFAULT_ADMIN_PASSWORD, "\" to be at least ",
					PASSWORDS_MIN_LENGTH, " bytes"));
		}
	}

	private static void _validateFIPSProvider(Provider[] providers) {
		if (ArrayUtil.isEmpty(providers)) {
			throw new SecurityException("There are no security providers");
		}

		Provider provider = providers[0];

		String name = provider.getName();

		if (Validator.isNull(name) ||
			!_allowedProviderNames.containsKey(name)) {

			throw new SecurityException(
				"The first security provider \"" + name +
					"\" is not allowed in FIPS mode");
		}

		try {
			Class<?> providerClass = provider.getClass();

			ClassLoader classLoader = providerClass.getClassLoader();

			Method isInApprovedOnlyModeMethod =
				ReflectionUtil.getDeclaredMethod(
					Class.forName(
						"org.bouncycastle.crypto.CryptoServicesRegistrar", true,
						classLoader),
					"isInApprovedOnlyMode");

			if (!GetterUtil.getBoolean(
					isInApprovedOnlyModeMethod.invoke(null))) {

				throw new SecurityException(
					"\"BCFIPS\" is not in approved only mode");
			}

			Class<?> fipsStatusClass = Class.forName(
				"org.bouncycastle.crypto.fips.FipsStatus", true, classLoader);

			Method isReadyMethod = ReflectionUtil.getDeclaredMethod(
				fipsStatusClass, "isReady");

			if (!GetterUtil.getBoolean(isReadyMethod.invoke(null))) {
				Method getStatusMessageMethod =
					ReflectionUtil.getDeclaredMethod(
						fipsStatusClass, "getStatusMessage");

				throw new SecurityException(
					"\"BCFIPS\" integrity self test failed: " +
						getStatusMessageMethod.invoke(null));
			}
		}
		catch (SecurityException securityException) {
			throw securityException;
		}
		catch (Throwable throwable) {
			Throwable causeThrowable = throwable.getCause();

			if (causeThrowable == null) {
				causeThrowable = throwable;
			}

			String message = causeThrowable.getMessage();

			if (message == null) {
				message = causeThrowable.toString();
			}

			throw new SecurityException(
				"FIPS provider integrity failed: " + message, causeThrowable);
		}
	}

	private static void _validateKey(String algorithm, int keySize) {
		_validateAlgorithm(algorithm);

		if ((keySize == 0) || _allowedSymmetricKeySizes.contains(keySize)) {
			return;
		}

		throw new SecurityException(
			"Key size " + keySize + " is not allowed in FIPS mode");
	}

	private static void _validateKeyEncryptionKey(
		long companyId, CompanyKeyResolver companyKeyResolver) {

		try {
			if (!companyKeyResolver.isEnabled(companyId)) {
				return;
			}

			Key key = EncryptorUtil.generateKey();

			Key unwrappedKey = companyKeyResolver.unwrapKey(
				companyId, companyKeyResolver.wrapKey(companyId, key));

			if (!Arrays.equals(key.getEncoded(), unwrappedKey.getEncoded())) {
				throw new SecurityException(
					"The key encryption key for company " + companyId +
						" did not return the key it wrapped");
			}
		}
		catch (SecurityException securityException) {
			throw securityException;
		}
		catch (Exception exception) {
			throw new SecurityException(
				StringBundler.concat(
					"Unable to reach the key encryption key for company ",
					companyId, ": ", exception.getMessage()),
				exception);
		}
	}

	private static void _validateKeyEncryptionKeys(
		List<ValidationError> validationErrors) {

		CompanyKeyResolver companyKeyResolver =
			_companyKeyResolverSnapshot.get();

		if (companyKeyResolver == null) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Unable to check the key encryption keys because no " +
						"company key resolver is available");
			}

			return;
		}

		CompanyLocalServiceUtil.forEachCompanyId(
			companyId -> _validate(
				() -> _validateKeyEncryptionKey(companyId, companyKeyResolver),
				validationErrors, ValidationErrorType.KEY_ENCRYPTION_KEY));
	}

	private static void _validateObjectEncryptionAlgorithm(
		String objectEncryptionAlgorithm) {

		if (Validator.isNull(objectEncryptionAlgorithm) ||
			StringUtil.equalsIgnoreCase(objectEncryptionAlgorithm, "AES")) {

			return;
		}

		throw new SecurityException(
			StringBundler.concat(
				"FIPS mode requires the property \"",
				PropsKeys.OBJECT_ENCRYPTION_ALGORITHM,
				"\" to be \"AES\" and encrypted object field values to be ",
				"reencrypted with AES"));
	}

	private static void _validatePasswordsDefaultPolicyMinLength(
		int passwordsDefaultPolicyMinLength) {

		if (passwordsDefaultPolicyMinLength < PASSWORDS_MIN_LENGTH) {
			throw new SecurityException(
				StringBundler.concat(
					"FIPS mode requires the property \"",
					PropsKeys.PASSWORDS_DEFAULT_POLICY_MIN_LENGTH,
					"\" to be at least ", PASSWORDS_MIN_LENGTH));
		}
	}

	private static void _validatePortalProperties(
		List<ValidationError> validationErrors) {

		if (GetterUtil.getBoolean(PropsUtil.get(PropsKeys.AUTH_MAC_ALLOW))) {
			_validate(
				() -> _validateAlgorithm(
					PropsUtil.get(PropsKeys.AUTH_MAC_ALGORITHM)),
				validationErrors, ValidationErrorType.ENCRYPTION_ALGORITHMS);
		}

		_validate(
			() -> _validateAlgorithm(
				PropsUtil.get(PropsKeys.COMPANY_ENCRYPTION_ALGORITHM)),
			validationErrors, ValidationErrorType.ENCRYPTION_ALGORITHMS);
		_validate(
			() -> _validateAlgorithm(
				PropsValues.TUNNELING_SERVLET_ENCRYPTION_ALGORITHM),
			validationErrors, ValidationErrorType.ENCRYPTION_ALGORITHMS);
		_validate(
			() -> _validateDefaultAdminPassword(
				PropsValues.DEFAULT_ADMIN_PASSWORD),
			validationErrors, ValidationErrorType.PASSWORDS);
		_validate(
			() -> _validateObjectEncryptionAlgorithm(
				PropsValues.OBJECT_ENCRYPTION_ALGORITHM),
			validationErrors, ValidationErrorType.ENCRYPTION_ALGORITHMS);
		_validate(
			() -> _validatePasswordsDefaultPolicyMinLength(
				PropsValues.PASSWORDS_DEFAULT_POLICY_MIN_LENGTH),
			validationErrors, ValidationErrorType.PASSWORDS);
		_validate(
			() -> validatePasswordsEncryptionAlgorithm(
				PropsUtil.get(PropsKeys.PASSWORDS_ENCRYPTION_ALGORITHM)),
			validationErrors, ValidationErrorType.PASSWORDS);
		_validate(
			() -> _validateSessionTimeout(PropsValues.SESSION_TIMEOUT),
			validationErrors, ValidationErrorType.SESSION_TIMEOUT);
		_validate(
			() -> _validateTunnelUtilVerifySSLHostname(
				PropsUtil.get(PropsKeys.TUNNEL_UTIL_VERIFY_SSL_HOSTNAME)),
			validationErrors,
			ValidationErrorType.TLS_AND_CERTIFICATE_REVOCATION);

		_warnPlaintextSecrets(PropsUtil.getLoadedSources());
	}

	private static void _validateProviders(Provider[] providers) {
		if (ArrayUtil.isEmpty(providers)) {
			return;
		}

		Provider provider = providers[0];

		String name = provider.getName();

		if (Validator.isNull(name) ||
			!_allowedProviderNames.containsKey(name)) {

			return;
		}

		List<String> allowedProviderNames = _allowedProviderNames.get(name);

		Provider[] notAllowedProviders = ArrayUtil.filter(
			providers,
			curProvider ->
				!curProvider.equals(provider) &&
				!allowedProviderNames.contains(curProvider.getName()));

		if (ArrayUtil.isEmpty(notAllowedProviders)) {
			return;
		}

		throw new SecurityException(
			StringBundler.concat(
				"The security providers ", Arrays.toString(notAllowedProviders),
				" are not allowed in FIPS mode for ", provider.getName()));
	}

	private static void _validateRequiredPropertyValues(
		Function<String, String> function, Map<String, String[]> propertiesMap,
		List<ValidationError> validationErrors) {

		for (Map.Entry<String, String[]> entry : propertiesMap.entrySet()) {
			_validate(
				() -> _validateRequiredPropertyValues(
					entry.getKey(), entry.getValue(),
					StringUtil.removeChar(
						function.apply(entry.getKey()), CharPool.SPACE)),
				validationErrors,
				ValidationErrorType.TLS_AND_CERTIFICATE_REVOCATION);
		}
	}

	private static void _validateRequiredPropertyValues(
		String key, String[] requiredValues, String value) {

		for (String requiredValue : requiredValues) {
			if (StringUtil.containsIgnoreCase(value, requiredValue)) {
				continue;
			}

			throw new SecurityException(
				StringBundler.concat(
					"FIPS mode requires the property \"", key,
					"\" to include \"", requiredValue, "\""));
		}
	}

	private static void _validateSecureRandomProvider() {
		try {
			Field field = ReflectionUtil.getDeclaredField(
				SecureRandomUtil.class, "_random");

			Object secureRandom = field.get(null);

			Method getProviderMethod = ReflectionUtil.getDeclaredMethod(
				secureRandom.getClass(), "getProvider");

			Provider provider = (Provider)getProviderMethod.invoke(
				secureRandom);

			String providerName = provider.getName();

			if (Validator.isNull(providerName) ||
				!_allowedProviderNames.containsKey(providerName)) {

				throw new SecurityException(
					"The secure random provider \"" + providerName +
						"\" is not allowed in FIPS mode");
			}
		}
		catch (SecurityException securityException) {
			throw securityException;
		}
		catch (Throwable throwable) {
			throw new SecurityException(
				"Unable to determine the default SecureRandom provider",
				throwable);
		}
	}

	private static void _validateSecurityProviders(
		List<ValidationError> validationErrors) {

		Provider[] providers = Security.getProviders();

		_validate(
			() -> _validateFIPSProvider(providers), validationErrors,
			ValidationErrorType.SECURITY_PROVIDERS);
		_validate(
			() -> _validateProviders(providers), validationErrors,
			ValidationErrorType.SECURITY_PROVIDERS);

		_validate(
			FIPSModeValidator::_validateSecureRandomProvider, validationErrors,
			ValidationErrorType.SECURITY_PROVIDERS);
	}

	private static void _validateSessionTimeout(int sessionTimeout) {
		if (sessionTimeout <= 720) {
			return;
		}

		throw new SecurityException(
			"Session timeout must not be greater than 12 hours in FIPS mode");
	}

	private static void _validateTunnelUtilVerifySSLHostname(
		String tunnelUtilVerifySSLHostname) {

		if (!GetterUtil.getBoolean(tunnelUtilVerifySSLHostname)) {
			throw new SecurityException(
				"FIPS mode requires the property \"" +
					PropsKeys.TUNNEL_UTIL_VERIFY_SSL_HOSTNAME +
						"\" to be enabled");
		}
	}

	private static void _warnPlaintextSecrets(List<String> sources) {
		List<String> messages = new ArrayList<>();

		for (String source : sources) {
			String fileName = source.substring(source.lastIndexOf('/') + 1);

			if (fileName.equals("portal.properties")) {
				continue;
			}

			Properties properties = null;

			try {
				properties = PropertiesUtil.load(new URL(source));
			}
			catch (IOException ioException) {
				continue;
			}

			for (String key : _getPlaintextSecretProperties(properties)) {
				messages.add(
					StringBundler.concat(
						"property \"", key, "\" in \"", fileName, "\""));
			}
		}

		if (!messages.isEmpty() && _log.isWarnEnabled()) {
			_log.warn(
				"A value for " + StringUtil.merge(messages, ", ") +
					" is stored in plaintext");
		}
	}

	private static final int _PASSWORDS_ENCRYPTION_ALGORITHM_KEY_SIZE_MIN = 112;

	private static final int _PASSWORDS_ENCRYPTION_ALGORITHM_ROUNDS_MIN =
		1300000;

	private static final Log _log = LogFactoryUtil.getLog(
		FIPSModeValidator.class);

	private static final Set<String> _allowedAlgorithms = Set.of(
		"AES", "HmacSHA256", "HmacSHA384", "HmacSHA512", "PBKDF2WithHmacSHA256",
		"PBKDF2WithHmacSHA384", "PBKDF2WithHmacSHA512", "SHA-256", "SHA-384",
		"SHA-512");
	private static final Set<String> _allowedJWSAlgorithms = Set.of(
		"ES256", "ES384", "ES512", "EdDSA", "PS256", "PS384", "PS512", "RS256",
		"RS384", "RS512");
	private static final Map<String, Integer>
		_allowedJWSHMACAlgorithmKeyLengths = Map.of(
			"HS256", 32, "HS384", 48, "HS512", 64);
	private static final Map<String, List<String>> _allowedProviderNames =
		Map.of(
			"BCFIPS",
			List.of(
				"BCJSSE", "JdkLDAP", "JdkSASL", "SUN", "SunJCE", "SunJGSS",
				"SunSASL", "XMLDSig"));
	private static final Set<Integer> _allowedSymmetricKeySizes = Set.of(
		128, 192, 256);
	private static final Map<String, String[]> _allowedSystemProperties =
		Map.of("jdk.tls.client.protocols", new String[] {"TLSv1.2", "TLSv1.3"});
	private static final Set<String> _allowedTLSCipherSuites = Set.of(
		"TLS_AES_128_GCM_SHA256", "TLS_AES_256_GCM_SHA384",
		"TLS_ECDHE_ECDSA_WITH_AES_128_GCM_SHA256",
		"TLS_ECDHE_ECDSA_WITH_AES_256_GCM_SHA384",
		"TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256",
		"TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384");
	private static final Set<String> _allowedTLSProtocols = Set.of(
		"TLSv1.2", "TLSv1.3");
	private static final Snapshot<CompanyKeyResolver>
		_companyKeyResolverSnapshot = new Snapshot<>(
			FIPSModeValidator.class, CompanyKeyResolver.class, null, true);
	private static final Pattern _pbkdf2Pattern = Pattern.compile(
		"^[^/]*/([0-9]+)/([0-9]+)$");
	private static final Map<String, String[]> _requiredSecurityProperties =
		TreeMapBuilder.put(
			"jdk.tls.disabledAlgorithms",
			new String[] {"SSLv3", "TLS_RSA_*", "TLSv1", "TLSv1.1"}
		).put(
			"ocsp.enable", new String[] {"true"}
		).put(
			"ssl.TrustManagerFactory.algorithm", new String[] {"PKIX"}
		).build();
	private static final Map<String, String[]> _requiredSystemProperties =
		TreeMapBuilder.put(
			"com.sun.net.ssl.checkRevocation", new String[] {"true"}
		).put(
			"com.sun.security.enableCRLDP", new String[] {"true"}
		).build();

}