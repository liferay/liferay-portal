/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.site.internal.resource.v1_0.util;

import com.liferay.client.extension.constants.ClientExtensionEntryConstants;
import com.liferay.client.extension.service.ClientExtensionEntryRelLocalServiceUtil;
import com.liferay.client.extension.type.CET;
import com.liferay.client.extension.type.manager.CETManager;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.model.DepotEntryGroupRel;
import com.liferay.depot.service.DepotEntryGroupRelLocalServiceUtil;
import com.liferay.depot.service.DepotEntryLocalServiceUtil;
import com.liferay.expando.kernel.util.ExpandoUtil;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.exportimport.kernel.staging.StagingUtil;
import com.liferay.fragment.processor.FragmentEntryProcessorRegistry;
import com.liferay.headless.admin.site.dto.v1_0.AdvancedStylingConfig;
import com.liferay.headless.admin.site.dto.v1_0.BasicWidgetPageWidgetInstance;
import com.liferay.headless.admin.site.dto.v1_0.ClientExtension;
import com.liferay.headless.admin.site.dto.v1_0.ContentPageSpecification;
import com.liferay.headless.admin.site.dto.v1_0.FavIcon;
import com.liferay.headless.admin.site.dto.v1_0.FavIconClientExtension;
import com.liferay.headless.admin.site.dto.v1_0.FavIconItemExternalReference;
import com.liferay.headless.admin.site.dto.v1_0.GeneralConfig;
import com.liferay.headless.admin.site.dto.v1_0.IconImageURL;
import com.liferay.headless.admin.site.dto.v1_0.ItemExternalReference;
import com.liferay.headless.admin.site.dto.v1_0.NestedApplicationsWidgetPageWidgetInstance;
import com.liferay.headless.admin.site.dto.v1_0.NestedWidgetSection;
import com.liferay.headless.admin.site.dto.v1_0.PageExperience;
import com.liferay.headless.admin.site.dto.v1_0.PageSpecification;
import com.liferay.headless.admin.site.dto.v1_0.Settings;
import com.liferay.headless.admin.site.dto.v1_0.WidgetLookAndFeelConfig;
import com.liferay.headless.admin.site.dto.v1_0.WidgetPageSection;
import com.liferay.headless.admin.site.dto.v1_0.WidgetPageSpecification;
import com.liferay.headless.admin.site.dto.v1_0.WidgetPageWidgetInstance;
import com.liferay.headless.admin.site.dto.v1_0.util.URLUtil;
import com.liferay.headless.admin.site.internal.dto.v1_0.util.FileEntryUtil;
import com.liferay.headless.admin.site.internal.dto.v1_0.util.ItemScopeUtil;
import com.liferay.headless.admin.site.internal.util.LogUtil;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.importer.util.PortletPermissionsImporterUtil;
import com.liferay.layout.importer.util.PortletPreferencesPortletConfigurationImporterUtil;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalServiceUtil;
import com.liferay.layout.util.LayoutServiceContextHelperUtil;
import com.liferay.layout.util.UpdateLayoutModifiedDateThreadLocal;
import com.liferay.layout.util.UpdateLayoutStatusThreadLocal;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.CustomizedPages;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.LayoutTemplate;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.model.LayoutTypePortletConstants;
import com.liferay.portal.kernel.model.Theme;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.service.LayoutLocalServiceUtil;
import com.liferay.portal.kernel.service.LayoutServiceUtil;
import com.liferay.portal.kernel.service.LayoutTemplateLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.vulcan.custom.field.CustomFieldsUtil;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;
import com.liferay.segments.constants.SegmentsExperienceConstants;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.service.SegmentsExperienceLocalServiceUtil;
import com.liferay.style.book.model.StyleBookEntry;
import com.liferay.style.book.service.StyleBookEntryLocalServiceUtil;

import jakarta.ws.rs.NotFoundException;

import java.io.Serializable;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * @author Lourdes Fernández Besada
 */
public class LayoutUtil {

	public static Layout addContentLayout(
			CETManager cetManager,
			FragmentEntryProcessorRegistry fragmentEntryProcessorRegistry,
			long groupId, InfoItemServiceRegistry infoItemServiceRegistry,
			PageSpecification[] pageSpecifications, boolean privateLayout,
			long parentLayoutId, Map<Locale, String> nameMap,
			Map<Locale, String> titleMap, Map<Locale, String> descriptionMap,
			Map<Locale, String> keywordsMap, Map<Locale, String> robotsMap,
			String type, UnicodeProperties typeSettingsUnicodeProperties,
			boolean hidden, boolean system, Map<Locale, String> friendlyURLMap,
			int status, ServiceContext serviceContext)
		throws Exception {

		if (typeSettingsUnicodeProperties == null) {
			typeSettingsUnicodeProperties = new UnicodeProperties();
		}

		if (pageSpecifications == null) {
			Layout layout = LayoutServiceUtil.addLayout(
				GetterUtil.getString(
					serviceContext.getAttribute("layoutExternalReferenceCode"),
					null),
				groupId, privateLayout, parentLayoutId, 0, 0, nameMap, titleMap,
				descriptionMap, keywordsMap, robotsMap, type,
				typeSettingsUnicodeProperties.toString(), hidden, system,
				friendlyURLMap, null, null, serviceContext);

			return LayoutLocalServiceUtil.updateStatus(
				serviceContext.getUserId(), layout.getPlid(), status,
				serviceContext);
		}

		PageSpecification[] sortedContentPageSpecifications =
			PageSpecificationUtil.getSortedContentPageSpecifications(
				pageSpecifications);

		ContentPageSpecification publishedContentPageSpecification =
			(ContentPageSpecification)sortedContentPageSpecifications[1];

		Settings settings = publishedContentPageSpecification.getSettings();

		if ((settings == null) ||
			Validator.isNull(settings.getMasterPageItemExternalReference())) {

			typeSettingsUnicodeProperties.setProperty(
				"lfr-theme:regular:show-footer", Boolean.FALSE.toString());
			typeSettingsUnicodeProperties.setProperty(
				"lfr-theme:regular:show-header", Boolean.FALSE.toString());
			typeSettingsUnicodeProperties.setProperty(
				"lfr-theme:regular:show-header-search",
				Boolean.FALSE.toString());
			typeSettingsUnicodeProperties.setProperty(
				"lfr-theme:regular:wrap-widget-page-content",
				Boolean.FALSE.toString());
		}

		String masterLayoutPageTemplateEntryERC = null;

		if ((settings != null) &&
			(settings.getMasterPageItemExternalReference() != null)) {

			if (Objects.equals(
					LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
					serviceContext.getAttribute(
						"layout.page.template.entry.type"))) {

				throw new IllegalArgumentException(
					"A master page cannot reference another master page");
			}

			ItemExternalReference itemExternalReference =
				settings.getMasterPageItemExternalReference();

			if (Validator.isNotNull(
					itemExternalReference.getExternalReferenceCode())) {

				LayoutPageTemplateEntry layoutPageTemplateEntry =
					_fetchMasterLayoutPageTemplateEntry(
						serviceContext.getCompanyId(), itemExternalReference,
						null, groupId);

				if ((layoutPageTemplateEntry != null) &&
					!Objects.equals(
						LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
						layoutPageTemplateEntry.getType())) {

					throw new IllegalArgumentException(
						"The master page reference does not point to a " +
							"master page");
				}

				if (layoutPageTemplateEntry == null) {
					LogUtil.logOptionalReference(
						LayoutPageTemplateEntry.class.getName(),
						itemExternalReference.getExternalReferenceCode(),
						itemExternalReference.getScope(), groupId);
				}

				masterLayoutPageTemplateEntryERC =
					itemExternalReference.getExternalReferenceCode();
			}
		}

		ContentPageSpecification draftContentPageSpecification =
			(ContentPageSpecification)sortedContentPageSpecifications[0];

		ServiceContextUtil.setContentPageSpecificationsAttributes(
			draftContentPageSpecification, groupId, privateLayout,
			publishedContentPageSpecification, serviceContext);

		if (GetterUtil.getBoolean(serviceContext.getAttribute("published"))) {
			typeSettingsUnicodeProperties.setProperty(
				LayoutTypeSettingsConstants.KEY_PUBLISHED,
				Boolean.TRUE.toString());
		}

		Layout layout = LayoutServiceUtil.addLayout(
			publishedContentPageSpecification.getExternalReferenceCode(),
			groupId, privateLayout, parentLayoutId, 0, 0, nameMap, titleMap,
			descriptionMap, keywordsMap, robotsMap, type,
			typeSettingsUnicodeProperties.toString(), hidden, system,
			friendlyURLMap, masterLayoutPageTemplateEntryERC, null,
			serviceContext);

		Layout draftLayout = layout.fetchDraftLayout();

		int draftLayoutStatus = WorkflowConstants.STATUS_APPROVED;

		if (Objects.equals(
				draftContentPageSpecification.getStatus(),
				PageSpecification.Status.DRAFT)) {

			draftLayoutStatus = WorkflowConstants.STATUS_DRAFT;
		}

		updateLayout(
			cetManager, fragmentEntryProcessorRegistry, infoItemServiceRegistry,
			draftLayout, draftLayout.getNameMap(), draftLayout.getTitleMap(),
			draftLayout.getDescriptionMap(), draftLayout.getKeywordsMap(),
			draftLayout.getRobotsMap(), draftLayout.getFriendlyURLMap(),
			draftContentPageSpecification, draftLayoutStatus, serviceContext);

		return updateLayout(
			cetManager, fragmentEntryProcessorRegistry, infoItemServiceRegistry,
			layout, nameMap, titleMap, descriptionMap, keywordsMap, robotsMap,
			friendlyURLMap, publishedContentPageSpecification, status,
			serviceContext);
	}

