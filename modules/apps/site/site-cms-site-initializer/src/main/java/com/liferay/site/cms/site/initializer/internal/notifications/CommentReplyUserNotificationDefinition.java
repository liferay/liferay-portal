/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.notifications;

import com.liferay.object.constants.ObjectPortletKeys;
import com.liferay.portal.kernel.model.UserNotificationDeliveryConstants;
import com.liferay.portal.kernel.notifications.UserNotificationDefinition;
import com.liferay.portal.kernel.notifications.UserNotificationDeliveryType;

import org.osgi.service.component.annotations.Component;

/**
 * @author Jan Brychta
 */
@Component(
	property = "jakarta.portlet.name=" + ObjectPortletKeys.CMS_OBJECT_ENTRY,
	service = UserNotificationDefinition.class
)
public class CommentReplyUserNotificationDefinition
	extends UserNotificationDefinition {

	public CommentReplyUserNotificationDefinition() {
		super(
			ObjectPortletKeys.CMS_OBJECT_ENTRY, 0,
			UserNotificationDefinition.NOTIFICATION_TYPE_ADD_ENTRY,
			"receive-a-notification-when-someone-replies-to-a-comment-you-" +
				"are-subscribed-to");

		addUserNotificationDeliveryType(
			new UserNotificationDeliveryType(
				"website", UserNotificationDeliveryConstants.TYPE_WEBSITE, true,
				true));
	}

}