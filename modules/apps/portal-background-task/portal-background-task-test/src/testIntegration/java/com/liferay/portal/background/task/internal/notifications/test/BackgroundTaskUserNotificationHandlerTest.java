/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.background.task.internal.notifications.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.background.task.constants.BackgroundTaskPortletKeys;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.UserNotificationEvent;
import com.liferay.portal.kernel.notifications.UserNotificationFeedEntry;
import com.liferay.portal.kernel.notifications.UserNotificationHandler;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserNotificationEventLocalService;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jose Luis Navarro
 */
@RunWith(Arquillian.class)
public class BackgroundTaskUserNotificationHandlerTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testInterpret() throws Exception {
		String name = RandomTestUtil.randomString();
		String taskExecutorClassName = RandomTestUtil.randomString();

		_assertInterpret(
			StringBundler.concat(
				"<div class=\"title\">Background Task</div><div class=",
				"\"body\">Background task ", name, " (", taskExecutorClassName,
				") failed during execution. Please retrigger.</div>"),
			name, taskExecutorClassName);
		_assertInterpret(
			StringBundler.concat(
				"<div class=\"title\">Background Task</div><div class=",
				"\"body\">Background task &lt;div&gt;", name, "&lt;/div&gt; (",
				taskExecutorClassName,
				") failed during execution. Please retrigger.</div>"),
			"<div>" + name + "</div>", taskExecutorClassName);
		_assertInterpret(
			StringBundler.concat(
				"<div class=\"title\">Background Task</div><div class=",
				"\"body\">Background task publish (", taskExecutorClassName,
				") failed during execution. Please retrigger.</div>"),
			"publish", taskExecutorClassName);
	}

	private void _assertInterpret(
			String expectedBody, String name, String taskExecutorClassName)
		throws Exception {

		UserNotificationEvent userNotificationEvent =
			_userNotificationEventLocalService.createUserNotificationEvent(
				_counterLocalService.increment());

		userNotificationEvent.setPayload(
			JSONUtil.put(
				"name", name
			).put(
				"taskExecutorClassName", taskExecutorClassName
			).toString());

		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setLanguageId(LocaleUtil.toLanguageId(LocaleUtil.US));

		UserNotificationFeedEntry userNotificationFeedEntry =
			_userNotificationHandler.interpret(
				userNotificationEvent, serviceContext);

		Assert.assertEquals(expectedBody, userNotificationFeedEntry.getBody());
	}

	@Inject
	private CounterLocalService _counterLocalService;

	@Inject
	private UserNotificationEventLocalService
		_userNotificationEventLocalService;

	@Inject(
		filter = "jakarta.portlet.name=" + BackgroundTaskPortletKeys.BACKGROUND_TASK
	)
	private UserNotificationHandler _userNotificationHandler;

}