	public static Layout addDraftToLayout(
			CETManager cetManager,
			ContentPageSpecification contentPageSpecification,
			FragmentEntryProcessorRegistry fragmentEntryProcessorRegistry,
			InfoItemServiceRegistry infoItemServiceRegistry, Layout layout,
			ServiceContext serviceContext)
		throws Exception {

		if ((Validator.isNotNull(contentPageSpecification.getStatus()) &&
			 !Objects.equals(
				 contentPageSpecification.getStatus(),
				 PageSpecification.Status.DRAFT)) ||
			layout.isDraftLayout()) {

			throw new IllegalArgumentException(
				"The draft page specification is not in draft status");
		}

		Layout draftLayout = layout.fetchDraftLayout();

		if ((Validator.isNotNull(
				contentPageSpecification.getExternalReferenceCode()) &&
			 !Objects.equals(
				 contentPageSpecification.getExternalReferenceCode(),
				 draftLayout.getExternalReferenceCode())) ||
			!Objects.equals(
				draftLayout.getStatus(), WorkflowConstants.STATUS_APPROVED)) {

			throw new IllegalArgumentException(
				"The draft page specification's external reference code does " +
					"not match the expected value");
		}

		return updateLayout(
			cetManager, fragmentEntryProcessorRegistry, infoItemServiceRegistry,
			draftLayout, layout.getNameMap(), layout.getTitleMap(),
			layout.getDescriptionMap(), draftLayout.getKeywordsMap(),
			draftLayout.getRobotsMap(), draftLayout.getFriendlyURLMap(),
			contentPageSpecification, WorkflowConstants.STATUS_DRAFT,
			serviceContext);
	}

	public static Layout addLayout(
			String externalReferenceCode, long groupId, boolean privateLayout,
			long parentLayoutId, Map<Locale, String> nameMap, String type,
			UnicodeProperties typeSettingsUnicodeProperties,
			boolean hiddenFromNavigation, Map<Locale, String> friendlyURLMap,
			PageSpecification pageSpecification, ServiceContext serviceContext)
		throws Exception {

		String typeSettings = null;

		if (typeSettingsUnicodeProperties != null) {
			typeSettings = typeSettingsUnicodeProperties.toString();
		}

		_setExpandoBridgeAttributes(pageSpecification, serviceContext);

		return LayoutServiceUtil.addLayout(
			externalReferenceCode, groupId, privateLayout, parentLayoutId,
			nameMap, null, null, null, null, type, typeSettings,
			hiddenFromNavigation, friendlyURLMap, null, null, serviceContext);
	}

	public static Layout addPortletLayout(
			CETManager cetManager, String externalReferenceCode,
			InfoItemServiceRegistry infoItemServiceRegistry, long groupId,
			boolean privateLayout, long parentLayoutId,
			Map<Locale, String> nameMap, Map<Locale, String> titleMap,
			Map<Locale, String> descriptionMap, Map<Locale, String> keywordsMap,
			Map<Locale, String> robotsMap,
			UnicodeProperties typeSettingsUnicodeProperties,
			boolean hiddenFromNavigation, Map<Locale, String> friendlyURLMap,
			ServiceContext serviceContext,
			WidgetPageSpecification widgetPageSpecification)
		throws Exception {

		String typeSettings = null;

		if (typeSettingsUnicodeProperties != null) {
			typeSettings = typeSettingsUnicodeProperties.toString();
		}

		_setExpandoBridgeAttributes(widgetPageSpecification, serviceContext);

		Layout layout = LayoutServiceUtil.addLayout(
			externalReferenceCode, groupId, privateLayout, parentLayoutId,
			nameMap, titleMap, descriptionMap, keywordsMap, robotsMap,
			LayoutConstants.TYPE_PORTLET, typeSettings, hiddenFromNavigation,
			friendlyURLMap, null, null, serviceContext);

		layout = updateLayout(
			cetManager, null, infoItemServiceRegistry, layout,
			layout.getNameMap(), layout.getTitleMap(),
			layout.getDescriptionMap(), layout.getKeywordsMap(),
			layout.getRobotsMap(), layout.getFriendlyURLMap(),
			widgetPageSpecification, layout.getStatus(), serviceContext);

		return updatePortletLayout(
			cetManager, layout, layout.getNameMap(), layout.getTitleMap(),
			layout.getDescriptionMap(), layout.getKeywordsMap(),
			layout.getRobotsMap(), layout.getFriendlyURLMap(),
			typeSettingsUnicodeProperties, serviceContext,
			widgetPageSpecification);
	}

	public static String getParentSectionId(Layout layout, String portletId) {
		LayoutTypePortlet layoutTypePortlet =
			(LayoutTypePortlet)layout.getLayoutType();

		return layoutTypePortlet.getColumn(portletId);
	}

