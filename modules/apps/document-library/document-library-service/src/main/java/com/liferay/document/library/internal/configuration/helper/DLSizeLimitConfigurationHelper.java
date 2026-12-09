/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.internal.configuration.helper;

import com.liferay.document.library.internal.configuration.DLConfigurationScopeKey;
import com.liferay.document.library.internal.configuration.DLSizeLimitConfiguration;
import com.liferay.document.library.internal.util.MimeTypeSizeLimitUtil;
import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.configuration.module.configuration.ScopedConfigurationTrackerMapFactory;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.util.GetterUtil;

import java.util.Collections;
import java.util.Dictionary;
import java.util.LinkedHashMap;
import java.util.Map;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;

/**
 * @author Renan Vasconcelos
 */
@Component(service = DLSizeLimitConfigurationHelper.class)
public class DLSizeLimitConfigurationHelper {

	public long getCompanyFileMaxSize(long companyId) {
		DLSizeLimitConfiguration dlSizeLimitConfiguration =
			_getCompanyDLSizeLimitConfiguration(companyId);

		return dlSizeLimitConfiguration.fileMaxSize();
	}

	public long getCompanyMaxSizeToCopy(long companyId) {
		DLSizeLimitConfiguration dlSizeLimitConfiguration =
			_getCompanyDLSizeLimitConfiguration(companyId);

		return dlSizeLimitConfiguration.maxSizeToCopy();
	}

	public long getCompanyMaxSizeToDownload(long companyId) {
		DLSizeLimitConfiguration dlSizeLimitConfiguration =
			_getCompanyDLSizeLimitConfiguration(companyId);

		return dlSizeLimitConfiguration.maxSizeToDownload();
	}

	public Map<String, Long> getCompanyMimeTypeSizeLimit(long companyId) {
		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_getCompanyEntry(companyId);

		return Collections.unmodifiableMap(entry.getValue());
	}

	public long getGroupFileMaxSize(long companyId, long groupId) {
		DLSizeLimitConfiguration dlSizeLimitConfiguration =
			_getGroupDLSizeLimitConfiguration(companyId, groupId);

		return dlSizeLimitConfiguration.fileMaxSize();
	}

	public long getGroupMaxSizeToCopy(long companyId, long groupId) {
		DLSizeLimitConfiguration dlSizeLimitConfiguration =
			_getGroupDLSizeLimitConfiguration(companyId, groupId);

		return dlSizeLimitConfiguration.maxSizeToCopy();
	}

	public long getGroupMaxSizeToDownload(long companyId, long groupId) {
		DLSizeLimitConfiguration dlSizeLimitConfiguration =
			_getGroupDLSizeLimitConfiguration(companyId, groupId);

		return dlSizeLimitConfiguration.maxSizeToDownload();
	}

	public Map<String, Long> getGroupMimeTypeSizeLimit(
		long companyId, long groupId) {

		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_getGroupEntry(companyId, groupId);

		return Collections.unmodifiableMap(entry.getValue());
	}

	public long getSystemFileMaxSize() {
		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_configurationTrackerMap.getSystemService();

		DLSizeLimitConfiguration dlSizeLimitConfiguration = entry.getKey();

		return dlSizeLimitConfiguration.fileMaxSize();
	}

	public long getSystemMaxSizeToCopy() {
		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_configurationTrackerMap.getSystemService();

		DLSizeLimitConfiguration dlSizeLimitConfiguration = entry.getKey();

		return dlSizeLimitConfiguration.maxSizeToCopy();
	}

	public long getSystemMaxSizeToDownload() {
		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_configurationTrackerMap.getSystemService();

		DLSizeLimitConfiguration dlSizeLimitConfiguration = entry.getKey();

		return dlSizeLimitConfiguration.maxSizeToDownload();
	}

	public Map<String, Long> getSystemMimeTypeSizeLimit() {
		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_configurationTrackerMap.getSystemService();

		return Collections.unmodifiableMap(entry.getValue());
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_configurationTrackerMap =
			ScopedConfigurationTrackerMapFactory.openScopedSingleValueMap(
				bundleContext, DLSizeLimitConfiguration.class,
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
				this::_createEntry);
	}

	@Deactivate
	protected void deactivate() {
		_configurationTrackerMap.close();
	}

	private Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> _createEntry(
		Dictionary<String, ?> dictionary) {

		DLSizeLimitConfiguration dlSizeLimitConfiguration =
			ConfigurableUtil.createConfigurable(
				DLSizeLimitConfiguration.class, dictionary);

		Map<String, Long> mimeTypeSizeLimits = new LinkedHashMap<>();

		for (String mimeTypeSizeLimit :
				dlSizeLimitConfiguration.mimeTypeSizeLimit()) {

			MimeTypeSizeLimitUtil.parseMimeTypeSizeLimit(
				mimeTypeSizeLimit, mimeTypeSizeLimits::put);
		}

		return Map.entry(dlSizeLimitConfiguration, mimeTypeSizeLimits);
	}

	private DLSizeLimitConfiguration _getCompanyDLSizeLimitConfiguration(
		long companyId) {

		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_getCompanyEntry(companyId);

		return entry.getKey();
	}

	private Map.Entry<DLSizeLimitConfiguration, Map<String, Long>>
		_getCompanyEntry(long companyId) {

		return _configurationTrackerMap.getService(
			new DLConfigurationScopeKey(companyId));
	}

	private DLSizeLimitConfiguration _getGroupDLSizeLimitConfiguration(
		long companyId, long groupId) {

		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_getGroupEntry(companyId, groupId);

		return entry.getKey();
	}

	private Map.Entry<DLSizeLimitConfiguration, Map<String, Long>>
		_getGroupEntry(long companyId, long groupId) {

		return _configurationTrackerMap.getService(
			new DLConfigurationScopeKey(companyId, groupId),
			new DLConfigurationScopeKey(companyId));
	}

	private ConfigurationTrackerMap
		<DLConfigurationScopeKey,
		 Map.Entry<DLSizeLimitConfiguration, Map<String, Long>>>
			_configurationTrackerMap;

}