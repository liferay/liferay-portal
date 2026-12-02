/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.auth;

import com.liferay.osgi.service.tracker.collections.map.ServiceReferenceMapper;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.portlet.LiferayPortletURL;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCRenderCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.security.auth.BaseAuthTokenWhitelist;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.PortletRequest;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author Tomas Polesovsky
 */
public class MVCPortletAuthTokenWhitelist extends BaseAuthTokenWhitelist {

	public MVCPortletAuthTokenWhitelist() {
		_portletCSRFWhitelist = _openWhitelist(
			MVCActionCommand.class, "auth.token.ignore.mvc.action");
		_portletInvocationWhitelistAction = _openWhitelist(
			MVCActionCommand.class,
			"portlet.add.default.resource.check.whitelist.mvc.action");
		_portletInvocationWhitelistRender = _openWhitelist(
			MVCRenderCommand.class,
			"portlet.add.default.resource.check.whitelist.mvc.action");
		_portletInvocationWhitelistResource = _openWhitelist(
			MVCResourceCommand.class,
			"portlet.add.default.resource.check.whitelist.mvc.action");
	}

	@Override
	public boolean isPortletCSRFWhitelisted(
		HttpServletRequest httpServletRequest, Portlet portlet) {

		String portletId = portlet.getPortletId();

		String[] mvcActionCommandNames = getMVCActionCommandNames(
			httpServletRequest, portletId);

		return _containsAll(
			portletId, _portletCSRFWhitelist, mvcActionCommandNames);
	}

	@Override
	public boolean isPortletInvocationWhitelisted(
		HttpServletRequest httpServletRequest, Portlet portlet) {

		String portletId = portlet.getPortletId();

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		if (themeDisplay.isLifecycleAction()) {
			String[] mvcActionCommandNames = getMVCActionCommandNames(
				httpServletRequest, portletId);

			return _containsAll(
				portletId, _portletInvocationWhitelistAction,
				mvcActionCommandNames);
		}
		else if (themeDisplay.isLifecycleRender()) {
			String namespace = PortalUtil.getPortletNamespace(portletId);

			String mvcRenderCommandName = httpServletRequest.getParameter(
				namespace.concat("mvcRenderCommandName"));

			return _contains(
				portletId, _portletInvocationWhitelistRender,
				mvcRenderCommandName);
		}
		else if (themeDisplay.isLifecycleResource()) {
			String ppid = httpServletRequest.getParameter("p_p_id");

			if (!portletId.equals(ppid)) {
				return false;
			}

			String mvcResourceCommandName = httpServletRequest.getParameter(
				"p_p_resource_id");

			return _contains(
				portletId, _portletInvocationWhitelistResource,
				mvcResourceCommandName);
		}

		return false;
	}

	@Override
	public boolean isPortletURLCSRFWhitelisted(
		LiferayPortletURL liferayPortletURL) {

		return _containsAll(
			liferayPortletURL.getPortletId(), _portletCSRFWhitelist,
			getMVCActionCommandNames(liferayPortletURL));
	}

	@Override
	public boolean isPortletURLPortletInvocationWhitelisted(
		LiferayPortletURL liferayPortletURL) {

		String portletId = liferayPortletURL.getPortletId();

		String lifecycle = liferayPortletURL.getLifecycle();

		if (lifecycle.equals(PortletRequest.ACTION_PHASE)) {
			return _containsAll(
				portletId, _portletInvocationWhitelistAction,
				getMVCActionCommandNames(liferayPortletURL));
		}
		else if (lifecycle.equals(PortletRequest.RENDER_PHASE)) {
			String mvcRenderCommandName = liferayPortletURL.getParameter(
				"mvcRenderCommandName");

			return _contains(
				portletId, _portletInvocationWhitelistRender,
				mvcRenderCommandName);
		}
		else if (lifecycle.equals(PortletRequest.RESOURCE_PHASE)) {
			String mvcResourceCommandName = liferayPortletURL.getResourceID();

			return _contains(
				portletId, _portletInvocationWhitelistResource,
				mvcResourceCommandName);
		}

		return false;
	}

	protected String[] getMVCActionCommandNames(
		HttpServletRequest httpServletRequest, String portletId) {

		String namespace = PortalUtil.getPortletNamespace(portletId);

		return httpServletRequest.getParameterValues(
			namespace.concat(ActionRequest.ACTION_NAME));
	}

	protected String[] getMVCActionCommandNames(
		LiferayPortletURL liferayPortletURL) {

		Map<String, String[]> parameterMap =
			liferayPortletURL.getParameterMap();

		return parameterMap.get(ActionRequest.ACTION_NAME);
	}

	protected String getWhitelistValue(
		String portletName, String whitelistAction) {

		return StringBundler.concat(
			portletName, StringPool.POUND, whitelistAction);
	}

	private boolean _contains(
		String portletId, Set<String> whitelist, String item) {

		if (Validator.isBlank(item)) {
			return false;
		}

		String rootPortletId = PortletIdCodec.decodePortletName(portletId);

		return whitelist.contains(getWhitelistValue(rootPortletId, item));
	}

	private boolean _containsAll(
		String portletId, Set<String> whitelist, String[] items) {

		if (ArrayUtil.isEmpty(items)) {
			return false;
		}

		String rootPortletId = PortletIdCodec.decodePortletName(portletId);

		for (String action : items) {
			if (!whitelist.contains(getWhitelistValue(rootPortletId, action))) {
				return false;
			}
		}

		return true;
	}

	private Set<String> _openWhitelist(
		Class<?> serviceClass, String whitelistName) {

		return openWhitelist(
			StringBundler.concat(
				"(&(&(", whitelistName, "=*)(jakarta.portlet.name=*))",
				"(objectClass=", serviceClass.getName(), "))"),
			_serviceReferenceMapper);
	}

	private final Set<String> _portletCSRFWhitelist;
	private final Set<String> _portletInvocationWhitelistAction;
	private final Set<String> _portletInvocationWhitelistRender;
	private final Set<String> _portletInvocationWhitelistResource;

	private final ServiceReferenceMapper<String, Object>
		_serviceReferenceMapper = (serviceReference, emitter) -> {
			List<String> portletNames = StringUtil.asList(
				serviceReference.getProperty("jakarta.portlet.name"));
			List<String> whitelistActions = StringUtil.asList(
				serviceReference.getProperty("mvc.command.name"));

			for (String portletName : portletNames) {
				for (String whitelistAction : whitelistActions) {
					emitter.emit(
						getWhitelistValue(portletName, whitelistAction));
				}
			}
		};

}