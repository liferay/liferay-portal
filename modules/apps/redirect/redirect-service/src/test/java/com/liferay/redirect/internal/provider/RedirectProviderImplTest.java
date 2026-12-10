/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.internal.provider;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.redirect.constants.RedirectEntryConstants;
import com.liferay.redirect.matcher.UserAgentMatcher;
import com.liferay.redirect.model.RedirectEntry;
import com.liferay.redirect.provider.RedirectProvider;
import com.liferay.redirect.service.RedirectEntryLocalService;

import java.time.Instant;

import java.util.Arrays;
import java.util.Date;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Adolfo Pérez
 */
public class RedirectProviderImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_redirectProviderImpl.setCrawlerUserAgentsMatcher(_userAgentMatcher);
		_redirectProviderImpl.setRedirectEntryLocalService(
			_redirectEntryLocalService);

		Mockito.when(
			_redirectEntryLocalService.fetchRedirectEntry(
				Mockito.anyLong(), Mockito.anyString(), Mockito.anyBoolean())
		).thenReturn(
			null
		);
	}

	@Test
	public void testControlPanelURLs() {
		_setUpRedirectEntries(
			_mockRedirectEntry(
				"xyz", null, false, "^.*/control_panel/manage",
				StringPool.BLANK));

		Assert.assertNull(
			_getRedirectProviderRedirect(
				"/control_panel/manage", StringPool.BLANK));

		Mockito.verify(
			_redirectEntryLocalService, Mockito.never()
		).fetchRedirectEntry(
			Mockito.anyLong(), Mockito.anyString(), Mockito.anyBoolean()
		);
	}

	@Test
	public void testEmptyPatterns() {
		_setUpRedirectEntries();

		Assert.assertNull(
			_getRedirectProviderRedirect(
				StringUtil.randomString(), StringPool.BLANK));

		_verifyMockInvocations();
	}

	@Test
	public void testExpiredPatternDoesntMatch() {
		Instant instant = Instant.now();

		_setUpRedirectEntries(
			_mockRedirectEntry(
				"xyz", Date.from(instant.minusSeconds(3600)), false, "^abc",
				StringPool.BLANK),
			_mockRedirectEntry(
				"u$1w", Date.from(instant.plusSeconds(3600)), false, "^a(b)c",
				StringPool.BLANK));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", StringPool.BLANK);

		Assert.assertEquals("ubw", redirect.getDestinationURL());

		_verifyMockInvocations();
	}

	@Test
	public void testFirstReplacementPatternMatches() {
		_setUpRedirectEntries(
			_mockRedirectEntry("u$1w", null, false, "^a(b)c", StringPool.BLANK),
			_mockRedirectEntry("xyz", null, false, "^abc", StringPool.BLANK));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", StringPool.BLANK);

		Assert.assertEquals("ubw", redirect.getDestinationURL());

		_verifyMockInvocations();
	}

	@Test
	public void testFirstSimplePatternMatches() {
		_setUpRedirectEntries(
			_mockRedirectEntry("xyz", null, false, "^abc", StringPool.BLANK),
			_mockRedirectEntry(
				"u$1w", null, false, "^a(b)c", StringPool.BLANK));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", StringPool.BLANK);

		Assert.assertEquals("xyz", redirect.getDestinationURL());

		_verifyMockInvocations();
	}

	@Test
	public void testLastReplacementPatternMatches() {
		_setUpRedirectEntries(
			_mockRedirectEntry("xyz", null, false, "^uvw", StringPool.BLANK),
			_mockRedirectEntry(
				"u$1w", null, false, "^a(b)c", StringPool.BLANK));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", StringPool.BLANK);

		Assert.assertEquals("ubw", redirect.getDestinationURL());

		_verifyMockInvocations();
	}

	@Test
	public void testLastSimplePatternMatches() {
		_setUpRedirectEntries(
			_mockRedirectEntry("x$1z", null, false, "^u(v)w", StringPool.BLANK),
			_mockRedirectEntry("123", null, false, "^abc", StringPool.BLANK));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", StringPool.BLANK);

		Assert.assertEquals("123", redirect.getDestinationURL());

		_verifyMockInvocations();
	}

	@Test
	public void testPermanentPatternMatches() {
		_setUpRedirectEntries(
			_mockRedirectEntry("xyz", null, true, "^abc", StringPool.BLANK));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", StringPool.BLANK);

		Assert.assertEquals("xyz", redirect.getDestinationURL());
		Assert.assertTrue(redirect.isPermanent());

		_verifyMockInvocations();
	}

	@Test
	public void testRewritePatternSingleMatch() {
		_setUpRedirectEntries(
			_mockRedirectEntry(
				"x$1z", null, false, "^a(b)c", StringPool.BLANK));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", StringPool.BLANK);

		Assert.assertEquals("xbz", redirect.getDestinationURL());

		_verifyMockInvocations();
	}

	@Test
	public void testRewritePatternSingleMismatch() {
		_setUpRedirectEntries(
			_mockRedirectEntry(
				"x$1z", null, false, "^a(b)c", StringPool.BLANK));

		Assert.assertNull(
			_getRedirectProviderRedirect("123", StringPool.BLANK));

		_verifyMockInvocations();
	}

	@Test
	public void testSimplePatternDoesntMatchUserAgentBot() {
		Mockito.when(
			_userAgentMatcher.isCrawlerUserAgent(Mockito.anyString())
		).thenReturn(
			false
		);

		_setUpRedirectEntries(
			_mockRedirectEntry(
				"xyz", null, false, "^abc",
				RedirectEntryConstants.USER_AGENT_BOT));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", "another");

		Assert.assertNull(redirect);

		_verifyMockInvocations();
	}

	@Test
	public void testSimplePatternDoesntMatchUserAgentHuman() {
		Mockito.when(
			_userAgentMatcher.isCrawlerUserAgent(Mockito.anyString())
		).thenReturn(
			true
		);

		_setUpRedirectEntries(
			_mockRedirectEntry(
				"xyz", null, false, "^abc",
				RedirectEntryConstants.USER_AGENT_HUMAN));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", "bot");

		Assert.assertNull(redirect);

		_verifyMockInvocations();
	}

	@Test
	public void testSimplePatternMatchesNoUserAgent() {
		Mockito.when(
			_userAgentMatcher.isCrawlerUserAgent(Mockito.anyString())
		).thenReturn(
			true
		);

		_setUpRedirectEntries(
			_mockRedirectEntry("xyz", null, false, "^abc", StringPool.BLANK));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", "CrawlerBot");

		Assert.assertEquals("xyz", redirect.getDestinationURL());

		_verifyMockInvocations();
	}

	@Test
	public void testSimplePatternMatchesNoUserAgentOnRedirect() {
		_setUpRedirectEntries(
			_mockRedirectEntry(
				"xyz", null, false, "^abc",
				RedirectEntryConstants.USER_AGENT_BOT));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", StringPool.BLANK);

		Assert.assertEquals("xyz", redirect.getDestinationURL());

		_verifyMockInvocations();
	}

	@Test
	public void testSimplePatternMatchesUserAgentBot() {
		Mockito.when(
			_userAgentMatcher.isCrawlerUserAgent(Mockito.anyString())
		).thenReturn(
			true
		);

		_setUpRedirectEntries(
			_mockRedirectEntry(
				"xyz", null, false, "^abc",
				RedirectEntryConstants.USER_AGENT_BOT));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", "CrawlerBot");

		Assert.assertEquals("xyz", redirect.getDestinationURL());

		_verifyMockInvocations();
	}

	@Test
	public void testSimplePatternSingleMatch() {
		_setUpRedirectEntries(
			_mockRedirectEntry("xyz", null, false, "^abc", StringPool.BLANK));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", StringPool.BLANK);

		Assert.assertEquals("xyz", redirect.getDestinationURL());

		_verifyMockInvocations();
	}

	@Test
	public void testSimplePatternSingleMatchesUserAgentAll() {
		Mockito.when(
			_userAgentMatcher.isCrawlerUserAgent(Mockito.anyString())
		).thenReturn(
			true
		);

		_setUpRedirectEntries(
			_mockRedirectEntry(
				"xyz", null, false, "^abc",
				RedirectEntryConstants.USER_AGENT_ALL));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", "CrawlerBot");

		Assert.assertEquals("xyz", redirect.getDestinationURL());

		_verifyMockInvocations();
	}

	@Test
	public void testSimplePatternSingleMatchesUserAgentHuman() {
		Mockito.when(
			_userAgentMatcher.isCrawlerUserAgent(Mockito.anyString())
		).thenReturn(
			false
		);

		_setUpRedirectEntries(
			_mockRedirectEntry(
				"xyz", null, false, "^abc",
				RedirectEntryConstants.USER_AGENT_HUMAN));

		RedirectProvider.Redirect redirect = _getRedirectProviderRedirect(
			"abc", "human");

		Assert.assertEquals("xyz", redirect.getDestinationURL());

		_verifyMockInvocations();
	}

	@Test
	public void testSimplePatternSingleMismatch() {
		_setUpRedirectEntries(
			_mockRedirectEntry("xyz", null, false, "^abc", StringPool.BLANK));

		Assert.assertNull(
			_getRedirectProviderRedirect("123", StringPool.BLANK));

		_verifyMockInvocations();
	}

	private RedirectProvider.Redirect _getRedirectProviderRedirect(
		String friendlyURL, String userAgent) {

		return _redirectProviderImpl.getRedirect(
			_GROUP_ID, friendlyURL, StringUtil.randomString(), userAgent);
	}

	private RedirectEntry _mockRedirectEntry(
		String destinationURL, Date expirationDate, boolean permanent,
		String sourceURL, String userAgent) {

		RedirectEntry redirectEntry = Mockito.mock(RedirectEntry.class);

		Mockito.when(
			redirectEntry.getDestinationURL()
		).thenReturn(
			destinationURL
		);

		Mockito.when(
			redirectEntry.getExpirationDate()
		).thenReturn(
			expirationDate
		);

		Mockito.when(
			redirectEntry.getSourceURL()
		).thenReturn(
			sourceURL
		);

		Mockito.when(
			redirectEntry.getUserAgent()
		).thenReturn(
			userAgent
		);

		Mockito.when(
			redirectEntry.isPermanent()
		).thenReturn(
			permanent
		);

		return redirectEntry;
	}

	private void _setUpRedirectEntries(RedirectEntry... redirectEntries) {
		Mockito.when(
			_redirectEntryLocalService.getRedirectEntries(
				_GROUP_ID, RedirectEntryConstants.TYPE_PATTERN,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS)
		).thenReturn(
			Arrays.asList(redirectEntries)
		);
	}

	private void _verifyMockInvocations() {
		Mockito.verify(
			_redirectEntryLocalService, Mockito.times(1)
		).fetchRedirectEntry(
			Mockito.eq(_GROUP_ID), Mockito.anyString(), Mockito.eq(false)
		);

		Mockito.verify(
			_redirectEntryLocalService, Mockito.times(1)
		).fetchRedirectEntry(
			Mockito.eq(_GROUP_ID), Mockito.anyString(), Mockito.eq(true)
		);
	}

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private final RedirectEntryLocalService _redirectEntryLocalService =
		Mockito.mock(RedirectEntryLocalService.class);
	private final RedirectProviderImpl _redirectProviderImpl =
		new RedirectProviderImpl();
	private final UserAgentMatcher _userAgentMatcher = Mockito.mock(
		UserAgentMatcher.class);

}