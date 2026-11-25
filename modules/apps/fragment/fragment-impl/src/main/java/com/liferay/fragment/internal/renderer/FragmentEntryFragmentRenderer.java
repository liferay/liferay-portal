/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.renderer;

import com.liferay.fragment.cache.FragmentEntryLinkCache;
import com.liferay.fragment.configuration.FragmentCacheConfiguration;
import com.liferay.fragment.configuration.FragmentJavaScriptConfiguration;
import com.liferay.fragment.contributor.FragmentCollectionContributorRegistry;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.entry.processor.helper.FragmentEntryProcessorHelper;
import com.liferay.fragment.helper.FragmentEntryLinkHelper;
import com.liferay.fragment.input.template.parser.FragmentEntryInputTemplateNodeContextHelper;
import com.liferay.fragment.input.template.parser.InputTemplateNode;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.processor.DefaultFragmentEntryProcessorContext;
import com.liferay.fragment.processor.FragmentEntryProcessorRegistry;
import com.liferay.fragment.processor.PortletRegistry;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererContext;
import com.liferay.fragment.renderer.constants.FragmentRendererConstants;
import com.liferay.fragment.util.configuration.FragmentEntryConfigurationParser;
import com.liferay.petra.io.unsync.UnsyncStringWriter;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.cache.PortalCache;
import com.liferay.portal.kernel.cache.PortalCacheHelperUtil;
import com.liferay.portal.kernel.cache.PortalCacheManagerNames;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.content.security.policy.ContentSecurityPolicyNonceProviderUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONException;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.launch.LaunchSetThreadLocal;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.module.configuration.ConfigurationException;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.servlet.PipingServletResponse;
import com.liferay.portal.kernel.servlet.taglib.util.OutputData;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.ScopeUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

import java.util.AbstractMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Jorge Ferrer
 * @author Pablo Molina
 */
@Component(service = FragmentRenderer.class)
public class FragmentEntryFragmentRenderer implements FragmentRenderer {

	@Override
	public String getCollectionKey() {
		return StringPool.BLANK;
	}

	@Override
	public JSONObject getConfigurationJSONObject(
		FragmentRendererContext fragmentRendererContext) {

		FragmentEntryLink fragmentEntryLink =
			fragmentRendererContext.getFragmentEntryLink();

		return fragmentEntryLink.getConfigurationJSONObject(true);
	}

	@Override
	public String getKey() {
		return FragmentRendererConstants.FRAGMENT_RENDERER_KEY_FRAGMENT_ENTRY;
	}

	@Override
	public boolean isSelectable(HttpServletRequest httpServletRequest) {
		return false;
	}

