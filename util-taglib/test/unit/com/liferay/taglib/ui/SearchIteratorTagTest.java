/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.taglib.ui;

import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Brian Wulbern
 */
public class SearchIteratorTagTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-118197")
	public void testGetPage() {
		SearchIteratorTag<Object> searchIteratorTag = new SearchIteratorTag<>();

		searchIteratorTag.setDisplayStyle("icon");
		searchIteratorTag.setMarkupView("lexicon");

		Assert.assertEquals(
			"/html/taglib/ui/search_iterator/icon.jsp",
			searchIteratorTag.getPage());

		searchIteratorTag.setDisplayStyle(RandomTestUtil.randomString());

		Assert.assertEquals(
			"/html/taglib/ui/search_iterator/list.jsp",
			searchIteratorTag.getPage());
	}

}