/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.servlet.filter.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.servlet.LiferayFilter;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.webdav.methods.Method;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.Filter;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class WorkspaceURLServletFilterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testIsFilterEnabled() {
		LiferayFilter liferayFilter = (LiferayFilter)_filter;

		Assert.assertTrue(
			liferayFilter.isFilterEnabled(
				new MockHttpServletRequest(), new MockHttpServletResponse()));
	}

	@Test
	public void testProcessFilterWithChannelPages() throws Exception {
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "?channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/asset-accounts?assetType=",
				_ASSET_TYPE, "&assetId=", _ID, "&touchpoint=", _TOUCHPOINT,
				"&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/assets/", _ASSET_TYPE, "/", _ID, "/accounts/",
					_TOUCHPOINT)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/asset?assetType=",
				_ASSET_TYPE, "&assetId=", _ID,
				"&touchpoint=https%3A%2F%2Fliferay.com&title=", _TITLE,
				"&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/assets/", _ASSET_TYPE, "/", _ID,
					"/page/https%3A%2F%2Fliferay.com/", _TITLE)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/assets?channelId=",
				_CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/assets/blog")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/campaign?id=", _ID,
				"&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/campaigns/", _ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/accounts?channelId=",
				_CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/contacts/accounts")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/account-activities?id=", _ID,
				"&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/contacts/accounts/", _ID, "/activities")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/account?id=", _ID,
				"&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/contacts/accounts/", _ID, "/overview")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(),
				"/individuals-distribution?channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/contacts/individuals/distribution")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/individual?id=", _ID,
				"&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/contacts/individuals/known-individuals/", _ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/individual-interest?id=",
				_ID, "&interestId=", _INTEREST_ID, "&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/contacts/individuals/known-individuals/", _ID,
					"/interests/", _INTEREST_ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/segment?id=", _ID,
				"&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/contacts/segments/", _ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/segment-interest?id=", _ID,
				"&interestId=", _INTEREST_ID, "&tabId=", _TAB_ID, "&channelId=",
				_CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/contacts/segments/", _ID, "/interests/", _INTEREST_ID,
					"/", _TAB_ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/segment-membership?id=", _ID,
				"&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/contacts/segments/", _ID, "/membership")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/edit-segment?channelId=",
				_CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/contacts/segments/create")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/edit-event-analysis?id=",
				_ID, "&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/event-analysis/", _ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(),
				"/edit-event-analysis?channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/event-analysis/create")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/lifecycle?lifecycleId=", _ID,
				"&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/lifecycle/", _ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(),
				"/edit-lifecycle?sourceLifecycleId=", _ID, "&channelId=",
				_CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/lifecycle/", _ID, "/duplicate")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/edit-lifecycle?channelId=",
				_CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/lifecycle/new")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/site-interest?interestId=",
				_INTEREST_ID, "&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/sites/interests/", _INTEREST_ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(),
				"/page-overview?touchpoint=https%3A%2F%2Fliferay.com&",
				"channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/sites/pages/overview/https%3A%2F%2Fliferay.com")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/page-path?touchpoint=",
				_TOUCHPOINT, "&title=", _TITLE, "&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/sites/pages/path/", _TOUCHPOINT, "/", _TITLE)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/test?id=", _ID,
				"&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/tests/overview/", _ID)));
		Assert.assertEquals(
			StringBundler.concat("/web", _group.getFriendlyURL(), "/sites"),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/sites")));
	}

	@Test
	public void testProcessFilterWithGroupId() throws Exception {
		Assert.assertEquals(
			StringBundler.concat("/web", _group.getFriendlyURL(), "/sites"),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace/", _group.getGroupId(), "/sites")));
	}

	@Test
	public void testProcessFilterWithGuestPages() throws Exception {
		Assert.assertEquals(
			"/web/guest/add-workspace?corpProjectUuid=" + _CORP_PROJECT_UUID,
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace/", _CORP_PROJECT_UUID, "/add")));
		Assert.assertEquals(
			"/web/guest/select-account",
			_getRedirectedURL(null, "/workspace/add"));
		Assert.assertEquals(
			"/web/guest/add-workspace",
			_getRedirectedURL(null, "/workspace/add/trial"));
		Assert.assertEquals(
			"/web/guest/select-account",
			_getRedirectedURL(null, "/workspace/select-account"));
	}

	@Test
	public void testProcessFilterWithPages() throws Exception {
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/segment?id=", _ID),
			_getRedirectedURL(
				"id=" + _ID,
				StringBundler.concat(
					"/workspace/", _group.getGroupId(), "/segment")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/test?id=", _ID,
				"&channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				StringBundler.concat("id=", _ID, "&channelId=", _CHANNEL_ID),
				StringBundler.concat(
					"/workspace/", _group.getGroupId(), "/test")));
	}

	@Test
	public void testProcessFilterWithQueryString() throws Exception {
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/sites?channelId=",
				_CHANNEL_ID, "&rangeKey=30"),
			_getRedirectedURL(
				"rangeKey=30",
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/sites/")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(),
				"/data-privacy?view=request-log&rangeKey=7"),
			_getRedirectedURL(
				"rangeKey=7",
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/data-privacy/request-log")));
	}

	@Test
	public void testProcessFilterWithSettingsPages() throws Exception {
		Assert.assertEquals(
			StringBundler.concat("/web", _group.getFriendlyURL(), "/tokens"),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/settings/apis")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/data-sources"),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/data-source")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/data-source?id=", _ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/data-source/", _ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/data-source?id=", _ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/data-source/", _ID, "/clear-data")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/data-source-onboarding?id=",
				_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/data-source/", _ID, "/onboarding")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(),
				"/configure-csv?fileVersionId=", _ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/data-source/csv/", _ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(),
				"/event-attribute?attributeId=", _ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/definitions/event-attributes/", _ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/event-attributes?tab=local"),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/definitions/event-attributes/local")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/event-definition?eventId=",
				_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/definitions/events/", _ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(),
				"/event-definitions?tab=block-list"),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/definitions/events/block-list")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/event-definitions"),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/definitions/events/default")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/property?id=", _ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/properties/", _ID)));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/edit-recommendation?jobId=",
				_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/recommendations/", _ID, "/edit")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/edit-recommendation"),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/recommendations/create-item-similarity-model")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/access-requests"),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/users/requests")));
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "/workspace-settings"),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(),
					"/settings/workspace")));
	}

	@Test
	public void testProcessFilterWithUnknownPage() throws Exception {
		Assert.assertEquals(
			StringBundler.concat(
				"/web", _group.getFriendlyURL(), "?channelId=", _CHANNEL_ID),
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace", _group.getFriendlyURL(), "/", _CHANNEL_ID,
					"/unknown")));
	}

	@Test
	public void testProcessFilterWithUnknownWorkspace() throws Exception {
		Assert.assertEquals(
			"/web/guest/workspaces", _getRedirectedURL(null, "/workspace"));
		Assert.assertEquals(
			"/web/guest/workspaces",
			_getRedirectedURL(
				null,
				StringBundler.concat(
					"/workspace/unknown/", _CHANNEL_ID, "/sites")));
	}

	private String _getRedirectedURL(String queryString, String requestURI)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(Method.GET, requestURI);

		mockHttpServletRequest.setQueryString(queryString);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_filter.doFilter(
			mockHttpServletRequest, mockHttpServletResponse,
			new MockFilterChain());

		return mockHttpServletResponse.getRedirectedUrl();
	}

	private static final String _ASSET_TYPE = RandomTestUtil.randomString();

	private static final long _CHANNEL_ID = RandomTestUtil.randomLong();

	private static final String _CORP_PROJECT_UUID =
		RandomTestUtil.randomString();

	private static final long _ID = RandomTestUtil.randomLong();

	private static final String _INTEREST_ID = RandomTestUtil.randomString();

	private static final String _TAB_ID = RandomTestUtil.randomString();

	private static final String _TITLE = RandomTestUtil.randomString();

	private static final String _TOUCHPOINT = RandomTestUtil.randomString();

	@Inject(
		filter = "servlet-filter-name=Workspace URL Filter", type = Filter.class
	)
	private Filter _filter;

	@DeleteAfterTestRun
	private Group _group;

}