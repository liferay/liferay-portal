/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.internal.importer.structure.util;

import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.model.DepotEntryGroupRel;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.util.DLURLHelperUtil;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.constants.FragmentEntryLinkConstants;
import com.liferay.fragment.contributor.FragmentCollectionContributorRegistry;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.entry.processor.editable.element.constants.ActionEditableElementConstants;
import com.liferay.fragment.entry.processor.util.EditableFragmentEntryProcessorUtil;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.processor.DefaultFragmentEntryProcessorContext;
import com.liferay.fragment.processor.FragmentEntryProcessorRegistry;
import com.liferay.fragment.renderer.DefaultFragmentRendererContext;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererRegistry;
import com.liferay.fragment.service.FragmentCollectionService;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.fragment.validator.FragmentEntryValidator;
import com.liferay.headless.delivery.dto.v1_0.ActionExecutionResult;
import com.liferay.headless.delivery.dto.v1_0.FragmentLink;
import com.liferay.headless.delivery.dto.v1_0.PageElement;
import com.liferay.layout.importer.PortletPermissionsImporter;
import com.liferay.layout.internal.importer.LayoutStructureItemImporterContext;
import com.liferay.layout.internal.importer.helper.PortletConfigurationImporterHelper;
import com.liferay.layout.util.structure.FragmentStyledLayoutStructureItem;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.LayoutStructureItem;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepository;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.ScopeUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Jürgen Kappler
 */
