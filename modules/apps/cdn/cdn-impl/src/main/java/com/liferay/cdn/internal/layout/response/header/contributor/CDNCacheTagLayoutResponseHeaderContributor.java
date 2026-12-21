/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.layout.response.header.contributor;

import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.model.AssetListEntryUsage;
import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntryUsageLocalService;
import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderImpl;
import com.liferay.cdn.internal.cache.tag.provider.ClassedModelCDNCacheTagProviderRegistry;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.dynamic.data.mapping.model.DDMFormInstance;
import com.liferay.info.constants.InfoDisplayWebKeys;
import com.liferay.info.item.ClassPKInfoItemIdentifier;
import com.liferay.info.item.InfoItemDetails;
import com.liferay.info.item.InfoItemIdentifier;
import com.liferay.info.item.InfoItemReference;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemDetailsProvider;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.model.LayoutClassedModelUsage;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.layout.util.structure.FormStyledLayoutStructureItem;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.layout.response.header.contributor.LayoutResponseHeaderContributor;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PrefsProps;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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

		if (!cdnConfiguration.emitCacheTags() ||
			(cdnConfiguration.cacheControlMaxAge() <= 0) ||
			!_isShareable(httpServletResponse, layout, themeDisplay)) {

			return;
		}

		long masterLayoutPlid = layout.getMasterLayoutPlid();

		List<AssetListEntryUsage> assetListEntryUsages = new ArrayList<>(
			_assetListEntryUsageLocalService.getAssetEntryListUsagesByPlid(
				layout.getPlid()));

		List<LayoutClassedModelUsage> layoutClassedModelUsages =
			new ArrayList<>(
				_layoutClassedModelUsageLocalService.
					getLayoutClassedModelUsagesByPlid(layout.getPlid()));

		if (masterLayoutPlid > 0) {
			assetListEntryUsages.addAll(
				_assetListEntryUsageLocalService.getAssetEntryListUsagesByPlid(
					masterLayoutPlid));
			layoutClassedModelUsages.addAll(
				_layoutClassedModelUsageLocalService.
					getLayoutClassedModelUsagesByPlid(masterLayoutPlid));
		}

		if (_hasUnshareableUsages(
				assetListEntryUsages, layoutClassedModelUsages)) {

			return;
		}

		CDNCacheTagBuilderImpl cdnCacheTagBuilderImpl =
			new CDNCacheTagBuilderImpl(
				_classedModelCDNCacheTagProviderRegistry::
					getClassedModelCDNCacheTagProvider,
				cdnConfiguration.namespace());

		cdnCacheTagBuilderImpl.add(
			Company.class.getName(), layout.getCompanyId());
		cdnCacheTagBuilderImpl.add(Group.class.getName(), layout.getGroupId());
		cdnCacheTagBuilderImpl.add(Layout.class.getName(), layout.getPlid());

		if (masterLayoutPlid > 0) {
			cdnCacheTagBuilderImpl.add(
				Layout.class.getName(), masterLayoutPlid);
		}

		_contributeUsageCacheTags(
			assetListEntryUsages, cdnCacheTagBuilderImpl,
			layoutClassedModelUsages);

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
		httpServletResponse.setHeader(
			cdnProvider.getCDNCacheControlHeaderName(),
			_getCDNCacheControlHeaderValue(cdnConfiguration));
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

	private void _contributeUsageCacheTags(
		List<AssetListEntryUsage> assetListEntryUsages,
		CDNCacheTagBuilderImpl cdnCacheTagBuilderImpl,
		List<LayoutClassedModelUsage> layoutClassedModelUsages) {

		for (AssetListEntryUsage assetListEntryUsage : assetListEntryUsages) {
			if (!Objects.equals(
					assetListEntryUsage.getClassName(),
					AssetListEntry.class.getName())) {

				continue;
			}

			cdnCacheTagBuilderImpl.add(
				AssetListEntry.class.getName(),
				GetterUtil.getLong(assetListEntryUsage.getKey()));
		}

		for (LayoutClassedModelUsage layoutClassedModelUsage :
				layoutClassedModelUsages) {

			cdnCacheTagBuilderImpl.add(
				layoutClassedModelUsage.getClassName(),
				layoutClassedModelUsage.getClassPK());
		}
	}

	private String _getCDNCacheControlHeaderValue(
		CDNConfiguration cdnConfiguration) {

		StringBundler sb = new StringBundler(6);

		sb.append("max-age=");
		sb.append(cdnConfiguration.cacheControlMaxAge());

		if (cdnConfiguration.cacheControlStaleWhileRevalidate() > 0) {
			sb.append(", stale-while-revalidate=");
			sb.append(cdnConfiguration.cacheControlStaleWhileRevalidate());
		}

		if (cdnConfiguration.cacheControlStaleIfError() > 0) {
			sb.append(", stale-if-error=");
			sb.append(cdnConfiguration.cacheControlStaleIfError());
		}

		return sb.toString();
	}

	private boolean _hasUnshareableCookies(
		HttpServletResponse httpServletResponse) {

		if (httpServletResponse instanceof HttpServletResponseWrapper) {
			HttpServletResponseWrapper httpServletResponseWrapper =
				(HttpServletResponseWrapper)httpServletResponse;

			return _hasUnshareableCookies(
				(HttpServletResponse)httpServletResponseWrapper.getResponse());
		}

		for (String setCookieHeaderValue :
				httpServletResponse.getHeaders(HttpHeaders.SET_COOKIE)) {

			String cookieName = StringUtil.extractFirst(
				setCookieHeaderValue, CharPool.EQUAL);

			if (!_shareableCookieNames.contains(StringUtil.trim(cookieName))) {
				return true;
			}
		}

		return false;
	}

	private boolean _hasUnshareableUsages(
		List<AssetListEntryUsage> assetListEntryUsages,
		List<LayoutClassedModelUsage> layoutClassedModelUsages) {

		for (AssetListEntryUsage assetListEntryUsage : assetListEntryUsages) {
			if (!Objects.equals(
					assetListEntryUsage.getClassName(),
					AssetListEntry.class.getName())) {

				continue;
			}

			if (_isTargeted(GetterUtil.getLong(assetListEntryUsage.getKey()))) {
				return true;
			}
		}

		for (LayoutClassedModelUsage layoutClassedModelUsage :
				layoutClassedModelUsages) {

			if (!_isShareable(layoutClassedModelUsage)) {
				return true;
			}
		}

		return false;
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

	private boolean _isShareable(
		HttpServletResponse httpServletResponse, Layout layout,
		ThemeDisplay themeDisplay) {

		if ((httpServletResponse.getStatus() != HttpServletResponse.SC_OK) ||
			themeDisplay.isAddSessionIdToURL() ||
			_hasUnshareableCookies(httpServletResponse)) {

			return false;
		}

		String languageId = themeDisplay.getI18nLanguageId();

		if (Validator.isNull(languageId)) {
			int localePrependFriendlyURLStyle = _prefsProps.getInteger(
				layout.getCompanyId(),
				PropsKeys.LOCALE_PREPEND_FRIENDLY_URL_STYLE);

			if (localePrependFriendlyURLStyle == 0) {
				return false;
			}

			languageId = LocaleUtil.toLanguageId(
				themeDisplay.getSiteDefaultLocale());
		}

		return Objects.equals(themeDisplay.getLanguageId(), languageId);
	}

	private boolean _isShareable(
		LayoutClassedModelUsage layoutClassedModelUsage) {

		String className = layoutClassedModelUsage.getClassName();

		if (Objects.equals(className, DDMFormInstance.class.getName()) ||
			Objects.equals(
				className, FormStyledLayoutStructureItem.class.getName())) {

			return false;
		}

		return true;
	}

	private boolean _isTargeted(long assetListEntryId) {
		int assetListEntryAudienceEntryRelsCount =
			_assetListEntryAudienceEntryRelLocalService.
				getAssetListEntryAudienceEntryRelsCount(assetListEntryId);

		if (assetListEntryAudienceEntryRelsCount > 0) {
			return true;
		}

		int assetListEntrySegmentsEntryRelsCount =
			_assetListEntrySegmentsEntryRelLocalService.
				getAssetListEntrySegmentsEntryRelsCount(assetListEntryId);

		if (assetListEntrySegmentsEntryRelsCount > 1) {
			return true;
		}

		return false;
	}

	private static final Set<String> _shareableCookieNames = SetUtil.fromArray(
		CookiesConstants.NAME_COOKIE_SUPPORT,
		CookiesConstants.NAME_GUEST_LANGUAGE_ID,
		CookiesConstants.NAME_JSESSIONID);

	@Reference
	private AssetListEntryAudienceEntryRelLocalService
		_assetListEntryAudienceEntryRelLocalService;

	@Reference
	private AssetListEntrySegmentsEntryRelLocalService
		_assetListEntrySegmentsEntryRelLocalService;

	@Reference
	private AssetListEntryUsageLocalService _assetListEntryUsageLocalService;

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
	private LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService;

	@Reference
	private PrefsProps _prefsProps;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}