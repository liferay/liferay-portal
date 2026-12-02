/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.configuration.admin.web.internal.display.context;

import com.liferay.configuration.admin.util.ConfigurationPidUtil;
import com.liferay.configuration.admin.web.internal.constants.ConfigurationAdminWebKeys;
import com.liferay.configuration.admin.web.internal.model.ConfigurationModel;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItem;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItemListBuilder;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.portlet.url.builder.ResourceURLBuilder;

import jakarta.portlet.PortletURL;
import jakarta.portlet.RenderResponse;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
 * @author Evan Thibodeau
 */
public class EditConfigurationDisplayContext {

	public EditConfigurationDisplayContext(
		HttpServletRequest httpServletRequest, RenderResponse renderResponse) {

		_httpServletRequest = httpServletRequest;
		_renderResponse = renderResponse;

		_configurationModel =
			(ConfigurationModel)httpServletRequest.getAttribute(
				ConfigurationAdminWebKeys.CONFIGURATION_MODEL);
	}

	public List<DropdownItem> getDropdownItems() throws Exception {
		return DropdownItemListBuilder.add(
			dropdownItem -> {
				dropdownItem.putData("action", "delete");

				PortletURL portletURL = PortletURLBuilder.createRenderURL(
					_renderResponse
				).setParameter(
					"factoryPid", _configurationModel.getFactoryPid()
				).buildPortletURL();

				if (_configurationModel.isFactory()) {
					portletURL.setParameter(
						"mvcRenderCommandName",
						"/configuration_admin/view_factory_instances");
				}
				else {
					portletURL.setParameter(
						"mvcRenderCommandName",
						"/configuration_admin/edit_configuration");
					portletURL.setParameter(
						"pid",
						ConfigurationPidUtil.getRawPid(
							_configurationModel.getID()));
				}

				dropdownItem.putData(
					"deleteConfigActionURL",
					PortletURLBuilder.createActionURL(
						_renderResponse
					).setActionName(
						"/configuration_admin/delete_configuration"
					).setRedirect(
						portletURL
					).setParameter(
						"factoryPid", _configurationModel.getFactoryPid()
					).setParameter(
						"pid", _configurationModel.getID()
					).buildString());

				String label = LanguageUtil.get(
					_httpServletRequest, "reset-default-values");

				if (_configurationModel.isFactory()) {
					label = LanguageUtil.get(_httpServletRequest, "delete");
				}

				dropdownItem.setLabel(label);
			}
		).add(
			dropdownItem -> {
				dropdownItem.setHref(
					ResourceURLBuilder.createResourceURL(
						_renderResponse
					).setParameter(
						"factoryPid", _configurationModel.getFactoryPid()
					).setParameter(
						"pid", _configurationModel.getID()
					).setResourceID(
						"/configuration_admin/export_configuration"
					).buildString());
				dropdownItem.setLabel(
					LanguageUtil.get(_httpServletRequest, "export"));
			}
		).build();
	}

	private final ConfigurationModel _configurationModel;
	private final HttpServletRequest _httpServletRequest;
	private final RenderResponse _renderResponse;

}