	public static Integer getPosition(Layout layout, String portletId) {
		UnicodeProperties typeSettingsUnicodeProperties =
			layout.getTypeSettingsProperties();

		LayoutTypePortlet layoutTypePortlet =
			(LayoutTypePortlet)layout.getLayoutType();

		for (String columnId : layoutTypePortlet.getColumns()) {
			String columnValue = typeSettingsUnicodeProperties.getProperty(
				columnId, StringPool.BLANK);

			List<String> portletIds = ListUtil.fromString(
				columnValue, StringPool.COMMA);

			int position = portletIds.indexOf(portletId);

			if (position >= 0) {
				return position;
			}
		}

		if (_log.isInfoEnabled()) {
			_log.info(
				StringBundler.concat(
					"Position for portlet cannot be obtained since portlet ",
					portletId, " cannot be found in layout ",
					layout.getPlid()));
		}

		return null;
	}

	public static boolean isDraft(Layout layout) {
		Layout draftLayout = _fetchDraftLayout(layout);

		if (draftLayout == null) {
			return false;
		}

		if (!isPublished(draftLayout)) {
			return true;
		}

		return draftLayout.isDraft();
	}

	public static boolean isPublished(Layout layout) {
		Layout draftLayout = _fetchDraftLayout(layout);

		if (draftLayout == null) {
			return true;
		}

		return GetterUtil.getBoolean(
			draftLayout.getTypeSettingsProperty(
				LayoutTypeSettingsConstants.KEY_PUBLISHED));
	}

	public static Layout updateContentLayout(
			CETManager cetManager,
			FragmentEntryProcessorRegistry fragmentEntryProcessorRegistry,
			InfoItemServiceRegistry infoItemServiceRegistry, Layout layout,
			Map<Locale, String> nameMap, Map<Locale, String> titleMap,
			Map<Locale, String> descriptionMap, Map<Locale, String> keywordsMap,
			Map<Locale, String> robotsMap, Map<Locale, String> friendlyURLMap,
			UnicodeProperties typeSettingsUnicodeProperties,
			PageSpecification[] pageSpecifications,
			ServiceContext serviceContext)
		throws Exception {

		typeSettingsUnicodeProperties.putAll(
			_getLastImportSettingsMap(serviceContext.getUserId()));

		if (!Objects.equals(
				typeSettingsUnicodeProperties,
				layout.getTypeSettingsProperties())) {

			layout = LayoutServiceUtil.updateTypeSettings(
				layout.getGroupId(), layout.isPrivateLayout(),
				layout.getLayoutId(), typeSettingsUnicodeProperties.toString());
		}

		if (pageSpecifications == null) {
			return _updateLayout(
				layout, nameMap, titleMap, descriptionMap, keywordsMap,
				robotsMap, layout.getStyleBookEntryERC(),
				layout.getStyleBookEntryScopeERC(),
				layout.getFaviconFileEntryERC(),
				layout.getFaviconFileEntryScopeERC(),
				layout.getMasterLayoutPageTemplateEntryERC(),
				layout.getMasterLayoutPageTemplateEntryScopeERC(),
				friendlyURLMap, serviceContext);
		}

		PageSpecification[] sortedContentPageSpecifications =
			PageSpecificationUtil.getSortedContentPageSpecifications(
				pageSpecifications);

		ContentPageSpecification draftContentPageSpecification =
			(ContentPageSpecification)sortedContentPageSpecifications[0];

		Layout draftLayout = layout.fetchDraftLayout();

		ContentPageSpecification publishedContentPageSpecification =
			(ContentPageSpecification)sortedContentPageSpecifications[1];

		if (!Objects.equals(
				draftLayout.getExternalReferenceCode(),
				draftContentPageSpecification.getExternalReferenceCode()) ||
			!Objects.equals(
				layout.getExternalReferenceCode(),
				publishedContentPageSpecification.getExternalReferenceCode())) {

			throw new IllegalArgumentException(
				"The published page specification's external reference code " +
					"does not match the expected value");
		}

		int draftLayoutStatus = WorkflowConstants.STATUS_APPROVED;

		if (Objects.equals(
				draftContentPageSpecification.getStatus(),
				PageSpecification.Status.DRAFT)) {

			draftLayoutStatus = WorkflowConstants.STATUS_DRAFT;
		}

		int status = layout.getStatus();

		if (Objects.equals(
				publishedContentPageSpecification.getStatus(),
				PageSpecification.Status.APPROVED)) {

			serviceContext.setAttribute("published", Boolean.TRUE.toString());

			status = WorkflowConstants.STATUS_APPROVED;
		}

		updateLayout(
			cetManager, fragmentEntryProcessorRegistry, infoItemServiceRegistry,
			draftLayout, nameMap, titleMap, descriptionMap, keywordsMap,
			robotsMap, draftLayout.getFriendlyURLMap(),
			draftContentPageSpecification, draftLayoutStatus, serviceContext);

		return updateLayout(
			cetManager, fragmentEntryProcessorRegistry, infoItemServiceRegistry,
			layout, nameMap, titleMap, descriptionMap, keywordsMap, robotsMap,
			friendlyURLMap, publishedContentPageSpecification, status,
			serviceContext);
	}

	public static Layout updateLayout(
			CETManager cetManager,
			FragmentEntryProcessorRegistry fragmentEntryProcessorRegistry,
			InfoItemServiceRegistry infoItemServiceRegistry, Layout layout,
			Map<Locale, String> nameMap, Map<Locale, String> titleMap,
			Map<Locale, String> descriptionMap, Map<Locale, String> keywordsMap,
			Map<Locale, String> robotsMap, Map<Locale, String> friendlyURLMap,
			PageSpecification pageSpecification, int status,
			ServiceContext serviceContext)
		throws Exception {

		layout = _updateLayout(
			cetManager, layout, nameMap, titleMap, descriptionMap, keywordsMap,
			robotsMap, friendlyURLMap, pageSpecification, serviceContext);

		if (pageSpecification instanceof
				ContentPageSpecification contentPageSpecification) {

			_updatePageExperiences(
				fragmentEntryProcessorRegistry, infoItemServiceRegistry, layout,
				contentPageSpecification.getPageExperiences(), serviceContext);
		}

		if ((status == layout.getStatus()) &&
			!(layout.isDraftLayout() &&
			  (status == WorkflowConstants.STATUS_APPROVED) &&
			  !isPublished(layout))) {

			return layout;
		}

		return LayoutLocalServiceUtil.updateStatus(
			serviceContext.getUserId(), layout.getPlid(), status,
			serviceContext);
	}

