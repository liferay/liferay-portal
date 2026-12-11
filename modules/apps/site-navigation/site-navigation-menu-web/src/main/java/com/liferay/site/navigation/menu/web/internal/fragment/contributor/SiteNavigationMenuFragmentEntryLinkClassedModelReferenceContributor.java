/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.navigation.menu.web.internal.fragment.contributor;

import com.liferay.fragment.contributor.ClassedModelReference;
import com.liferay.fragment.contributor.FragmentEntryLinkClassedModelReferenceContributor;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.util.configuration.FragmentConfigurationField;
import com.liferay.fragment.util.configuration.FragmentEntryConfigurationParser;
import com.liferay.fragment.util.configuration.FragmentEntryMenuDisplayConfiguration;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.site.navigation.model.SiteNavigationMenu;
import com.liferay.site.navigation.service.SiteNavigationMenuLocalService;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = FragmentEntryLinkClassedModelReferenceContributor.class)
public class SiteNavigationMenuFragmentEntryLinkClassedModelReferenceContributor
	implements FragmentEntryLinkClassedModelReferenceContributor {

	@Override
	public void contribute(
		Set<ClassedModelReference> classedModelReferences,
		FragmentEntryLink fragmentEntryLink) {

		JSONObject configurationJSONObject =
			fragmentEntryLink.getConfigurationJSONObject();

		List<FragmentConfigurationField> fragmentConfigurationFields =
			ListUtil.filter(
				_fragmentEntryConfigurationParser.
					getFragmentConfigurationFields(configurationJSONObject),
				fragmentConfigurationField -> StringUtil.equalsIgnoreCase(
					fragmentConfigurationField.getType(),
					"navigationMenuSelector"));

		if (ListUtil.isEmpty(fragmentConfigurationFields)) {
			return;
		}

		Collection<Locale> availableLocales = LanguageUtil.getAvailableLocales(
			fragmentEntryLink.getGroupId());
		long classNameId = _portal.getClassNameId(SiteNavigationMenu.class);
		JSONObject editableValuesJSONObject =
			fragmentEntryLink.getEditableValuesJSONObject();
		Set<String> fieldValues = new HashSet<>();
		Locale layoutDefaultLocale = _getLayoutDefaultLocale(
			fragmentEntryLink.getPlid());

		for (FragmentConfigurationField fragmentConfigurationField :
				fragmentConfigurationFields) {

			Collection<Locale> locales = availableLocales;

			if (!fragmentConfigurationField.isLocalizable()) {
				locales = Collections.singletonList(layoutDefaultLocale);
			}

			for (Locale locale : locales) {
				Object fieldValue =
					_fragmentEntryConfigurationParser.getFieldValue(
						configurationJSONObject, editableValuesJSONObject,
						locale, fragmentConfigurationField.getName());

				if (!(fieldValue instanceof String) ||
					!fieldValues.add((String)fieldValue)) {

					continue;
				}

				FragmentEntryMenuDisplayConfiguration
					fragmentEntryMenuDisplayConfiguration =
						new FragmentEntryMenuDisplayConfiguration(
							fragmentEntryLink.getCompanyId(),
							(String)fieldValue, fragmentEntryLink.getGroupId());

				long siteNavigationMenuId =
					fragmentEntryMenuDisplayConfiguration.
						getSiteNavigationMenuId();

				if (siteNavigationMenuId <= 0) {
					continue;
				}

				SiteNavigationMenu siteNavigationMenu =
					_siteNavigationMenuLocalService.fetchSiteNavigationMenu(
						siteNavigationMenuId);

				if (siteNavigationMenu == null) {
					continue;
				}

				classedModelReferences.add(
					new ClassedModelReference(
						siteNavigationMenu.getExternalReferenceCode(),
						classNameId, siteNavigationMenuId));
			}
		}
	}

	private Locale _getLayoutDefaultLocale(long plid) {
		Layout layout = _layoutLocalService.fetchLayout(plid);

		if (layout == null) {
			return LocaleUtil.getSiteDefault();
		}

		return LocaleUtil.fromLanguageId(layout.getDefaultLanguageId());
	}

	@Reference
	private FragmentEntryConfigurationParser _fragmentEntryConfigurationParser;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private Portal _portal;

	@Reference
	private SiteNavigationMenuLocalService _siteNavigationMenuLocalService;

}