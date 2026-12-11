/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.key.internal.secret;

import aQute.bnd.annotation.metatype.Meta;

import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.cache.PortalCache;
import com.liferay.portal.kernel.cache.PortalCacheHelperUtil;
import com.liferay.portal.kernel.cache.PortalCacheManagerNames;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.security.fips.FIPSAuditEvent;
import com.liferay.portal.kernel.security.fips.FIPSAuditUtil;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.settings.CompanyServiceSettingsLocator;
import com.liferay.portal.kernel.settings.GroupServiceSettingsLocator;
import com.liferay.portal.kernel.settings.PortletInstanceSettingsLocator;
import com.liferay.portal.kernel.settings.Settings;
import com.liferay.portal.kernel.settings.SettingsLocator;
import com.liferay.portal.kernel.settings.SettingsLocatorHelper;
import com.liferay.portal.kernel.settings.SystemSettingsLocator;
import com.liferay.portal.kernel.settings.definition.ConfigurationPidMapping;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.key.KeyReference;
import com.liferay.portal.security.key.KeyReferenceUtil;
import com.liferay.portal.security.key.internal.profile.configuration.KeyManagerConfiguration;
import com.liferay.portal.security.key.secret.ConfigurationSecretContext;
import com.liferay.portal.security.key.secret.PortalPreferencesSecretContext;
import com.liferay.portal.security.key.secret.Secret;
import com.liferay.portal.security.key.secret.SecretContext;
import com.liferay.portal.security.key.secret.SecretManager;
import com.liferay.portal.security.key.secret.SecretResolver;
import com.liferay.portal.security.key.secret.SettingsSecretContext;
import com.liferay.portal.security.key.secret.exception.SecretException;
import com.liferay.portal.security.key.spi.profile.KeyManagerProfile;
import com.liferay.portal.security.key.spi.profile.KeyManagerProfileRegistry;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.SequencedMap;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Pedro Victor Silvestre
 */
@Component(
	configurationPid = "com.liferay.portal.security.key.internal.profile.configuration.KeyManagerConfiguration",
	service = SecretResolver.class
)
public class SecretResolverImpl implements SecretResolver {

	public static final String PORTAL_CACHE_NAME =
		SecretResolverImpl.class.getName();

	public static String getKey(long companyId, String keyReferenceString) {
		return StringBundler.concat(
			companyId, StringPool.POUND, keyReferenceString);
	}

	@Override
	public void delete(
		long companyId, SecretContext secretContext, String value) {

		if (!KeyReferenceUtil.isKeyReference(value)) {
			return;
		}

		try {
			SequencedMap<String, Long> secretIdentifiers =
				_getSecretIdentifiers(secretContext);

			Map.Entry<String, Long> entry = secretIdentifiers.firstEntry();

			KeyReference keyReference = _getKeyReference(value);

			_secretManager.deleteSecret(
				_getScopeCompanyId(
					companyId, keyReference.getIdentifier(), "delete",
					Collections.singletonMap(entry.getKey(), entry.getValue())),
				keyReference);
		}
		catch (PortalException portalException) {
			ReflectionUtil.throwException(portalException);
		}
	}

	@Override
	public String resolve(
		long companyId, SecretContext secretContext, String value) {

		if (!KeyReferenceUtil.isKeyReference(value)) {
			return value;
		}

		try {
			KeyReference keyReference = _getKeyReference(value);

			long scopeCompanyId = _getScopeCompanyId(
				companyId, keyReference.getIdentifier(), "resolve",
				_getSecretIdentifiers(secretContext));

			String key = getKey(scopeCompanyId, value);

			String resolvedValue = _portalCache.get(key);

			if (resolvedValue != null) {
				return resolvedValue;
			}

			try (Secret secret = _secretManager.getSecret(
					scopeCompanyId, keyReference)) {

				resolvedValue = new String(secret.getChars());
			}

			_portalCache.put(key, resolvedValue, 600);

			return resolvedValue;
		}
		catch (PortalException portalException) {
			return ReflectionUtil.throwException(portalException);
		}
	}

