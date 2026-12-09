/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.content.marketing.platform.web.internal.upgrade.v2_3_1.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.content.marketing.platform.test.util.CMPTestUtil;
import com.liferay.notification.model.NotificationTemplate;
import com.liferay.notification.service.NotificationTemplateLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Tina Tian
 */
@RunWith(Arquillian.class)
public class CMPNotificationTemplatePathFriendlyURLPublicUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testUpgrade() throws Exception {
		CMPTestUtil.getOrAddGroup(
			CMPNotificationTemplatePathFriendlyURLPublicUpgradeProcessTest.
				class);

		Map<String, Map<Locale, String>> bodyMaps = new HashMap<>();

		_setOldBodyMap(
			bodyMaps,
			"L_CMP_PROJECT_SUBSCRIPTION_COMMENT_ADDED_NOTIFICATION_TEMPLATE");
		_setOldBodyMap(
			bodyMaps,
			"L_CMP_PROJECT_SUBSCRIPTION_STATE_BLOCKED_NOTIFICATION_TEMPLATE");
		_setOldBodyMap(
			bodyMaps,
			"L_CMP_PROJECT_SUBSCRIPTION_UPDATED_NOTIFICATION_TEMPLATE");
		_setOldBodyMap(
			bodyMaps, "L_CMP_TASK_SUBSCRIPTION_ADDED_NOTIFICATION_TEMPLATE");
		_setOldBodyMap(
			bodyMaps,
			"L_CMP_TASK_SUBSCRIPTION_COMMENT_ADDED_NOTIFICATION_TEMPLATE");
		_setOldBodyMap(
			bodyMaps,
			"L_CMP_TASK_SUBSCRIPTION_STATE_BLOCKED_NOTIFICATION_TEMPLATE");
		_setOldBodyMap(
			bodyMaps, "L_CMP_TASK_SUBSCRIPTION_UPDATED_NOTIFICATION_TEMPLATE");

		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.content.marketing.platform.web.internal.upgrade." +
				"v2_3_1.CMPNotificationTemplatePathFriendlyURLPublicUpgrade" +
					"Process");

		upgradeProcess.upgrade();

		_assertNewBodyMap(
			bodyMaps,
			"L_CMP_PROJECT_SUBSCRIPTION_COMMENT_ADDED_NOTIFICATION_TEMPLATE");
		_assertNewBodyMap(
			bodyMaps,
			"L_CMP_PROJECT_SUBSCRIPTION_STATE_BLOCKED_NOTIFICATION_TEMPLATE");
		_assertNewBodyMap(
			bodyMaps,
			"L_CMP_PROJECT_SUBSCRIPTION_UPDATED_NOTIFICATION_TEMPLATE");
		_assertNewBodyMap(
			bodyMaps, "L_CMP_TASK_SUBSCRIPTION_ADDED_NOTIFICATION_TEMPLATE");
		_assertNewBodyMap(
			bodyMaps,
			"L_CMP_TASK_SUBSCRIPTION_COMMENT_ADDED_NOTIFICATION_TEMPLATE");
		_assertNewBodyMap(
			bodyMaps,
			"L_CMP_TASK_SUBSCRIPTION_STATE_BLOCKED_NOTIFICATION_TEMPLATE");
		_assertNewBodyMap(
			bodyMaps, "L_CMP_TASK_SUBSCRIPTION_UPDATED_NOTIFICATION_TEMPLATE");
	}

	private void _assertNewBodyMap(
			Map<String, Map<Locale, String>> bodyMaps,
			String externalReferenceCode)
		throws Exception {

		NotificationTemplate notificationTemplate =
			_notificationTemplateLocalService.
				getNotificationTemplateByExternalReferenceCode(
					externalReferenceCode, TestPropsValues.getCompanyId());

		Assert.assertEquals(
			bodyMaps.get(externalReferenceCode),
			notificationTemplate.getBodyMap());
	}

	private void _setOldBodyMap(
			Map<String, Map<Locale, String>> bodyMaps,
			String externalReferenceCode)
		throws Exception {

		NotificationTemplate notificationTemplate =
			_notificationTemplateLocalService.
				getNotificationTemplateByExternalReferenceCode(
					externalReferenceCode, TestPropsValues.getCompanyId());

		Map<Locale, String> bodyMap = notificationTemplate.getBodyMap();

		bodyMaps.put(externalReferenceCode, bodyMap);

		Map<Locale, String> oldBodyMap = new HashMap<>();

		for (Map.Entry<Locale, String> entry : bodyMap.entrySet()) {
			String body = entry.getValue();

			Assert.assertTrue(body.contains("pathFriendlyURLPublic"));

			oldBodyMap.put(
				entry.getKey(),
				StringUtil.replace(
					body, "pathFriendlyURLPublic",
					"portalUtil.getPathFriendlyURLPublic()"));
		}

		notificationTemplate.setBodyMap(oldBodyMap);

		_notificationTemplateLocalService.updateNotificationTemplate(
			notificationTemplate);
	}

	@Inject
	private NotificationTemplateLocalService _notificationTemplateLocalService;

	@Inject(
		filter = "component.name=com.liferay.content.marketing.platform.web.internal.upgrade.registry.CMPSiteInitializerUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}