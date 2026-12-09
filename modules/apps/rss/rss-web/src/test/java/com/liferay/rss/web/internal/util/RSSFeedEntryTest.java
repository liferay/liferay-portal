/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.rss.web.internal.util;

import com.liferay.portal.kernel.sanitizer.Sanitizer;
import com.liferay.portal.kernel.sanitizer.SanitizerException;
import com.liferay.portal.kernel.sanitizer.SanitizerUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import com.rometools.rome.feed.synd.SyndContent;
import com.rometools.rome.feed.synd.SyndContentImpl;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndEntryImpl;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.feed.synd.SyndFeedImpl;

import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Brian Wulbern
 */
public class RSSFeedEntryTest {

	@ClassRule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-119584")
	public void testGetSanitizedContent() throws Exception {
		RSSFeed rssFeed = Mockito.mock(RSSFeed.class);

		SyndFeed syndFeed = new SyndFeedImpl();

		syndFeed.setFeedType("rss_2.0");

		Mockito.when(
			rssFeed.getBaseURL()
		).thenReturn(
			"http://" + RandomTestUtil.randomString() + ".com"
		);

		Mockito.when(
			rssFeed.getSyndFeed()
		).thenReturn(
			syndFeed
		);

		SyndEntry syndEntry = new SyndEntryImpl();

		SyndContent syndContent = new SyndContentImpl();

		syndContent.setType("text/html");

		String randomString = RandomTestUtil.randomString();

		syndContent.setValue("<b>" + randomString + "</b>");

		syndEntry.setDescription(syndContent);

		RSSFeedEntry rssFeedEntry = new RSSFeedEntry(
			rssFeed, syndEntry, Mockito.mock(ThemeDisplay.class));

		try (MockedStatic<SanitizerUtil> sanitizerUtilMockedStatic =
				Mockito.mockStatic(SanitizerUtil.class)) {

			sanitizerUtilMockedStatic.when(
				() -> SanitizerUtil.sanitize(
					Mockito.anyLong(), Mockito.anyLong(), Mockito.anyLong(),
					Mockito.any(), Mockito.anyLong(), Mockito.anyString(),
					Mockito.eq(Sanitizer.MODE_XSS), Mockito.anyString(),
					Mockito.<Map<String, Object>>any())
			).thenThrow(
				new SanitizerException()
			);

			Assert.assertEquals(
				"&lt;b&gt;" + randomString + "&lt;/b&gt;",
				rssFeedEntry.getSanitizedContent());
		}
	}

}