	@Override
	public String resolve(long companyId, String value) {
		if (!KeyReferenceUtil.isKeyReference(value)) {
			return value;
		}

		try {
			KeyReference keyReference = _getKeyReference(value);

			if (companyId != CompanyConstants.SYSTEM) {
				KeyManagerProfile keyManagerProfile =
					_keyManagerProfileRegistry.getActiveKeyManagerProfile();

				if ((keyManagerProfile != null) &&
					Objects.equals(
						keyReference.getProviderId(),
						keyManagerProfile.getSystemSecretProviderId())) {

					companyId = CompanyConstants.SYSTEM;
				}
			}

			String key = getKey(companyId, value);

			String resolvedValue = _portalCache.get(key);

			if (resolvedValue != null) {
				return resolvedValue;
			}

			try (Secret secret = _secretManager.getSecret(
					companyId, keyReference)) {

				resolvedValue = new String(secret.getChars());
			}

			_portalCache.put(key, resolvedValue, 600);

			return resolvedValue;
		}
		catch (SecretException secretException) {
			return ReflectionUtil.throwException(secretException);
		}
	}

	@Override
	public String resolve(long companyId, String identifier, String value) {
		KeyReference keyReference = KeyReferenceUtil.parseKeyReference(value);

		if ((keyReference == null) ||
			!Objects.equals(identifier, keyReference.getIdentifier())) {

			return value;
		}

		return resolve(companyId, value);
	}

	@Override
	public String store(
		long companyId, SecretContext secretContext, String value) {

		if (!PropsValues.FIPS_ENABLED || Validator.isNull(value)) {
			return value;
		}

		try {
			SequencedMap<String, Long> secretIdentifiers =
				_getSecretIdentifiers(secretContext);

			if (KeyReferenceUtil.isKeyReference(value)) {
				KeyReference keyReference = _getKeyReference(value);

				_getScopeCompanyId(
					companyId, keyReference.getIdentifier(), "store",
					secretIdentifiers);

				return value;
			}

			Map.Entry<String, Long> entry = secretIdentifiers.firstEntry();

			String identifier = entry.getKey();

			return _store(
				_getScopeCompanyId(
					companyId, identifier, "store", secretIdentifiers),
				identifier, value);
		}
		catch (PortalException portalException) {
			return ReflectionUtil.throwException(portalException);
		}
	}

	@Override
	public String store(long companyId, String identifier, String value) {
		if (!PropsValues.FIPS_ENABLED || Validator.isNull(value)) {
			return value;
		}

		try {
			if (KeyReferenceUtil.isKeyReference(value)) {
				KeyReference keyReference = KeyReferenceUtil.parseKeyReference(
					value);

				if (keyReference == null) {
					throw new SecretException(
						"Unable to parse the key reference");
				}

				String keyReferenceIdentifier = keyReference.getIdentifier();

				if (Objects.equals(identifier, keyReferenceIdentifier) ||
					(identifier.startsWith(_IDENTIFIER_PREFIX_PREFERENCE) &&
					 keyReferenceIdentifier.startsWith(
						 _IDENTIFIER_PREFIX_PREFERENCE) &&
					 Objects.equals(
						 StringUtil.extractLast(identifier, CharPool.SLASH),
						 StringUtil.extractLast(
							 keyReferenceIdentifier, CharPool.SLASH)))) {

					return value;
				}

				throw new SecretException(
					StringBundler.concat(
						"Unable to store \"", identifier,
						"\" because it references \"", keyReferenceIdentifier,
						"\""));
			}

			return _store(companyId, identifier, value);
		}
		catch (SecretException secretException) {
			return ReflectionUtil.throwException(secretException);
		}
	}

