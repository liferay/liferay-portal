/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.internal.ml.embedding.util;

import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class TextExtractionUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testExtractSentences() {
		Assert.assertEquals(
			"One two. Three four. ",
			TextExtractionUtil.extractSentences(25, _TEXT, "beginning"));
		Assert.assertEquals(
			"Five six. Seven eight.",
			TextExtractionUtil.extractSentences(25, _TEXT, "end"));
		Assert.assertEquals(
			"Three four. Five six. ",
			TextExtractionUtil.extractSentences(26, _TEXT, "middle"));
	}

	private static final String _TEXT =
		"One two. Three four. Five six. Seven eight.";

}