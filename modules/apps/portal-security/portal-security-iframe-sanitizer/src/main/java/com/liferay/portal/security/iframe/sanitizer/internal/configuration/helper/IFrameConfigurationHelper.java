/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.iframe.sanitizer.internal.configuration.helper;

import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.configuration.module.configuration.ScopedConfigurationTrackerMapFactory;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.security.iframe.sanitizer.configuration.IFrameConfiguration;

import java.util.Collections;
import java.util.Dictionary;
import java.util.Set;

import org.osgi.framework.BundleContext;

/**
 * @author Alicia García
 */
public class IFrameConfigurationHelper {

	public IFrameConfigurationHelper(BundleContext bundleContext) {
		_configurationTrackerMap =
			ScopedConfigurationTrackerMapFactory.openScopedSingleValueMap(
				bundleContext, IFrameConfiguration.class,
				(dictionary, emitter) -> {
					long companyId = GetterUtil.getLong(
						dictionary.get("companyId"));

					if (companyId != CompanyConstants.SYSTEM) {
						emitter.emit(companyId);
					}
				},
				this::_createCompanyIFrameConfiguration);
	}

	public void destroy() {
		_configurationTrackerMap.close();
	}

	public Set<String> getCompanyBlacklist(long companyId) {
		CompanyIFrameConfiguration companyIFrameConfiguration =
			_configurationTrackerMap.getService(companyId);

		return companyIFrameConfiguration.getBlacklist();
	}

	public IFrameConfiguration getCompanyIFrameConfiguration(long companyId) {
		CompanyIFrameConfiguration companyIFrameConfiguration =
			_configurationTrackerMap.getService(companyId);

		return companyIFrameConfiguration.getIFrameConfiguration();
	}

	public Set<String> getCompanyWhitelist(long companyId) {
		CompanyIFrameConfiguration companyIFrameConfiguration =
			_configurationTrackerMap.getService(companyId);

		return companyIFrameConfiguration.getWhitelist();
	}

	private CompanyIFrameConfiguration _createCompanyIFrameConfiguration(
		Dictionary<String, ?> dictionary) {

		IFrameConfiguration iFrameConfiguration =
			ConfigurableUtil.createConfigurable(
				IFrameConfiguration.class, dictionary);

		Set<String> blacklist = SetUtil.fromArray(
			iFrameConfiguration.blacklist());
		Set<String> whitelist = SetUtil.fromArray(
			iFrameConfiguration.whitelist());

		long companyId = GetterUtil.getLong(dictionary.get("companyId"));

		if (companyId == CompanyConstants.SYSTEM) {
			return new CompanyIFrameConfiguration(
				blacklist, iFrameConfiguration, whitelist);
		}

		return new CompanyIFrameConfiguration(
			_getClassNames(blacklist), iFrameConfiguration,
			_getClassNames(whitelist));
	}

	private Set<String> _getClassNames(Set<String> classNames) {
		if (SetUtil.isEmpty(classNames)) {
			return Collections.emptySet();
		}

		for (String className : classNames) {
			className = className.trim();

			if (className.isEmpty()) {
				continue;
			}

			className = _stripTrailingStar(className);

			classNames.add(className);
		}

		return classNames;
	}

	private String _stripTrailingStar(String item) {
		if (item.equals(StringPool.STAR)) {
			return item;
		}

		char c = item.charAt(item.length() - 1);

		if (c == CharPool.STAR) {
			return item.substring(0, item.length() - 1);
		}

		return item;
	}

	private final ConfigurationTrackerMap<Long, CompanyIFrameConfiguration>
		_configurationTrackerMap;

	private static class CompanyIFrameConfiguration {

		public CompanyIFrameConfiguration(
			Set<String> blacklist, IFrameConfiguration iFrameConfiguration,
			Set<String> whitelist) {

			_blacklist = blacklist;
			_iFrameConfiguration = iFrameConfiguration;
			_whitelist = whitelist;
		}

		public Set<String> getBlacklist() {
			return _blacklist;
		}

		public IFrameConfiguration getIFrameConfiguration() {
			return _iFrameConfiguration;
		}

		public Set<String> getWhitelist() {
			return _whitelist;
		}

		private final Set<String> _blacklist;
		private final IFrameConfiguration _iFrameConfiguration;
		private final Set<String> _whitelist;

	}

}