/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.internal.configuration.helper;

import com.liferay.document.library.configuration.DLFileEntryConfiguration;
import com.liferay.document.library.internal.configuration.DLConfigurationScopeKey;
import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.configuration.module.configuration.ScopedConfigurationTrackerMapFactory;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.util.GetterUtil;

import java.util.Dictionary;
import java.util.HashSet;
import java.util.Set;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;

/**
 * @author Marco Galluzzi
 */
@Component(service = DLFileEntryConfigurationHelper.class)
public class DLFileEntryConfigurationHelper {

	public int getCompanyMaxNumberOfPages(long companyId) {
		DLFileEntryConfiguration dlFileEntryConfiguration =
			_getCompanyDLFileEntryConfiguration(companyId);

		return dlFileEntryConfiguration.maxNumberOfPages();
	}

	public long getCompanyPreviewableProcessorMaxSize(long companyId) {
		DLFileEntryConfiguration dlFileEntryConfiguration =
			_getCompanyDLFileEntryConfiguration(companyId);

		return dlFileEntryConfiguration.previewableProcessorMaxSize();
	}

	public Set<Long> getGroupIds() {
		Set<Long> groupIds = new HashSet<>();

		for (DLConfigurationScopeKey dlConfigurationScopeKey :
				_configurationTrackerMap.keySet()) {

			long groupId = dlConfigurationScopeKey.getGroupId();

			if (groupId == GroupConstants.DEFAULT_PARENT_GROUP_ID) {
				continue;
			}

			groupIds.add(groupId);
		}

		return groupIds;
	}

	public int getGroupMaxNumberOfPages(long companyId, long groupId) {
		DLFileEntryConfiguration dlFileEntryConfiguration =
			_getGroupDLFileEntryConfiguration(companyId, groupId);

		return dlFileEntryConfiguration.maxNumberOfPages();
	}

	public long getGroupPreviewableProcessorMaxSize(
		long companyId, long groupId) {

		DLFileEntryConfiguration dlFileEntryConfiguration =
			_getGroupDLFileEntryConfiguration(companyId, groupId);

		return dlFileEntryConfiguration.previewableProcessorMaxSize();
	}

	public int getSystemMaxNumberOfPages() {
		DLFileEntryConfiguration dlFileEntryConfiguration =
			_configurationTrackerMap.getSystemService();

		return dlFileEntryConfiguration.maxNumberOfPages();
	}

	public long getSystemPreviewableProcessorMaxSize() {
		DLFileEntryConfiguration dlFileEntryConfiguration =
			_configurationTrackerMap.getSystemService();

		return dlFileEntryConfiguration.previewableProcessorMaxSize();
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_configurationTrackerMap =
			ScopedConfigurationTrackerMapFactory.openScopedSingleValueMap(
				bundleContext, DLFileEntryConfiguration.class,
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

	private DLFileEntryConfiguration _createConfigurable(
		Dictionary<String, ?> dictionary) {

		return ConfigurableUtil.createConfigurable(
			DLFileEntryConfiguration.class, dictionary);
	}

	private DLFileEntryConfiguration _getCompanyDLFileEntryConfiguration(
		long companyId) {

		return _configurationTrackerMap.getService(
			new DLConfigurationScopeKey(companyId));
	}

	private DLFileEntryConfiguration _getGroupDLFileEntryConfiguration(
		long companyId, long groupId) {

		return _configurationTrackerMap.getService(
			new DLConfigurationScopeKey(companyId, groupId),
			new DLConfigurationScopeKey(companyId));
	}

	private ConfigurationTrackerMap
		<DLConfigurationScopeKey, DLFileEntryConfiguration>
			_configurationTrackerMap;

}