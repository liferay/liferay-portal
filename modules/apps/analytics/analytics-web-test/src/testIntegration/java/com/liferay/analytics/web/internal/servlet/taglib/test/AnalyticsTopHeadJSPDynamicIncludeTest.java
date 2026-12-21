/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.web.internal.servlet.taglib.test;

import com.liferay.analytics.settings.configuration.AnalyticsConfiguration;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Dictionary;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Shuyang Zhou
 */
@RunWith(Arquillian.class)
public class AnalyticsTopHeadJSPDynamicIncludeTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo({"LPD-119045", "LPD-121757"})
	public void testInclude() throws Exception {
		_assertInclude(false);

		Dictionary<String, Object> properties =
			HashMapDictionaryBuilder.<String, Object>put(
				"liferayAnalyticsDataSourceId", RandomTestUtil.randomString()
			).put(
				"liferayAnalyticsEnableAllGroupIds", true
			).put(
				"liferayAnalyticsEndpointURL",
				"http://" + RandomTestUtil.randomString()
			).build();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						AnalyticsConfiguration.class.getName(), properties)) {

			_assertInclude(true);

			_testIncludeWithAnalyticsChannelId();
			_testIncludeWithSDKVersion(properties);
		}
	}

	private void _assertInclude(boolean analyticsTrackingEnabled)
		throws Exception {

		String content = _getContent();

		Assert.assertEquals(
			analyticsTrackingEnabled,
			content.contains("id=\"liferayAnalyticsScript\""));

		for (String eventId :
				new String[] {
					"'VOTE'", "'documentDownloaded'", "'fieldBlurred'",
					"'posted'", "'shared'"
				}) {

			Assert.assertEquals(
				eventId, analyticsTrackingEnabled, content.contains(eventId));
		}
	}

	private String _getContent() throws Exception {
		return _http.URLtoString(
			"http://localhost:" + _portal.getPortalServerPort(false) +
				"/web/guest");
	}

	private void _testIncludeWithAnalyticsChannelId() throws Exception {
		String analyticsChannelId = "1';alert(document.domain);//";

		Group group = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.GUEST);

		String typeSettings = group.getTypeSettings();

		_groupLocalService.updateGroup(
			group.getGroupId(),
			UnicodePropertiesBuilder.load(
				typeSettings
			).put(
				"analyticsChannelId", analyticsChannelId
			).buildString());

		try {
			String content = _getContent();

			Assert.assertTrue(
				content.contains(
					"'" + HtmlUtil.escapeJS(analyticsChannelId) + "'"));
		}
		finally {
			_groupLocalService.updateGroup(group.getGroupId(), typeSettings);
		}
	}

	private void _testIncludeWithSDKVersion(
			Dictionary<String, Object> properties)
		throws Exception {

		String content = _getContent();

		Assert.assertFalse(content.contains("/1.5.0/analytics-all-min.js"));
		Assert.assertFalse(content.contains("\"crossOrigin\":\"anonymous\""));

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						AnalyticsConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>putAll(
							properties
						).put(
							"sdkVersion", "1.5.0"
						).build())) {

			content = _getContent();

			Assert.assertTrue(
				content.contains("\"crossOrigin\":\"anonymous\""));
			Assert.assertTrue(
				content.contains(
					"\"integrity\":\"sha384-FBofodPUsUo8ZjutDB4l4IK7TSblFz" +
						"GN59xDxaB+hGrLJr3OnVBFxe/nAPl9uChi\""));
			Assert.assertTrue(content.contains("/1.5.0/analytics-all-min.js"));
		}
	}

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private Http _http;

	@Inject
	private Portal _portal;

}