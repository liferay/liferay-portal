/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.converter.internal;

import com.liferay.layout.markdown.converter.LayoutMarkdownConverter;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Balázs Sáfrány-Kovalik
 */
public class FlexmarkLayoutMarkdownConverterTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-114541")
	public void testConvert() {
		_testConvertBlank();
		_testConvertEmpty();
		_testConvertHeading();
		_testConvertImage();
		_testConvertLink();
		_testConvertNestedMarkup();
		_testConvertNull();
		_testConvertPage();
		_testConvertParagraph();
		_testConvertScript();
		_testConvertUnorderedList();
	}

	private void _testConvertBlank() {
		Assert.assertEquals("", _layoutMarkdownConverter.convert("   "));
	}

	private void _testConvertEmpty() {
		Assert.assertEquals("", _layoutMarkdownConverter.convert(""));
	}

	private void _testConvertHeading() {
		Assert.assertEquals(
			"# Title\n\n", _layoutMarkdownConverter.convert("<h1>Title</h1>"));
	}

	private void _testConvertImage() {
		Assert.assertEquals(
			"![Logo](/documents/20121/0/logo.png)\n",
			_layoutMarkdownConverter.convert(
				"<p><img src=\"/documents/20121/0/logo.png\" alt=\"Logo\" />" +
					"</p>"));
	}

	private void _testConvertLink() {
		Assert.assertEquals(
			"[Liferay](https://liferay.com)\n",
			_layoutMarkdownConverter.convert(
				"<p><a href=\"https://liferay.com\">Liferay</a></p>"));
	}

	private void _testConvertNestedMarkup() {
		Assert.assertEquals(
			"## Section\n\nA **bold** word.\n",
			_layoutMarkdownConverter.convert(
				"<div><div><h2>Section</h2><div><p>A <strong>bold</strong> " +
					"word.</p></div></div></div>"));
	}

	private void _testConvertNull() {
		Assert.assertEquals("", _layoutMarkdownConverter.convert(null));
	}

	private void _testConvertPage() {
		Assert.assertEquals(
			"# Title\n\nIntro with [a link](/page).\n" +
				"![Pic](/o/img.png)\n\n* One\n\n",
			_layoutMarkdownConverter.convert(
				"<div><h1>Title</h1><p>Intro with <a href=\"/page\">a link" +
					"</a>.</p><img src=\"/o/img.png\" alt=\"Pic\"><ul>" +
						"<li>One</li></ul><script>alert(1);</script></div>"));
	}

	private void _testConvertParagraph() {
		Assert.assertEquals(
			"Hello world.\n",
			_layoutMarkdownConverter.convert("<p>Hello world.</p>"));
	}

	private void _testConvertScript() {
		Assert.assertEquals(
			"Before.\n\nAfter.\n",
			_layoutMarkdownConverter.convert(
				"<div><p>Before.</p><script>var x = 1;</script>" +
					"<p>After.</p></div>"));
	}

	private void _testConvertUnorderedList() {
		Assert.assertEquals(
			"* One\n* Two\n",
			_layoutMarkdownConverter.convert(
				"<ul><li>One</li><li>Two</li></ul>"));
	}

	private final LayoutMarkdownConverter _layoutMarkdownConverter =
		new FlexmarkLayoutMarkdownConverter();

}