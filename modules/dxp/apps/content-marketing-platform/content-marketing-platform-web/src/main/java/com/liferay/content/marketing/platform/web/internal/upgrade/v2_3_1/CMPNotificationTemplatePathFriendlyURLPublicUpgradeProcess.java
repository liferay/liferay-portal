/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.content.marketing.platform.web.internal.upgrade.v2_3_1;

import com.liferay.notification.model.NotificationTemplate;
import com.liferay.notification.service.NotificationTemplateLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * @author Tina Tian
 */
public class CMPNotificationTemplatePathFriendlyURLPublicUpgradeProcess
	extends UpgradeProcess {

	public CMPNotificationTemplatePathFriendlyURLPublicUpgradeProcess(
		CompanyLocalService companyLocalService,
		NotificationTemplateLocalService notificationTemplateLocalService) {

		_companyLocalService = companyLocalService;
		_notificationTemplateLocalService = notificationTemplateLocalService;
	}

	@Override
	protected void doUpgrade() throws Exception {
		_companyLocalService.forEachCompanyId(this::_upgradeCompany);
	}

	private void _upgradeCompany(long companyId) {
		for (String externalReferenceCode : _EXTERNAL_REFERENCE_CODES) {
			NotificationTemplate notificationTemplate =
				_notificationTemplateLocalService.
					fetchNotificationTemplateByExternalReferenceCode(
						externalReferenceCode, companyId);

			if (notificationTemplate == null) {
				continue;
			}

			Map<Locale, String> bodyMap = new HashMap<>(
				notificationTemplate.getBodyMap());

			boolean modified = false;

			for (Map.Entry<Locale, String> entry : bodyMap.entrySet()) {
				String body = entry.getValue();

				if ((body == null) ||
					!body.contains(_OLD_PATH_FRIENDLY_URL_PUBLIC)) {

					continue;
				}

				entry.setValue(
					StringUtil.replace(
						body, _OLD_PATH_FRIENDLY_URL_PUBLIC,
						"pathFriendlyURLPublic"));

				modified = true;
			}

			if (!modified) {
				continue;
			}

			notificationTemplate.setBodyMap(bodyMap);

			_notificationTemplateLocalService.updateNotificationTemplate(
				notificationTemplate);
		}
	}

	private static final String[] _EXTERNAL_REFERENCE_CODES = {
		"L_CMP_PROJECT_SUBSCRIPTION_COMMENT_ADDED_NOTIFICATION_TEMPLATE",
		"L_CMP_PROJECT_SUBSCRIPTION_STATE_BLOCKED_NOTIFICATION_TEMPLATE",
		"L_CMP_PROJECT_SUBSCRIPTION_UPDATED_NOTIFICATION_TEMPLATE",
		"L_CMP_TASK_SUBSCRIPTION_ADDED_NOTIFICATION_TEMPLATE",
		"L_CMP_TASK_SUBSCRIPTION_COMMENT_ADDED_NOTIFICATION_TEMPLATE",
		"L_CMP_TASK_SUBSCRIPTION_STATE_BLOCKED_NOTIFICATION_TEMPLATE",
		"L_CMP_TASK_SUBSCRIPTION_UPDATED_NOTIFICATION_TEMPLATE"
	};

	private static final String _OLD_PATH_FRIENDLY_URL_PUBLIC =
		"portalUtil.getPathFriendlyURLPublic()";

	private final CompanyLocalService _companyLocalService;
	private final NotificationTemplateLocalService
		_notificationTemplateLocalService;

}