/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.internal.configuration;

import com.liferay.document.library.configuration.DLFileOrderConfigurationProvider;
import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.configuration.module.configuration.ScopedConfigurationTrackerMapFactory;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.util.GetterUtil;

import java.util.Dictionary;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Sam Ziemer
 */
@Component(service = DLFileOrderConfigurationProvider.class)
public class DLFileOrderConfigurationProviderImpl
	implements DLFileOrderConfigurationProvider {

	@Override
	public String getCompanyOrderByColumn(long companyId) {
		DLFileOrderConfiguration dlFileOrderConfiguration =
			_getCompanyDLFileOrderConfiguration(companyId);

		return dlFileOrderConfiguration.orderByColumn();
	}

	@Override
	public String getCompanySortBy(long companyId) {
		DLFileOrderConfiguration dlFileOrderConfiguration =
			_getCompanyDLFileOrderConfiguration(companyId);

		return dlFileOrderConfiguration.sortBy();
	}

	@Override
	public String getGroupOrderByColumn(long groupId) {
		DLFileOrderConfiguration dlFileOrderConfiguration =
			_getGroupDLFileOrderConfiguration(_getCompanyId(groupId), groupId);

		return dlFileOrderConfiguration.orderByColumn();
	}

	@Override
	public String getGroupSortBy(long groupId) {
		DLFileOrderConfiguration dlFileOrderConfiguration =
			_getGroupDLFileOrderConfiguration(_getCompanyId(groupId), groupId);

		return dlFileOrderConfiguration.sortBy();
	}

	@Override
	public String getSystemOrderByColumn() {
		DLFileOrderConfiguration dlFileOrderConfiguration =
			_configurationTrackerMap.getSystemService();

		return dlFileOrderConfiguration.orderByColumn();
	}

	@Override
	public String getSystemSortBy() {
		DLFileOrderConfiguration dlFileOrderConfiguration =
			_configurationTrackerMap.getSystemService();

		return dlFileOrderConfiguration.sortBy();
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_configurationTrackerMap =
			ScopedConfigurationTrackerMapFactory.openScopedSingleValueMap(
				bundleContext, DLFileOrderConfiguration.class,
				(dictionary, emitter) -> {
					long companyId = GetterUtil.getLong(
						dictionary.get("companyId"));

					if (companyId == CompanyConstants.SYSTEM) {
						return;
					}

					emitter.emit(
						new DLConfigurationScopeKey(
							companyId,
							GetterUtil.getLong(
								dictionary.get("groupId"),
								GroupConstants.DEFAULT_PARENT_GROUP_ID)));
				},
				this::_createConfigurable);
	}

	@Deactivate
	protected void deactivate() {
		_configurationTrackerMap.close();
	}

	private DLFileOrderConfiguration _createConfigurable(
		Dictionary<String, ?> dictionary) {

		return ConfigurableUtil.createConfigurable(
			DLFileOrderConfiguration.class, dictionary);
	}

	private DLFileOrderConfiguration _getCompanyDLFileOrderConfiguration(
		long companyId) {

		return _configurationTrackerMap.getService(
			new DLConfigurationScopeKey(companyId));
	}

	private long _getCompanyId(long groupId) {
		Group group = _groupLocalService.fetchGroup(groupId);

		if (group != null) {
			return group.getCompanyId();
		}

		return CompanyThreadLocal.getCompanyId();
	}

	private DLFileOrderConfiguration _getGroupDLFileOrderConfiguration(
		long companyId, long groupId) {

		return _configurationTrackerMap.getService(
			new DLConfigurationScopeKey(companyId, groupId),
			new DLConfigurationScopeKey(companyId));
	}

	private ConfigurationTrackerMap
		<DLConfigurationScopeKey, DLFileOrderConfiguration>
			_configurationTrackerMap;

	@Reference
	private GroupLocalService _groupLocalService;

}