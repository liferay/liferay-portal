/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.renderer;

import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererContext;
import com.liferay.fragment.util.configuration.FragmentEntryConfigurationParser;
import com.liferay.frontend.taglib.react.servlet.taglib.ComponentTag;
import com.liferay.map.util.MapProviderHelperUtil;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PrefsPropsUtil;
import com.liferay.portal.kernel.util.ResourceBundleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.security.key.secret.SecretResolver;
import com.liferay.taglib.servlet.PageContextFactoryUtil;

import jakarta.portlet.PortletPreferences;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.PrintWriter;
import java.io.Serializable;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Sandro Chinea
 */
@Component(service = FragmentRenderer.class)
public class LocationMapFragmentRenderer implements FragmentRenderer {

	@Override
	public String getCollectionKey() {
		return "BASIC_COMPONENT";
	}

	@Override
	public JSONObject getConfigurationJSONObject(
		FragmentRendererContext fragmentRendererContext) {

		try {
			ResourceBundle resourceBundle = ResourceBundleUtil.getBundle(
				"content.Language", LocaleUtil.getMostRelevantLocale(),
				getClass());

			String json = StringUtil.read(
				getClass(),
				"/com/liferay/fragment/internal/renderer/dependencies" +
					"/location_map_configuration.json");

			return _fragmentEntryConfigurationParser.translateConfiguration(
				_jsonFactory.createJSONObject(json), resourceBundle);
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
		return "globe-pin";
	}

	@Override
	public String getKey() {
		return "location-map";
	}

	@Override
	public String getLabel(Locale locale) {
		return _language.get(locale, "location-map");
	}

	@Override
	public boolean hasViewPermission(
		FragmentRendererContext fragmentRendererContext,
		HttpServletRequest httpServletRequest) {

		return FeatureFlagManagerUtil.isEnabled(
			PortalUtil.getCompanyId(httpServletRequest), "LPD-70668");
	}

	@Override
	public boolean isSelectable(HttpServletRequest httpServletRequest) {
		return FeatureFlagManagerUtil.isEnabled(
			PortalUtil.getCompanyId(httpServletRequest), "LPD-70668");
	}

	@Override
	public void render(
		FragmentRendererContext fragmentRendererContext,
		HttpServletRequest httpServletRequest,
		HttpServletResponse httpServletResponse) {

		if (!FeatureFlagManagerUtil.isEnabled(
				PortalUtil.getCompanyId(httpServletRequest), "LPD-70668")) {

			return;
		}

		try {
			JSONObject configurationJSONObject = getConfigurationJSONObject(
				fragmentRendererContext);

			FragmentEntryLink fragmentEntryLink =
				fragmentRendererContext.getFragmentEntryLink();

			JSONObject editableValuesJSONObject =
				fragmentEntryLink.getEditableValuesJSONObject();

			JSONObject configurationValuesJSONObject =
				_fragmentEntryConfigurationParser.getConfigurationJSONObject(
					configurationJSONObject, editableValuesJSONObject,
					fragmentRendererContext.getLocale());

			Map<String, Object> contextObjects =
				_fragmentEntryConfigurationParser.getContextObjects(
					configurationValuesJSONObject, configurationJSONObject,
					editableValuesJSONObject,
					fragmentRendererContext.getContextInfoItem(),
					fragmentRendererContext.getContextInfoItemReference(),
					fragmentRendererContext.getSegmentsEntryIds());

			Object itemObject = contextObjects.get("itemObject");

			if (!(itemObject instanceof ObjectEntry)) {
				if (fragmentRendererContext.isEditMode()) {
					FragmentRendererUtil.printPortletMessageInfo(
						httpServletRequest, httpServletResponse,
						"select-entry");
				}

				return;
			}

			ObjectEntry objectEntry = (ObjectEntry)itemObject;

			if (!_objectEntryService.hasModelResourcePermission(
					objectEntry, ActionKeys.VIEW)) {

				if (fragmentRendererContext.isEditMode()) {
					FragmentRendererUtil.printRestrictedContentMessage(
						httpServletRequest, httpServletResponse);
				}

				return;
			}

			Map<String, Object> locationMap = _getLocationMap(
				configurationValuesJSONObject.getString("fieldName"),
				fragmentRendererContext.getLocale(), objectEntry);

			if (locationMap == null) {
				if (fragmentRendererContext.isEditMode()) {
					FragmentRendererUtil.printPortletMessageInfo(
						httpServletRequest, httpServletResponse,
						"the-selected-field-does-not-have-a-valid-location.-" +
							"add-a-valid-location-or-choose-a-different-" +
								"field-to-display-the-map");
				}

				return;
			}

			ThemeDisplay themeDisplay =
				(ThemeDisplay)httpServletRequest.getAttribute(
					WebKeys.THEME_DISPLAY);

			String mapProviderKey = GetterUtil.getString(
				MapProviderHelperUtil.getMapProviderKey(
					_groupLocalService, themeDisplay.getCompanyId(),
					themeDisplay.getScopeGroupId()),
				"OpenStreetMap");

			PrintWriter printWriter = httpServletResponse.getWriter();

			printWriter.write(
				"<div class=\"h-100\"><span aria-hidden=\"true\" ");
			printWriter.write("class=\"loading-animation\"></span>");

			ComponentTag componentTag = new ComponentTag();

			componentTag.setModule("{LocationMap} from fragment-impl/api");
			componentTag.setPageContext(
				PageContextFactoryUtil.create(
					httpServletRequest, httpServletResponse));
			componentTag.setProps(
				HashMapBuilder.<String, Object>put(
					"displayAddress",
					configurationValuesJSONObject.getBoolean("displayAddress")
				).put(
					"editMode", fragmentRendererContext.isEditMode()
				).put(
					"googleMapsAPIKey",
					() -> {
						if (!Objects.equals(mapProviderKey, "GoogleMaps")) {
							return null;
						}

						return _getGoogleMapsAPIKey(
							themeDisplay.getCompanyId(),
							themeDisplay.getScopeGroupId());
					}
				).put(
					"id",
					fragmentRendererContext.getFragmentElementId() +
						"-location-map"
				).put(
					"mapProviderKey", mapProviderKey
				).put(
					"popover",
					_getPopover(
						configurationValuesJSONObject, fragmentRendererContext)
				).put(
					"title",
					objectEntry.getTitleValue(themeDisplay.getLanguageId())
				).put(
					"value", locationMap
				).build());
			componentTag.setServletContext(_servletContext);

			componentTag.doStartTag();

			componentTag.doEndTag();

			printWriter.write("</div>");
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}
		}
	}

