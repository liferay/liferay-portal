/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.admin.web.internal.configuration.admin.display;

import com.liferay.configuration.admin.display.ConfigurationScreen;
import com.liferay.configuration.admin.display.ConfigurationScreenWrapper;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.exception.NoSuchLayoutSetPrototypeException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.LayoutSetPrototype;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.service.LayoutSetPrototypeLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.site.admin.web.internal.helper.LayoutSetPrototypeLinkHelper;
import com.liferay.site.settings.configuration.admin.display.SiteSettingsConfigurationScreenContributor;
import com.liferay.site.settings.configuration.admin.display.SiteSettingsConfigurationScreenFactory;
import com.liferay.sites.kernel.util.Sites;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.Serializable;

import java.util.Dictionary;
import java.util.Locale;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Eudaldo Alonso
 */
@Component(service = ConfigurationScreen.class)
public class LayoutsSiteSettingsConfigurationScreenWrapper
	extends ConfigurationScreenWrapper {

	@Activate
	protected void activate() {
		_layoutSetPrototypeLinkHelper = new LayoutSetPrototypeLinkHelper(
			_configurationProvider, _language, _layoutSetLocalService,
			_layoutSetPrototypeLocalService, _sites);
	}

	@Override
	protected ConfigurationScreen getConfigurationScreen() {
		return _siteSettingsConfigurationScreenFactory.create(
			new LayoutsSiteSettingsConfigurationScreenContributor());
	}

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private Language _language;

	@Reference
	private LayoutSetLocalService _layoutSetLocalService;

	private LayoutSetPrototypeLinkHelper _layoutSetPrototypeLinkHelper;

	@Reference
	private LayoutSetPrototypeLocalService _layoutSetPrototypeLocalService;

	@Reference(target = "(osgi.web.symbolicname=com.liferay.site.admin.web)")
	private ServletContext _servletContext;

	@Reference
	private SiteSettingsConfigurationScreenFactory
		_siteSettingsConfigurationScreenFactory;

	@Reference
	private Sites _sites;

	private class LayoutsSiteSettingsConfigurationScreenContributor
		implements SiteSettingsConfigurationScreenContributor {

		@Override
		public Dictionary<String, Object> exportProperties(Serializable scopePK)
			throws Exception {

			Group group = _getGroup(_groupLocalService.getGroup((long)scopePK));

			LayoutSet privateLayoutSet = _layoutSetLocalService.getLayoutSet(
				group.getGroupId(), true);

			LayoutSetPrototype privateLayoutSetPrototype =
				_fetchLayoutSetPrototype(privateLayoutSet);

			LayoutSet publicLayoutSet = _layoutSetLocalService.getLayoutSet(
				group.getGroupId(), false);

			LayoutSetPrototype publicLayoutSetPrototype =
				_fetchLayoutSetPrototype(publicLayoutSet);

			return HashMapDictionaryBuilder.<String, Object>put(
				"privateLayoutSetPrototypeLinkEnabled",
				() -> {
					if (privateLayoutSetPrototype == null) {
						return null;
					}

					return privateLayoutSet.isLayoutSetPrototypeLinkEnabled();
				}
			).put(
				"privateLayoutSetPrototypeSiteExternalReferenceCode",
				() -> _getGroupExternalReferenceCode(privateLayoutSetPrototype)
			).put(
				"publicLayoutSetPrototypeLinkEnabled",
				() -> {
					if (publicLayoutSetPrototype == null) {
						return null;
					}

					return publicLayoutSet.isLayoutSetPrototypeLinkEnabled();
				}
			).put(
				"publicLayoutSetPrototypeSiteExternalReferenceCode",
				() -> _getGroupExternalReferenceCode(publicLayoutSetPrototype)
			).build();
		}

		@Override
		public String getCategoryKey() {
			return "pages";
		}

		@Override
		public String getJspPath() {
			return "/site_settings/layouts.jsp";
		}

		@Override
		public String getKey() {
			return "site-configuration-pages";
		}

		@Override
		public String getName(Locale locale) {
			if (FeatureFlagManagerUtil.isEnabled(
					CompanyThreadLocal.getCompanyId(), "LPD-82107")) {

				return _language.get(locale, "site-template-sync");
			}

			return _language.get(locale, "pages");
		}

		@Override
		public String getSaveMVCActionCommandName() {
			return "/site_admin/edit_layouts";
		}

		@Override
		public ServletContext getServletContext() {
			return _servletContext;
		}

		@Override
		public void importProperties(
				Dictionary<String, Object> properties, Serializable scopePK)
			throws Exception {

			Group liveGroup = _groupLocalService.getGroup((long)scopePK);

			Group group = _getGroup(liveGroup);

			long privateLayoutSetPrototypeId = _getLayoutSetPrototypeId(
				group.getCompanyId(),
				properties.get(
					"privateLayoutSetPrototypeSiteExternalReferenceCode"));
			long publicLayoutSetPrototypeId = _getLayoutSetPrototypeId(
				group.getCompanyId(),
				properties.get(
					"publicLayoutSetPrototypeSiteExternalReferenceCode"));

			_layoutSetPrototypeLinkHelper.updateLayoutSetPrototypesLinks(
				liveGroup, publicLayoutSetPrototypeId,
				privateLayoutSetPrototypeId,
				_isLayoutSetPrototypeLinkEnabled(
					group, publicLayoutSetPrototypeId,
					properties.get("publicLayoutSetPrototypeLinkEnabled"),
					false),
				_isLayoutSetPrototypeLinkEnabled(
					group, privateLayoutSetPrototypeId,
					properties.get("privateLayoutSetPrototypeLinkEnabled"),
					true));
		}

		@Override
		public boolean isVisible(Group group) {
			if ((group != null) && group.isCompany()) {
				return false;
			}

			if ((group != null) && !group.isPrivateLayoutsEnabled()) {
				return true;
			}

			ServiceContext serviceContext =
				ServiceContextThreadLocal.getServiceContext();

			ThemeDisplay themeDisplay = serviceContext.getThemeDisplay();

			HttpServletRequest httpServletRequest = themeDisplay.getRequest();

			long layoutSetPrototypeId = ParamUtil.getLong(
				httpServletRequest, "layoutSetPrototypeId");

			if (layoutSetPrototypeId > 0) {
				LayoutSetPrototype layoutSetPrototype =
					_layoutSetPrototypeLocalService.fetchLayoutSetPrototype(
						layoutSetPrototypeId);

				if (layoutSetPrototype != null) {
					return true;
				}
			}

			return false;
		}

		@Override
		public void setAttributes(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse) {

			SiteSettingsConfigurationScreenContributor.super.setAttributes(
				httpServletRequest, httpServletResponse);

			httpServletRequest.setAttribute(
				LayoutSetPrototypeLinkHelper.class.getName(),
				_layoutSetPrototypeLinkHelper);
		}

		private LayoutSetPrototype _fetchLayoutSetPrototype(
			LayoutSet layoutSet) {

			if (Validator.isNull(layoutSet.getLayoutSetPrototypeUuid())) {
				return null;
			}

			return _layoutSetPrototypeLocalService.
				fetchLayoutSetPrototypeByUuidAndCompanyId(
					layoutSet.getLayoutSetPrototypeUuid(),
					layoutSet.getCompanyId());
		}

		private Group _getGroup(Group liveGroup) {
			if (liveGroup.isStaged() && !liveGroup.isStagedRemotely()) {
				return liveGroup.getStagingGroup();
			}

			return liveGroup;
		}

		private String _getGroupExternalReferenceCode(
				LayoutSetPrototype layoutSetPrototype)
			throws Exception {

			if (layoutSetPrototype == null) {
				return null;
			}

			Group group = layoutSetPrototype.getGroup();

			return group.getExternalReferenceCode();
		}

		private long _getLayoutSetPrototypeId(
				long companyId, Object groupExternalReferenceCode)
			throws Exception {

			if (Validator.isNull(groupExternalReferenceCode)) {
				return 0;
			}

			Group group = _groupLocalService.getGroupByExternalReferenceCode(
				GetterUtil.getString(groupExternalReferenceCode), companyId);

			if (!group.isLayoutSetPrototype()) {
				throw new NoSuchLayoutSetPrototypeException(
					"No layout set prototype exists with group external " +
						"reference code " + groupExternalReferenceCode);
			}

			return group.getClassPK();
		}

		private boolean _isLayoutSetPrototypeLinkEnabled(
				Group group, long layoutSetPrototypeId,
				Object layoutSetPrototypeLinkEnabled, boolean privateLayout)
			throws Exception {

			if (layoutSetPrototypeLinkEnabled != null) {
				return GetterUtil.getBoolean(layoutSetPrototypeLinkEnabled);
			}

			LayoutSet layoutSet = _layoutSetLocalService.getLayoutSet(
				group.getGroupId(), privateLayout);

			if ((layoutSetPrototypeId > 0) &&
				Validator.isNull(layoutSet.getLayoutSetPrototypeUuid())) {

				return _layoutSetPrototypeLinkHelper.
					isDefaultLayoutSetPrototypeLinkEnabled(group);
			}

			return layoutSet.isLayoutSetPrototypeLinkEnabled();
		}

	}

}