	@Override
	public void render(
			FragmentRendererContext fragmentRendererContext,
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws IOException {

		try {
			PrintWriter printWriter = httpServletResponse.getWriter();

			printWriter.write(
				_renderFragmentEntryLink(
					fragmentRendererContext, httpServletRequest,
					httpServletResponse));
		}
		catch (PortalException portalException) {
			throw new IOException(portalException);
		}
	}

	@Activate
	protected void activate() {
		_configurationPortalCache = PortalCacheHelperUtil.getPortalCache(
			PortalCacheManagerNames.SINGLE_VM,
			FragmentEntryFragmentRenderer.class.getName());
	}

	@Deactivate
	protected void deactivate() {
		PortalCacheHelperUtil.removePortalCache(
			PortalCacheManagerNames.SINGLE_VM,
			FragmentEntryFragmentRenderer.class.getName());
	}

	private FragmentEntryLink _getFragmentEntryLink(
		FragmentRendererContext fragmentRendererContext) {

		FragmentEntryLink fragmentEntryLink =
			fragmentRendererContext.getFragmentEntryLink();

		FragmentEntry fragmentEntry =
			_fragmentCollectionContributorRegistry.getFragmentEntry(
				fragmentEntryLink.getRendererKey());

		if (fragmentEntry != null) {
			fragmentEntryLink.setCss(fragmentEntry.getCss());
			fragmentEntryLink.setHtml(fragmentEntry.getHtml());
			fragmentEntryLink.setJs(fragmentEntry.getJs());

			if (!Objects.equals(
					fragmentEntryLink.getConfiguration(),
					fragmentEntry.getConfiguration())) {

				fragmentEntryLink.setConfiguration(
					fragmentEntry.getConfiguration());
			}

			fragmentEntryLink.setType(fragmentEntry.getType());
		}

		return fragmentEntryLink;
	}

	private boolean _hasMappedImageWithAltFieldId(
		FragmentEntryLink fragmentEntryLink) {

		JSONObject editableValuesJSONObject =
			fragmentEntryLink.getEditableValuesJSONObject();

		JSONObject editableFragmentEntryProcessorJSONObject =
			editableValuesJSONObject.getJSONObject(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR);

		if (editableFragmentEntryProcessorJSONObject == null) {
			return false;
		}

		for (String key : editableFragmentEntryProcessorJSONObject.keySet()) {
			JSONObject editableValueJSONObject =
				editableFragmentEntryProcessorJSONObject.getJSONObject(key);

			if (editableValueJSONObject == null) {
				continue;
			}

			JSONObject configJSONObject = editableValueJSONObject.getJSONObject(
				"config");

			if ((configJSONObject != null) &&
				Validator.isNotNull(configJSONObject.getString("altFieldId")) &&
				_fragmentEntryProcessorHelper.isMapped(
					editableValueJSONObject)) {

				return true;
			}
		}

		return false;
	}

	private boolean _isCacheable(
		FragmentEntryLink fragmentEntryLink,
		FragmentRendererContext fragmentRendererContext) {

		if (!CTCollectionThreadLocal.isProductionMode() ||
			fragmentEntryLink.isTypeInput() ||
			!fragmentRendererContext.isViewMode() ||
			(fragmentRendererContext.getPreviewClassPK() > 0) ||
			!fragmentRendererContext.isUseCachedContent() ||
			(LaunchSetThreadLocal.getLaunchSetId() > 0) ||
			_hasMappedImageWithAltFieldId(fragmentEntryLink)) {

			return false;
		}

		if (fragmentEntryLink.getPlid() > 0) {
			Layout layout = _layoutLocalService.fetchLayout(
				fragmentEntryLink.getPlid());

			if (layout.isDraftLayout() || layout.isTypeAssetDisplay()) {
				return false;
			}
		}

		if (Validator.isNotNull(fragmentEntryLink.getRendererKey())) {
			FragmentEntry fragmentEntry =
				_fragmentCollectionContributorRegistry.getFragmentEntry(
					fragmentEntryLink.getRendererKey());

			if (fragmentEntry == null) {
				return false;
			}
		}

		FragmentEntry fragmentEntry = fragmentEntryLink.fetchFragmentEntry();

		if (fragmentEntry == null) {
			return fragmentEntryLink.isCacheable();
		}

		return fragmentEntry.isCacheable();
	}

	private boolean _isFragmentCacheHostAllowed(long companyId, String host)
		throws PortalException {

		FragmentCacheConfiguration fragmentCacheConfiguration =
			_configurationProvider.getCompanyConfiguration(
				FragmentCacheConfiguration.class, companyId);

		String[] fragmentCacheHostsAllowed =
			fragmentCacheConfiguration.fragmentCacheHostsAllowed();

		if (ArrayUtil.isEmpty(fragmentCacheHostsAllowed) ||
			ArrayUtil.contains(fragmentCacheHostsAllowed, host, true)) {

			return true;
		}

		return false;
	}

	private boolean _isJavaScriptModuleEnabled(
		HttpServletRequest httpServletRequest) {

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		try {
			FragmentJavaScriptConfiguration fragmentJavaScriptConfiguration =
				_configurationProvider.getCompanyConfiguration(
					FragmentJavaScriptConfiguration.class,
					themeDisplay.getCompanyId());

			return fragmentJavaScriptConfiguration.javaScriptModuleEnabled();
		}
		catch (ConfigurationException configurationException) {
			_log.error(configurationException);

			return true;
		}
	}

	private String _renderFragmentEntry(
		String configuration, String css,
		FragmentRendererContext fragmentRendererContext, String html,
		HttpServletRequest httpServletRequest,
		InputTemplateNode inputTemplateNode, String nonce) {

		StringBundler sb = new StringBundler(41);

		sb.append("<div id=\"");

		sb.append(fragmentRendererContext.getFragmentElementId());

		sb.append("\" >");
		sb.append(html);
		sb.append("</div>");

		FragmentEntryLink fragmentEntryLink =
			fragmentRendererContext.getFragmentEntryLink();

		if (Validator.isNotNull(css)) {
			if (fragmentRendererContext.isEditMode() ||
				fragmentRendererContext.isIndexMode()) {

				sb.append("<style ");
				sb.append(nonce);
				sb.append(StringPool.GREATER_THAN);
				sb.append(css);
				sb.append("</style>");
			}
			else {
				Long groupId = ScopeUtil.getItemGroupId(
					fragmentEntryLink.getCompanyId(),
					fragmentEntryLink.getFragmentEntryScopeERC(),
					fragmentEntryLink.getGroupId());

				String outputKey = StringBundler.concat(
					fragmentEntryLink.getFragmentEntryERC(), "_", groupId,
					"_CSS");

				OutputData outputData =
					(OutputData)httpServletRequest.getAttribute(
						WebKeys.OUTPUT_DATA);

				boolean cssLoaded = false;

				if (outputData != null) {
					Set<String> outputKeys = outputData.getOutputKeys();

					cssLoaded = outputKeys.contains(outputKey);

					StringBundler cssSB = outputData.getDataSB(
						outputKey, StringPool.BLANK);

					if (cssSB != null) {
						cssLoaded = Objects.equals(cssSB.toString(), css);
					}
				}
				else {
					outputData = new OutputData();
				}

				if (!cssLoaded) {
					sb.append("<style ");
					sb.append(nonce);
					sb.append(StringPool.GREATER_THAN);
					sb.append(css);
					sb.append("</style>");

					outputData.addOutputKey(outputKey);

					outputData.setDataSB(
						outputKey, StringPool.BLANK, new StringBundler(css));

					httpServletRequest.setAttribute(
						WebKeys.OUTPUT_DATA, outputData);
				}
			}
		}

		if (Validator.isNull(fragmentEntryLink.getJs())) {
			return sb.toString();
		}

		boolean javaScriptModuleEnabled = _isJavaScriptModuleEnabled(
			httpServletRequest);

		if (javaScriptModuleEnabled) {
			sb.append("<script type=\"module\" ");
			sb.append(nonce);
			sb.append(StringPool.GREATER_THAN);
		}
		else {
			sb.append("<script>(function() {");
		}

		sb.append("const configuration = ");
		sb.append(configuration);
		sb.append("; const fragmentElement = document.querySelector('#");
		sb.append(fragmentRendererContext.getFragmentElementId());
		sb.append("'); const fragmentElementId = '");
		sb.append(fragmentRendererContext.getFragmentElementId());
		sb.append("'; const fragmentEntryLinkNamespace = '");
		sb.append(fragmentEntryLink.getNamespace());
		sb.append("'; const fragmentNamespace = '");
		sb.append(fragmentEntryLink.getNamespace());
		sb.append("'");

		if (fragmentEntryLink.isTypeInput()) {
			sb.append("; const input = ");
			sb.append(inputTemplateNode.toJSONObject());
			sb.append("; input.value = Liferay.Util.unescapeHTML(input.value ");
			sb.append("?? ''); Object.keys(input.valueI18n).forEach(");
			sb.append("function(key){ input.valueI18n[key] = Liferay.Util.");
			sb.append("unescapeHTML(input.valueI18n[key] ?? '');}); if ");
			sb.append("(input.attributes.selectedOptionLabel) {");
			sb.append("input.attributes.selectedOptionLabel = Liferay.Util.");
			sb.append("unescapeHTML(input.attributes.selectedOptionLabel);} ");
			sb.append("(input.attributes.options || []).forEach(");
			sb.append("function(option){ option.label = Liferay.Util.");
			sb.append("unescapeHTML(option.label ?? '');})");
		}

		sb.append("; const layoutMode = '");
		sb.append(
			HtmlUtil.escapeJS(
				ParamUtil.getString(
					_portal.getOriginalServletRequest(httpServletRequest),
					"p_l_mode", Constants.VIEW)));
		sb.append("';");
		sb.append(fragmentEntryLink.getJs());

		if (javaScriptModuleEnabled) {
			sb.append(";</script>");
		}
		else {
			sb.append(";}());</script>");
		}

		return sb.toString();
	}

	private String _renderFragmentEntryLink(
			FragmentRendererContext fragmentRendererContext,
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws PortalException {

		boolean cacheable = false;

		FragmentEntryLink fragmentEntryLink = _getFragmentEntryLink(
			fragmentRendererContext);

		boolean fragmentCacheHostAllowed = _isFragmentCacheHostAllowed(
			fragmentEntryLink.getCompanyId(),
			_portal.getForwardedHost(httpServletRequest));

		if (fragmentCacheHostAllowed) {
			cacheable = _isCacheable(
				fragmentEntryLink, fragmentRendererContext);
		}

		String content = StringPool.BLANK;
		String nonce = _NONCE;

		if (cacheable) {
			content = _fragmentEntryLinkCache.getFragmentEntryLinkContent(
				fragmentEntryLink, fragmentRendererContext.getLocale());

			if (Validator.isNotNull(content)) {
				return StringUtil.replace(
					content, _NONCE,
					ContentSecurityPolicyNonceProviderUtil.getNonceAttribute(
						httpServletRequest));
			}
		}
		else {
			nonce = ContentSecurityPolicyNonceProviderUtil.getNonceAttribute(
				httpServletRequest);
		}

		DefaultFragmentEntryProcessorContext
			defaultFragmentEntryProcessorContext =
				new DefaultFragmentEntryProcessorContext(
					fragmentEntryLink.getCompanyId(), httpServletRequest,
					httpServletResponse, fragmentRendererContext.getLocale(),
					fragmentRendererContext.getMode(),
					fragmentEntryLink.getGroupId());

		defaultFragmentEntryProcessorContext.setAttributes(
			fragmentRendererContext.getAttributes());
		defaultFragmentEntryProcessorContext.setContextInfoItem(
			fragmentRendererContext.getContextInfoItem());
		defaultFragmentEntryProcessorContext.setContextInfoItemReference(
			fragmentRendererContext.getContextInfoItemReference());
		defaultFragmentEntryProcessorContext.setDisablePortletRender(
			fragmentRendererContext.isDisablePortletRender());
		defaultFragmentEntryProcessorContext.setFragmentElementId(
			fragmentRendererContext.getFragmentElementId());
		defaultFragmentEntryProcessorContext.setInfoForm(
			fragmentRendererContext.getInfoForm());
		defaultFragmentEntryProcessorContext.setPreviewClassNameId(
			fragmentRendererContext.getPreviewClassNameId());
		defaultFragmentEntryProcessorContext.setPreviewClassPK(
			fragmentRendererContext.getPreviewClassPK());
		defaultFragmentEntryProcessorContext.setPreviewType(
			fragmentRendererContext.getPreviewType());
		defaultFragmentEntryProcessorContext.setPreviewVersion(
			fragmentRendererContext.getPreviewVersion());
		defaultFragmentEntryProcessorContext.setSegmentsEntryIds(
			fragmentRendererContext.getSegmentsEntryIds());

		InputTemplateNode inputTemplateNode = null;

		if (fragmentEntryLink.isTypeInput()) {
			inputTemplateNode =
				_fragmentEntryInputTemplateNodeContextHelper.
					toInputTemplateNode(
						fragmentRendererContext.getAttributes(),
						_fragmentEntryLinkHelper.getFragmentEntryName(
							fragmentEntryLink,
							fragmentRendererContext.getLocale()),
						fragmentEntryLink, httpServletRequest,
						fragmentRendererContext.getInfoForm(),
						fragmentRendererContext.getLocale());

			defaultFragmentEntryProcessorContext.setInputTemplateNode(
				inputTemplateNode);
		}

		String css = StringPool.BLANK;

		if (Validator.isNotNull(fragmentEntryLink.getCss())) {
			css = _fragmentEntryProcessorRegistry.processFragmentEntryLinkCSS(
				fragmentEntryLink, defaultFragmentEntryProcessorContext);
		}

		String html = StringPool.BLANK;

		if (Validator.isNotNull(fragmentEntryLink.getHtml()) ||
			Validator.isNotNull(fragmentEntryLink.getEditableValues())) {

			if (fragmentRendererContext.isEditMode()) {
				html =
					_fragmentEntryProcessorRegistry.
						processFragmentEntryLinkHTML(
							fragmentRendererContext.
								getModifiableEditableValuesJSONObject(),
							fragmentEntryLink,
							defaultFragmentEntryProcessorContext);
			}
			else {
				html =
					_fragmentEntryProcessorRegistry.
						processFragmentEntryLinkHTML(
							fragmentEntryLink,
							defaultFragmentEntryProcessorContext);
			}
		}

		if (defaultFragmentEntryProcessorContext.isEditMode()) {
			html = _writePortletPaths(
				fragmentEntryLink, html, httpServletRequest,
				httpServletResponse);
		}

		content = _renderFragmentEntry(
			_toConfiguration(
				fragmentCacheHostAllowed, fragmentEntryLink,
				fragmentRendererContext),
			css, fragmentRendererContext, html, httpServletRequest,
			inputTemplateNode, nonce);

		if (!cacheable) {
			return content;
		}

		_fragmentEntryLinkCache.putFragmentEntryLinkContent(
			content, fragmentEntryLink, fragmentRendererContext.getLocale());

		return StringUtil.replace(
			content, _NONCE,
			ContentSecurityPolicyNonceProviderUtil.getNonceAttribute(
				httpServletRequest));
	}

	private String _toConfiguration(
			boolean fragmentCacheHostAllowed,
			FragmentEntryLink fragmentEntryLink,
			FragmentRendererContext fragmentRendererContext)
		throws JSONException {

		String configuration = fragmentEntryLink.getConfiguration();

		if (Validator.isNull(configuration)) {
			return "{}";
		}

		String key = null;

		if (fragmentCacheHostAllowed) {
			key = String.valueOf(fragmentEntryLink.getFragmentEntryLinkId());

			if (configuration.contains("localizable")) {
				key = key.concat(StringPool.POUND);
				key = key.concat(
					LocaleUtil.toLanguageId(
						fragmentRendererContext.getLocale()));
			}

			Map.Entry<Long, String> entry = _configurationPortalCache.get(key);

			if ((entry != null) &&
				(entry.getKey() == fragmentEntryLink.getMvccVersion())) {

				return entry.getValue();
			}
		}

		String configurationJSON = String.valueOf(
			_fragmentEntryConfigurationParser.getConfigurationJSONObject(
				fragmentEntryLink.getConfigurationJSONObject(),
				fragmentEntryLink.getEditableValuesJSONObject(),
				fragmentRendererContext.getLocale()));

		if (fragmentCacheHostAllowed) {
			_configurationPortalCache.put(
				key,
				new AbstractMap.SimpleImmutableEntry<>(
					fragmentEntryLink.getMvccVersion(), configurationJSON));
		}

		return configurationJSON;
	}

	private String _writePortletPaths(
			FragmentEntryLink fragmentEntryLink, String html,
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws PortalException {

		UnsyncStringWriter unsyncStringWriter = new UnsyncStringWriter();

		_portletRegistry.writePortletPaths(
			fragmentEntryLink, httpServletRequest,
			new PipingServletResponse(httpServletResponse, unsyncStringWriter));

		unsyncStringWriter.append(html);

		return unsyncStringWriter.toString();
	}

	private static final String _NONCE = "data-lfr-nonce";

	private static final Log _log = LogFactoryUtil.getLog(
		FragmentEntryFragmentRenderer.class);

	private PortalCache<String, Map.Entry<Long, String>>
		_configurationPortalCache;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private FragmentCollectionContributorRegistry
		_fragmentCollectionContributorRegistry;

	@Reference
	private FragmentEntryConfigurationParser _fragmentEntryConfigurationParser;

	@Reference
	private FragmentEntryInputTemplateNodeContextHelper
		_fragmentEntryInputTemplateNodeContextHelper;

	@Reference
	private FragmentEntryLinkCache _fragmentEntryLinkCache;

	@Reference
	private FragmentEntryLinkHelper _fragmentEntryLinkHelper;

	@Reference
	private FragmentEntryProcessorHelper _fragmentEntryProcessorHelper;

	@Reference
	private FragmentEntryProcessorRegistry _fragmentEntryProcessorRegistry;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private Portal _portal;

	@Reference
	private PortletRegistry _portletRegistry;

}