	public static Layout updateLayout(
			Layout layout, Map<Locale, String> nameMap,
			Map<Locale, String> friendlyURLMap,
			PageSpecification pageSpecification,
			UnicodeProperties typeSettingsUnicodeProperties,
			ServiceContext serviceContext)
		throws Exception {

		_setExpandoBridgeAttributes(pageSpecification, serviceContext);

		typeSettingsUnicodeProperties.putAll(
			_getLastImportSettingsMap(serviceContext.getUserId()));

		layout = _updateLayout(
			layout, nameMap, null, null, null, null, null, null, null, null,
			null, null, friendlyURLMap, serviceContext);

		UnicodeProperties layoutTypeSettingsUnicodeProperties =
			layout.getTypeSettingsProperties();

		for (String key : new String[] {"layoutUpdateable", "privateLayout"}) {
			String value = layoutTypeSettingsUnicodeProperties.getProperty(key);

			if (value == null) {
				continue;
			}

			typeSettingsUnicodeProperties.setProperty(key, value);
		}

		if (Objects.equals(
				typeSettingsUnicodeProperties,
				layoutTypeSettingsUnicodeProperties)) {

			return layout;
		}

		return LayoutServiceUtil.updateTypeSettings(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			typeSettingsUnicodeProperties.toString());
	}

	public static Layout updatePortletLayout(
			CETManager cetManager, Layout layout, Map<Locale, String> nameMap,
			Map<Locale, String> titleMap, Map<Locale, String> descriptionMap,
			Map<Locale, String> keywordsMap, Map<Locale, String> robotsMap,
			Map<Locale, String> friendlyURLMap,
			UnicodeProperties typeSettingsUnicodeProperties,
			ServiceContext serviceContext,
			WidgetPageSpecification widgetPageSpecification)
		throws Exception {

		layout = _updateLayout(
			cetManager, layout, nameMap, titleMap, descriptionMap, keywordsMap,
			robotsMap, friendlyURLMap, widgetPageSpecification, serviceContext);

		UnicodeProperties unicodeProperties = UnicodePropertiesBuilder.create(
			true
		).fastLoad(
			layout.getTypeSettings()
		).build();

		if (typeSettingsUnicodeProperties != null) {
			LayoutTypePortlet layoutTypePortlet =
				(LayoutTypePortlet)layout.getLayoutType();

			layoutTypePortlet.removeCustomization(unicodeProperties);

			typeSettingsUnicodeProperties.setProperty(
				LayoutConstants.CUSTOMIZABLE_LAYOUT,
				String.valueOf(
					GetterUtil.getBoolean(
						typeSettingsUnicodeProperties.get(
							LayoutConstants.CUSTOMIZABLE_LAYOUT))));

			String layoutTemplateId = typeSettingsUnicodeProperties.getProperty(
				LayoutTypePortletConstants.LAYOUT_TEMPLATE_ID,
				PropsValues.DEFAULT_LAYOUT_TEMPLATE_ID);

			typeSettingsUnicodeProperties.setProperty(
				LayoutTypePortletConstants.LAYOUT_TEMPLATE_ID,
				layoutTemplateId);

			if (!Objects.equals(
					layoutTemplateId,
					layoutTypePortlet.getLayoutTemplateId())) {

				layoutTypePortlet.setLayoutTemplateId(
					serviceContext.getUserId(), layoutTemplateId);
			}

			unicodeProperties.putAll(typeSettingsUnicodeProperties);

			layout.setTypeSettingsProperties(unicodeProperties);
		}

		return _updatePortletLayout(
			layout, serviceContext, widgetPageSpecification);
	}

	private static void _addPortletLookAndFeelToConfigurationMap(
		long groupId, Map<String, Object> map,
		WidgetLookAndFeelConfig widgetLookAndFeelConfig) {

		if (widgetLookAndFeelConfig == null) {
			return;
		}

		AdvancedStylingConfig advancedStylingConfig =
			widgetLookAndFeelConfig.getAdvancedStylingConfig();

		if (advancedStylingConfig != null) {
			JSONObject advancedDataJSONObject = JSONUtil.put(
				"customCSS", advancedStylingConfig.getCustomCSS());

			advancedDataJSONObject.put(
				"customCSSClassName",
				advancedStylingConfig.getCustomCSSClassNames());

			JSONObject portletSetupCssJSONObject = JSONUtil.put(
				"advancedData", advancedDataJSONObject);

			map.put("portletSetupCss", portletSetupCssJSONObject.toString());
		}

		GeneralConfig generalConfig =
			widgetLookAndFeelConfig.getGeneralConfig();

		if (generalConfig == null) {
			return;
		}

		String portletSetupPortletDecoratorId =
			generalConfig.getCustomApplicationDecorator();

		if ((portletSetupPortletDecoratorId == null) &&
			(generalConfig.getApplicationDecorator() != null)) {

			portletSetupPortletDecoratorId = StringUtil.lowerCase(
				generalConfig.getApplicationDecoratorAsString());
		}

		map.put(
			"portletSetupPortletDecoratorId", portletSetupPortletDecoratorId);

		Map<String, String> customTitleI18n =
			generalConfig.getCustomTitle_i18n();

		if (customTitleI18n != null) {
			Map<Locale, String> localizedMap = LocalizedMapUtil.getLocalizedMap(
				customTitleI18n);

			for (Locale locale : LanguageUtil.getAvailableLocales(groupId)) {
				if (!localizedMap.containsKey(locale)) {
					continue;
				}

				map.put(
					"portletSetupTitle_" + LocaleUtil.toLanguageId(locale),
					localizedMap.get(locale));
			}
		}

		if (generalConfig.getUseCustomTitle() != null) {
			map.put(
				"portletSetupUseCustomTitle",
				Boolean.toString(generalConfig.getUseCustomTitle()));
		}
	}

	private static Layout _fetchDraftLayout(Layout layout) {
		if (!layout.isTypeAssetDisplay() && !layout.isTypeContent()) {
			return null;
		}

		if (layout.isDraftLayout()) {
			return layout;
		}

		return layout.fetchDraftLayout();
	}

	private static LayoutPageTemplateEntry _fetchMasterLayoutPageTemplateEntry(
			long companyId, ItemExternalReference itemExternalReference,
			Layout layout, long scopeGroupId)
		throws Exception {

		String scopeExternalReferenceCode =
			ItemScopeUtil.getItemScopeExternalReferenceCode(
				itemExternalReference.getScope(), scopeGroupId);

		if (Validator.isNotNull(scopeExternalReferenceCode)) {
			FeatureFlagManagerUtil.checkEnabled(companyId, "LPD-81022");
		}

		Long groupId = ItemScopeUtil.getItemGroupId(
			companyId, itemExternalReference.getScope(), scopeGroupId);

		if (groupId == null) {
			return null;
		}

		if (groupId != scopeGroupId) {
			DepotEntry depotEntry =
				DepotEntryLocalServiceUtil.fetchGroupDepotEntry(groupId);

			if ((depotEntry == null) ||
				(depotEntry.getType() != DepotConstants.TYPE_DESIGN_LIBRARY)) {

				throw new IllegalArgumentException(
					"The master page reference does not belong to the same " +
						"scope as the target page");
			}

			if (!LazyReferencingThreadLocal.isEnabled() &&
				!ExportImportThreadLocal.isImportInProcess() &&
				!ExportImportThreadLocal.isStagingInProcess() &&
				((layout == null) ||
				 !Objects.equals(
					 itemExternalReference.getExternalReferenceCode(),
					 layout.getMasterLayoutPageTemplateEntryERC()) ||
				 !Objects.equals(
					 GetterUtil.getString(scopeExternalReferenceCode),
					 GetterUtil.getString(
						 layout.getMasterLayoutPageTemplateEntryScopeERC())))) {

				DepotEntryGroupRel depotEntryGroupRel =
					DepotEntryGroupRelLocalServiceUtil.
						fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
							depotEntry.getDepotEntryId(), scopeGroupId);

				if (depotEntryGroupRel == null) {
					throw new NotFoundException();
				}
			}
		}

