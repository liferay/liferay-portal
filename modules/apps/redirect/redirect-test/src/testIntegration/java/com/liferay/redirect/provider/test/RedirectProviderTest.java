/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.provider.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.redirect.constants.RedirectEntryConstants;
import com.liferay.redirect.model.RedirectEntry;
import com.liferay.redirect.provider.RedirectProvider;
import com.liferay.redirect.service.RedirectEntryLocalService;

import java.time.Instant;

import java.util.Date;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jonathan McCann
 */
@RunWith(Arquillian.class)
public class RedirectProviderTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testGetRedirect() throws Exception {
		Assert.assertNull(_getRedirect("blog/2020/post"));

		RedirectEntry redirectEntry1 = _addPatternRedirectEntry(
			"/news/$1", "/blog/(.*)");

		_assertRedirect("/news/2020/post", false, "blog/2020/post");

		_redirectEntryLocalService.updateRedirectEntry(
			redirectEntry1.getRedirectEntryId(), "/archive/$1", null, true,
			"^blog/(.*)", RedirectEntryConstants.USER_AGENT_ALL);

		_assertRedirect("/archive/2020/post", true, "blog/2020/post");

		RedirectEntry redirectEntry2 = _addPatternRedirectEntry(
			"/posts/2020/$1", "blog/2020/(.*)");

		_assertRedirect("/archive/2020/post", true, "blog/2020/post");

		_redirectEntryLocalService.updatePriority(
			redirectEntry2.getRedirectEntryId(), 0);

		_assertRedirect("/posts/2020/post", false, "blog/2020/post");

		Instant instant = Instant.now();

		_redirectEntryLocalService.updateRedirectEntry(
			redirectEntry2.getRedirectEntryId(), "/posts/2020/$1",
			Date.from(instant.minusSeconds(3600)), false, "blog/2020/(.*)",
			RedirectEntryConstants.USER_AGENT_ALL);

		_assertRedirect("/archive/2020/post", true, "blog/2020/post");

		RedirectEntry redirectEntry3 =
			_redirectEntryLocalService.addRedirectEntry(
				_group.getGroupId(), "/alias", null, false, "blog/2020/post",
				RedirectEntryConstants.TYPE_ALIAS,
				RedirectEntryConstants.USER_AGENT_ALL,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assertRedirect("/alias", false, "blog/2020/post");

		_redirectEntryLocalService.deleteRedirectEntry(redirectEntry3);

		_assertRedirect("/archive/2020/post", true, "blog/2020/post");

		_redirectEntryLocalService.deleteRedirectEntry(redirectEntry1);

		Assert.assertNull(_getRedirect("blog/2020/post"));
	}

	private RedirectEntry _addPatternRedirectEntry(
			String destinationURL, String sourceURL)
		throws Exception {

		return _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), destinationURL, null, false, sourceURL,
			RedirectEntryConstants.TYPE_PATTERN,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private void _assertRedirect(
		String expectedDestinationURL, boolean expectedPermanent,
		String friendlyURL) {

		RedirectProvider.Redirect redirect = _getRedirect(friendlyURL);

		Assert.assertEquals(
			expectedDestinationURL, redirect.getDestinationURL());
		Assert.assertEquals(expectedPermanent, redirect.isPermanent());
	}

	private RedirectProvider.Redirect _getRedirect(String friendlyURL) {
		return _redirectProvider.getRedirect(
			_group.getGroupId(), friendlyURL, RandomTestUtil.randomString(),
			null);
	}

	private Group _group;

	@Inject
	private RedirectEntryLocalService _redirectEntryLocalService;

	@Inject
	private RedirectProvider _redirectProvider;

}