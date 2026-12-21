/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.web.internal.model.listener;

import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.asset.list.service.AssetListEntryUsageLocalService;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.util.configuration.FragmentConfigurationField;
import com.liferay.fragment.util.configuration.FragmentEntryConfigurationParser;
import com.liferay.info.collection.provider.InfoCollectionProvider;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.ScopeUtil;
import com.liferay.portal.kernel.util.Validator;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Víctor Galán
 */
@Component(service = ModelListener.class)
public class FragmentEntryLinkModelListener
	extends BaseModelListener<FragmentEntryLink> {

	@Override
	public void onAfterCreate(FragmentEntryLink fragmentEntryLink)
		throws ModelListenerException {

		_updateAssetListEntryUsages(fragmentEntryLink);
	}

	@Override
	public void onAfterRemove(FragmentEntryLink fragmentEntryLink)
		throws ModelListenerException {

		_assetListEntryUsageLocalService.deleteAssetListEntryUsages(
			String.valueOf(fragmentEntryLink.getFragmentEntryLinkId()),
			_portal.getClassNameId(FragmentEntryLink.class.getName()),
			fragmentEntryLink.getPlid());
	}

	@Override
	public void onAfterUpdate(
			FragmentEntryLink originalFragmentEntryLink,
			FragmentEntryLink fragmentEntryLink)
		throws ModelListenerException {

		_updateAssetListEntryUsages(fragmentEntryLink);
	}

	private void _addAssetListEntryUsage(
		long classNameId, long fragmentEntryLinkId, long groupId, String key,
		long plid, long userId) {

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		if (serviceContext == null) {
			serviceContext = new ServiceContext();
		}

		try {
			_assetListEntryUsageLocalService.addAssetListEntryUsage(
				userId, groupId, classNameId,
				String.valueOf(fragmentEntryLinkId),
				_portal.getClassNameId(FragmentEntryLink.class.getName()), key,
				plid, serviceContext);
		}
		catch (PortalException portalException) {
			_log.error(portalException);
		}
	}

	private AssetListEntry _fetchAssetListEntry(
		JSONObject fieldValueJSONObject, FragmentEntryLink fragmentEntryLink) {

		String externalReferenceCode = fieldValueJSONObject.getString(
			"externalReferenceCode");

		if (Validator.isNull(externalReferenceCode)) {
			return null;
		}

		Long groupId = ScopeUtil.getItemGroupId(
			fragmentEntryLink.getCompanyId(),
			fieldValueJSONObject.getString("scopeExternalReferenceCode"),
			fragmentEntryLink.getGroupId());

		if (groupId == null) {
			return null;
		}

		return _assetListEntryLocalService.
			fetchAssetListEntryByExternalReferenceCode(
				externalReferenceCode, groupId);
	}

	private List<FragmentConfigurationField>
		_getCollectionSelectorFragmentConfigurationFields(
			FragmentEntryLink fragmentEntryLink) {

		return ListUtil.filter(
			_fragmentEntryConfigurationParser.getFragmentConfigurationFields(
				fragmentEntryLink.getConfigurationJSONObject()),
			fragmentConfigurationField -> Objects.equals(
				fragmentConfigurationField.getType(), "collectionSelector"));
	}

	private Locale _getLayoutDefaultLocale(long plid) {
		Layout layout = _layoutLocalService.fetchLayout(plid);

		if (layout == null) {
			return LocaleUtil.getSiteDefault();
		}

		return LocaleUtil.fromLanguageId(layout.getDefaultLanguageId());
	}

	private void _updateAssetListEntryUsages(
		FragmentEntryLink fragmentEntryLink) {

		_assetListEntryUsageLocalService.deleteAssetListEntryUsages(
			String.valueOf(fragmentEntryLink.getFragmentEntryLinkId()),
			_portal.getClassNameId(FragmentEntryLink.class.getName()),
			fragmentEntryLink.getPlid());

		Set<String> assetListEntryClassPKs = new HashSet<>();
		Set<String> infoCollectionProviderKeys = new HashSet<>();

		List<FragmentConfigurationField> fragmentConfigurationFields =
			_getCollectionSelectorFragmentConfigurationFields(
				fragmentEntryLink);

		Set<Locale> availableLocales = null;
		Locale layoutDefaultLocale = null;

		for (FragmentConfigurationField fragmentConfigurationField :
				fragmentConfigurationFields) {

			Set<Locale> locales = null;

			if (fragmentConfigurationField.isLocalizable()) {
				if (availableLocales == null) {
					availableLocales = LanguageUtil.getAvailableLocales(
						fragmentEntryLink.getGroupId());
				}

				locales = availableLocales;
			}
			else {
				if (layoutDefaultLocale == null) {
					layoutDefaultLocale = _getLayoutDefaultLocale(
						fragmentEntryLink.getPlid());
				}

				locales = Collections.singleton(layoutDefaultLocale);
			}

			for (Locale locale : locales) {
				Object fieldValue =
					_fragmentEntryConfigurationParser.getFieldValue(
						fragmentEntryLink.getEditableValuesJSONObject(),
						fragmentConfigurationField, locale);

				if (!(fieldValue instanceof JSONObject)) {
					continue;
				}

				JSONObject fieldValueJSONObject = (JSONObject)fieldValue;

				String key = fieldValueJSONObject.getString("key", null);

				if (key != null) {
					infoCollectionProviderKeys.add(key);
				}

				String classPK = fieldValueJSONObject.getString(
					"classPK", null);

				if (classPK != null) {
					assetListEntryClassPKs.add(classPK);

					continue;
				}

				AssetListEntry assetListEntry = _fetchAssetListEntry(
					fieldValueJSONObject, fragmentEntryLink);

				if (assetListEntry == null) {
					continue;
				}

				assetListEntryClassPKs.add(
					String.valueOf(assetListEntry.getAssetListEntryId()));
			}
		}

		for (String key : infoCollectionProviderKeys) {
			_addAssetListEntryUsage(
				_portal.getClassNameId(InfoCollectionProvider.class.getName()),
				fragmentEntryLink.getFragmentEntryLinkId(),
				fragmentEntryLink.getGroupId(), key,
				fragmentEntryLink.getPlid(), fragmentEntryLink.getUserId());
		}

		for (String classPK : assetListEntryClassPKs) {
			_addAssetListEntryUsage(
				_portal.getClassNameId(AssetListEntry.class.getName()),
				fragmentEntryLink.getFragmentEntryLinkId(),
				fragmentEntryLink.getGroupId(), classPK,
				fragmentEntryLink.getPlid(), fragmentEntryLink.getUserId());
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		FragmentEntryLinkModelListener.class);

	@Reference
	private AssetListEntryLocalService _assetListEntryLocalService;

	@Reference
	private AssetListEntryUsageLocalService _assetListEntryUsageLocalService;

	@Reference
	private FragmentEntryConfigurationParser _fragmentEntryConfigurationParser;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private Portal _portal;

}