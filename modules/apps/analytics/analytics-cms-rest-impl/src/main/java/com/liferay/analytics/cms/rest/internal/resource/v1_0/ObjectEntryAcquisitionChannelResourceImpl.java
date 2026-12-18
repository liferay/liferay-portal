/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.cms.rest.internal.resource.v1_0;

import com.liferay.analytics.cms.rest.dto.v1_0.ObjectEntryAcquisitionChannel;
import com.liferay.analytics.cms.rest.internal.client.AnalyticsCloudClient;
import com.liferay.analytics.cms.rest.resource.v1_0.ObjectEntryAcquisitionChannelResource;
import com.liferay.analytics.settings.rest.manager.AnalyticsSettingsManager;
import com.liferay.analytics.settings.rest.util.AnalyticsSettingsManagerUtil;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.portal.kernel.license.util.EntitlementManagerUtil;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.vulcan.pagination.Page;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author Rachael Koestartyo
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v1_0/object-entry-acquisition-channel.properties",
	scope = ServiceScope.PROTOTYPE,
	service = ObjectEntryAcquisitionChannelResource.class
)
public class ObjectEntryAcquisitionChannelResourceImpl
	extends BaseObjectEntryAcquisitionChannelResourceImpl {

	@Override
	public Page<ObjectEntryAcquisitionChannel>
			getObjectEntryAcquisitionChannelsPage(
				Long groupId, Long objectEntryId, Integer rangeKey)
		throws Exception {

		EntitlementManagerUtil.checkFreeTier();

		AnalyticsSettingsManagerUtil.checkAnalyticsEnabled(
			_analyticsSettingsManager, contextCompany.getCompanyId());

		if (groupId != null) {
			AnalyticsSettingsManagerUtil.checkSiteIdSynced(
				_analyticsSettingsManager,
				_groupLocalService.getGroup(groupId));
		}

		AnalyticsCloudClient analyticsCloudClient = new AnalyticsCloudClient(
			_http);

		ObjectEntry objectEntry = _objectEntryService.getObjectEntry(
			objectEntryId);

		return Page.of(
			analyticsCloudClient.getObjectEntryAcquisitionChannels(
				_analyticsSettingsManager.getAnalyticsConfiguration(
					contextCompany.getCompanyId()),
				objectEntry.getExternalReferenceCode(), groupId, rangeKey));
	}

	@Reference
	private AnalyticsSettingsManager _analyticsSettingsManager;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private Http _http;

	@Reference
	private ObjectEntryService _objectEntryService;

}