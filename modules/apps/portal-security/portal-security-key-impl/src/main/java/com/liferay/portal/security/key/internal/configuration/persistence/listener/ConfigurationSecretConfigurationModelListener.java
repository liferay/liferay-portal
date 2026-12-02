/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.key.internal.configuration.persistence.listener;

import com.liferay.configuration.admin.util.ConfigurationPidUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.configuration.metatype.definitions.ExtendedMetaTypeInformation;
import com.liferay.portal.configuration.metatype.definitions.ExtendedMetaTypeService;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListener;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListenerException;
import com.liferay.portal.file.install.constants.FileInstallConstants;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.security.fips.FIPSAuditEvent;
import com.liferay.portal.kernel.security.fips.FIPSAuditUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapDictionary;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.key.KeyReference;
import com.liferay.portal.security.key.KeyReferenceUtil;
import com.liferay.portal.security.key.internal.secret.SecretIdentifierUtil;
import com.liferay.portal.security.key.secret.ConfigurationSecretContext;
import com.liferay.portal.security.key.secret.SecretContextFactory;
import com.liferay.portal.security.key.secret.SecretManager;
import com.liferay.portal.security.key.secret.SecretResolver;
import com.liferay.portal.security.key.spi.profile.KeyManagerProfileRegistry;

import java.util.Dictionary;
import java.util.Enumeration;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.AttributeDefinition;
import org.osgi.service.metatype.ObjectClassDefinition;

/**
 * @author Pedro Victor Silvestre
 */
