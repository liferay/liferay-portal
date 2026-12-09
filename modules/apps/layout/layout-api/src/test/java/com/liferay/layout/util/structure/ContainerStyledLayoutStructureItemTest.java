/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.util.structure;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Balázs Sáfrány-Kovalik
 */
public class ContainerStyledLayoutStructureItemTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-119710")
	public void testUpdateItemConfigWithHTMLTag() {
		ContainerStyledLayoutStructureItem containerStyledLayoutStructureItem =
			new ContainerStyledLayoutStructureItem(
				RandomTestUtil.randomString());

		containerStyledLayoutStructureItem.updateItemConfig(
			JSONUtil.put("htmlTag", "section"));

		Assert.assertEquals(
			"section", containerStyledLayoutStructureItem.getHtmlTag());

		containerStyledLayoutStructureItem.updateItemConfig(
			JSONUtil.put("htmlTag", "main"));

		Assert.assertEquals(
			"section", containerStyledLayoutStructureItem.getHtmlTag());

		containerStyledLayoutStructureItem.updateItemConfig(
			JSONUtil.put("htmlTag", RandomTestUtil.randomString()));

		Assert.assertEquals(
			"section", containerStyledLayoutStructureItem.getHtmlTag());

		containerStyledLayoutStructureItem.updateItemConfig(
			JSONUtil.put("htmlTag", StringPool.BLANK));

		Assert.assertEquals(
			StringPool.BLANK, containerStyledLayoutStructureItem.getHtmlTag());
	}

}