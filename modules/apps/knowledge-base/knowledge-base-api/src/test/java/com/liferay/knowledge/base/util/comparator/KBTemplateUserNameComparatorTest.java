/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.knowledge.base.util.comparator;

import com.liferay.knowledge.base.model.KBTemplate;
import com.liferay.knowledge.base.model.KBTemplateWrapper;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class KBTemplateUserNameComparatorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testCompare() {
		KBTemplateUserNameComparator kbTemplateUserNameComparator =
			KBTemplateUserNameComparator.getInstance(true);

		Assert.assertEquals(
			1,
			kbTemplateUserNameComparator.compare(
				_getKBTemplate("b"), _getKBTemplate("a")));
	}

	private KBTemplate _getKBTemplate(String title) {
		return new KBTemplateWrapper(null) {

			@Override
			public String getTitle() {
				return title;
			}

			@Override
			public String getUserName() {
				return "user";
			}

		};
	}

}