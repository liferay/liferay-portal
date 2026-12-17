/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.knowledge.base.util.comparator;

import com.liferay.knowledge.base.model.KBArticle;
import com.liferay.knowledge.base.model.KBArticleWrapper;
import com.liferay.knowledge.base.model.KBFolder;
import com.liferay.knowledge.base.model.KBFolderWrapper;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class KBObjectsViewCountComparatorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testCompare() {
		KBObjectsViewCountComparator<Object> kbObjectsViewCountComparator =
			KBObjectsViewCountComparator.getInstance(true);

		Assert.assertEquals(
			1,
			kbObjectsViewCountComparator.compare(
				_getKBArticle("b"), _getKBArticle("a")));
		Assert.assertEquals(
			1,
			kbObjectsViewCountComparator.compare(
				_getKBFolder("b"), _getKBFolder("a")));
	}

	private KBArticle _getKBArticle(String title) {
		return new KBArticleWrapper(null) {

			@Override
			public double getPriority() {
				return 1.0;
			}

			@Override
			public String getTitle() {
				return title;
			}

			@Override
			public long getViewCount() {
				return 1;
			}

		};
	}

	private KBFolder _getKBFolder(String name) {
		return new KBFolderWrapper(null) {

			@Override
			public String getName() {
				return name;
			}

		};
	}

}