/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.notifications.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.exportimport.constants.ExportImportPortletKeys;
import com.liferay.exportimport.kernel.background.task.BackgroundTaskExecutorNames;
import com.liferay.exportimport.kernel.configuration.constants.ExportImportConfigurationConstants;
import com.liferay.exportimport.kernel.model.ExportImportConfiguration;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.background.task.model.BackgroundTask;
import com.liferay.portal.background.task.service.BackgroundTaskLocalService;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.UserNotificationEvent;
import com.liferay.portal.kernel.notifications.UserNotificationFeedEntry;
import com.liferay.portal.kernel.notifications.UserNotificationHandler;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserNotificationEventLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.Serializable;

import java.util.HashMap;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Jose Luis Navarro
 */
@RunWith(Arquillian.class)
public class ExportImportUserNotificationHandlerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_exportImportConfiguration =
			_exportImportConfigurationLocalService.addExportImportConfiguration(
				TestPropsValues.getUserId(), TestPropsValues.getGroupId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				ExportImportConfigurationConstants.TYPE_PUBLISH_LAYOUT_LOCAL,
				new HashMap<>(), ServiceContextTestUtil.getServiceContext());

		BackgroundTask backgroundTask =
			_backgroundTaskLocalService.createBackgroundTask(
				_counterLocalService.increment());

		backgroundTask.setGroupId(TestPropsValues.getGroupId());
		backgroundTask.setCompanyId(TestPropsValues.getCompanyId());
		backgroundTask.setUserId(TestPropsValues.getUserId());
		backgroundTask.setTaskExecutorClassName(
			BackgroundTaskExecutorNames.
				LAYOUT_STAGING_BACKGROUND_TASK_EXECUTOR);
		backgroundTask.setTaskContextMap(
			HashMapBuilder.<String, Serializable>put(
				"exportImportConfigurationId",
				_exportImportConfiguration.getExportImportConfigurationId()
			).build());
		backgroundTask.setCompleted(true);
		backgroundTask.setStatus(BackgroundTaskConstants.STATUS_SUCCESSFUL);

		_backgroundTask = _backgroundTaskLocalService.updateBackgroundTask(
			backgroundTask);
	}

	@Test
	public void testInterpret() throws Exception {
		String name = RandomTestUtil.randomString();

		_assertInterpret(
			StringBundler.concat(
				"&lt;div&gt;", name,
				"&lt;/div&gt; Local Publication Process Finished Successfully"),
			"<div>" + name + "</div>");
		_assertInterpret(
			name + " Local Publication Process Finished Successfully", name);
	}

	private void _assertInterpret(String expectedMessage, String name)
		throws Exception {

		_backgroundTask.setName(name);

		_backgroundTask = _backgroundTaskLocalService.updateBackgroundTask(
			_backgroundTask);

		UserNotificationEvent userNotificationEvent =
			_userNotificationEventLocalService.createUserNotificationEvent(
				_counterLocalService.increment());

		userNotificationEvent.setPayload(
			JSONUtil.put(
				"backgroundTaskId", _backgroundTask.getBackgroundTaskId()
			).put(
				"exportImportConfigurationId",
				_exportImportConfiguration.getExportImportConfigurationId()
			).put(
				"status", BackgroundTaskConstants.STATUS_SUCCESSFUL
			).toString());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.LOCALE, LocaleUtil.US);

		serviceContext.setRequest(mockHttpServletRequest);

		UserNotificationFeedEntry userNotificationFeedEntry =
			_userNotificationHandler.interpret(
				userNotificationEvent, serviceContext);

		Assert.assertEquals(
			expectedMessage, userNotificationFeedEntry.getBody());
		Assert.assertEquals(
			expectedMessage, userNotificationFeedEntry.getTitle());
	}

	@DeleteAfterTestRun
	private BackgroundTask _backgroundTask;

	@Inject
	private BackgroundTaskLocalService _backgroundTaskLocalService;

	@Inject
	private CounterLocalService _counterLocalService;

	@DeleteAfterTestRun
	private ExportImportConfiguration _exportImportConfiguration;

	@Inject
	private ExportImportConfigurationLocalService
		_exportImportConfigurationLocalService;

	@Inject
	private UserNotificationEventLocalService
		_userNotificationEventLocalService;

	@Inject(
		filter = "jakarta.portlet.name=" + ExportImportPortletKeys.EXPORT_IMPORT
	)
	private UserNotificationHandler _userNotificationHandler;

}