@Component(
	enabled = false, property = "model.class.name=*",
	service = ConfigurationModelListener.class
)
public class ConfigurationSecretConfigurationModelListener
	implements ConfigurationModelListener {

	@Override
	public void onBeforeDelete(String pid)
		throws ConfigurationModelListenerException {

		if (_keyManagerProfileRegistry.getActiveKeyManagerProfile() == null) {
			return;
		}

		try {
			Configuration[] configurations =
				_configurationAdmin.listConfigurations(
					"(service.pid=" + SystemBundleUtil.escapeFilterValue(pid) +
						")");

			if (configurations == null) {
				return;
			}

			for (Configuration configuration : configurations) {
				Dictionary<String, Object> properties =
					configuration.getProperties();

				if (properties == null) {
					continue;
				}

				long companyId = GetterUtil.getLong(
					properties.get(
						ExtendedObjectClassDefinition.Scope.COMPANY.
							getPropertyKey()),
					CompanyConstants.SYSTEM);

				Enumeration<String> enumeration = properties.keys();

				while (enumeration.hasMoreElements()) {
					String key = enumeration.nextElement();

					if (!(properties.get(key) instanceof String value)) {
						continue;
					}

					KeyReference keyReference =
						KeyReferenceUtil.parseKeyReference(value);

					if (keyReference == null) {
						continue;
					}

					ConfigurationSecretContext configurationSecretContext =
						SecretContextFactory.fromConfiguration(key, properties);
					String identifier = keyReference.getIdentifier();

					if (!identifier.equals(
							SecretIdentifierUtil.getSecretIdentifier(
								configurationSecretContext))) {

						continue;
					}

					try {
						_secretManager.deleteSecret(companyId, keyReference);
					}
					catch (Exception exception) {
						_auditSecretDeletionFailure(pid, exception);
					}
				}
			}
		}
		catch (Exception exception) {
			_auditSecretDeletionFailure(pid, exception);
		}
	}

	@Override
	public void onBeforeSave(String pid, Dictionary<String, Object> properties)
		throws ConfigurationModelListenerException {

		if (_keyManagerProfileRegistry.getActiveKeyManagerProfile() == null) {
			return;
		}

		ObjectClassDefinition objectClassDefinition = _getObjectClassDefinition(
			pid, properties);

		if (objectClassDefinition == null) {
			return;
		}

		long companyId = GetterUtil.getLong(
			properties.get(
				ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey()),
			CompanyConstants.SYSTEM);

		Dictionary<String, Object> storedProperties = null;

		if (Validator.isNotNull(
				properties.get(
					FileInstallConstants.FELIX_FILE_INSTALL_FILENAME))) {

			storedProperties = _getStoredProperties(pid);
		}

		for (AttributeDefinition attributeDefinition :
				objectClassDefinition.getAttributeDefinitions(
					ObjectClassDefinition.ALL)) {

			if (attributeDefinition.getType() != AttributeDefinition.PASSWORD) {
				continue;
			}

			String id = attributeDefinition.getID();

			if (!(properties.get(id) instanceof String value) ||
				Validator.isNull(value)) {

				continue;
			}

			Matcher matcher = _interpolationPattern.matcher(value);

			if (matcher.find()) {
				continue;
			}

			if (storedProperties != null) {
				if (!Objects.equals(value, storedProperties.get(id))) {
					FIPSAuditEvent fipsAuditEvent = new FIPSAuditEvent(
						"configuration-secret-store-skipped",
						FIPSAuditEvent.Severity.WARNING);

					fipsAuditEvent.put(
						"configuration-pid", GetterUtil.getString(pid));
					fipsAuditEvent.put("property-id", GetterUtil.getString(id));

					FIPSAuditUtil.write(fipsAuditEvent);

					if (_log.isWarnEnabled()) {
						_log.warn(
							StringBundler.concat(
								"Configuration ", pid,
								" is installed from a file, so its credential ",
								id, " stays in plaintext"));
					}
				}

				continue;
			}

			try {
				properties.put(
					id,
					_secretResolver.store(
						companyId,
						SecretContextFactory.fromConfiguration(id, properties),
						value));
			}
			catch (Exception exception) {
				FIPSAuditEvent fipsAuditEvent = new FIPSAuditEvent(
					"configuration-secret-store-failure",
					FIPSAuditEvent.Severity.WARNING);

				fipsAuditEvent.put(
					"configuration-pid", GetterUtil.getString(pid));
				fipsAuditEvent.put("property-id", GetterUtil.getString(id));

				FIPSAuditUtil.write(fipsAuditEvent);

				throw new ConfigurationModelListenerException(
					exception, Object.class,
					ConfigurationSecretConfigurationModelListener.class,
					properties);
			}
		}
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_bundleContext = bundleContext;
	}

	private void _auditSecretDeletionFailure(String pid, Exception exception) {
		FIPSAuditEvent fipsAuditEvent = new FIPSAuditEvent(
			"configuration-secret-deletion-failure",
			FIPSAuditEvent.Severity.WARNING);

		fipsAuditEvent.put("configuration-pid", GetterUtil.getString(pid));

		FIPSAuditUtil.write(fipsAuditEvent);

		_log.error(
			"Unable to delete the stored secrets of configuration " + pid,
			exception);
	}

	private ObjectClassDefinition _getObjectClassDefinition(
		String pid, Dictionary<String, Object> properties) {

		String factoryPid = GetterUtil.getString(
			properties.get(ConfigurationAdmin.SERVICE_FACTORYPID));

		if (Validator.isNotNull(factoryPid)) {
			pid = factoryPid;
		}

		String metaTypePid = ConfigurationPidUtil.getRawPid(pid);

		for (Bundle bundle : _bundleContext.getBundles()) {
			ExtendedMetaTypeInformation extendedMetaTypeInformation =
				_extendedMetaTypeService.getMetaTypeInformation(bundle);

			if ((extendedMetaTypeInformation == null) ||
				(!ArrayUtil.contains(
					extendedMetaTypeInformation.getFactoryPids(),
					metaTypePid) &&
				 !ArrayUtil.contains(
					 extendedMetaTypeInformation.getPids(), metaTypePid))) {

				continue;
			}

			String location = bundle.getLocation();

			if ((location != null) && location.contains("static=true")) {
				FIPSAuditEvent fipsAuditEvent = new FIPSAuditEvent(
					"configuration-secret-store-skipped",
					FIPSAuditEvent.Severity.WARNING);

				fipsAuditEvent.put(
					"configuration-pid", GetterUtil.getString(metaTypePid));

				FIPSAuditUtil.write(fipsAuditEvent);

				if (_log.isWarnEnabled()) {
					_log.warn(
						StringBundler.concat(
							"Configuration ", metaTypePid,
							" is declared by a static module and its ",
							"credentials are not stored"));
				}

				return null;
			}

			return extendedMetaTypeInformation.getObjectClassDefinition(
				metaTypePid, null);
		}

		return null;
	}

	private Dictionary<String, Object> _getStoredProperties(String pid) {
		try {
			Configuration[] configurations =
				_configurationAdmin.listConfigurations(
					"(service.pid=" + SystemBundleUtil.escapeFilterValue(pid) +
						")");

			if (configurations == null) {
				return new HashMapDictionary<>();
			}

			Configuration configuration = configurations[0];

			Dictionary<String, Object> properties =
				configuration.getProperties();

			if (properties == null) {
				return new HashMapDictionary<>();
			}

			return properties;
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}
		}

		return new HashMapDictionary<>();
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ConfigurationSecretConfigurationModelListener.class);

	private static final Pattern _interpolationPattern = Pattern.compile(
		"\\$\\[(env|prop|secret):[^\\]]+\\]");

	private BundleContext _bundleContext;

	@Reference
	private ConfigurationAdmin _configurationAdmin;

	@Reference
	private ExtendedMetaTypeService _extendedMetaTypeService;

	@Reference
	private KeyManagerProfileRegistry _keyManagerProfileRegistry;

	@Reference
	private SecretManager _secretManager;

	@Reference
	private SecretResolver _secretResolver;

}