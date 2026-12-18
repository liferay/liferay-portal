/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.fragment.renderer;

import com.liferay.depot.constants.DepotConstants;
import com.liferay.fragment.constants.FragmentEntryLinkConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererContext;
import com.liferay.fragment.util.configuration.FragmentConfigurationField;
import com.liferay.fragment.util.configuration.FragmentEntryConfigurationParser;
import com.liferay.frontend.taglib.react.servlet.taglib.ComponentTag;
import com.liferay.headless.asset.library.resource.v1_0.AssetLibraryResource;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ResourceBundleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.site.cms.site.initializer.internal.display.context.CMSSidebarDisplayContext;
import com.liferay.site.cms.site.initializer.internal.util.CMSSidebarUtil;
import com.liferay.taglib.servlet.PageContextFactoryUtil;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mario Leandro
 */
@Component(service = FragmentRenderer.class)
public class CMSSidebarFragmentRenderer extends BaseSectionFragmentRenderer {

	@Override
	public String getCollectionKey() {
		return "sections";
	}

	@Override
	public JSONObject getConfigurationJSONObject(
		FragmentRendererContext fragmentRendererContext) {

		try {
			JSONObject jsonObject = _jsonFactory.createJSONObject(
				StringUtil.read(
					getClass(), "dependencies/cms_sidebar_configuration.json"));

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
		return "product-menu-open";
	}

	@Override
	public String getLabel(Locale locale) {
		return _language.get(locale, "product-menu");
	}

	@Override
	public boolean isSelectable(HttpServletRequest httpServletRequest) {
		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		Group group = themeDisplay.getScopeGroup();

		if (!group.isCMS()) {
			return false;
		}

		return FeatureFlagManagerUtil.isEnabled(
			themeDisplay.getCompanyId(), "LPD-88120");
	}

	@Override
	public void render(
			FragmentRendererContext fragmentRendererContext,
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws IOException {

		boolean preview = Objects.equals(
			fragmentRendererContext.getMode(), FragmentEntryLinkConstants.EDIT);

		if (fragmentRendererContext.isDisablePortletRender() ||
			(!preview && !CMSSidebarUtil.isViewMode(httpServletRequest)) ||
			!CMSSidebarUtil.isUnifiedSidebarLayout(httpServletRequest)) {

			return;
		}

		Map<String, Object> configurationValuesMap = _getConfigurationValuesMap(
			fragmentRendererContext);

		CMSSidebarDisplayContext cmsSidebarDisplayContext =
			new CMSSidebarDisplayContext(
				_assetLibraryResourceFactory, httpServletRequest, _jsonFactory,
				_portletResourcePermission, preview,
				GetterUtil.getString(
					configurationValuesMap.get("primaryNavigation")),
				GetterUtil.getString(
					configurationValuesMap.get("secondaryNavigation")),
				GetterUtil.getBoolean(configurationValuesMap.get("showBanner")),
				GetterUtil.getBoolean(
					configurationValuesMap.get("showSpaces")));

		PrintWriter printWriter = httpServletResponse.getWriter();

		printWriter.write(
			"<div class=\"cadmin cms-sidebar-container d-print-none\">");

		if (!preview) {
			ThemeDisplay themeDisplay =
				(ThemeDisplay)httpServletRequest.getAttribute(
					WebKeys.THEME_DISPLAY);

			String state = "closed";
			String symbol = "product-menu-closed";

			if (cmsSidebarDisplayContext.isVisible()) {
				printWriter.write(
					StringBundler.concat(
						"<div class=\"c-slideout c-slideout-fixed ",
						"c-slideout-height-full c-slideout-push ",
						"c-slideout-shown c-slideout-start ",
						"cms-sidebar-skeleton\"><section class=\"",
						"c-slideout-show sidebar sidebar-light skeleton\">",
						"<svg class=\"cms-sidebar-skeleton-image\"><use ",
						"href=\"", themeDisplay.getPathThemeImages(),
						"/skeletons/homes_side_navigation.svg",
						"#homes-side-navigation\" /></svg></section></div>"));

				state = "pinned";
				symbol = "product-menu-open";
			}

			printWriter.write(
				StringBundler.concat(
					"<div aria-hidden=\"true\" class=\"",
					"unified-sidebar-toggler ",
					"unified-sidebar-toggler-placeholder\" data-state=\"",
					state, "\"><svg class=\"lexicon-icon lexicon-icon-", symbol,
					"\" role=\"presentation\"><use href=\"",
					themeDisplay.getPathThemeSpritemap(), "#", symbol,
					"\" /></svg></div>"));
		}

		try {
			ComponentTag componentTag = new ComponentTag();

			componentTag.setModule(
				"{CMSSidebar} from site-cms-site-initializer");
			componentTag.setPageContext(
				PageContextFactoryUtil.create(
					httpServletRequest, httpServletResponse));
			componentTag.setProps(cmsSidebarDisplayContext.getProps());
			componentTag.setServletContext(_servletContext);

			componentTag.doStartTag();

			componentTag.doEndTag();
		}
		catch (IOException | RuntimeException exception) {
			throw exception;
		}
		catch (Exception exception) {
			throw new IOException(exception);
		}

		printWriter.write("</div>");
	}

	private Map<String, Object> _getConfigurationValuesMap(
		FragmentRendererContext fragmentRendererContext) {

		Map<String, Object> configurationValuesMap = new HashMap<>();

		FragmentEntryLink fragmentEntryLink =
			fragmentRendererContext.getFragmentEntryLink();

		for (FragmentConfigurationField fragmentConfigurationField :
				_fragmentEntryConfigurationParser.
					getFragmentConfigurationFields(
						getConfigurationJSONObject(fragmentRendererContext))) {

			configurationValuesMap.put(
				fragmentConfigurationField.getName(),
				_fragmentEntryConfigurationParser.getFieldValue(
					fragmentEntryLink.getEditableValuesJSONObject(),
					fragmentConfigurationField,
					fragmentRendererContext.getLocale()));
		}

		return configurationValuesMap;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CMSSidebarFragmentRenderer.class);

	@Reference
	private AssetLibraryResource.Factory _assetLibraryResourceFactory;

	@Reference
	private FragmentEntryConfigurationParser _fragmentEntryConfigurationParser;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private Language _language;

	@Reference(target = "(resource.name=" + DepotConstants.RESOURCE_NAME + ")")
	private PortletResourcePermission _portletResourcePermission;

	@Reference(
		target = "(osgi.web.symbolicname=com.liferay.site.cms.site.initializer)"
	)
	private ServletContext _servletContext;

}