	@Activate
	@Modified
	protected void activate(Map<String, Object> properties) {
		_keyManagerConfiguration = ConfigurableUtil.createConfigurable(
			KeyManagerConfiguration.class, properties);

		_portalCache = PortalCacheHelperUtil.getPortalCache(
			PortalCacheManagerNames.SINGLE_VM, PORTAL_CACHE_NAME);
	}

	@Deactivate
	protected void deactivate() {
		PortalCacheHelperUtil.removePortalCache(
			PortalCacheManagerNames.SINGLE_VM, PORTAL_CACHE_NAME);
	}

	private KeyReference _getKeyReference(String keyReferenceString)
		throws SecretException {

		KeyReference keyReference = KeyReferenceUtil.parseKeyReference(
			keyReferenceString);

		if (keyReference == null) {
			throw new SecretException("Unable to parse the key reference");
		}

		if (keyReference.getType() != KeyReference.Type.SECRET) {
			throw new SecretException("Only secret references are supported");
		}

		return keyReference;
	}

	private String _getPreferenceSecretIdentifier(
		String key, ExtendedObjectClassDefinition.Scope scope, Object scopePK,
		String settingsId) {

		return StringBundler.concat(
			_IDENTIFIER_PREFIX_PREFERENCE, settingsId, StringPool.SLASH,
			scope.getValue(), StringPool.SLASH, scopePK, StringPool.SLASH, key);
	}

	private long _getScopeCompanyId(
			long companyId, String identifier, String operation,
			Map<String, Long> secretIdentifiers)
		throws SecretException {

		Long scopeCompanyId = secretIdentifiers.get(identifier);

		if ((scopeCompanyId != null) &&
			((scopeCompanyId == CompanyConstants.SYSTEM) ||
			 (scopeCompanyId == companyId))) {

			return scopeCompanyId;
		}

		FIPSAuditEvent fipsAuditEvent = new FIPSAuditEvent(
			"secret-reference-refused", FIPSAuditEvent.Severity.WARNING);

		fipsAuditEvent.put("company-id", companyId);
		fipsAuditEvent.put("identifier", identifier);
		fipsAuditEvent.put("operation", operation);

		FIPSAuditUtil.write(fipsAuditEvent);

		throw new SecretException(
			StringBundler.concat(
				"Unable to ", operation, " the secret reference \"", identifier,
				"\" in this secret context"));
	}

