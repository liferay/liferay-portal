/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.portlet;

import com.liferay.object.constants.ObjectPortletKeys;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCPortlet;

import jakarta.portlet.Portlet;

import org.osgi.service.component.annotations.Component;

/**
 * @author Jan Brychta
 */
@Component(
	property = {
		"com.liferay.portlet.display-category=category.hidden",
		"jakarta.portlet.display-name=Replies to my comments",
		"jakarta.portlet.expiration-cache=0",
		"jakarta.portlet.name=" + ObjectPortletKeys.COMMENT_REPLY,
		"jakarta.portlet.resource-bundle=content.Language",
		"jakarta.portlet.security-role-ref=guest",
		"jakarta.portlet.security-role-ref=power-user",
		"jakarta.portlet.security-role-ref=user", "jakarta.portlet.version=4.0"
	},
	service = Portlet.class
)
public class CommentReplyPortlet extends MVCPortlet {
}