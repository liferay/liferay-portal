/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.internal.configuration;

import com.liferay.document.library.configuration.DLSizeLimitConfigurationProvider;
import com.liferay.document.library.internal.util.MimeTypeSizeLimitUtil;
import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.configuration.module.configuration.ScopedConfigurationTrackerMapFactory;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapDictionary;

import java.util.Collections;
import java.util.Dictionary;
import java.util.LinkedHashMap;
import java.util.Map;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Adolfo Pérez
 */
@Component(service = DLSizeLimitConfigurationProvider.class)
public class DLSizeLimitConfigurationProviderImpl
	implements DLSizeLimitConfigurationProvider {

	@Override
	public long getCompanyFileMaxSize(long companyId) {
		DLSizeLimitConfiguration dlSizeLimitConfiguration =
			_getCompanyDLSizeLimitConfiguration(companyId);

		return dlSizeLimitConfiguration.fileMaxSize();
	}

	@Override
	public long getCompanyMaxSizeToCopy(long companyId) {
		DLSizeLimitConfiguration dlSizeLimitConfiguration =
			_getCompanyDLSizeLimitConfiguration(companyId);

		return dlSizeLimitConfiguration.maxSizeToCopy();
	}

	@Override
	public long getCompanyMaxSizeToDownload(long companyId) {
		DLSizeLimitConfiguration dlSizeLimitConfiguration =
			_getCompanyDLSizeLimitConfiguration(companyId);

		return dlSizeLimitConfiguration.maxSizeToDownload();
	}

	@Override
	public Map<String, Long> getCompanyMimeTypeSizeLimit(long companyId) {
		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_getCompanyEntry(companyId);

		return Collections.unmodifiableMap(entry.getValue());
	}

	@Override
	public long getGroupFileMaxSize(long groupId) {
		DLSizeLimitConfiguration dlSizeLimitConfiguration =
			_getGroupDLSizeLimitConfiguration(groupId);

		return dlSizeLimitConfiguration.fileMaxSize();
	}

	@Override
	public long getGroupMaxSizeToCopy(long groupId) {
		DLSizeLimitConfiguration dlSizeLimitConfiguration =
			_getGroupDLSizeLimitConfiguration(groupId);

		return dlSizeLimitConfiguration.maxSizeToCopy();
	}

	@Override
	public long getGroupMaxSizeToDownload(long groupId) {
		DLSizeLimitConfiguration dlSizeLimitConfiguration =
			_getGroupDLSizeLimitConfiguration(groupId);

		return dlSizeLimitConfiguration.maxSizeToDownload();
	}

	@Override
	public Map<String, Long> getGroupMimeTypeSizeLimit(long groupId) {
		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_getGroupEntry(groupId);

		return Collections.unmodifiableMap(entry.getValue());
	}

	@Override
	public long getSystemFileMaxSize() {
		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_configurationTrackerMap.getSystemService();

		DLSizeLimitConfiguration dlSizeLimitConfiguration = entry.getKey();

		return dlSizeLimitConfiguration.fileMaxSize();
	}

	@Override
	public long getSystemMaxSizeToCopy() {
		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_configurationTrackerMap.getSystemService();

		DLSizeLimitConfiguration dlSizeLimitConfiguration = entry.getKey();

		return dlSizeLimitConfiguration.maxSizeToCopy();
	}

	@Override
	public long getSystemMaxSizeToDownload() {
		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_configurationTrackerMap.getSystemService();

		DLSizeLimitConfiguration dlSizeLimitConfiguration = entry.getKey();

		return dlSizeLimitConfiguration.maxSizeToDownload();
	}

	@Override
	public Map<String, Long> getSystemMimeTypeSizeLimit() {
		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_configurationTrackerMap.getSystemService();

		return Collections.unmodifiableMap(entry.getValue());
	}

	@Override
	public void updateCompanySizeLimit(
			long companyId, long fileMaxSize, long maxSizeToCopy,
			Map<String, Long> mimeTypeSizeLimit)
		throws Exception {

		Dictionary<String, Object> properties = new HashMapDictionary<>();

		_updateMimeTypeSizeLimitProperty(properties, mimeTypeSizeLimit);

		properties.put("fileMaxSize", fileMaxSize);
		properties.put("maxSizeToCopy", maxSizeToCopy);

		_configurationProvider.saveCompanyConfiguration(
			DLSizeLimitConfiguration.class, companyId, properties);
	}

	@Override
	public void updateGroupSizeLimit(
			long groupId, long fileMaxSize, long maxSizeToCopy,
			Map<String, Long> mimeTypeSizeLimit)
		throws Exception {

		Group group = _groupLocalService.fetchGroup(groupId);

		Dictionary<String, Object> properties = new HashMapDictionary<>();

		_updateMimeTypeSizeLimitProperty(properties, mimeTypeSizeLimit);

		properties.put("fileMaxSize", fileMaxSize);
		properties.put("maxSizeToCopy", maxSizeToCopy);

		_configurationProvider.saveGroupConfiguration(
			DLSizeLimitConfiguration.class, group.getCompanyId(), groupId,
			properties);
	}

	@Override
	public void updateSystemSizeLimit(
			long fileMaxSize, long maxSizeToCopy,
			Map<String, Long> mimeTypeSizeLimit)
		throws Exception {

		Dictionary<String, Object> properties = new HashMapDictionary<>();

		_updateMimeTypeSizeLimitProperty(properties, mimeTypeSizeLimit);

		properties.put("fileMaxSize", fileMaxSize);
		properties.put("maxSizeToCopy", maxSizeToCopy);

		_configurationProvider.saveSystemConfiguration(
			DLSizeLimitConfiguration.class, properties);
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

	private long _getCompanyId(long groupId) {
		Group group = _groupLocalService.fetchGroup(groupId);

		if (group != null) {
			return group.getCompanyId();
		}

		return CompanyThreadLocal.getCompanyId();
	}

	private DLSizeLimitConfiguration _getGroupDLSizeLimitConfiguration(
		long groupId) {

		Map.Entry<DLSizeLimitConfiguration, Map<String, Long>> entry =
			_getGroupEntry(groupId);

		return entry.getKey();
	}

	private Map.Entry<DLSizeLimitConfiguration, Map<String, Long>>
		_getGroupEntry(long groupId) {

		long companyId = _getCompanyId(groupId);

		return _configurationTrackerMap.getService(
			new DLConfigurationScopeKey(companyId, groupId),
			new DLConfigurationScopeKey(companyId));
	}

	private void _updateMimeTypeSizeLimitProperty(
		Dictionary<String, Object> properties,
		Map<String, Long> mimeTypeSizeLimit) {

		if (mimeTypeSizeLimit.isEmpty()) {
			properties.put("mimeTypeSizeLimit", new String[0]);
		}
		else {
			String[] mimeTypeSizeLimitArray =
				new String[mimeTypeSizeLimit.size()];

			int i = 0;

			for (Map.Entry<String, Long> entry : mimeTypeSizeLimit.entrySet()) {
				mimeTypeSizeLimitArray[i] =
					entry.getKey() + StringPool.COLON + entry.getValue();

				i++;
			}

			properties.put("mimeTypeSizeLimit", mimeTypeSizeLimitArray);
		}
	}

	@Reference
	private ConfigurationProvider _configurationProvider;

	private ConfigurationTrackerMap
		<DLConfigurationScopeKey,
		 Map.Entry<DLSizeLimitConfiguration, Map<String, Long>>>
			_configurationTrackerMap;

	@Reference
	private GroupLocalService _groupLocalService;

}