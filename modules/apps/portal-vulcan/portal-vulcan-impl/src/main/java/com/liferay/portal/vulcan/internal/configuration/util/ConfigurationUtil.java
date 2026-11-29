/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.vulcan.internal.configuration.util;

import com.liferay.configuration.admin.util.ConfigurationFilterStringUtil;
import com.liferay.configuration.admin.util.ConfigurationPidUtil;
import com.liferay.petra.string.StringUtil;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.vulcan.internal.configuration.VulcanCompanyConfiguration;
import com.liferay.portal.vulcan.internal.configuration.VulcanConfiguration;

import java.util.Collections;
import java.util.Dictionary;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Javier Gamarra
 */
public class ConfigurationUtil {

	public static void clearCache(String path) {
		_excludedOperationIdsMaps.remove(path);
		_restEnabledMaps.remove(path);
	}

	public static Configuration fetchConfiguration(
		Configuration[] configurations) {

		if (ArrayUtil.isEmpty(configurations)) {
			return null;
		}

		for (Configuration configuration : configurations) {
			if (Objects.equals(
					configuration.getFactoryPid(),
					VulcanCompanyConfiguration.class.getName())) {

				return configuration;
			}
		}

		return configurations[0];
	}

	public static Set<String> getExcludedOperationIds(
		long companyId, ConfigurationAdmin configurationAdmin, String path) {

		try {
			Map<Long, Set<String>> excludedOperationIdsMap =
				_excludedOperationIdsMaps.computeIfAbsent(
					path,
					excludedOperationIdsPath -> new ConcurrentHashMap<>());

			Set<String> excludedOperationIds = excludedOperationIdsMap.get(
				companyId);

			if (excludedOperationIds == null) {
				excludedOperationIds = _getExcludedOperationIds(
					companyId, configurationAdmin, path);

				excludedOperationIdsMap.put(companyId, excludedOperationIds);
			}

			return excludedOperationIds;
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}
		}

		return Collections.emptySet();
	}

	public static boolean isRESTEnabled(
		Company company, ConfigurationAdmin configurationAdmin, String path) {

		try {
			Map<Long, Boolean> restEnabledMap =
				_restEnabledMaps.computeIfAbsent(
					path, restPath -> new ConcurrentHashMap<>());

			Boolean restEnabled = restEnabledMap.get(company.getCompanyId());

			if (restEnabled == null) {
				restEnabled = _isRESTEnabled(company, configurationAdmin, path);

				restEnabledMap.put(company.getCompanyId(), restEnabled);
			}

			return restEnabled;
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}
		}

		return true;
	}

	private static Set<String> _getExcludedOperationIds(
		Configuration configuration) {

		Dictionary<String, Object> properties = configuration.getProperties();

		String excludedOperationIds = GetterUtil.getString(
			properties.get("excludedOperationIds"));

		return Collections.unmodifiableSet(
			SetUtil.fromList(StringUtil.split(excludedOperationIds)));
	}

	private static Set<String> _getExcludedOperationIds(
			long companyId, ConfigurationAdmin configurationAdmin, String path)
		throws Exception {

		String filterString = String.format(
			"(&(path=%s)(|(service.factoryPid=%s)" +
				"(&(service.factoryPid=%s)(%s=%d))))",
			SystemBundleUtil.escapeFilterValue(path),
			VulcanConfiguration.class.getName(),
			VulcanCompanyConfiguration.class.getName(),
			ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey(),
			companyId);

		Configuration configuration = fetchConfiguration(
			configurationAdmin.listConfigurations(filterString));

		if (configuration == null) {
			return Collections.emptySet();
		}

		return _getExcludedOperationIds(configuration);
	}

	private static boolean _isCompanyFactoryPid(String factoryPid) {
		if (factoryPid == null) {
			return false;
		}

		return Objects.equals(
			ConfigurationPidUtil.getRawPid(factoryPid),
			VulcanCompanyConfiguration.class.getName());
	}

	private static Boolean _isRESTEnabled(
		boolean companyScope, Configuration[] configurations) {

		if (configurations == null) {
			return null;
		}

		for (Configuration configuration : configurations) {
			if (_isCompanyFactoryPid(configuration.getFactoryPid()) !=
					companyScope) {

				continue;
			}

			Dictionary<String, Object> properties =
				configuration.getProperties();

			Object restEnabled = properties.get("restEnabled");

			if (restEnabled != null) {
				return GetterUtil.getBoolean(restEnabled);
			}
		}

		return null;
	}

	private static boolean _isRESTEnabled(
			Company company, ConfigurationAdmin configurationAdmin, String path)
		throws Exception {

		Configuration[] configurations = configurationAdmin.listConfigurations(
			String.format(
				"(&(path=%s)(|(service.factoryPid=%s)%s))",
				SystemBundleUtil.escapeFilterValue(path),
				VulcanConfiguration.class.getName(),
				ConfigurationFilterStringUtil.getCompanyScopedFilterString(
					company.getCompanyId(),
					VulcanCompanyConfiguration.class.getName(),
					company.getWebId())));

		Boolean restEnabled = _isRESTEnabled(true, configurations);

		if (restEnabled != null) {
			return restEnabled;
		}

		restEnabled = _isRESTEnabled(false, configurations);

		if (restEnabled != null) {
			return restEnabled;
		}

		return true;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ConfigurationUtil.class);

	private static final Map<String, Map<Long, Set<String>>>
		_excludedOperationIdsMaps = new ConcurrentHashMap<>();
	private static final Map<String, Map<Long, Boolean>> _restEnabledMaps =
		new ConcurrentHashMap<>();

}