	private SequencedMap<String, Long> _getSecretIdentifiers(
			SecretContext secretContext)
		throws PortalException {

		SequencedMap<String, Long> secretIdentifiers = new LinkedHashMap<>();

		if (secretContext instanceof
				ConfigurationSecretContext configurationSecretContext) {

			Map<String, Object> properties =
				configurationSecretContext.getProperties();

			secretIdentifiers.put(
				SecretIdentifierUtil.getSecretIdentifier(
					configurationSecretContext),
				MapUtil.getLong(
					properties,
					ExtendedObjectClassDefinition.Scope.COMPANY.
						getPropertyKey(),
					CompanyConstants.SYSTEM));
		}
		else if (secretContext instanceof
					PortalPreferencesSecretContext
						portalPreferencesSecretContext) {

			secretIdentifiers.put(
				StringBundler.concat(
					_IDENTIFIER_PREFIX_PREFERENCE, "portal/",
					portalPreferencesSecretContext.getCompanyId(),
					StringPool.SLASH, secretContext.getKey()),
				portalPreferencesSecretContext.getCompanyId());
		}
		else if (secretContext instanceof
					SettingsSecretContext settingsSecretContext) {

			SettingsLocator settingsLocator =
				settingsSecretContext.getSettingsLocator();

			if (settingsLocator instanceof
					CompanyServiceSettingsLocator
						companyServiceSettingsLocator) {

				_putCompanyScopes(
					companyServiceSettingsLocator.getCompanyId(),
					companyServiceSettingsLocator.getConfigurationPid(),
					secretContext.getKey(), secretIdentifiers,
					companyServiceSettingsLocator.getSettingsId());
			}
			else if (settingsLocator instanceof
						GroupServiceSettingsLocator
							groupServiceSettingsLocator) {

				Group group = _groupLocalService.getGroup(
					groupServiceSettingsLocator.getGroupId());

				_putGroupScopes(
					groupServiceSettingsLocator.getConfigurationPid(), group,
					secretContext.getKey(), secretIdentifiers,
					groupServiceSettingsLocator.getSettingsId());

				_putCompanyScopes(
					group.getCompanyId(),
					groupServiceSettingsLocator.getConfigurationPid(),
					secretContext.getKey(), secretIdentifiers,
					groupServiceSettingsLocator.getSettingsId());
			}
			else if (settingsLocator instanceof
						PortletInstanceSettingsLocator
							portletInstanceSettingsLocator) {

				String portletId =
					portletInstanceSettingsLocator.getSettingsId();

				long ownerId = portletInstanceSettingsLocator.getOwnerId();

				long userId = PortletIdCodec.decodeUserId(portletId);

				if (userId > 0) {
					ownerId = userId;
				}

				Layout layout = portletInstanceSettingsLocator.getLayout();

				secretIdentifiers.put(
					_getPreferenceSecretIdentifier(
						secretContext.getKey(),
						ExtendedObjectClassDefinition.Scope.PORTLET_INSTANCE,
						StringBundler.concat(
							ownerId, StringPool.SLASH,
							portletInstanceSettingsLocator.getPlid()),
						portletId),
					layout.getCompanyId());

				String configurationPid =
					portletInstanceSettingsLocator.getConfigurationPid();

				secretIdentifiers.put(
					SecretIdentifierUtil.getSecretIdentifier(
						configurationPid, secretContext.getKey(),
						ExtendedObjectClassDefinition.Scope.PORTLET_INSTANCE,
						portletId),
					CompanyConstants.SYSTEM);

				String portletName = PortletIdCodec.decodePortletName(
					portletId);

				_putGroupScopes(
					configurationPid,
					_groupLocalService.getGroup(layout.getGroupId()),
					secretContext.getKey(), secretIdentifiers, portletName);

				_putCompanyScopes(
					layout.getCompanyId(), configurationPid,
					secretContext.getKey(), secretIdentifiers, portletName);
			}
			else if (settingsLocator instanceof SystemSettingsLocator) {
				_putSystemScope(
					settingsLocator.getSettingsId(), secretContext.getKey(),
					secretIdentifiers);
			}
			else {
				throw new IllegalArgumentException(
					"Unsupported settings locator " +
						settingsLocator.getClass());
			}
		}
		else {
			throw new IllegalArgumentException(
				"Unsupported secret context " + secretContext.getClass());
		}

		return secretIdentifiers;
	}

	private boolean _hasSecretProviderId(
		long companyId, KeyManagerProfile keyManagerProfile) {

		if (keyManagerProfile == null) {
			return false;
		}

		if (companyId == CompanyConstants.SYSTEM) {
			return Validator.isNotNull(
				keyManagerProfile.getSystemSecretProviderId());
		}

		return Validator.isNotNull(
			keyManagerProfile.getCompanySecretProviderId());
	}

	private void _putCompanyScopes(
		long companyId, String configurationPid, String key,
		Map<String, Long> secretIdentifiers, String settingsId) {

		_putScope(
			companyId, configurationPid, key,
			ExtendedObjectClassDefinition.Scope.COMPANY, companyId,
			secretIdentifiers, settingsId);
		_putSystemScope(configurationPid, key, secretIdentifiers);
	}

	private void _putGroupScopes(
		String configurationPid, Group group, String key,
		Map<String, Long> secretIdentifiers, String settingsId) {

		_putScope(
			group.getCompanyId(), configurationPid, key,
			ExtendedObjectClassDefinition.Scope.GROUP, group.getGroupId(),
			secretIdentifiers, settingsId);

		long counterpartGroupId = 0;

		if (group.isStagingGroup()) {
			counterpartGroupId = group.getLiveGroupId();
		}
		else {
			Group stagingGroup = group.getStagingGroup();

			if (stagingGroup != null) {
				counterpartGroupId = stagingGroup.getGroupId();
			}
		}

		if (counterpartGroupId > 0) {
			secretIdentifiers.put(
				_getPreferenceSecretIdentifier(
					key, ExtendedObjectClassDefinition.Scope.GROUP,
					counterpartGroupId, settingsId),
				group.getCompanyId());
		}
	}