		return LayoutPageTemplateEntryLocalServiceUtil.
			fetchLayoutPageTemplateEntryByExternalReferenceCode(
				itemExternalReference.getExternalReferenceCode(), groupId);
	}

	private static byte[] _getIconImageByteArray(Settings settings)
		throws Exception {

		if (settings == null) {
			return null;
		}

		IconImageURL iconImageURL = settings.getIconImageURL();

		if ((iconImageURL == null) || Validator.isNull(iconImageURL.getUrl())) {
			return null;
		}

		return URLUtil.getByteArray(iconImageURL.getUrl());
	}

	private static Map<String, String> _getLastImportSettingsMap(long userId) {
		if (!ExportImportThreadLocal.isLayoutImportInProcess() ||
			!ExportImportThreadLocal.isStagingInProcess()) {

			return Collections.emptyMap();
		}

		String lastImportUserName =
			ExportImportThreadLocal.getLastImportUserName();
		String lastImportUserUuid =
			ExportImportThreadLocal.getLastImportUserUuid();

		if (Validator.isNull(lastImportUserName) ||
			Validator.isNull(lastImportUserUuid)) {

			User user = UserLocalServiceUtil.fetchUser(userId);

			if (user != null) {
				lastImportUserName = user.getFullName();
				lastImportUserUuid = user.getUuid();
			}
		}

		return HashMapBuilder.put(
			"last-import-date", String.valueOf(System.currentTimeMillis())
		).put(
			"last-import-user-name", lastImportUserName
		).put(
			"last-import-user-uuid", lastImportUserUuid
		).build();
	}

	private static MasterLayoutPageTemplateEntryReference
			_getMasterLayoutPageTemplateEntryReference(
				Layout layout, long scopeGroupId, Settings settings)
		throws Exception {

		if (settings == null) {
			return new MasterLayoutPageTemplateEntryReference(null, null);
		}

		ItemExternalReference itemExternalReference =
			settings.getMasterPageItemExternalReference();

		if ((itemExternalReference == null) ||
			Validator.isNull(
				itemExternalReference.getExternalReferenceCode())) {

			return new MasterLayoutPageTemplateEntryReference(null, null);
		}

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateEntryLocalServiceUtil.
				fetchLayoutPageTemplateEntryByPlid(layout.getPlid());

		if ((layoutPageTemplateEntry != null) &&
			Objects.equals(
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				layoutPageTemplateEntry.getType())) {

			throw new IllegalArgumentException(
				"A master page cannot reference another master page");
		}

		layoutPageTemplateEntry = _fetchMasterLayoutPageTemplateEntry(
			layout.getCompanyId(), itemExternalReference, layout, scopeGroupId);

		if ((layoutPageTemplateEntry != null) &&
			!Objects.equals(
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				layoutPageTemplateEntry.getType())) {

			throw new IllegalArgumentException(
				StringBundler.concat(
					"The external reference code \"",
					itemExternalReference.getExternalReferenceCode(),
					"\" does not point to a master page"));
		}

		if (layoutPageTemplateEntry == null) {
			LogUtil.logOptionalReference(
				LayoutPageTemplateEntry.class.getName(),
				itemExternalReference.getExternalReferenceCode(),
				itemExternalReference.getScope(), scopeGroupId);
		}

		return new MasterLayoutPageTemplateEntryReference(
			itemExternalReference.getExternalReferenceCode(),
			ItemScopeUtil.getItemScopeExternalReferenceCode(
				itemExternalReference.getScope(), scopeGroupId));
	}

	private static StyleBookEntryReference _getStyleBookEntryReference(
			long companyId, long scopeGroupId, Settings settings)
		throws Exception {

		if (settings == null) {
			return new StyleBookEntryReference(null, null);
		}

		ItemExternalReference itemExternalReference =
			settings.getStyleBookItemExternalReference();

		if ((itemExternalReference == null) ||
			Validator.isNull(
				itemExternalReference.getExternalReferenceCode())) {

			return new StyleBookEntryReference(null, null);
		}

		String styleBookEntryScopeERC =
			ItemScopeUtil.getItemScopeExternalReferenceCode(
				itemExternalReference.getScope(), scopeGroupId);

		if (Validator.isNotNull(styleBookEntryScopeERC)) {
			FeatureFlagManagerUtil.checkEnabled(companyId, "LPD-57283");
		}

		StyleBookEntry styleBookEntry = null;

		Long groupId = ItemScopeUtil.getItemGroupId(
			companyId, itemExternalReference.getScope(), scopeGroupId);

		if (groupId != null) {
			styleBookEntry =
				StyleBookEntryLocalServiceUtil.
					fetchStyleBookEntryByExternalReferenceCode(
						itemExternalReference.getExternalReferenceCode(),
						StagingUtil.getLiveGroupId(groupId));
		}

		if (styleBookEntry == null) {
			LogUtil.logOptionalReference(
				StyleBookEntry.class.getName(),
				itemExternalReference.getExternalReferenceCode(),
				itemExternalReference.getScope(), scopeGroupId);
		}

		return new StyleBookEntryReference(
			itemExternalReference.getExternalReferenceCode(),
			styleBookEntryScopeERC);
	}

	private static void _importPortletConfiguration(
			Layout layout, String portletId,
			WidgetPageWidgetInstance widgetPageWidgetInstance)
		throws Exception {

		Map<String, Object> configurationMap =
			widgetPageWidgetInstance.getWidgetConfig();

		if ((configurationMap != null) &&
			ListUtil.isNotEmpty(
				TransformUtil.transform(
					configurationMap.keySet(),
					key -> {
						if (_excludePreferencesNames.contains(key) ||
							key.startsWith("portletSetupTitle_")) {

							return key;
						}

						return null;
					}))) {

			throw new IllegalArgumentException(
				"The look and feel preferences cannot be modified using " +
					"widget configuration");
		}

		if (configurationMap == null) {
			configurationMap = new HashMap<>();
		}

		_addPortletLookAndFeelToConfigurationMap(
			layout.getGroupId(), configurationMap,
			widgetPageWidgetInstance.getWidgetLookAndFeelConfig());

		PortletPreferencesPortletConfigurationImporterUtil.
			importPortletConfiguration(
				layout.getPlid(), portletId, configurationMap);
	}

	private static void _processWidgetPageWidgetInstance(
			Layout layout, LayoutTypePortlet layoutTypePortlet,
			List<String> portletIds, ServiceContext serviceContext,
			WidgetPageWidgetInstance widgetPageWidgetInstance)
		throws Exception {

		String portletId = PortletIdCodec.encode(
			widgetPageWidgetInstance.getWidgetName(),
			widgetPageWidgetInstance.getWidgetInstanceId());

		if (!layoutTypePortlet.hasPortletId(portletId)) {
			layoutTypePortlet.addPortletId(
				serviceContext.getUserId(), portletId,
				widgetPageWidgetInstance.getParentSectionId(),
				widgetPageWidgetInstance.getPosition());
		}
		else if (!Objects.equals(
					widgetPageWidgetInstance.getParentSectionId(),
					getParentSectionId(layout, portletId)) ||
				 !Objects.equals(
					 widgetPageWidgetInstance.getPosition(),
					 getPosition(layout, portletId))) {

			layoutTypePortlet.movePortletId(
				serviceContext.getUserId(), portletId,
				widgetPageWidgetInstance.getParentSectionId(),
				widgetPageWidgetInstance.getPosition());
		}

		_importPortletConfiguration(
			layout, portletId, widgetPageWidgetInstance);

		PortletPermissionsImporterUtil.importPortletPermissions(
			layout.getPlid(), portletId, new HashSet<>(),
			TransformUtil.transform(
				ListUtil.fromArray(
					widgetPageWidgetInstance.getWidgetPermissions()),
				widgetPermission -> HashMapBuilder.<String, Object>put(
					"actionKeys",
					ListUtil.fromArray(widgetPermission.getActionIds())
				).put(
					"roleKey", widgetPermission.getRoleName()
				).build()));

		portletIds.remove(portletId);

		if (widgetPageWidgetInstance instanceof BasicWidgetPageWidgetInstance) {
			return;
		}

		NestedApplicationsWidgetPageWidgetInstance
			nestedApplicationsWidgetPageWidgetInstance =
				(NestedApplicationsWidgetPageWidgetInstance)
					widgetPageWidgetInstance;

		NestedWidgetSection[] nestedWidgetSections =
			nestedApplicationsWidgetPageWidgetInstance.
				getNestedWidgetSections();

		if (nestedWidgetSections == null) {
			return;
		}

		for (NestedWidgetSection nestedWidgetSection : nestedWidgetSections) {
			WidgetPageWidgetInstance[] widgetPageWidgetInstances =
				nestedWidgetSection.getWidgetPageWidgetInstances();

			if (widgetPageWidgetInstances == null) {
				continue;
			}

			for (WidgetPageWidgetInstance nestedWidgetPageWidgetInstance :
					widgetPageWidgetInstances) {

				_processWidgetPageWidgetInstance(
					layout, layoutTypePortlet, portletIds, serviceContext,
					nestedWidgetPageWidgetInstance);
			}
		}
	}

	private static void _setExpandoBridgeAttributes(
		PageSpecification pageSpecification, ServiceContext serviceContext) {

		if (pageSpecification == null) {
			serviceContext.setExpandoBridgeAttributes(null);
		}
		else {
			Map<String, Serializable> expandoBridgeAttributes =
				CustomFieldsUtil.toMap(
					Layout.class.getName(), serviceContext.getCompanyId(),
					pageSpecification.getCustomFields(),
					LocaleUtil.getSiteDefault());

			if (expandoBridgeAttributes != null) {
				ExpandoUtil.fillMissingDefaultLocaleValues(
					expandoBridgeAttributes);

				serviceContext.setExpandoBridgeAttributes(
					expandoBridgeAttributes);
			}
		}
	}

	private static void _updateClientExtensionEntryRel(
			CETManager cetManager, long classNameId,
			ClientExtension clientExtension, Layout layout, String type,
			ServiceContext serviceContext)
		throws Exception {

		ClientExtension[] clientExtensions = null;

		if (clientExtension != null) {
			clientExtensions = new ClientExtension[] {clientExtension};
		}

		_updateClientExtensionEntryRels(
			cetManager, classNameId, clientExtensions, layout, type,
			serviceContext);
	}

	private static void _updateClientExtensionEntryRels(
			CETManager cetManager, long classNameId,
			ClientExtension[] clientExtensions, Layout layout, String type,
			ServiceContext serviceContext)
		throws Exception {

		ClientExtensionEntryRelLocalServiceUtil.deleteClientExtensionEntryRels(
			classNameId, layout.getPlid(), type);

		if (ArrayUtil.isEmpty(clientExtensions)) {
			return;
		}

		for (ClientExtension clientExtension : clientExtensions) {
			CET cet = cetManager.getCET(
				layout.getCompanyId(),
				clientExtension.getExternalReferenceCode());

			if (cet == null) {
				LogUtil.logOptionalReference(
					ClientExtension.class,
					clientExtension.getExternalReferenceCode(),
					layout.getCompanyId());
			}

			ClientExtensionEntryRelLocalServiceUtil.addClientExtensionEntryRel(
				serviceContext.getUserId(), layout.getGroupId(), classNameId,
				layout.getPlid(), clientExtension.getExternalReferenceCode(),
				type,
				UnicodePropertiesBuilder.create(
					clientExtension.getClientExtensionConfig(), true
				).buildString(),
				serviceContext);
		}
	}

	private static void _updateClientExtensions(
			CETManager cetManager, Layout layout, Settings settings,
			ServiceContext serviceContext)
		throws Exception {

		if (settings == null) {
			ClientExtensionEntryRelLocalServiceUtil.
				deleteClientExtensionEntryRels(
					PortalUtil.getClassNameId(Layout.class), layout.getPlid());

			return;
		}

		if (layout.isTypeUtility()) {
			if (Validator.isNotNull(settings.getFavIcon()) ||
				ArrayUtil.isNotEmpty(settings.getGlobalCSSClientExtensions()) ||
				ArrayUtil.isNotEmpty(settings.getGlobalJSClientExtensions()) ||
				Validator.isNotNull(settings.getThemeCSSClientExtension()) ||
				Validator.isNotNull(
					settings.getThemeSpritemapClientExtension())) {

				throw new IllegalArgumentException(
					"Utility pages do not support client extensions");
			}

			return;
		}

		long classNameId = PortalUtil.getClassNameId(Layout.class);

		ClientExtension clientExtension = null;

		FavIcon favIcon = settings.getFavIcon();

		if (favIcon instanceof FavIconClientExtension favIconClientExtension) {
			clientExtension = new ClientExtension() {
				{
					setClientExtensionConfig(
						favIconClientExtension::getClientExtensionConfig);
					setExternalReferenceCode(
						favIconClientExtension::getExternalReferenceCode);
				}
			};
		}

		_updateClientExtensionEntryRels(
			cetManager, classNameId, settings.getGlobalCSSClientExtensions(),
			layout, ClientExtensionEntryConstants.TYPE_GLOBAL_CSS,
			serviceContext);
		_updateClientExtensionEntryRels(
			cetManager, classNameId, settings.getGlobalJSClientExtensions(),
			layout, ClientExtensionEntryConstants.TYPE_GLOBAL_JS,
			serviceContext);
		_updateClientExtensionEntryRel(
			cetManager, classNameId, settings.getThemeCSSClientExtension(),
			layout, ClientExtensionEntryConstants.TYPE_THEME_CSS,
			serviceContext);
		_updateClientExtensionEntryRel(
			cetManager, classNameId, clientExtension, layout,
			ClientExtensionEntryConstants.TYPE_THEME_FAVICON, serviceContext);
		_updateClientExtensionEntryRel(
			cetManager, classNameId,
			settings.getThemeSpritemapClientExtension(), layout,
			ClientExtensionEntryConstants.TYPE_THEME_SPRITEMAP, serviceContext);
	}

	private static Layout _updateLayout(
			CETManager cetManager, Layout layout, Map<Locale, String> nameMap,
			Map<Locale, String> titleMap, Map<Locale, String> descriptionMap,
			Map<Locale, String> keywordsMap, Map<Locale, String> robotsMap,
			Map<Locale, String> friendlyURLMap,
			PageSpecification pageSpecification, ServiceContext serviceContext)
		throws Exception {

		Settings settings = SettingsUtil.getSettings(pageSpecification);

		_validateThemeSettings(settings);

		_updateClientExtensions(cetManager, layout, settings, serviceContext);

		_setExpandoBridgeAttributes(pageSpecification, serviceContext);

		String faviconFileEntryERC = null;
		String faviconFileEntryScopeERC = null;

		if ((settings != null) && (settings.getFavIcon() != null)) {
			FavIcon favIcon = settings.getFavIcon();

			if (favIcon instanceof
					FavIconItemExternalReference favIconItemExternalReference) {

				faviconFileEntryERC =
					favIconItemExternalReference.getExternalReferenceCode();

				faviconFileEntryScopeERC =
					ItemScopeUtil.getItemScopeExternalReferenceCode(
						favIconItemExternalReference.getScope(),
						serviceContext.getScopeGroupId());

				FileEntryUtil.fetchFileEntryByExternalReferenceCode(
					serviceContext.getCompanyId(),
					favIconItemExternalReference.getExternalReferenceCode(),
					favIconItemExternalReference.getScope(),
					serviceContext.getScopeGroupId());
			}
		}

		MasterLayoutPageTemplateEntryReference
			masterLayoutPageTemplateEntryReference =
				_getMasterLayoutPageTemplateEntryReference(
					layout, serviceContext.getScopeGroupId(), settings);
		StyleBookEntryReference styleBookEntryReference =
			_getStyleBookEntryReference(
				layout.getCompanyId(), serviceContext.getScopeGroupId(),
				settings);

		layout = _updateLayout(
			layout, nameMap, titleMap, descriptionMap, keywordsMap, robotsMap,
			styleBookEntryReference.getStyleBookEntryERC(),
			styleBookEntryReference.getStyleBookEntryScopeERC(),
			faviconFileEntryERC, faviconFileEntryScopeERC,
			masterLayoutPageTemplateEntryReference.
				getMasterLayoutPageTemplateEntryERC(),
			GetterUtil.getString(
				masterLayoutPageTemplateEntryReference.
					getMasterLayoutPageTemplateEntryScopeERC()),
			friendlyURLMap, serviceContext);

		layout = LayoutLocalServiceUtil.updateIconImage(
			layout.getPlid(), _getIconImageByteArray(settings));

		return _updateLookAndFeel(layout, settings);
	}

	private static Layout _updateLayout(
			Layout layout, Map<Locale, String> nameMap,
			Map<Locale, String> titleMap, Map<Locale, String> descriptionMap,
			Map<Locale, String> keywordsMap, Map<Locale, String> robotsMap,
			String styleBookEntryERC, String styleBookEntryScopeERC,
			String faviconFileEntryERC, String faviconFileEntryScopeERC,
			String masterLayoutPageTemplateEntryERC,
			String masterLayoutPageTemplateEntryScopeERC,
			Map<Locale, String> friendlyURLMap, ServiceContext serviceContext)
		throws Exception {

		if (layout.isTypeAssetDisplay() || layout.isTypeUtility()) {
			serviceContext.setAttribute(
				"layout.instanceable.allowed", Boolean.TRUE);
		}

		return LayoutServiceUtil.updateLayout(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			GetterUtil.getLong(
				serviceContext.getAttribute("parentLayoutId"),
				layout.getParentLayoutId()),
			nameMap, titleMap, descriptionMap, keywordsMap, robotsMap,
			layout.getType(),
			GetterUtil.getBoolean(
				serviceContext.getAttribute("hidden"), layout.isHidden()),
			friendlyURLMap, layout.getIconImage(), null, styleBookEntryERC,
			styleBookEntryScopeERC, faviconFileEntryERC,
			faviconFileEntryScopeERC, masterLayoutPageTemplateEntryERC,
			masterLayoutPageTemplateEntryScopeERC, serviceContext);
	}

	private static Layout _updateLookAndFeel(Layout layout, Settings settings)
		throws Exception {

		UnicodeProperties unicodeProperties =
			layout.getTypeSettingsProperties();

		if (settings != null) {
			unicodeProperties.setProperty(
				"javascript", settings.getJavascript());
		}
		else {
			unicodeProperties.remove("javascript");
		}

		for (String key : ListUtil.fromCollection(unicodeProperties.keySet())) {
			if (!key.startsWith("lfr-theme:")) {
				continue;
			}

			unicodeProperties.remove(key);
		}

		if ((settings != null) &&
			MapUtil.isNotEmpty(settings.getThemeSettings())) {

			unicodeProperties.putAll(settings.getThemeSettings());
		}

		layout = LayoutServiceUtil.updateTypeSettings(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			unicodeProperties.toString());

		String themeId = null;
		String colorSchemeId = null;
		String css = null;

		if (settings != null) {
			themeId = settings.getThemeName();
			colorSchemeId = settings.getColorSchemeName();
			css = settings.getCss();
		}

		return LayoutServiceUtil.updateLookAndFeel(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			themeId, colorSchemeId, css);
	}

	private static void _updatePageExperiences(
			FragmentEntryProcessorRegistry fragmentEntryProcessorRegistry,
			InfoItemServiceRegistry infoItemServiceRegistry, Layout layout,
			PageExperience[] pageExperiences, ServiceContext serviceContext)
		throws Exception {

		PageExperienceUtil.validatePageExperiences(
			SegmentsExperienceLocalServiceUtil.fetchDefaultSegmentsExperience(
				layout.getPlid()),
			pageExperiences);

		if (pageExperiences.length > 1) {
			SegmentsExperienceUtil.validateSegmentsExperienceLayout(layout);
		}

		try (AutoCloseable autoCloseable =
				LayoutServiceContextHelperUtil.getServiceContextAutoCloseable(
					layout,
					UserLocalServiceUtil.getUser(serviceContext.getUserId()));
			SafeCloseable safeCloseable =
				UpdateLayoutStatusThreadLocal.
					setUpdateLayoutStatusWithSafeCloseable(false)) {

			Map<String, SegmentsExperience> actualSegmentsExperiencesMap =
				new HashMap<>();
			int minPriority = Integer.MIN_VALUE;

			Map<String, SegmentsExperience> originalSegmentsExperiencesMap =
				new HashMap<>();

			for (SegmentsExperience segmentsExperience :
					SegmentsExperienceLocalServiceUtil.getSegmentsExperiences(
						layout.getGroupId(), layout.getPlid())) {

				originalSegmentsExperiencesMap.put(
					segmentsExperience.getExternalReferenceCode(),
					segmentsExperience);
			}

			Arrays.sort(
				pageExperiences,
				Comparator.comparing(
					PageExperience::getPriority,
					Comparator.nullsLast(Comparator.naturalOrder())));

			for (PageExperience pageExperience : pageExperiences) {
				SegmentsExperience oldSegmentsExperience =
					originalSegmentsExperiencesMap.remove(
						pageExperience.getExternalReferenceCode());

				int priority = 0;

				if (!Objects.equals(
						pageExperience.getKey(),
						SegmentsExperienceConstants.KEY_DEFAULT)) {

					priority = minPriority++;
				}

				if (oldSegmentsExperience == null) {
					actualSegmentsExperiencesMap.put(
						pageExperience.getExternalReferenceCode(),
						SegmentsExperienceUtil.addSegmentsExperience(
							fragmentEntryProcessorRegistry,
							infoItemServiceRegistry, layout, pageExperience,
							priority, serviceContext));
				}
				else {
					actualSegmentsExperiencesMap.put(
						pageExperience.getExternalReferenceCode(),
						SegmentsExperienceUtil.updateSegmentsExperience(
							fragmentEntryProcessorRegistry,
							infoItemServiceRegistry, layout, pageExperience,
							priority, oldSegmentsExperience, serviceContext));
				}
			}

			for (SegmentsExperience originalSegmentsExperience :
					originalSegmentsExperiencesMap.values()) {

				SegmentsExperienceLocalServiceUtil.deleteSegmentsExperience(
					originalSegmentsExperience);
			}

			for (PageExperience pageExperience : pageExperiences) {
				SegmentsExperience actualSegmentsExperience =
					actualSegmentsExperiencesMap.get(
						pageExperience.getExternalReferenceCode());

				SegmentsExperienceLocalServiceUtil.
					updateSegmentsExperiencePriority(
						serviceContext.getUserId(),
						actualSegmentsExperience.getSegmentsExperienceId(),
						SegmentsExperienceUtil.getPriority(
							pageExperience.getKey(), layout,
							pageExperience.getPriority()));
			}
		}
	}

	private static Layout _updatePortletLayout(
			Layout layout, ServiceContext serviceContext,
			WidgetPageSpecification widgetPageSpecification)
		throws Exception {

		UnicodeProperties unicodeProperties =
			layout.getTypeSettingsProperties();

		unicodeProperties.putAll(
			_getLastImportSettingsMap(serviceContext.getUserId()));

		if (widgetPageSpecification == null) {
			return LayoutServiceUtil.updateTypeSettings(
				layout.getGroupId(), layout.isPrivateLayout(),
				layout.getLayoutId(), unicodeProperties.toString());
		}

		LayoutTypePortlet layoutTypePortlet =
			(LayoutTypePortlet)layout.getLayoutType();
		Theme theme = layout.getTheme();

		LayoutTemplate layoutTemplate =
			LayoutTemplateLocalServiceUtil.getLayoutTemplate(
				layoutTypePortlet.getLayoutTemplateId(), false,
				theme.getThemeId());

		if (layoutTemplate == null) {
			LogUtil.logOptionalReference(
				LayoutTemplate.class, layoutTypePortlet.getLayoutTemplateId(),
				0);
		}

		WidgetPageSection[] widgetPageSections =
			widgetPageSpecification.getWidgetPageSections();

		if ((layoutTemplate != null) &&
			(widgetPageSections.length !=
				layoutTypePortlet.getNumOfColumns())) {

			throw new IllegalArgumentException(
				"The widget layout template columns do not match the widget " +
					"page columns");
		}

		List<String> columns = layoutTypePortlet.getColumns();
		List<String> portletIds = layoutTypePortlet.getPortletIds();

		boolean layoutCustomizable = GetterUtil.getBoolean(
			unicodeProperties.get(LayoutConstants.CUSTOMIZABLE_LAYOUT));

		List<String> nestedColumnIds =
			com.liferay.petra.string.StringUtil.split(
				unicodeProperties.get(
					com.liferay.layout.admin.kernel.model.
						LayoutTypePortletConstants.NESTED_COLUMN_IDS));

		for (String column : columns) {
			if (nestedColumnIds.contains(column)) {
				unicodeProperties.remove(column);
			}
			else {
				unicodeProperties.put(column, StringPool.BLANK);
			}
		}

		try (SafeCloseable safeCloseable =
				UpdateLayoutModifiedDateThreadLocal.
					setUpdateLayoutModifiedDateWithSafeCloseable(false)) {

			for (WidgetPageSection widgetPageSection : widgetPageSections) {
				boolean customizable = GetterUtil.getBoolean(
					unicodeProperties.get(
						CustomizedPages.namespaceColumnId(
							widgetPageSection.getId())));

				if (!columns.contains(widgetPageSection.getId()) ||
					(!layoutCustomizable && customizable)) {

					throw new IllegalArgumentException(
						"The widget page section is missing, or the page is " +
							"not customizable");
				}

				for (WidgetPageWidgetInstance widgetPageWidgetInstance :
						widgetPageSection.getWidgetPageWidgetInstances()) {

					_processWidgetPageWidgetInstance(
						layout, layoutTypePortlet, portletIds, serviceContext,
						widgetPageWidgetInstance);
				}
			}
		}

		for (String portletId : portletIds) {
			layoutTypePortlet.removePortletId(
				serviceContext.getUserId(), portletId);
		}

		return LayoutServiceUtil.updateTypeSettings(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			unicodeProperties.toString());
	}

	private static void _validateThemeSettings(Settings settings) {
		if ((settings == null) ||
			MapUtil.isEmpty(settings.getThemeSettings())) {

			return;
		}

		Map<String, String> themeSettings = settings.getThemeSettings();

		for (String key : themeSettings.keySet()) {
			if (!key.startsWith("lfr-theme:")) {
				throw new IllegalArgumentException(
					StringBundler.concat(
						"The theme setting \"", key,
						"\" must start with \"lfr-theme:\""));
			}
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(LayoutUtil.class);

	private static final Collection<String> _excludePreferencesNames =
		ListUtil.fromArray(
			"portletSetupUseCustomTitle", "portletSetupPortletDecoratorId",
			"portletSetupCss");

	private static class MasterLayoutPageTemplateEntryReference {

		public MasterLayoutPageTemplateEntryReference(
			String masterLayoutPageTemplateEntryERC,
			String masterLayoutPageTemplateEntryScopeERC) {

			_masterLayoutPageTemplateEntryERC =
				masterLayoutPageTemplateEntryERC;
			_masterLayoutPageTemplateEntryScopeERC =
				masterLayoutPageTemplateEntryScopeERC;
		}

		public String getMasterLayoutPageTemplateEntryERC() {
			return _masterLayoutPageTemplateEntryERC;
		}

		public String getMasterLayoutPageTemplateEntryScopeERC() {
			return _masterLayoutPageTemplateEntryScopeERC;
		}

		private final String _masterLayoutPageTemplateEntryERC;
		private final String _masterLayoutPageTemplateEntryScopeERC;

	}

	private static class StyleBookEntryReference {

		public StyleBookEntryReference(
			String styleBookEntryERC, String styleBookEntryScopeERC) {

			_styleBookEntryERC = styleBookEntryERC;
			_styleBookEntryScopeERC = styleBookEntryScopeERC;
		}

		public String getStyleBookEntryERC() {
			return _styleBookEntryERC;
		}

		public String getStyleBookEntryScopeERC() {
			return _styleBookEntryScopeERC;
		}

		private final String _styleBookEntryERC;
		private final String _styleBookEntryScopeERC;

	}

}