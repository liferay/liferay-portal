/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.key.internal.secret;

import com.liferay.configuration.admin.util.ConfigurationPidUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.key.secret.ConfigurationSecretContext;

import java.util.Map;

import org.osgi.framework.Constants;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Caio Farias
 */
public class SecretIdentifierUtil {

	public static String getSecretIdentifier(
		ConfigurationSecretContext configurationSecretContext) {

		Map<String, Object> properties =
			configurationSecretContext.getProperties();

		String configurationPid = _getConfigurationPid(properties);

		String portletInstanceId = GetterUtil.getString(
			properties.get(
				ExtendedObjectClassDefinition.Scope.PORTLET_INSTANCE.
					getPropertyKey()));

		if (Validator.isNotNull(portletInstanceId)) {
			return getSecretIdentifier(
				configurationPid, configurationSecretContext.getKey(),
				ExtendedObjectClassDefinition.Scope.PORTLET_INSTANCE,
				portletInstanceId);
		}

		long groupId = GetterUtil.getLong(
			properties.get(
				ExtendedObjectClassDefinition.Scope.GROUP.getPropertyKey()));

		if (groupId > 0) {
			return getSecretIdentifier(
				configurationPid, configurationSecretContext.getKey(),
				ExtendedObjectClassDefinition.Scope.GROUP, groupId);
		}

		long companyId = GetterUtil.getLong(
			properties.get(
				ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey()),
			CompanyConstants.SYSTEM);

		if (companyId != CompanyConstants.SYSTEM) {
			return getSecretIdentifier(
				configurationPid, configurationSecretContext.getKey(),
				ExtendedObjectClassDefinition.Scope.COMPANY, companyId);
		}

		return getSecretIdentifier(
			configurationPid, configurationSecretContext.getKey(),
			ExtendedObjectClassDefinition.Scope.SYSTEM,
			CompanyConstants.SYSTEM);
	}

	public static String getSecretIdentifier(
		String configurationPid, String key,
		ExtendedObjectClassDefinition.Scope scope, Object scopePK) {

		return StringBundler.concat(
			"config/", configurationPid, StringPool.SLASH, scope.getValue(),
			StringPool.SLASH, scopePK, StringPool.SLASH, key);
	}

	private static String _getConfigurationPid(Map<String, Object> properties) {
		String factoryPid = GetterUtil.getString(
			properties.get(ConfigurationAdmin.SERVICE_FACTORYPID));

		if (factoryPid.endsWith(".scoped")) {
			return ConfigurationPidUtil.getRawPid(factoryPid);
		}

		return StringUtil.replace(
			GetterUtil.getString(properties.get(Constants.SERVICE_PID)),
			CharPool.TILDE, CharPool.SLASH);
	}

}