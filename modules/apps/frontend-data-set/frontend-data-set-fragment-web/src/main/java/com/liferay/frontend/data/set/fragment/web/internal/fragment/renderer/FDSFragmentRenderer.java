/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.data.set.fragment.web.internal.fragment.renderer;

import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererContext;
import com.liferay.fragment.util.configuration.FragmentEntryConfigurationParser;
import com.liferay.frontend.data.set.renderer.FDSRenderer;
import com.liferay.info.constants.InfoDisplayWebKeys;
import com.liferay.info.item.ClassPKInfoItemIdentifier;
import com.liferay.info.item.ERCInfoItemIdentifier;
import com.liferay.info.item.InfoItemDetails;
import com.liferay.info.item.InfoItemIdentifier;
import com.liferay.info.item.InfoItemReference;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemDetailsProvider;
import com.liferay.info.item.provider.InfoItemObjectProvider;
import com.liferay.object.entry.util.ObjectEntryThreadLocal;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.rest.dto.v1_0.ObjectEntry;
import com.liferay.object.rest.manager.v1_0.DefaultObjectEntryManager;
import com.liferay.object.rest.manager.v1_0.DefaultObjectEntryManagerProvider;
import com.liferay.object.rest.manager.v1_0.ObjectEntryManagerRegistry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.servlet.taglib.aui.ScriptData;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.ResourceBundleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.template.react.renderer.ComponentDescriptor;
import com.liferay.portal.template.react.renderer.ReactRenderer;
import com.liferay.portal.vulcan.dto.converter.DefaultDTOConverterContext;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Daniel Sanz
 * @author Marko Cikos
 */
@Component(service = FragmentRenderer.class)
public class FDSFragmentRenderer implements FragmentRenderer {

	@Override
	public String getCollectionKey() {
		return "content-display";
	}

	@Override
	public JSONObject getConfigurationJSONObject(
		FragmentRendererContext fragmentRendererContext) {

		try {
			JSONObject jsonObject = _jsonFactory.createJSONObject(
				StringUtil.read(getClass(), "fds/configuration.json"));

			return _fragmentEntryConfigurationParser.translateConfiguration(
				jsonObject,
				ResourceBundleUtil.getBundle("content.Language", getClass()));
		}
		catch (JSONException jsonException) {
			if (_log.isDebugEnabled()) {
				_log.debug(jsonException);
			}

			return null;
		}
	}

	@Override
	public String getIcon() {
		return "table";
	}

	@Override
	public String getLabel(Locale locale) {
		return _language.get(locale, "data-set");
	}

