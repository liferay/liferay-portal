/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.admin.web.internal.portlet.action;

import com.liferay.configuration.admin.constants.ConfigurationAdminPortletKeys;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseTransactionalMVCActionCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.GroupService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextFactory;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.PropertiesParamUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.ratings.kernel.RatingsType;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Eudaldo Alonso
 */
@Component(
	property = {
		"jakarta.portlet.name=" + ConfigurationAdminPortletKeys.SITE_SETTINGS,
		"mvc.command.name=/site_admin/edit_ratings"
	},
	service = MVCActionCommand.class
)
public class EditRatingsMVCActionCommand
	extends BaseTransactionalMVCActionCommand {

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

			UnicodeProperties formTypeSettingsUnicodeProperties =
				PropertiesParamUtil.getProperties(
					actionRequest, "TypeSettingsProperties--");

			typeSettingsUnicodeProperties.putAll(
				formTypeSettingsUnicodeProperties);

			UnicodeProperties ratingsTypeUnicodeProperties =
				PropertiesParamUtil.getProperties(
					actionRequest, "RatingsType--");

			for (String propertyKey : ratingsTypeUnicodeProperties.keySet()) {
				String newRatingsType =
					ratingsTypeUnicodeProperties.getProperty(propertyKey);

				String oldRatingsType =
					typeSettingsUnicodeProperties.getProperty(propertyKey);

				if (newRatingsType.equals(oldRatingsType)) {
					continue;
				}

				if (RatingsType.isValid(newRatingsType)) {
					typeSettingsUnicodeProperties.put(
						propertyKey, newRatingsType);
				}
				else {
					typeSettingsUnicodeProperties.remove(propertyKey);
				}
			}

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

			_groupService.updateGroup(
				liveGroup.getGroupId(),
				typeSettingsUnicodeProperties.toString());
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private GroupService _groupService;

}