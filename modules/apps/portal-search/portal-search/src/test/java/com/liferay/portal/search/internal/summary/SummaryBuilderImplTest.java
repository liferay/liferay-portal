/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.internal.summary;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.search.highlight.HighlightUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.search.summary.Summary;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author André de Oliveira
 */
public class SummaryBuilderImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testContent() {
		String content = RandomTestUtil.randomString();

		_builder.content(content);

		Summary summary = _builder.build();

		Assert.assertEquals(content, summary.getContent());
	}

	@Test
	public void testContentHighlight() {
		_builder.content(
			StringBundler.concat(
				"AAA<strong>BBB</strong>CCC", HighlightUtil.HIGHLIGHT_TAG_OPEN,
				"DDD<strong>EEE</strong>FFF", HighlightUtil.HIGHLIGHT_TAG_CLOSE,
				"GGG<strong>HHH</strong>III"));
		_builder.highlight(true);

		Summary summary = _builder.build();

		Assert.assertEquals(
			StringBundler.concat(
				"AAA&lt;strong&gt;BBB&lt;/strong&gt;CCC",
				HighlightUtil.HIGHLIGHTS[0],
				"DDD&lt;strong&gt;EEE&lt;/strong&gt;FFF",
				HighlightUtil.HIGHLIGHTS[1],
				"GGG&lt;strong&gt;HHH&lt;/strong&gt;III"),
			summary.getContent());
	}

	@Test
	public void testContentHighlightUnescaped() {
		_builder.content(
			StringBundler.concat(
				"AAA<strong>BBB</strong>CCC", HighlightUtil.HIGHLIGHT_TAG_OPEN,
				"DDD<strong>EEE</strong>FFF", HighlightUtil.HIGHLIGHT_TAG_CLOSE,
				"GGG<strong>HHH</strong>III"));
		_builder.escape(false);
		_builder.highlight(true);

		Summary summary = _builder.build();

		Assert.assertEquals(
			StringBundler.concat(
				"AAA<strong>BBB</strong>CCC", HighlightUtil.HIGHLIGHTS[0],
				"DDD<strong>EEE</strong>FFF", HighlightUtil.HIGHLIGHTS[1],
				"GGG<strong>HHH</strong>III"),
			summary.getContent());
	}

	@Test
	public void testMaxContentLength() {
		String content = "12345678";

		testMaxContentLength(content, -99, content);
		testMaxContentLength(content, 0, content);
		testMaxContentLength(content, 2, "12");
		testMaxContentLength(content, 3, "...");
		testMaxContentLength(content, 4, "1...");
		testMaxContentLength(content, 7, "1234...");
		testMaxContentLength(content, 8, content);
		testMaxContentLength(content, 99, content);
	}

	@Test
	public void testMaxContentLengthIgnoredForTitle() {
		String title = RandomTestUtil.randomString(8);

		_builder.title(title);

		_builder.maxContentLength(1);

		Summary summary = _builder.build();

		Assert.assertEquals(title, summary.getTitle());
	}

	@Test
	public void testMaxContentLengthWithHighlight() {
		String content = StringBundler.concat(
			"alpha ", HighlightUtil.HIGHLIGHT_TAG_OPEN, "bravo",
			HighlightUtil.HIGHLIGHT_TAG_CLOSE, " charlie");

		testMaxContentLength(
			content, -1, true,
			StringBundler.concat(
				"alpha ", HighlightUtil.HIGHLIGHTS[0], "bravo",
				HighlightUtil.HIGHLIGHTS[1], " charlie"));
		testMaxContentLength(
			content, 0, true,
			StringBundler.concat(
				"alpha ", HighlightUtil.HIGHLIGHTS[0], "bravo",
				HighlightUtil.HIGHLIGHTS[1], " charlie"));
		testMaxContentLength(content, 1, true, "a");
		testMaxContentLength(content, 2, true, "al");
		testMaxContentLength(content, 3, true, "...");
		testMaxContentLength(content, 4, true, "a...");
		testMaxContentLength(content, 13, true, "alpha...");
		testMaxContentLength(
			content, 14, true,
			StringBundler.concat(
				"alpha ", HighlightUtil.HIGHLIGHTS[0], "bravo",
				HighlightUtil.HIGHLIGHTS[1], "..."));
		testMaxContentLength(
			content, 18, true,
			StringBundler.concat(
				"alpha ", HighlightUtil.HIGHLIGHTS[0], "bravo",
				HighlightUtil.HIGHLIGHTS[1], "..."));
		testMaxContentLength(
			content, 19, true,
			StringBundler.concat(
				"alpha ", HighlightUtil.HIGHLIGHTS[0], "bravo",
				HighlightUtil.HIGHLIGHTS[1], " charlie"));
	}

	@Test
	public void testTitle() {
		String title = RandomTestUtil.randomString();

		_builder.title(title);

		Summary summary = _builder.build();

		Assert.assertEquals(title, summary.getTitle());
	}

	@Test
	public void testTitleHighlight() {
		_builder.highlight(true);
		_builder.title(
			StringBundler.concat(
				"AAA<strong>BBB</strong>CCC", HighlightUtil.HIGHLIGHT_TAG_OPEN,
				"DDD<strong>EEE</strong>FFF", HighlightUtil.HIGHLIGHT_TAG_CLOSE,
				"GGG<strong>HHH</strong>III"));

		Summary summary = _builder.build();

		Assert.assertEquals(
			StringBundler.concat(
				"AAA&lt;strong&gt;BBB&lt;/strong&gt;CCC",
				HighlightUtil.HIGHLIGHTS[0],
				"DDD&lt;strong&gt;EEE&lt;/strong&gt;FFF",
				HighlightUtil.HIGHLIGHTS[1],
				"GGG&lt;strong&gt;HHH&lt;/strong&gt;III"),
			summary.getTitle());
	}

	@Test
	public void testTitleHighlightUnescaped() {
		_builder.escape(false);
		_builder.highlight(true);
		_builder.title(
			StringBundler.concat(
				"AAA<strong>BBB</strong>CCC", HighlightUtil.HIGHLIGHT_TAG_OPEN,
				"DDD<strong>EEE</strong>FFF", HighlightUtil.HIGHLIGHT_TAG_CLOSE,
				"GGG<strong>HHH</strong>III"));

		Summary summary = _builder.build();

		Assert.assertEquals(
			StringBundler.concat(
				"AAA<strong>BBB</strong>CCC", HighlightUtil.HIGHLIGHTS[0],
				"DDD<strong>EEE</strong>FFF", HighlightUtil.HIGHLIGHTS[1],
				"GGG<strong>HHH</strong>III"),
			summary.getTitle());
	}

	protected void testMaxContentLength(
		String content, int maxContentLength, boolean highlight,
		String expected) {

		Summary.Builder builder = new Summary.Builder();

		builder.content(content);
		builder.highlight(highlight);
		builder.maxContentLength(maxContentLength);

		Summary summary = builder.build();

		Assert.assertEquals(expected, summary.getContent());
	}

	protected void testMaxContentLength(
		String content, int maxContentLength, String expected) {

		testMaxContentLength(content, maxContentLength, false, expected);
	}

	private final Summary.Builder _builder = new Summary.Builder();

}