public class FragmentLayoutStructureItemImporter
	extends BaseLayoutStructureItemImporter
	implements LayoutStructureItemImporter {

	public FragmentLayoutStructureItemImporter(
		CompanyLocalService companyLocalService,
		DepotEntryGroupRelLocalService depotEntryGroupRelLocalService,
		DepotEntryLocalService depotEntryLocalService,
		FragmentCollectionContributorRegistry
			fragmentCollectionContributorRegistry,
		FragmentCollectionService fragmentCollectionService,
		FragmentEntryLinkLocalService fragmentEntryLinkLocalService,
		FragmentEntryLocalService fragmentEntryLocalService,
		FragmentEntryProcessorRegistry fragmentEntryProcessorRegistry,
		FragmentEntryValidator fragmentEntryValidator,
		FragmentRendererRegistry fragmentRendererRegistry,
		PortletConfigurationImporterHelper portletConfigurationImporterHelper,
		PortletFileRepository portletFileRepository,
		PortletLocalService portletLocalService,
		PortletPermissionsImporter portletPermissionsImporter,
		SegmentsExperienceLocalService segmentsExperienceLocalService) {

		_companyLocalService = companyLocalService;
		_depotEntryGroupRelLocalService = depotEntryGroupRelLocalService;
		_depotEntryLocalService = depotEntryLocalService;
		_fragmentCollectionContributorRegistry =
			fragmentCollectionContributorRegistry;
		_fragmentCollectionService = fragmentCollectionService;
		_fragmentEntryLinkLocalService = fragmentEntryLinkLocalService;
		_fragmentEntryLocalService = fragmentEntryLocalService;
		_fragmentEntryProcessorRegistry = fragmentEntryProcessorRegistry;
		_fragmentEntryValidator = fragmentEntryValidator;
		_fragmentRendererRegistry = fragmentRendererRegistry;
		_portletConfigurationImporterHelper =
			portletConfigurationImporterHelper;
		_portletFileRepository = portletFileRepository;
		_portletLocalService = portletLocalService;
		_portletPermissionsImporter = portletPermissionsImporter;
		_segmentsExperienceLocalService = segmentsExperienceLocalService;
	}

	@Override
	public LayoutStructureItem addLayoutStructureItem(
			LayoutStructure layoutStructure,
			LayoutStructureItemImporterContext
				layoutStructureItemImporterContext,
			PageElement pageElement, Set<String> warningMessages)
		throws Exception {

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			layoutStructureItemImporterContext.getLayout(),
			layoutStructureItemImporterContext, pageElement,
			layoutStructureItemImporterContext.getPosition(), warningMessages);

		if (fragmentEntryLink == null) {
			return null;
		}

		FragmentStyledLayoutStructureItem fragmentStyledLayoutStructureItem =
			(FragmentStyledLayoutStructureItem)
				layoutStructure.addFragmentStyledLayoutStructureItem(
					fragmentEntryLink.getFragmentEntryLinkId(),
					layoutStructureItemImporterContext.getItemId(pageElement),
					layoutStructureItemImporterContext.getParentItemId(),
					layoutStructureItemImporterContext.getPosition());

		Map<String, Object> definitionMap = getDefinitionMap(
			pageElement.getDefinition());

		if (definitionMap == null) {
			return fragmentStyledLayoutStructureItem;
		}

		if (definitionMap.get("cssClasses") instanceof List<?> cssClasses) {
			fragmentStyledLayoutStructureItem.setCssClasses(
				new HashSet<>((List<String>)cssClasses));
		}

		Object customCSS = definitionMap.get("customCSS");

		if (customCSS != null) {
			fragmentStyledLayoutStructureItem.setCustomCSS(
				String.valueOf(customCSS));
		}

		if (definitionMap.get("customCSSViewports") instanceof
				List<?> customCSSViewports) {

			for (Map<String, Object> customCSSViewport :
					(List<Map<String, Object>>)customCSSViewports) {

				fragmentStyledLayoutStructureItem.setCustomCSSViewport(
					(String)customCSSViewport.get("id"),
					(String)customCSSViewport.get("customCSS"));
			}
		}

		Map<String, Object> fragmentStyleMap =
			(Map<String, Object>)definitionMap.get("fragmentStyle");

		int oldVersionCompareValue = Double.compare(
			layoutStructureItemImporterContext.getPageDefinitionVersion(), 1.1);

		if (oldVersionCompareValue < 0) {
			Map<String, Object> fragmentConfigMap =
				(Map<String, Object>)definitionMap.get("fragmentConfig");

			if (MapUtil.isNotEmpty(fragmentConfigMap) ||
				MapUtil.isNotEmpty(fragmentStyleMap)) {

				JSONObject commonStylesJSONObject = toStylesJSONObject(
					layoutStructureItemImporterContext, fragmentStyleMap);
				JSONObject configStylesJSONObject = toStylesJSONObject(
					layoutStructureItemImporterContext, fragmentConfigMap);

				for (String key : commonStylesJSONObject.keySet()) {
					if (Validator.isNotNull(
							configStylesJSONObject.getString(key))) {

						continue;
					}

					configStylesJSONObject.put(
						key, commonStylesJSONObject.get(key));
				}

				JSONObject jsonObject = JSONUtil.put(
					"styles",
					JSONUtil.merge(
						commonStylesJSONObject, configStylesJSONObject));

				fragmentStyledLayoutStructureItem.updateItemConfig(jsonObject);
			}
		}
		else if (fragmentStyleMap != null) {
			JSONObject jsonObject = JSONUtil.put(
				"styles",
				toStylesJSONObject(
					layoutStructureItemImporterContext, fragmentStyleMap));

			fragmentStyledLayoutStructureItem.updateItemConfig(jsonObject);
		}

		if (definitionMap.get("fragmentViewports") instanceof
				List<?> fragmentViewports) {

			for (Map<String, Object> fragmentViewport :
					(List<Map<String, Object>>)fragmentViewports) {

				JSONObject jsonObject = JSONUtil.put(
					(String)fragmentViewport.get("id"),
					toFragmentViewportStylesJSONObject(fragmentViewport));

				fragmentStyledLayoutStructureItem.updateItemConfig(jsonObject);
			}
		}

		Object indexed = definitionMap.get("indexed");

		if (indexed != null) {
			fragmentStyledLayoutStructureItem.setIndexed(
				GetterUtil.getBoolean(indexed));
		}

		String name = GetterUtil.getString(definitionMap.get("name"), null);

		if (name != null) {
			fragmentStyledLayoutStructureItem.setName(name);
		}

		return fragmentStyledLayoutStructureItem;
	}

	@Override
	public PageElement.Type getPageElementType() {
		return PageElement.Type.FRAGMENT;
	}

	private FragmentEntryLink _addFragmentEntryLink(
			Layout layout,
			LayoutStructureItemImporterContext
				layoutStructureItemImporterContext,
			PageElement pageElement, int position, Set<String> warningMessages)
		throws Exception {

		Map<String, Object> definitionMap = getDefinitionMap(
			pageElement.getDefinition());

		if (definitionMap == null) {
			return null;
		}

		Map<String, Object> fragmentDefinitionMap =
			(Map<String, Object>)definitionMap.get("fragment");

		String fragmentKey = (String)fragmentDefinitionMap.get("key");

		if (Validator.isNull(fragmentKey)) {
			return null;
		}

		Group layoutGroup = layout.getGroup();

		String groupKey = GetterUtil.getString(
			fragmentDefinitionMap.get("siteKey"), null);

		boolean useGlobalAsFallback = true;

		Group fragmentEntryGroup = null;

		if (groupKey != null) {
			useGlobalAsFallback = false;

			GroupLocalService groupLocalService =
				layoutStructureItemImporterContext.getGroupLocalService();

			fragmentEntryGroup = groupLocalService.fetchGroup(
				layout.getCompanyId(), groupKey);
		}

		boolean enabledDesignLibrary = _isEnabledDesignLibrary(
			fragmentEntryGroup);

		if (enabledDesignLibrary &&
			!_isConnectedDepot(
				fragmentEntryGroup.getGroupId(), layoutGroup.getGroupId())) {

			warningMessages.add(
				_getWarningMessage(
					fragmentEntryGroup.getGroupId(), fragmentKey,
					"fragment-with-key-x-was-ignored-because-its-design-" +
						"library-is-not-connected-to-this-site"));

			return null;
		}

		long groupId = layoutGroup.getGroupId();

		if (enabledDesignLibrary) {
			groupId = fragmentEntryGroup.getGroupId();
		}
		else if (fragmentEntryGroup != null) {
			Company company = _companyLocalService.fetchCompany(
				layout.getCompanyId());

			if (fragmentEntryGroup.getGroupId() == company.getGroupId()) {
				groupId = company.getGroupId();
			}
		}

		FragmentEntry fragmentEntry = _getFragmentEntry(
			layout.getCompanyId(), groupId, fragmentKey, useGlobalAsFallback);

		FragmentRenderer fragmentRenderer =
			_fragmentRendererRegistry.getFragmentRenderer(fragmentKey);

		if ((fragmentEntry == null) && (fragmentRenderer == null)) {
			warningMessages.add(
				_getWarningMessage(
					groupId, fragmentKey,
					"fragment-with-key-x-was-ignored-because-it-does-not-" +
						"exist"));

			return null;
		}

		long segmentsExperienceId =
			layoutStructureItemImporterContext.getSegmentsExperienceId();

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperienceId);

		if (segmentsExperience == null) {
			segmentsExperienceId =
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid());
		}

		String html = StringPool.BLANK;
		String js = StringPool.BLANK;
		String css = StringPool.BLANK;
		String configuration = StringPool.BLANK;
		JSONObject configurationJSONObject = null;
		int type = FragmentConstants.TYPE_COMPONENT;

		JSONObject defaultEditableValuesJSONObject =
			JSONFactoryUtil.createJSONObject();

		if (fragmentEntry != null) {
			js = fragmentEntry.getJs();
			css = fragmentEntry.getCss();

			configuration = fragmentEntry.getConfiguration();

			configurationJSONObject = JSONFactoryUtil.safeCreateJSONObject(
				configuration, true);

			html = fragmentEntry.getHtml();
			type = fragmentEntry.getType();
		}
		else {
			configurationJSONObject =
				fragmentRenderer.getConfigurationJSONObject(
					new DefaultFragmentRendererContext(null));

			configuration = JSONFactoryUtil.toString(configurationJSONObject);

			type = fragmentRenderer.getType();
		}

		JSONObject fragmentEntryProcessorValuesJSONObject =
			JSONFactoryUtil.createJSONObject();

		JSONObject freeMarkerFragmentEntryProcessorJSONObject =
			_toFreeMarkerFragmentEntryProcessorJSONObject(
				_getConfigurationTypes(configurationJSONObject),
				(Map<String, Object>)definitionMap.get("fragmentConfig"));

		_fragmentEntryValidator.validateConfigurationValues(
			configurationJSONObject, fragmentEntryProcessorValuesJSONObject);

		if (freeMarkerFragmentEntryProcessorJSONObject.length() > 0) {
			fragmentEntryProcessorValuesJSONObject.put(
				FragmentEntryProcessorConstants.
					KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
				freeMarkerFragmentEntryProcessorJSONObject);
		}

		String rendererKey = null;

		if (fragmentEntry != null) {
			FragmentCollection fragmentCollection =
				_fragmentCollectionService.fetchFragmentCollection(
					fragmentEntry.getFragmentCollectionId());

			if (fragmentEntry.getFragmentEntryId() == 0) {
				rendererKey = fragmentKey;
			}

			defaultEditableValuesJSONObject =
				_fragmentEntryProcessorRegistry.
					getDefaultEditableValuesJSONObject(
						_getProcessedHTML(
							layout.getCompanyId(), configuration,
							fragmentEntryProcessorValuesJSONObject.toString(),
							fragmentCollection, fragmentEntry.getHtml(),
							rendererKey, type),
						configurationJSONObject);
		}
		else {
			rendererKey = fragmentRenderer.getKey();
		}

		Map<String, String> editableTypes =
			EditableFragmentEntryProcessorUtil.getEditableTypes(html);

		fragmentEntryProcessorValuesJSONObject.put(
			FragmentEntryProcessorConstants.
				KEY_BACKGROUND_IMAGE_FRAGMENT_ENTRY_PROCESSOR,
			() -> {
				JSONObject backgroundImageFragmentEntryProcessorJSONObject =
					_toBackgroundImageFragmentEntryProcessorJSONObject(
						layoutStructureItemImporterContext,
						(List<Object>)definitionMap.get("fragmentFields"));

				if (backgroundImageFragmentEntryProcessorJSONObject.length() >
						0) {

					return backgroundImageFragmentEntryProcessorJSONObject;
				}

				return null;
			}
		).put(
			FragmentEntryProcessorConstants.
				KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
			() -> {
				JSONObject editableFragmentEntryProcessorJSONObject =
					_toEditableFragmentEntryProcessorJSONObject(
						editableTypes,
						(List<Object>)definitionMap.get("fragmentFields"),
						layoutStructureItemImporterContext);

				if (editableFragmentEntryProcessorJSONObject.length() > 0) {
					return editableFragmentEntryProcessorJSONObject;
				}

				return null;
			}
		);

		JSONObject jsonObject = _deepMerge(
			defaultEditableValuesJSONObject,
			fragmentEntryProcessorValuesJSONObject);

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		String fragmentEntryERC = null;
		String fragmentEntryScopeERC = null;

		if (fragmentEntry != null) {
			fragmentEntryERC = fragmentEntry.getExternalReferenceCode();
			fragmentEntryScopeERC = ScopeUtil.getItemScopeExternalReferenceCode(
				fragmentEntry.getGroupId(), layoutGroup.getGroupId());
		}

		String namespace = StringUtil.randomId();

		JSONObject editableJSONObject = jsonObject.getJSONObject(
			FragmentEntryProcessorConstants.
				KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR);

		if (editableJSONObject != null) {
			List<String> namespaceKeys = new ArrayList<>();

			for (String key : editableJSONObject.keySet()) {
				if (!key.contains(_NAMESPACE_PLACEHOLDER)) {
					continue;
				}

				namespaceKeys.add(key);
			}

			for (String key : namespaceKeys) {
				editableJSONObject.put(
					StringUtil.replace(key, _NAMESPACE_PLACEHOLDER, namespace),
					editableJSONObject.get(key));
				editableJSONObject.remove(key);
			}
		}

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, serviceContext.getUserId(), layout.getGroupId(), null,
				fragmentEntryERC, fragmentEntryScopeERC, segmentsExperienceId,
				layout.getPlid(), css, html, js, configuration,
				jsonObject.toString(), namespace, position, rendererKey, type,
				serviceContext);

		List<Object> widgetInstances = (List<Object>)definitionMap.get(
			"widgetInstances");

		if (widgetInstances != null) {
			_processWidgetInstances(
				fragmentEntryLink, layout, warningMessages, widgetInstances);
		}

		return fragmentEntryLink;
	}

	private JSONObject _createBaseFragmentFieldJSONObject(
		LayoutStructureItemImporterContext layoutStructureItemImporterContext,
		Map<String, Object> map) {

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		if (map == null) {
			return jsonObject;
		}

		Map<String, Object> valueMap = (Map<String, Object>)map.get("value");

		if (valueMap != null) {
			String title = String.valueOf(valueMap.get("title"));

			if (title != null) {
				jsonObject.put("defaultValue", title);
			}
		}

		Map<String, Object> defaultFragmentInlineValueMap =
			(Map<String, Object>)map.get("defaultFragmentInlineValue");

		if (defaultFragmentInlineValueMap == null) {
			defaultFragmentInlineValueMap = (Map<String, Object>)map.get(
				"defaultValue");
		}

		if (defaultFragmentInlineValueMap != null) {
			jsonObject.put(
				"defaultValue", defaultFragmentInlineValueMap.get("value"));
		}

		Map<String, Object> valueI18nMap = (Map<String, Object>)map.get(
			"value_i18n");

		if (valueI18nMap != null) {
			for (Map.Entry<String, Object> entry : valueI18nMap.entrySet()) {
				jsonObject.put(entry.getKey(), entry.getValue());
			}

			return jsonObject;
		}

		processMapping(
			jsonObject, layoutStructureItemImporterContext,
			(Map<String, Object>)map.get("mapping"));

		return jsonObject;
	}

	private JSONObject _createFragmentConfigJSONObject(
		Map<String, Object> fragmentImageMap) {

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		if (fragmentImageMap == null) {
			return jsonObject;
		}

		Map<String, Object> descriptionMap =
			(Map<String, Object>)fragmentImageMap.get("description");

		if (descriptionMap == null) {
			return jsonObject;
		}

		String value = (String)descriptionMap.get("value");

		if (value != null) {
			jsonObject.put("alt", value);
		}

		Map<String, Object> localizedDescriptionMap =
			(Map<String, Object>)descriptionMap.get("value_i18n");

		if (localizedDescriptionMap == null) {
			return jsonObject;
		}

		JSONObject localizedDescriptionJSONObject =
			JSONFactoryUtil.createJSONObject();

		for (Map.Entry<String, Object> entry :
				localizedDescriptionMap.entrySet()) {

			localizedDescriptionJSONObject.put(
				entry.getKey(), entry.getValue());
		}

		jsonObject.put("alt", localizedDescriptionJSONObject);

		return jsonObject;
	}

	private JSONObject _createFragmentLinkConfigJSONObject(
		Map<String, Object> fragmentLinkMap,
		LayoutStructureItemImporterContext layoutStructureItemImporterContext) {

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		if (fragmentLinkMap == null) {
			return jsonObject;
		}

		Map<String, Object> valueI18nMap =
			(Map<String, Object>)fragmentLinkMap.get("value_i18n");

		if (valueI18nMap != null) {
			for (Map.Entry<String, Object> entry : valueI18nMap.entrySet()) {
				Map<String, Object> fragmentLinkValueMap =
					(Map<String, Object>)entry.getValue();

				jsonObject.put(
					entry.getKey(),
					_createFragmentLinkValueConfigJSONObject(
						fragmentLinkValueMap,
						layoutStructureItemImporterContext));
			}
		}

		Map<String, Object> valueMap = (Map<String, Object>)fragmentLinkMap.get(
			"value");

		try {
			if (valueMap != null) {
				jsonObject = JSONUtil.merge(
					jsonObject,
					_createFragmentLinkValueConfigJSONObject(
						valueMap, layoutStructureItemImporterContext));
			}

			jsonObject = JSONUtil.merge(
				jsonObject,
				_createFragmentLinkValueConfigJSONObject(
					fragmentLinkMap, layoutStructureItemImporterContext));
		}
		catch (JSONException jsonException) {
			if (_log.isWarnEnabled()) {
				_log.warn(jsonException);
			}
		}

		jsonObject.put("mapperType", "link");

		return jsonObject;
	}

	private JSONObject _createFragmentLinkValueConfigJSONObject(
		Map<String, Object> fragmentLinkValueMap,
		LayoutStructureItemImporterContext layoutStructureItemImporterContext) {

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		if (fragmentLinkValueMap == null) {
			return jsonObject;
		}

		Map<String, Object> hrefMap =
			(Map<String, Object>)fragmentLinkValueMap.get("href");

		if (hrefMap == null) {
			return jsonObject;
		}

		Map<String, Object> defaultFragmentInlineValueMap =
			(Map<String, Object>)hrefMap.get("defaultFragmentInlineValue");

		if (defaultFragmentInlineValueMap == null) {
			defaultFragmentInlineValueMap = (Map<String, Object>)hrefMap.get(
				"defaultValue");
		}

		String target = (String)fragmentLinkValueMap.get("target");

		if (target != null) {
			if (Objects.equals(target, FragmentLink.Target.PARENT.getValue()) ||
				Objects.equals(target, FragmentLink.Target.TOP.getValue())) {

				target = FragmentLink.Target.SELF.getValue();
			}

			jsonObject.put(
				"target", "_" + StringUtil.lowerCaseFirstLetter(target));
		}

		Object value = hrefMap.get("value");

		if (value != null) {
			jsonObject.put("href", value);

			return jsonObject;
		}

		if (defaultFragmentInlineValueMap != null) {
			value = defaultFragmentInlineValueMap.get("value");
		}

		if (value != null) {
			jsonObject.put("href", value);
		}

		Map<String, Object> valueI18nMap = (Map<String, Object>)hrefMap.get(
			"value_i18n");

		if (valueI18nMap != null) {
			jsonObject.put("href", valueI18nMap);

			return jsonObject;
		}

		processMapping(
			jsonObject, layoutStructureItemImporterContext,
			(Map<String, Object>)hrefMap.get("mapping"));

		return jsonObject;
	}

	private JSONObject _createImageJSONObject(
		Map<String, Object> classPKReferencesMap) {

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		if (classPKReferencesMap == null) {
			return jsonObject;
		}

		for (Map.Entry<String, Object> entry :
				classPKReferencesMap.entrySet()) {

			Map<String, Object> classPKReferenceMap =
				(Map<String, Object>)entry.getValue();

			if (!Objects.equals(
					classPKReferenceMap.get("className"),
					FileEntry.class.getName())) {

				continue;
			}

			long fileEntryId = GetterUtil.getLong(
				classPKReferenceMap.get("classPK"));

			try {
				FileEntry fileEntry =
					_portletFileRepository.getPortletFileEntry(fileEntryId);

				jsonObject.put(
					entry.getKey(),
					JSONUtil.put(
						"fileEntryId", fileEntryId
					).put(
						"url",
						DLURLHelperUtil.getDownloadURL(
							fileEntry, fileEntry.getFileVersion(), null,
							StringPool.BLANK, false, false, false)
					));
			}
			catch (PortalException portalException) {
				if (_log.isWarnEnabled()) {
					_log.warn("Unable to get file entry", portalException);
				}
			}
		}

		return jsonObject;
	}

	private JSONObject _deepMerge(
			JSONObject jsonObject1, JSONObject jsonObject2)
		throws Exception {

		if (jsonObject1 == null) {
			return JSONFactoryUtil.createJSONObject(jsonObject2.toString());
		}

		if (jsonObject2 == null) {
			return JSONFactoryUtil.createJSONObject(jsonObject1.toString());
		}

		JSONObject jsonObject3 = JSONFactoryUtil.createJSONObject(
			jsonObject1.toString());

		Iterator<String> iterator = jsonObject2.keys();

		while (iterator.hasNext()) {
			String key = iterator.next();

			if (!jsonObject3.has(key)) {
				jsonObject3.put(key, jsonObject2.get(key));
			}
			else {
				Object value1 = jsonObject1.get(key);
				Object value2 = jsonObject2.get(key);

				if ((value1 instanceof JSONObject) &&
					(value2 instanceof JSONObject)) {

					jsonObject3.put(
						key,
						_deepMerge(
							(JSONObject)value1,
							jsonObject2.getJSONObject(key)));
				}
				else {
					jsonObject3.put(key, value2);
				}
			}
		}

		return jsonObject3;
	}

	private Map<String, String> _getConfigurationTypes(
			JSONObject configurationJSONObject)
		throws Exception {

		Map<String, String> configurationTypes = new HashMap<>();

		if (configurationJSONObject == null) {
			return configurationTypes;
		}

		JSONArray fieldSetsJSONArray = configurationJSONObject.getJSONArray(
			"fieldSets");

		if (fieldSetsJSONArray == null) {
			return configurationTypes;
		}

		for (int i = 0; i < fieldSetsJSONArray.length(); i++) {
			JSONObject fieldsJSONObject = fieldSetsJSONArray.getJSONObject(i);

			JSONArray fieldsJSONArray = fieldsJSONObject.getJSONArray("fields");

			for (int j = 0; j < fieldsJSONArray.length(); j++) {
				JSONObject fieldJSONObject = fieldsJSONArray.getJSONObject(j);

				configurationTypes.put(
					fieldJSONObject.getString("name"),
					fieldJSONObject.getString("type"));
			}
		}

		return configurationTypes;
	}

	private FragmentEntry _getFragmentEntry(
			long companyId, long groupId, String fragmentKey,
			boolean useGlobalAsFallback)
		throws Exception {

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.fetchFragmentEntry(groupId, fragmentKey);

		if (fragmentEntry != null) {
			return fragmentEntry;
		}

		if (useGlobalAsFallback) {
			Company company = _companyLocalService.getCompanyById(companyId);

			fragmentEntry = _fragmentEntryLocalService.fetchFragmentEntry(
				company.getGroupId(), fragmentKey);
		}

		if (fragmentEntry != null) {
			return fragmentEntry;
		}

		return _fragmentCollectionContributorRegistry.getFragmentEntry(
			fragmentKey);
	}

	private String _getProcessedHTML(
			long companyId, String configuration, String editableValues,
			FragmentCollection fragmentCollection, String html,
			String rendererKey, int type)
		throws Exception {

		String processedHTML = _replaceResources(fragmentCollection, html);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.createFragmentEntryLink(0L);

		fragmentEntryLink.setCompanyId(companyId);
		fragmentEntryLink.setHtml(processedHTML);
		fragmentEntryLink.setConfiguration(configuration);
		fragmentEntryLink.setEditableValues(editableValues);
		fragmentEntryLink.setNamespace(_NAMESPACE_PLACEHOLDER);
		fragmentEntryLink.setRendererKey(rendererKey);
		fragmentEntryLink.setType(type);

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		if (serviceContext == null) {
			return processedHTML;
		}

		HttpServletRequest httpServletRequest = serviceContext.getRequest();
		HttpServletResponse httpServletResponse = serviceContext.getResponse();
		ThemeDisplay themeDisplay = serviceContext.getThemeDisplay();

		if ((httpServletRequest == null) && (themeDisplay != null)) {
			httpServletRequest = themeDisplay.getRequest();
		}

		if ((httpServletResponse == null) && (themeDisplay != null)) {
			httpServletResponse = themeDisplay.getResponse();
		}

		if ((httpServletRequest == null) && (httpServletResponse == null)) {
			return processedHTML;
		}

		DefaultFragmentEntryProcessorContext
			defaultFragmentEntryProcessorContext =
				new DefaultFragmentEntryProcessorContext(
					companyId, httpServletRequest, httpServletResponse,
					LocaleUtil.getMostRelevantLocale(),
					FragmentEntryLinkConstants.EDIT,
					serviceContext.getScopeGroupId());

		defaultFragmentEntryProcessorContext.setDisablePortletRender(true);
		defaultFragmentEntryProcessorContext.setDisableRESTClient(false);

		return _fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
			fragmentEntryLink, defaultFragmentEntryProcessorContext);
	}

	private String _getWarningMessage(
			long groupId, String fragmentKey, String pattern)
		throws Exception {

		Locale locale = null;

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		if (serviceContext != null) {
			locale = serviceContext.getLocale();
		}
		else {
			locale = PortalUtil.getSiteDefaultLocale(groupId);
		}

		return LanguageUtil.format(locale, pattern, new String[] {fragmentKey});
	}

	private boolean _isConnectedDepot(long depotGroupId, long groupId) {
		DepotEntry depotEntry = _depotEntryLocalService.fetchGroupDepotEntry(
			depotGroupId);

		if (depotEntry == null) {
			return false;
		}

		DepotEntryGroupRel depotEntryGroupRel =
			_depotEntryGroupRelLocalService.
				fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
					depotEntry.getDepotEntryId(), groupId);

		if (depotEntryGroupRel != null) {
			return true;
		}

		return false;
	}

	private boolean _isEnabledDesignLibrary(Group fragmentEntryGroup) {
		if ((fragmentEntryGroup != null) && fragmentEntryGroup.isDepot() &&
			FeatureFlagManagerUtil.isEnabled(
				fragmentEntryGroup.getCompanyId(), "LPD-57283")) {

			return true;
		}

		return false;
	}

	private void _processActionFieldValue(
		JSONObject fragmentFieldJSONObject,
		LayoutStructureItemImporterContext layoutStructureItemImporterContext,
		Map<String, Object> valueMap) {

		if (valueMap == null) {
			return;
		}

		Map<String, Object> actionMap = (Map<String, Object>)valueMap.get(
			"action");

		if (actionMap == null) {
			return;
		}

		JSONObject configJSONObject = JSONFactoryUtil.createJSONObject();

		fragmentFieldJSONObject.put("config", configJSONObject);

		JSONObject mappedActionJSONObject = JSONFactoryUtil.createJSONObject();

		configJSONObject.put("mappedAction", mappedActionJSONObject);

		processMapping(
			mappedActionJSONObject, layoutStructureItemImporterContext,
			(Map<String, Object>)actionMap.get("mapping"));

		_processOnResult(
			configJSONObject, layoutStructureItemImporterContext,
			(Map<String, Object>)valueMap.get("onError"), "onError");
		_processOnResult(
			configJSONObject, layoutStructureItemImporterContext,
			(Map<String, Object>)valueMap.get("onSuccess"), "onSuccess");
	}

	private void _processOnResult(
		JSONObject configJSONObject,
		LayoutStructureItemImporterContext layoutStructureItemImporterContext,
		Map<String, Object> onResultMap, String resultType) {

		if (onResultMap == null) {
			return;
		}

		JSONObject resultJSONObject = JSONFactoryUtil.createJSONObject();

		configJSONObject.put(resultType, resultJSONObject);

		Map<String, Object> valueMap = (Map<String, Object>)onResultMap.get(
			"value");

		if (Objects.equals(
				onResultMap.get("type"),
				ActionExecutionResult.Type.DISPLAY_PAGE.getValue())) {

			resultJSONObject.put(
				"interaction",
				ActionEditableElementConstants.INTERACTION_DISPLAY_PAGE);

			if ((valueMap == null) ||
				!(valueMap.get("mapping") instanceof Map<?, ?> mappingMap)) {

				return;
			}

			resultJSONObject.put(
				"displayPageUniqueFieldId", (String)mappingMap.get("fieldKey"));
		}
		else if (Objects.equals(
					onResultMap.get("type"),
					ActionExecutionResult.Type.NONE.getValue())) {

			resultJSONObject.put(
				"interaction", ActionEditableElementConstants.INTERACTION_NONE);

			if (valueMap == null) {
				return;
			}

			Boolean reload = (Boolean)valueMap.get("reload");

			if (reload != null) {
				resultJSONObject.put("reload", reload);
			}
		}
		else if (Objects.equals(
					onResultMap.get("type"),
					ActionExecutionResult.Type.NOTIFICATION.getValue())) {

			resultJSONObject.put(
				"interaction",
				ActionEditableElementConstants.INTERACTION_NOTIFICATION);

			if (valueMap == null) {
				return;
			}

			Boolean reload = (Boolean)valueMap.get("reload");

			if (reload != null) {
				resultJSONObject.put("reload", reload);
			}

			Map<String, Object> textMap = (Map<String, Object>)valueMap.get(
				"text");

			if (textMap == null) {
				return;
			}

			Map<String, String> valueI18nMap = (Map<String, String>)textMap.get(
				"value_i18n");

			if (valueI18nMap == null) {
				return;
			}

			JSONObject textJSONObject = JSONFactoryUtil.createJSONObject();

			resultJSONObject.put("text", textJSONObject);

			for (Map.Entry<String, String> entry : valueI18nMap.entrySet()) {
				textJSONObject.put(entry.getKey(), entry.getValue());
			}
		}
		else if (Objects.equals(
					onResultMap.get("type"),
					ActionExecutionResult.Type.PAGE.getValue())) {

			resultJSONObject.put(
				"interaction", ActionEditableElementConstants.INTERACTION_PAGE);

			if ((valueMap == null) ||
				!(valueMap.get("itemReference") instanceof
					Map<?, ?> itemReference)) {

				return;
			}

			resultJSONObject.put(
				"page",
				getLayoutFromItemReferenceJSONObject(
					(Map<String, Object>)itemReference,
					layoutStructureItemImporterContext));
		}
		else if (Objects.equals(
					onResultMap.get("type"),
					ActionExecutionResult.Type.URL.getValue())) {

			resultJSONObject.put(
				"interaction", ActionEditableElementConstants.INTERACTION_URL);

			if (valueMap == null) {
				return;
			}

			Map<String, Object> urlMap = (Map<String, Object>)valueMap.get(
				"url");

			if (urlMap == null) {
				return;
			}

			Map<String, String> valueI18nMap = (Map<String, String>)urlMap.get(
				"value_i18n");

			if (valueI18nMap == null) {
				return;
			}

			JSONObject urlJSONObject = JSONFactoryUtil.createJSONObject();

			resultJSONObject.put("url", urlJSONObject);

			for (Map.Entry<String, String> entry : valueI18nMap.entrySet()) {
				urlJSONObject.put(entry.getKey(), entry.getValue());
			}
		}
	}

	private void _processWidgetInstances(
			FragmentEntryLink fragmentEntryLink, Layout layout,
			Set<String> warningMessages, List<Object> widgetInstances)
		throws Exception {

		for (Object widgetInstance : widgetInstances) {
			Map<String, Object> widgetInstanceMap =
				(Map<String, Object>)widgetInstance;

			String widgetName = (String)widgetInstanceMap.get("widgetName");

			if (Validator.isNull(widgetName)) {
				continue;
			}

			String widgetInstanceId = (String)widgetInstanceMap.get(
				"widgetInstanceId");

			if (widgetInstanceId != null) {
				widgetInstanceId =
					fragmentEntryLink.getNamespace() + widgetInstanceId;
			}
			else {
				Portlet portlet = _portletLocalService.getPortletById(
					widgetName);

				if ((portlet != null) && portlet.isInstanceable()) {
					widgetInstanceId = fragmentEntryLink.getNamespace();
				}
			}

			Map<String, Object> widgetConfigDefinitionMap =
				(Map<String, Object>)widgetInstanceMap.get("widgetConfig");

			_portletConfigurationImporterHelper.importPortletConfiguration(
				layout.getPlid(),
				PortletIdCodec.encode(widgetName, widgetInstanceId),
				widgetConfigDefinitionMap);

			List<Map<String, Object>> widgetPermissionsMaps =
				(List<Map<String, Object>>)widgetInstanceMap.get(
					"widgetPermissions");

			_portletPermissionsImporter.importPortletPermissions(
				layout.getPlid(),
				PortletIdCodec.encode(widgetName, widgetInstanceId),
				warningMessages, widgetPermissionsMaps);
		}
	}

	private String _replaceResources(
			FragmentCollection fragmentCollection, String html)
		throws Exception {

		if (fragmentCollection == null) {
			return html;
		}

		Matcher matcher = _pattern.matcher(html);

		while (matcher.find()) {
			FileEntry fileEntry = fragmentCollection.getResource(
				matcher.group(1));

			String fileEntryURL = StringPool.BLANK;

			if (fileEntry != null) {
				fileEntryURL = DLURLHelperUtil.getDownloadURL(
					fileEntry, fileEntry.getFileVersion(), null,
					StringPool.BLANK, false, false, false);
			}

			html = StringUtil.replace(html, matcher.group(), fileEntryURL);
		}

		return html;
	}

	private JSONObject _toBackgroundImageFragmentEntryProcessorJSONObject(
		LayoutStructureItemImporterContext layoutStructureItemImporterContext,
		List<Object> fragmentFields) {

		if (fragmentFields == null) {
			return JSONFactoryUtil.createJSONObject();
		}

		JSONObject backgroundImageFragmentEntryProcessorValuesJSONObject =
			JSONFactoryUtil.createJSONObject();

		for (Object fragmentField : fragmentFields) {
			Map<String, Object> fragmentFieldMap =
				(Map<String, Object>)fragmentField;

			Map<String, Object> fragmentFieldValueMap =
				(Map<String, Object>)fragmentFieldMap.get("value");

			Map<String, Object> backgroundFragmentImageMap =
				(Map<String, Object>)fragmentFieldValueMap.get(
					"backgroundFragmentImage");

			if (MapUtil.isEmpty(backgroundFragmentImageMap)) {
				backgroundFragmentImageMap =
					(Map<String, Object>)fragmentFieldValueMap.get(
						"backgroundImage");
			}

			if (backgroundFragmentImageMap == null) {
				continue;
			}

			Map<String, Object> urlMap =
				(Map<String, Object>)backgroundFragmentImageMap.get("url");

			JSONObject fragmentFieldValueJSONObject =
				_createBaseFragmentFieldJSONObject(
					layoutStructureItemImporterContext, urlMap);

			Map<String, Object> titleMap =
				(Map<String, Object>)backgroundFragmentImageMap.get("title");

			if (titleMap != null) {
				fragmentFieldValueJSONObject.put(
					"config",
					JSONUtil.put("imageTitle", titleMap.get("value")));
			}

			backgroundImageFragmentEntryProcessorValuesJSONObject.put(
				(String)fragmentFieldMap.get("id"),
				fragmentFieldValueJSONObject);
		}

		return backgroundImageFragmentEntryProcessorValuesJSONObject;
	}

	private JSONObject _toEditableFragmentEntryProcessorJSONObject(
		Map<String, String> editableTypes, List<Object> fragmentFields,
		LayoutStructureItemImporterContext layoutStructureItemImporterContext) {

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		if (fragmentFields == null) {
			return jsonObject;
		}

		for (Object fragmentField : fragmentFields) {
			JSONObject fragmentFieldJSONObject =
				JSONFactoryUtil.createJSONObject();

			Map<String, Object> fragmentFieldMap =
				(Map<String, Object>)fragmentField;

			String fragmentFieldId = (String)fragmentFieldMap.get("id");

			if (Validator.isNull(fragmentFieldId)) {
				continue;
			}

			Map<String, Object> valueMap =
				(Map<String, Object>)fragmentFieldMap.get("value");

			if (valueMap == null) {
				continue;
			}

			_processActionFieldValue(
				fragmentFieldJSONObject, layoutStructureItemImporterContext,
				valueMap);

			JSONObject editableFieldConfigJSONObject =
				_createFragmentLinkConfigJSONObject(
					(Map<String, Object>)valueMap.get("fragmentLink"),
					layoutStructureItemImporterContext);

			JSONObject baseFragmentFieldJSONObject =
				_createBaseFragmentFieldJSONObject(
					layoutStructureItemImporterContext,
					(Map<String, Object>)valueMap.get("text"));

			if (Objects.equals(
					editableTypes.get(fragmentFieldId), "date-time")) {

				baseFragmentFieldJSONObject =
					_createBaseFragmentFieldJSONObject(
						layoutStructureItemImporterContext,
						(Map<String, Object>)valueMap.get("date"));

				Map<String, Object> dateFormatMap =
					(Map<String, Object>)valueMap.get("dateFormat");

				if (dateFormatMap != null) {
					Map<String, Object> valueI18nMap =
						(Map<String, Object>)dateFormatMap.get("value_i18n");

					if (valueI18nMap != null) {
						try {
							editableFieldConfigJSONObject = JSONUtil.merge(
								editableFieldConfigJSONObject,
								JSONUtil.put(
									"dateFormat",
									JSONFactoryUtil.createJSONObject(
										valueI18nMap)));
						}
						catch (JSONException jsonException) {
							if (_log.isWarnEnabled()) {
								_log.warn(jsonException);
							}
						}
					}
				}
			}
			else if (Objects.equals(
						editableTypes.get(fragmentFieldId), "html")) {

				baseFragmentFieldJSONObject =
					_createBaseFragmentFieldJSONObject(
						layoutStructureItemImporterContext,
						(Map<String, Object>)valueMap.get("html"));
			}
			else if (Objects.equals(
						editableTypes.get(fragmentFieldId), "image")) {

				Map<String, Object> fragmentImageMap =
					(Map<String, Object>)valueMap.get("fragmentImage");

				baseFragmentFieldJSONObject =
					JSONFactoryUtil.createJSONObject();

				if (fragmentImageMap != null) {
					if (fragmentImageMap.get("url") instanceof
							Map<?, ?> urlMap) {

						baseFragmentFieldJSONObject =
							_createBaseFragmentFieldJSONObject(
								layoutStructureItemImporterContext,
								(Map<String, Object>)urlMap);
					}

					if (
							fragmentImageMap.get(
								"fragmentImageClassPKReference") instanceof
									Map<?, ?>
										fragmentImageClassPKReferenceMap) {

						Map<String, Object> fragmentImageClassPKReferences =
							(Map<String, Object>)
								fragmentImageClassPKReferenceMap;

						baseFragmentFieldJSONObject = _createImageJSONObject(
							(Map<String, Object>)
								fragmentImageClassPKReferences.get(
									"classPKReferences"));

						Map<String, String> fragmentImageConfigurationMap =
							(Map<String, String>)
								fragmentImageClassPKReferences.get(
									"fragmentImageConfiguration");

						JSONObject amImageConfigurationJSONObject =
							JSONFactoryUtil.createJSONObject();

						for (Map.Entry<String, String> entry :
								fragmentImageConfigurationMap.entrySet()) {

							amImageConfigurationJSONObject.put(
								entry.getKey(), entry.getValue());
						}

						try {
							editableFieldConfigJSONObject = JSONUtil.merge(
								editableFieldConfigJSONObject,
								JSONUtil.put(
									"imageConfiguration",
									amImageConfigurationJSONObject));
						}
						catch (JSONException jsonException) {
							if (_log.isWarnEnabled()) {
								_log.warn(jsonException);
							}
						}
					}

					if (
							fragmentImageMap.get(
								"fragmentImageConfiguration") instanceof
									Map<?, ?> fragmentImageConfigurationMap) {

						JSONObject imageConfigurationJSONObject =
							JSONFactoryUtil.createJSONObject();

						for (Map.Entry<?, ?> entry :
								fragmentImageConfigurationMap.entrySet()) {

							imageConfigurationJSONObject.put(
								GetterUtil.getString(entry.getKey()),
								GetterUtil.getString(entry.getValue()));
						}

						try {
							editableFieldConfigJSONObject = JSONUtil.merge(
								editableFieldConfigJSONObject,
								JSONUtil.put(
									"imageConfiguration",
									imageConfigurationJSONObject));
						}
						catch (JSONException jsonException) {
							if (_log.isWarnEnabled()) {
								_log.warn(jsonException);
							}
						}
					}
				}

				try {
					editableFieldConfigJSONObject = JSONUtil.merge(
						editableFieldConfigJSONObject,
						_createFragmentConfigJSONObject(fragmentImageMap));
				}
				catch (JSONException jsonException) {
					if (_log.isWarnEnabled()) {
						_log.warn(jsonException);
					}
				}
			}

			if (editableFieldConfigJSONObject.length() > 0) {
				fragmentFieldJSONObject.put(
					"config", editableFieldConfigJSONObject);
			}

			try {
				jsonObject.put(
					fragmentFieldId,
					JSONUtil.merge(
						fragmentFieldJSONObject, baseFragmentFieldJSONObject));
			}
			catch (JSONException jsonException) {
				if (_log.isWarnEnabled()) {
					_log.warn(jsonException);
				}
			}
		}

		return jsonObject;
	}

	private JSONObject _toFreeMarkerFragmentEntryProcessorJSONObject(
		Map<String, String> configurationTypes,
		Map<String, Object> fragmentConfigMap) {

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		if (fragmentConfigMap == null) {
			return jsonObject;
		}

		for (Map.Entry<String, Object> entry : fragmentConfigMap.entrySet()) {
			if (entry.getValue() instanceof HashMap) {
				Map<String, Object> childFragmentConfigMap =
					(Map<String, Object>)entry.getValue();

				jsonObject.put(
					entry.getKey(),
					_toFreeMarkerFragmentEntryProcessorJSONObject(
						configurationTypes, childFragmentConfigMap));
			}
			else {
				String type = configurationTypes.get(entry.getKey());

				if (Objects.equals(type, "colorPalette")) {
					jsonObject.put(
						entry.getKey(),
						JSONUtil.put("color", entry.getValue()));
				}
				else {
					jsonObject.put(entry.getKey(), entry.getValue());
				}
			}
		}

		return jsonObject;
	}

	private static final String _NAMESPACE_PLACEHOLDER = "[$NAMESPACE$]";

	private static final Log _log = LogFactoryUtil.getLog(
		FragmentLayoutStructureItemImporter.class);

	private static final Pattern _pattern = Pattern.compile(
		"\\[resources:(.+?)\\]");

	private final CompanyLocalService _companyLocalService;
	private final DepotEntryGroupRelLocalService
		_depotEntryGroupRelLocalService;
	private final DepotEntryLocalService _depotEntryLocalService;
	private final FragmentCollectionContributorRegistry
		_fragmentCollectionContributorRegistry;
	private final FragmentCollectionService _fragmentCollectionService;
	private final FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;
	private final FragmentEntryLocalService _fragmentEntryLocalService;
	private final FragmentEntryProcessorRegistry
		_fragmentEntryProcessorRegistry;
	private final FragmentEntryValidator _fragmentEntryValidator;
	private final FragmentRendererRegistry _fragmentRendererRegistry;
	private final PortletConfigurationImporterHelper
		_portletConfigurationImporterHelper;
	private final PortletFileRepository _portletFileRepository;
	private final PortletLocalService _portletLocalService;
	private final PortletPermissionsImporter _portletPermissionsImporter;
	private final SegmentsExperienceLocalService
		_segmentsExperienceLocalService;

}