/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.web.internal.display.context;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PrefsProps;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Balázs Sáfrány-Kovalik
 */
public class LayoutMarkdownDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_layout.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			_layout.getFriendlyURL(LocaleUtil.HUNGARY)
		).thenReturn(
			"/kezdolap"
		);

		Mockito.when(
			_layout.getFriendlyURL(LocaleUtil.US)
		).thenReturn(
			"/home"
		);

		Mockito.when(
			_language.getAvailableLocales(_GROUP_ID)
		).thenReturn(
			new LinkedHashSet<>(
				Arrays.asList(LocaleUtil.HUNGARY, LocaleUtil.US))
		);

		Mockito.when(
			_portal.getCanonicalURL(
				Mockito.nullable(String.class), Mockito.eq(_themeDisplay),
				Mockito.eq(_layout), Mockito.eq(true), Mockito.eq(false))
		).thenReturn(
			_PORTAL_URL + "/home"
		);

		Mockito.when(
			_portal.getI18nPathLanguageId(LocaleUtil.HUNGARY, "hu_HU")
		).thenReturn(
			"hu"
		);

		Mockito.when(
			_portal.getPathContext()
		).thenReturn(
			StringPool.BLANK
		);

		Mockito.when(
			_portal.getSiteDefaultLocale(_GROUP_ID)
		).thenReturn(
			LocaleUtil.US
		);

		Mockito.when(
			_prefsProps.getInteger(
				Mockito.anyLong(),
				Mockito.eq(PropsKeys.LOCALE_PREPEND_FRIENDLY_URL_STYLE))
		).thenReturn(
			1
		);
	}

	@Test
	@TestInfo("LPD-114540")
	public void testGetMarkdownURLs() throws Exception {
		_testGetMarkdownURLs();
		_testGetMarkdownURLsWithNullLayout();
		_testGetMarkdownURLsWithPathContext();
		_testGetMarkdownURLsWithStyleAlwaysPrepend();
		_testGetMarkdownURLsWithStyleNeverPrepend();
	}

	private Map<String, String> _getMarkdownURLs(Layout layout)
		throws Exception {

		LayoutMarkdownDisplayContext layoutMarkdownDisplayContext =
			new LayoutMarkdownDisplayContext(
				_language, layout, null, null, null, null, null, _portal,
				_prefsProps, null, null);

		return ReflectionTestUtil.invoke(
			layoutMarkdownDisplayContext, "_getMarkdownURLs",
			new Class<?>[] {Layout.class, ThemeDisplay.class}, layout,
			_themeDisplay);
	}

	private void _testGetMarkdownURLs() throws Exception {
		Map<String, String> markdownURLs = _getMarkdownURLs(_layout);

		Assert.assertEquals(
			_PORTAL_URL + "/home.md", markdownURLs.get("en_US"));

		Assert.assertEquals(
			_PORTAL_URL + "/hu/kezdolap.md", markdownURLs.get("hu_HU"));
	}

	private void _testGetMarkdownURLsWithNullLayout() throws Exception {
		Map<String, String> markdownURLs = _getMarkdownURLs(null);

		Assert.assertTrue(markdownURLs.isEmpty());
	}

	private void _testGetMarkdownURLsWithPathContext() throws Exception {
		Mockito.when(
			_portal.getPathContext()
		).thenReturn(
			_PATH_CONTEXT
		);

		Mockito.when(
			_portal.getCanonicalURL(
				Mockito.nullable(String.class), Mockito.eq(_themeDisplay),
				Mockito.eq(_layout), Mockito.eq(true), Mockito.eq(false))
		).thenReturn(
			_PORTAL_URL + _PATH_CONTEXT + "/home"
		);

		Map<String, String> markdownURLs = _getMarkdownURLs(_layout);

		Assert.assertEquals(
			_PORTAL_URL + _PATH_CONTEXT + "/hu/kezdolap.md",
			markdownURLs.get("hu_HU"));

		Mockito.when(
			_portal.getPathContext()
		).thenReturn(
			StringPool.BLANK
		);

		Mockito.when(
			_portal.getCanonicalURL(
				Mockito.nullable(String.class), Mockito.eq(_themeDisplay),
				Mockito.eq(_layout), Mockito.eq(true), Mockito.eq(false))
		).thenReturn(
			_PORTAL_URL + "/home"
		);
	}

	private void _testGetMarkdownURLsWithStyleAlwaysPrepend() throws Exception {
		Mockito.when(
			_prefsProps.getInteger(
				Mockito.anyLong(),
				Mockito.eq(PropsKeys.LOCALE_PREPEND_FRIENDLY_URL_STYLE))
		).thenReturn(
			2
		);

		Mockito.when(
			_portal.getI18nPathLanguageId(LocaleUtil.US, "en_US")
		).thenReturn(
			"en"
		);

		Map<String, String> markdownURLs = _getMarkdownURLs(_layout);

		Assert.assertEquals(
			_PORTAL_URL + "/en/home.md", markdownURLs.get("en_US"));

		Assert.assertEquals(
			_PORTAL_URL + "/hu/kezdolap.md", markdownURLs.get("hu_HU"));

		Mockito.when(
			_prefsProps.getInteger(
				Mockito.anyLong(),
				Mockito.eq(PropsKeys.LOCALE_PREPEND_FRIENDLY_URL_STYLE))
		).thenReturn(
			1
		);
	}

	private void _testGetMarkdownURLsWithStyleNeverPrepend() throws Exception {
		Mockito.when(
			_prefsProps.getInteger(
				Mockito.anyLong(),
				Mockito.eq(PropsKeys.LOCALE_PREPEND_FRIENDLY_URL_STYLE))
		).thenReturn(
			0
		);

		Map<String, String> markdownURLs = _getMarkdownURLs(_layout);

		Assert.assertEquals(
			_PORTAL_URL + "/home.md", markdownURLs.get("en_US"));

		Assert.assertEquals(
			_PORTAL_URL + "/kezdolap.md", markdownURLs.get("hu_HU"));

		Mockito.when(
			_prefsProps.getInteger(
				Mockito.anyLong(),
				Mockito.eq(PropsKeys.LOCALE_PREPEND_FRIENDLY_URL_STYLE))
		).thenReturn(
			1
		);
	}

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final String _PATH_CONTEXT =
		StringPool.SLASH + RandomTestUtil.randomString();

	private static final String _PORTAL_URL = StringBundler.concat(
		"http://", RandomTestUtil.randomString(), ":8080");

	private final Language _language = Mockito.mock(Language.class);
	private final Layout _layout = Mockito.mock(Layout.class);
	private final Portal _portal = Mockito.mock(Portal.class);
	private final PrefsProps _prefsProps = Mockito.mock(PrefsProps.class);
	private final ThemeDisplay _themeDisplay = Mockito.mock(ThemeDisplay.class);

}