	private String _getGoogleMapsAPIKey(long companyId, long groupId) {
		PortletPreferences companyPortletPreferences =
			PrefsPropsUtil.getPreferences(companyId);

		String googleMapsAPIKey = companyPortletPreferences.getValue(
			"googleMapsAPIKey", null);

		Group group = _groupLocalService.fetchGroup(groupId);

		if ((group != null) && !group.isControlPanel()) {
			googleMapsAPIKey = GetterUtil.getString(
				group.getTypeSettingsProperty("googleMapsAPIKey"),
				googleMapsAPIKey);
		}

		return _secretResolver.resolve(companyId, googleMapsAPIKey);
	}

	private Map<String, Object> _getLocationMap(
		String fieldName, Locale locale, ObjectEntry objectEntry) {

		Map<String, Serializable> values = objectEntry.getValues();

		String objectFieldName = _getObjectFieldName(fieldName, objectEntry);

		Object value = values.get(objectFieldName);

		Object i18nValue = values.get(objectFieldName + "_i18n");

		if (i18nValue instanceof Map) {
			Map<String, Object> i18nValueMap = (Map<String, Object>)i18nValue;

			Object localizedValue = i18nValueMap.get(
				LocaleUtil.toLanguageId(locale));

			if ((localizedValue instanceof Map) &&
				Validator.isNotNull(
					MapUtil.getString(
						(Map<String, Object>)localizedValue, "address"))) {

				value = localizedValue;
			}
		}

		if (!(value instanceof Map)) {
			return null;
		}

		Map<String, Object> valueMap = (Map<String, Object>)value;

		String address = MapUtil.getString(valueMap, "address");

		if (Validator.isNull(address)) {
			return null;
		}

		return HashMapBuilder.<String, Object>put(
			"address", address
		).put(
			"coordinates",
			HashMapBuilder.<String, Object>put(
				"latitude", MapUtil.getDouble(valueMap, "latitude")
			).put(
				"longitude", MapUtil.getDouble(valueMap, "longitude")
			).build()
		).build();
	}

	private String _getObjectFieldName(
		String fieldName, ObjectEntry objectEntry) {

		String objectFieldName = null;

		for (ObjectField objectField :
				_objectFieldLocalService.getObjectFields(
					objectEntry.getObjectDefinitionId())) {

			if (!objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_LOCATION)) {

				continue;
			}

			if (Objects.equals(objectField.getName(), fieldName)) {
				return fieldName;
			}

			if (objectFieldName != null) {
				continue;
			}

			objectFieldName = objectField.getName();
		}

		return objectFieldName;
	}

	private String _getPopover(
		JSONObject configurationValuesJSONObject,
		FragmentRendererContext fragmentRendererContext) {

		if (fragmentRendererContext.isEditMode()) {
			if (configurationValuesJSONObject.getBoolean(
					"keepPopoverOpenInEditMode")) {

				return "always";
			}

			return "click";
		}

		if (configurationValuesJSONObject.getBoolean("displayPopoverOnHover")) {
			return "hover";
		}

		return "click";
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LocationMapFragmentRenderer.class);

	@Reference
	private FragmentEntryConfigurationParser _fragmentEntryConfigurationParser;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private Language _language;

	@Reference
	private ObjectEntryService _objectEntryService;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

	@Reference
	private SecretResolver _secretResolver;

	@Reference(target = "(osgi.web.symbolicname=com.liferay.fragment.impl)")
	private ServletContext _servletContext;

}