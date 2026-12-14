/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.admin.web.internal.portlet.action;

import com.liferay.configuration.admin.constants.ConfigurationAdminPortletKeys;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseTransactionalMVCActionCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.GroupService;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.service.LayoutSetPrototypeLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextFactory;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.PropertiesParamUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.site.admin.web.internal.helper.LayoutSetPrototypeLinkHelper;
import com.liferay.sites.kernel.util.Sites;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Eudaldo Alonso
 */
@Component(
	property = {
		"jakarta.portlet.name=" + ConfigurationAdminPortletKeys.SITE_SETTINGS,
		"mvc.command.name=/site_admin/edit_layouts"
	},
	service = MVCActionCommand.class
)
public class EditLayoutsMVCActionCommand
	extends BaseTransactionalMVCActionCommand {

	@Activate
	protected void activate() {
		_layoutSetPrototypeLinkHelper = new LayoutSetPrototypeLinkHelper(
			_configurationProvider, _language, _layoutSetLocalService,
			_layoutSetPrototypeLocalService, _sites);
	}

	@Override
	protected void doTransactionalCommand(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		long liveGroupId = ParamUtil.getLong(actionRequest, "liveGroupId");

		ServiceContext serviceContext = ServiceContextFactory.getInstance(
			Group.class.getName(), actionRequest);

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		try {
			Group liveGroup = _groupLocalService.getGroup(liveGroupId);

			UnicodeProperties typeSettingsUnicodeProperties =
				liveGroup.getTypeSettingsProperties();

			String customJspServletContextName = ParamUtil.getString(
				actionRequest, "customJspServletContextName",
				typeSettingsUnicodeProperties.getProperty(
					"customJspServletContextName"));

			typeSettingsUnicodeProperties.setProperty(
				"customJspServletContextName", customJspServletContextName);

			UnicodeProperties formTypeSettingsUnicodeProperties =
				PropertiesParamUtil.getProperties(
					actionRequest, "TypeSettingsProperties--");

			typeSettingsUnicodeProperties.putAll(
				formTypeSettingsUnicodeProperties);

			if (liveGroup.hasStagingGroup()) {
				Group stagingGroup = liveGroup.getStagingGroup();

				UnicodeProperties stagedGroupTypeSettingsUnicodeProperties =
					stagingGroup.getTypeSettingsProperties();

				stagedGroupTypeSettingsUnicodeProperties.putAll(
					formTypeSettingsUnicodeProperties);

				_groupService.updateGroup(
					stagingGroup.getGroupId(),
					stagedGroupTypeSettingsUnicodeProperties.toString());
			}

			liveGroup = _groupService.updateGroup(
				liveGroup.getGroupId(),
				typeSettingsUnicodeProperties.toString());

			long privateLayoutSetPrototypeId = ParamUtil.getLong(
				actionRequest, "privateLayoutSetPrototypeId");
			long publicLayoutSetPrototypeId = ParamUtil.getLong(
				actionRequest, "publicLayoutSetPrototypeId");

			_layoutSetPrototypeLinkHelper.updateLayoutSetPrototypesLinks(
				liveGroup, publicLayoutSetPrototypeId,
				privateLayoutSetPrototypeId,
				_isLayoutSetPrototypeLinkEnabled(
					actionRequest, publicLayoutSetPrototypeId, liveGroup,
					false),
				_isLayoutSetPrototypeLinkEnabled(
					actionRequest, privateLayoutSetPrototypeId, liveGroup,
					true));
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private boolean _isLayoutSetPrototypeLinkEnabled(
			ActionRequest actionRequest, long layoutSetPrototypeId,
			Group liveGroup, boolean privateLayout)
		throws Exception {

		String name = "publicLayoutSetPrototypeLinkEnabled";

		if (privateLayout) {
			name = "privateLayoutSetPrototypeLinkEnabled";
		}

		if (layoutSetPrototypeId > 0) {
			return ParamUtil.getBoolean(actionRequest, name);
		}

		Group group = liveGroup;

		if (liveGroup.isStaged() && !liveGroup.isStagedRemotely()) {
			group = liveGroup.getStagingGroup();
		}

		LayoutSet layoutSet = _layoutSetLocalService.getLayoutSet(
			group.getGroupId(), privateLayout);

		if (Validator.isNull(layoutSet.getLayoutSetPrototypeUuid())) {
			return false;
		}

		return ParamUtil.getBoolean(actionRequest, name);
	}

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private GroupService _groupService;

	@Reference
	private Language _language;

	@Reference
	private LayoutSetLocalService _layoutSetLocalService;

	private LayoutSetPrototypeLinkHelper _layoutSetPrototypeLinkHelper;

	@Reference
	private LayoutSetPrototypeLocalService _layoutSetPrototypeLocalService;

	@Reference
	private Sites _sites;

}