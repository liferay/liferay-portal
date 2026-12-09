/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.settings.rest.internal.util.comparator;

import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupWrapper;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class IgnoreCaseOrderByComparatorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testCompare() {
		IgnoreCaseOrderByComparator ignoreCaseOrderByComparator =
			new IgnoreCaseOrderByComparator(
				new Object[] {"name", true, "friendlyURL", false},
				LocaleUtil.US);

		Assert.assertEquals(
			0,
			ignoreCaseOrderByComparator.compare(
				_createGroup("/a", "a"), _createGroup("/a", "A")));
		Assert.assertEquals(
			1,
			ignoreCaseOrderByComparator.compare(
				_createGroup("/a", "a"), _createGroup("/b", "A")));
		Assert.assertEquals(
			-1,
			ignoreCaseOrderByComparator.compare(
				_createGroup("/a", "a"), _createGroup("/a", "B")));
	}

	private Group _createGroup(String friendlyURL, String name) {
		return new GroupWrapper(null) {

			@Override
			public Map<String, Object> getModelAttributes() {
				return HashMapBuilder.<String, Object>put(
					"friendlyURL", friendlyURL
				).put(
					"name", name
				).build();
			}

		};
	}

}