	private void _putScope(
		long companyId, String configurationPid, String key,
		ExtendedObjectClassDefinition.Scope scope, long scopePK,
		Map<String, Long> secretIdentifiers, String settingsId) {

		secretIdentifiers.put(
			_getPreferenceSecretIdentifier(key, scope, scopePK, settingsId),
			companyId);
		secretIdentifiers.put(
			SecretIdentifierUtil.getSecretIdentifier(
				configurationPid, key, scope, scopePK),
			companyId);
	}

	private void _putSystemScope(
		String configurationPid, String key,
		Map<String, Long> secretIdentifiers) {

		ConfigurationPidMapping configurationPidMapping =
			_settingsLocatorHelper.getConfigurationPidMapping(configurationPid);

		if (configurationPidMapping != null) {
			Class<?> clazz =
				configurationPidMapping.getConfigurationBeanClass();

			Meta.OCD ocd = clazz.getAnnotation(Meta.OCD.class);

			if ((clazz.getAnnotation(Settings.Config.class) == null) &&
				(ocd != null)) {

				configurationPid = ocd.id();
			}
		}

		secretIdentifiers.put(
			SecretIdentifierUtil.getSecretIdentifier(
				configurationPid, key,
				ExtendedObjectClassDefinition.Scope.SYSTEM,
				CompanyConstants.SYSTEM),
			CompanyConstants.SYSTEM);
	}

	private String _store(long companyId, String identifier, String value)
		throws SecretException {

		KeyManagerProfile keyManagerProfile =
			_keyManagerProfileRegistry.getActiveKeyManagerProfile();

		if ((keyManagerProfile != null) &&
			!Objects.equals(
				keyManagerProfile.getProfileId(),
				_keyManagerConfiguration.activeProfileId())) {

			throw new SecretException(
				StringBundler.concat(
					"Unable to store \"", identifier,
					"\" because the key manager profile \"",
					_keyManagerConfiguration.activeProfileId(),
					"\" is not available"));
		}

		if (!_hasSecretProviderId(companyId, keyManagerProfile)) {
			FIPSAuditEvent fipsAuditEvent = new FIPSAuditEvent(
				"secret-store-skipped", FIPSAuditEvent.Severity.WARNING);

			fipsAuditEvent.put("company-id", companyId);
			fipsAuditEvent.put("identifier", GetterUtil.getString(identifier));

			FIPSAuditUtil.write(fipsAuditEvent);

			if (_log.isWarnEnabled()) {
				_log.warn(
					StringBundler.concat(
						identifier, " was stored in plaintext because no ",
						"secret provider is configured for company ",
						companyId));
			}

			return value;
		}

		try (Secret secret = new Secret(
				new KeyReference(
					identifier, StringPool.STAR, KeyReference.Type.SECRET),
				value)) {

			return KeyReferenceUtil.toKeyReferenceString(
				_secretManager.putSecret(companyId, secret));
		}
	}

	private static final String _IDENTIFIER_PREFIX_PREFERENCE = "preference/";

	private static final Log _log = LogFactoryUtil.getLog(
		SecretResolverImpl.class);

	@Reference
	private GroupLocalService _groupLocalService;

	private volatile KeyManagerConfiguration _keyManagerConfiguration;

	@Reference
	private KeyManagerProfileRegistry _keyManagerProfileRegistry;

	private volatile PortalCache<String, String> _portalCache;

	@Reference
	private SecretManager _secretManager;

	@Reference
	private SettingsLocatorHelper _settingsLocatorHelper;

}