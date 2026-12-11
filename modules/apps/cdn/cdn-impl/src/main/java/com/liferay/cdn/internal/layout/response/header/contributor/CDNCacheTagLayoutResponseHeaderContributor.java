/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.layout.response.header.contributor;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderImpl;
import com.liferay.cdn.internal.cache.tag.provider.ClassedModelCDNCacheTagProviderRegistry;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.info.constants.InfoDisplayWebKeys;
import com.liferay.info.item.ClassPKInfoItemIdentifier;
import com.liferay.info.item.InfoItemDetails;
import com.liferay.info.item.InfoItemIdentifier;
import com.liferay.info.item.InfoItemReference;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemDetailsProvider;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.model.LayoutClassedModelUsage;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.layout.response.header.contributor.LayoutResponseHeaderContributor;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = LayoutResponseHeaderContributor.class)
public class CDNCacheTagLayoutResponseHeaderContributor
	implements LayoutResponseHeaderContributor {

	@Override
	public void contribute(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, Layout layout)
		throws Exception {

		if (!Objects.equals(httpServletRequest.getMethod(), HttpMethods.GET) ||
			!CTCollectionThreadLocal.isProductionMode() ||
			!FeatureFlagManagerUtil.isEnabled(
				layout.getCompanyId(), "LPD-107638")) {

			return;
		}

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		if (themeDisplay.isSignedIn() || !_isCacheable(layout)) {
			return;
		}

		CDNProvider cdnProvider = _cdnProviderRegistry.fetchCDNProvider(
			layout.getCompanyId());

		if (cdnProvider == null) {
			return;
		}

		CDNConfiguration cdnConfiguration =
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, layout.getCompanyId());

		if (!cdnConfiguration.emitCacheTags()) {
			return;
		}

		CDNCacheTagBuilderImpl cdnCacheTagBuilderImpl =
			new CDNCacheTagBuilderImpl(
				_classedModelCDNCacheTagProviderRegistry::
					getClassedModelCDNCacheTagProvider,
				_infoItemServiceRegistry, _infoSearchClassMapperRegistry,
				cdnConfiguration.namespace());

		cdnCacheTagBuilderImpl.add(
			Company.class.getName(), layout.getCompanyId());
		cdnCacheTagBuilderImpl.add(Group.class.getName(), layout.getGroupId());
		cdnCacheTagBuilderImpl.add(Layout.class.getName(), layout.getPlid());

		long masterLayoutPlid = layout.getMasterLayoutPlid();

		if (masterLayoutPlid > 0) {
			cdnCacheTagBuilderImpl.add(
				Layout.class.getName(), masterLayoutPlid);

			for (LayoutClassedModelUsage layoutClassedModelUsage :
					_layoutClassedModelUsageLocalService.
						getLayoutClassedModelUsagesByPlid(masterLayoutPlid)) {

				cdnCacheTagBuilderImpl.add(
					layoutClassedModelUsage.getClassName(),
					layoutClassedModelUsage.getClassPK());
			}
		}

		for (LayoutClassedModelUsage layoutClassedModelUsage :
				_layoutClassedModelUsageLocalService.
					getLayoutClassedModelUsagesByPlid(layout.getPlid())) {

			cdnCacheTagBuilderImpl.add(
				layoutClassedModelUsage.getClassName(),
				layoutClassedModelUsage.getClassPK());
		}

		if (layout.isTypeAssetDisplay()) {
			_addInfoItemCacheTag(
				cdnCacheTagBuilderImpl, layout.getGroupId(),
				httpServletRequest);
		}

		httpServletResponse.setHeader(
			cdnProvider.getCacheTagHeaderName(),
			StringUtil.merge(
				cdnCacheTagBuilderImpl.build(),
				cdnProvider.getCacheTagHeaderSeparator()));
	}

	private void _addInfoItemCacheTag(
		CDNCacheTagBuilderImpl cdnCacheTagBuilderImpl, long groupId,
		HttpServletRequest httpServletRequest) {

		Object infoItem = httpServletRequest.getAttribute(
			InfoDisplayWebKeys.INFO_ITEM);
		InfoItemDetails infoItemDetails =
			(InfoItemDetails)httpServletRequest.getAttribute(
				InfoDisplayWebKeys.INFO_ITEM_DETAILS);

		if ((infoItem == null) || (infoItemDetails == null)) {
			return;
		}

		InfoItemDetailsProvider<Object> infoItemDetailsProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemDetailsProvider.class, infoItemDetails.getClassName());

		InfoItemDetails classPKInfoItemDetails =
			infoItemDetailsProvider.getInfoItemDetails(
				groupId, ClassPKInfoItemIdentifier.class, infoItem);

		InfoItemReference infoItemReference =
			classPKInfoItemDetails.getInfoItemReference();

		InfoItemIdentifier infoItemIdentifier =
			infoItemReference.getInfoItemIdentifier();

		ClassPKInfoItemIdentifier classPKInfoItemIdentifier =
			(ClassPKInfoItemIdentifier)infoItemIdentifier;

		cdnCacheTagBuilderImpl.add(
			classPKInfoItemDetails.getClassName(),
			classPKInfoItemIdentifier.getClassPK());
	}

	private boolean _isCacheable(Layout layout) {
		if (layout.isDraftLayout() || layout.isPrivateLayout() ||
			(!layout.isTypeContent() && !layout.isTypeAssetDisplay())) {

			return false;
		}

		Layout draftLayout = layout.fetchDraftLayout();

		if ((draftLayout == null) ||
			!GetterUtil.getBoolean(
				draftLayout.getTypeSettingsProperty(
					LayoutTypeSettingsConstants.KEY_PUBLISHED))) {

			return false;
		}

		int segmentsExperiencesCount =
			_segmentsExperienceLocalService.getSegmentsExperiencesCount(
				layout.getGroupId(), layout.getPlid());

		if (segmentsExperiencesCount == 1) {
			return true;
		}

		return false;
	}

	@Reference
	private CDNProviderRegistry _cdnProviderRegistry;

	@Reference
	private ClassedModelCDNCacheTagProviderRegistry
		_classedModelCDNCacheTagProviderRegistry;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;

	@Reference
	private LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}