	@Override
	public void render(
			FragmentRendererContext fragmentRendererContext,
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws IOException {

		try {
			ObjectEntryThreadLocal.setSkipObjectEntryResourcePermission(true);

			PrintWriter printWriter = httpServletResponse.getWriter();

			JSONObject configurationJSONObject = getConfigurationJSONObject(
				fragmentRendererContext);

			JSONObject editableValuesJSONObject = _getEditableValuesJSONObject(
				fragmentRendererContext);

			String externalReferenceCode = _getExternalReferenceCode(
				configurationJSONObject, editableValuesJSONObject,
				fragmentRendererContext.getLocale());

			ObjectEntry dataSetObjectEntry = _getDataSetObjectEntry(
				externalReferenceCode, fragmentRendererContext);

			if (dataSetObjectEntry == null) {
				if (fragmentRendererContext.isEditMode()) {
					printWriter.write(
						StringBundler.concat(
							"<div class=\"portlet-msg-info\">",
							_language.get(
								httpServletRequest, "select-a-data-set"),
							"</div>"));
				}

				return;
			}

			if (!FeatureFlagManagerUtil.isEnabled(
					_portal.getCompanyId(httpServletRequest), "LPD-38564")) {

				_fdsRenderer.render(
					HashMapBuilder.<String, Object>put(
						"namespace",
						fragmentRendererContext.getFragmentElementId()
					).put(
						"style", "fluid"
					).build(),
					fragmentRendererContext.getFragmentElementId(),
					externalReferenceCode, httpServletRequest,
					httpServletResponse, true, null, printWriter);

				return;
			}

			String fdsAPIURL = _fdsRenderer.getFDSAPIURL(
				externalReferenceCode, httpServletRequest, false, null);

			JSONObject apiURLTokenMappingsJSONObject = _getJSONObject(
				_fragmentEntryConfigurationParser.getFieldValue(
					configurationJSONObject, editableValuesJSONObject,
					fragmentRendererContext.getLocale(),
					"apiURLTokenMappings"));

			String autoResolvedFDSAPIURL = _fdsRenderer.getFDSAPIURL(
				externalReferenceCode, httpServletRequest, true, null);

			JSONObject tokenResolutionsJSONObject =
				_getTokenResolutionsJSONObject(
					fdsAPIURL, apiURLTokenMappingsJSONObject,
					autoResolvedFDSAPIURL, httpServletRequest);

			Set<String> unresolvedTokenNames = _getTokenNames(
				_fdsRenderer.getFDSAPIURL(
					externalReferenceCode, httpServletRequest, true,
					tokenResolutionsJSONObject));

			boolean tokensPresent = _hasTokens(fdsAPIURL);

			String componentId = externalReferenceCode;

			if (fragmentRendererContext.isEditMode()) {
				FragmentEntryLink fragmentEntryLink =
					fragmentRendererContext.getFragmentEntryLink();

				componentId = StringBundler.concat(
					componentId, StringPool.DASH,
					fragmentEntryLink.getFragmentEntryLinkId());

				_writeDestroyPreviousComponentScript(
					componentId, fragmentEntryLink, httpServletRequest,
					printWriter);

				if (tokensPresent) {
					_writeAutoResolvedTokenNames(
						_getAutoResolvedTokenNames(
							fdsAPIURL, autoResolvedFDSAPIURL),
						fragmentRendererContext);

					if (!unresolvedTokenNames.isEmpty()) {
						Set<String> unresolvedContextTokenNames =
							_getUnresolvedContextTokenNames(
								apiURLTokenMappingsJSONObject,
								httpServletRequest, unresolvedTokenNames);

						_reactRenderer.renderReact(
							new ComponentDescriptor(
								"{UnresolvedDataSetPreview} from " +
									"frontend-data-set-fragment-web",
								componentId, null, true),
							HashMapBuilder.<String, Object>put(
								"apiURL",
								_fdsRenderer.getFDSAPIURL(
									externalReferenceCode, httpServletRequest,
									true, tokenResolutionsJSONObject)
							).put(
								"hasUnmappedTokens",
								unresolvedTokenNames.size() >
									unresolvedContextTokenNames.size()
							).put(
								"hasUnresolvedContextTokens",
								!unresolvedContextTokenNames.isEmpty()
							).build(),
							httpServletRequest, printWriter);

						return;
					}
				}
			}

			if (unresolvedTokenNames.isEmpty()) {
				JSONObject selectionFilterTokenResolutionsJSONObject =
					_getSelectionFilterTokenResolutionsJSONObject(
						externalReferenceCode, httpServletRequest,
						_getJSONObject(
							_fragmentEntryConfigurationParser.getFieldValue(
								configurationJSONObject,
								editableValuesJSONObject,
								fragmentRendererContext.getLocale(),
								"selectionFilterAPIURLTokenMappings")));

				printWriter.write("<div>");

				_fdsRenderer.render(
					HashMapBuilder.<String, Object>put(
						"namespace",
						fragmentRendererContext.getFragmentElementId()
					).put(
						"selectionFilterTokenResolutions",
						() -> {
							if (JSONUtil.isEmpty(
									selectionFilterTokenResolutionsJSONObject)) {

								return null;
							}

							return selectionFilterTokenResolutionsJSONObject;
						}
					).put(
						"style", "fluid"
					).put(
						"tokenResolutions",
						() -> {
							if (tokensPresent) {
								return tokenResolutionsJSONObject;
							}

							return null;
						}
					).build(),
					componentId, externalReferenceCode, httpServletRequest,
					httpServletResponse, true, null, printWriter);

				printWriter.write("</div>");
			}
		}
		catch (Exception exception) {
			_log.error("Unable to render frontend data set", exception);

			throw new IOException(exception);
		}
		finally {
			ObjectEntryThreadLocal.setSkipObjectEntryResourcePermission(false);
		}
	}

	private Set<String> _getAutoResolvedTokenNames(
		String apiURL, String autoResolvedAPIURL) {

		Set<String> tokenNames = _getTokenNames(apiURL);

		tokenNames.removeAll(_getTokenNames(autoResolvedAPIURL));

		return tokenNames;
	}

	private JSONObject _getConfigurationValuesJSONObject(
		FragmentRendererContext fragmentRendererContext) {

		JSONObject editableValuesJSONObject =
			fragmentRendererContext.getModifiableEditableValuesJSONObject();

		if (editableValuesJSONObject == null) {
			FragmentEntryLink fragmentEntryLink =
				fragmentRendererContext.getFragmentEntryLink();

			fragmentEntryLink.setEditableValues(_jsonFactory.getNullJSON());

			return _jsonFactory.createJSONObject();
		}

		JSONObject configurationValuesJSONObject =
			editableValuesJSONObject.getJSONObject(
				FragmentEntryProcessorConstants.
					KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR);

		if (configurationValuesJSONObject == null) {
			configurationValuesJSONObject = _jsonFactory.createJSONObject();

			editableValuesJSONObject.put(
				FragmentEntryProcessorConstants.
					KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
				configurationValuesJSONObject);
		}

		return configurationValuesJSONObject;
	}

	private ObjectEntry _getDataSetObjectEntry(
		String externalReferenceCode,
		FragmentRendererContext fragmentRendererContext) {

		FragmentEntryLink fragmentEntryLink =
			fragmentRendererContext.getFragmentEntryLink();

		ObjectDefinition dataSetObjectDefinition =
			_dataSetObjectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					"L_DATA_SET", fragmentEntryLink.getCompanyId());

		if (fragmentRendererContext.isEditMode()) {
			_writeClassName(dataSetObjectDefinition, fragmentRendererContext);
		}

		if (Validator.isNull(externalReferenceCode)) {
			return null;
		}

		try {
			DefaultObjectEntryManager defaultObjectEntryManager =
				DefaultObjectEntryManagerProvider.provide(
					_dataSetObjectEntryManagerRegistry.getObjectEntryManager(
						dataSetObjectDefinition.getCompanyId(),
						dataSetObjectDefinition.getStorageType()));

			return defaultObjectEntryManager.getObjectEntry(
				fragmentEntryLink.getCompanyId(),
				new DefaultDTOConverterContext(
					false, null, null, null, null,
					LocaleUtil.getMostRelevantLocale(), null, null),
				externalReferenceCode, dataSetObjectDefinition, null);
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Unable to get frontend data set with external reference " +
						"code " + externalReferenceCode,
					exception);
			}
		}

		return null;
	}

	private JSONObject _getEditableValuesJSONObject(
		FragmentRendererContext fragmentRendererContext) {

		if (fragmentRendererContext.isEditMode()) {
			return fragmentRendererContext.
				getModifiableEditableValuesJSONObject();
		}

		FragmentEntryLink fragmentEntryLink =
			fragmentRendererContext.getFragmentEntryLink();

		return fragmentEntryLink.getEditableValuesJSONObject();
	}

	private String _getExternalReferenceCode(InfoItemDetails infoItemDetails) {
		if (infoItemDetails == null) {
			return null;
		}

		InfoItemReference infoItemReference =
			infoItemDetails.getInfoItemReference();

		InfoItemIdentifier infoItemIdentifier =
			infoItemReference.getInfoItemIdentifier();

		if (!(infoItemIdentifier instanceof ERCInfoItemIdentifier)) {
			return null;
		}

		ERCInfoItemIdentifier ercInfoItemIdentifier =
			(ERCInfoItemIdentifier)infoItemIdentifier;

		return ercInfoItemIdentifier.getExternalReferenceCode();
	}

	private String _getExternalReferenceCode(
		JSONObject configurationJSONObject, JSONObject editableValuesJSONObject,
		Locale locale) {

		JSONObject itemSelectorJSONObject =
			(JSONObject)_fragmentEntryConfigurationParser.getFieldValue(
				configurationJSONObject, editableValuesJSONObject, locale,
				"itemSelector");

		return itemSelectorJSONObject.getString("externalReferenceCode");
	}

	private InfoItemDetails _getInfoItemDetails(
		HttpServletRequest httpServletRequest,
		InfoItemReference infoItemReference) {

		String className = infoItemReference.getClassName();

		InfoItemIdentifier infoItemIdentifier =
			infoItemReference.getInfoItemIdentifier();

		InfoItemObjectProvider<Object> infoItemObjectProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemObjectProvider.class, className,
				infoItemIdentifier.getInfoItemServiceFilter());

		InfoItemDetailsProvider<Object> infoItemDetailsProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemDetailsProvider.class, className);

		if ((infoItemObjectProvider == null) ||
			(infoItemDetailsProvider == null)) {

			return null;
		}

		try {
			return infoItemDetailsProvider.getInfoItemDetails(
				_portal.getScopeGroupId(httpServletRequest),
				ERCInfoItemIdentifier.class,
				infoItemObjectProvider.getInfoItem(infoItemIdentifier));
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			return null;
		}
	}

	private JSONObject _getJSONObject(Object value) {
		if (Validator.isNull(value)) {
			return _jsonFactory.createJSONObject();
		}

		String valueString = GetterUtil.getString(value);

		try {
			return _jsonFactory.createJSONObject(valueString);
		}
		catch (JSONException jsonException) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					"Unable to create JSON object from: " + valueString,
					jsonException);
			}
		}

		return _jsonFactory.createJSONObject();
	}

	private JSONObject _getSelectionFilterTokenResolutionsJSONObject(
		String externalReferenceCode, HttpServletRequest httpServletRequest,
		JSONObject selectionFilterAPIURLTokenMappingsJSONObject) {

		JSONObject selectionFilterTokenResolutionsJSONObject =
			_jsonFactory.createJSONObject();

		Map<String, String> autoResolvedSelectionFilterFDSAPIURLs = null;
		Map<String, String> selectionFilterFDSAPIURLs =
			_fdsRenderer.getSelectionFilterFDSAPIURLs(
				externalReferenceCode, httpServletRequest, false, null);

		for (Map.Entry<String, String> entry :
				selectionFilterFDSAPIURLs.entrySet()) {

			String value = entry.getValue();

			if (!_hasTokens(value)) {
				continue;
			}

			if (autoResolvedSelectionFilterFDSAPIURLs == null) {
				autoResolvedSelectionFilterFDSAPIURLs =
					_fdsRenderer.getSelectionFilterFDSAPIURLs(
						externalReferenceCode, httpServletRequest, true, null);
			}

			String key = entry.getKey();

			JSONObject apiURLTokenMappingsJSONObject =
				selectionFilterAPIURLTokenMappingsJSONObject.getJSONObject(key);

			if (apiURLTokenMappingsJSONObject == null) {
				apiURLTokenMappingsJSONObject = _jsonFactory.createJSONObject();
			}

			selectionFilterTokenResolutionsJSONObject.put(
				key,
				_getTokenResolutionsJSONObject(
					value, apiURLTokenMappingsJSONObject,
					autoResolvedSelectionFilterFDSAPIURLs.get(key),
					httpServletRequest));
		}

		return selectionFilterTokenResolutionsJSONObject;
	}

	private Set<String> _getTokenNames(String apiURL) {
		Set<String> tokenNames = new HashSet<>();

		Matcher matcher = _pattern.matcher(apiURL);

		while (matcher.find()) {
			tokenNames.add(matcher.group(1));
		}

		return tokenNames;
	}

	private JSONObject _getTokenResolutionsJSONObject(
		String apiURL, JSONObject apiURLTokenMappingsJSONObject,
		String autoResolvedAPIURL, HttpServletRequest httpServletRequest) {

		JSONObject tokenResolutionsJSONObject = _jsonFactory.createJSONObject();

		Set<String> autoResolvedTokenNames = _getAutoResolvedTokenNames(
			apiURL, autoResolvedAPIURL);

		for (String tokenName : _getTokenNames(apiURL)) {
			String tokenValue = _getTokenValue(
				apiURLTokenMappingsJSONObject, httpServletRequest, tokenName);

			if (Validator.isNotNull(tokenValue)) {
				tokenResolutionsJSONObject.put(
					tokenName, HtmlUtil.escape(tokenValue));
			}
			else if (autoResolvedTokenNames.contains(tokenName) &&
					 _hasManualMapping(
						 apiURLTokenMappingsJSONObject, tokenName)) {

				// The user picked a manual mapping and left it empty. Mark the
				// token with an empty JSON object so the URL builder leaves it
				// unresolved instead of applying the automatic resolution.

				tokenResolutionsJSONObject.put(
					tokenName, _jsonFactory.createJSONObject());
			}
		}

		return tokenResolutionsJSONObject;
	}

	private String _getTokenValue(
		JSONObject apiURLTokenMappingsJSONObject,
		HttpServletRequest httpServletRequest, String tokenName) {

		JSONObject mappingJSONObject =
			apiURLTokenMappingsJSONObject.getJSONObject(tokenName);

		if (mappingJSONObject == null) {
			return apiURLTokenMappingsJSONObject.getString(tokenName);
		}

		String mappingMode = mappingJSONObject.getString("mappingMode");

		if (Objects.equals(mappingMode, "autoResolved")) {
			return null;
		}

		String fieldId = mappingJSONObject.getString("fieldId");

		if (Validator.isNull(fieldId)) {
			return null;
		}

		if (Objects.equals(mappingMode, "context")) {
			InfoItemReference infoItemReference =
				(InfoItemReference)httpServletRequest.getAttribute(
					InfoDisplayWebKeys.INFO_ITEM_REFERENCE);

			if (infoItemReference == null) {
				return null;
			}

			InfoItemIdentifier infoItemIdentifier =
				infoItemReference.getInfoItemIdentifier();

			if (Objects.equals(fieldId, "externalReferenceCode")) {
				if (infoItemIdentifier instanceof ERCInfoItemIdentifier) {
					ERCInfoItemIdentifier ercInfoItemIdentifier =
						(ERCInfoItemIdentifier)infoItemIdentifier;

					return ercInfoItemIdentifier.getExternalReferenceCode();
				}

				return _getExternalReferenceCode(
					_getInfoItemDetails(httpServletRequest, infoItemReference));
			}

			if (infoItemIdentifier instanceof ClassPKInfoItemIdentifier) {
				ClassPKInfoItemIdentifier classPKInfoItemIdentifier =
					(ClassPKInfoItemIdentifier)infoItemIdentifier;

				return String.valueOf(classPKInfoItemIdentifier.getClassPK());
			}

			return null;
		}

		if (Objects.equals(fieldId, "externalReferenceCode")) {
			return mappingJSONObject.getString("externalReferenceCode");
		}

		return mappingJSONObject.getString("classPK");
	}

	private Set<String> _getUnresolvedContextTokenNames(
		JSONObject apiURLTokenMappingsJSONObject,
		HttpServletRequest httpServletRequest,
		Set<String> unresolvedTokenNames) {

		InfoItemReference infoItemReference =
			(InfoItemReference)httpServletRequest.getAttribute(
				InfoDisplayWebKeys.INFO_ITEM_REFERENCE);

		if (infoItemReference != null) {
			return Collections.emptySet();
		}

		Set<String> unresolvedContextTokenNames = new HashSet<>();

		for (String unresolvedTokenName : unresolvedTokenNames) {
			JSONObject mappingJSONObject =
				apiURLTokenMappingsJSONObject.getJSONObject(
					unresolvedTokenName);

			if ((mappingJSONObject == null) ||
				!Objects.equals(
					mappingJSONObject.getString("mappingMode"), "context") ||
				Validator.isNull(mappingJSONObject.getString("fieldId"))) {

				continue;
			}

			unresolvedContextTokenNames.add(unresolvedTokenName);
		}

		return unresolvedContextTokenNames;
	}

	private boolean _hasManualMapping(
		JSONObject apiURLTokenMappingsJSONObject, String tokenName) {

		if (!apiURLTokenMappingsJSONObject.has(tokenName)) {
			return false;
		}

		JSONObject mappingJSONObject =
			apiURLTokenMappingsJSONObject.getJSONObject(tokenName);

		if (mappingJSONObject == null) {
			return true;
		}

		return !Objects.equals(
			mappingJSONObject.getString("mappingMode"), "autoResolved");
	}

	private boolean _hasTokens(String apiURL) {
		Matcher matcher = _pattern.matcher(apiURL);

		return matcher.find();
	}

	private void _writeAutoResolvedTokenNames(
		Set<String> autoResolvedTokenNames,
		FragmentRendererContext fragmentRendererContext) {

		JSONObject configurationValuesJSONObject =
			_getConfigurationValuesJSONObject(fragmentRendererContext);

		try {
			JSONArray jsonArray = JSONUtil.toJSONArray(
				autoResolvedTokenNames,
				autoResolvedTokenName -> autoResolvedTokenName);

			configurationValuesJSONObject.put(
				"autoResolvedTokenNames", jsonArray.toString());
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Unable to write auto resolved token names", exception);
			}
		}
	}

	private void _writeClassName(
		ObjectDefinition dataSetObjectDefinition,
		FragmentRendererContext fragmentRendererContext) {

		if (dataSetObjectDefinition == null) {
			if (_log.isWarnEnabled()) {
				FragmentEntryLink fragmentEntryLink =
					fragmentRendererContext.getFragmentEntryLink();

				_log.warn(
					"L_DATA_SET object definition was not found for company " +
						fragmentEntryLink.getCompanyId());
			}

			return;
		}

		JSONObject configurationValuesJSONObject =
			_getConfigurationValuesJSONObject(fragmentRendererContext);

		JSONObject jsonObject = configurationValuesJSONObject.getJSONObject(
			"itemSelector");

		if (jsonObject == null) {
			jsonObject = _jsonFactory.createJSONObject();

			configurationValuesJSONObject.put("itemSelector", jsonObject);
		}

		jsonObject.put("className", dataSetObjectDefinition.getClassName());
	}

	private void _writeDestroyPreviousComponentScript(
			String componentId, FragmentEntryLink fragmentEntryLink,
			HttpServletRequest httpServletRequest, PrintWriter printWriter)
		throws IOException {

		ScriptData scriptData = new ScriptData();

		scriptData.append(
			_portal.getPortletId(httpServletRequest),
			StringUtil.replace(
				StringUtil.read(
					getClass(), "dependencies/destroy_previous_component.js"),
				new String[] {"[$COMPONENT_ID$]", "[$FRAGMENT_ENTRY_LINK_ID$]"},
				new String[] {
					HtmlUtil.escapeJS(componentId),
					String.valueOf(fragmentEntryLink.getFragmentEntryLinkId())
				}),
			null, ScriptData.ModulesType.ES6);

		scriptData.writeTo(printWriter);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		FDSFragmentRenderer.class);

	private static final Pattern _pattern = Pattern.compile("\\{(.*?)\\}");

	@Reference
	private ObjectDefinitionLocalService _dataSetObjectDefinitionLocalService;

	@Reference
	private ObjectEntryManagerRegistry _dataSetObjectEntryManagerRegistry;

	@Reference
	private FDSRenderer _fdsRenderer;

	@Reference
	private FragmentEntryConfigurationParser _fragmentEntryConfigurationParser;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private Language _language;

	@Reference
	private Portal _portal;

	@Reference
	private ReactRenderer _reactRenderer;

}