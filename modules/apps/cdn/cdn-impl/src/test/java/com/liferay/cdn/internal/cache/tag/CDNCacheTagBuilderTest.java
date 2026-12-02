/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.ArrayList;
import java.util.Arrays;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNCacheTagBuilderTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-118828")
	public void testBuild() {
		String cacheTagNamespace = RandomTestUtil.randomString();

		CDNCacheTagBuilder cdnCacheTagBuilder = new CDNCacheTagBuilder(
			cacheTagNamespace);

		long classNameId = RandomTestUtil.randomLong();
		long companyId = RandomTestUtil.randomLong();
		long groupId = RandomTestUtil.randomLong();
		long plid = RandomTestUtil.randomLong();

		cdnCacheTagBuilder.add(Company.class.getName(), companyId);
		cdnCacheTagBuilder.add(Group.class.getName(), groupId);
		cdnCacheTagBuilder.add(Layout.class.getName(), plid);
		cdnCacheTagBuilder.add(Layout.class.getName(), plid);
		cdnCacheTagBuilder.add(
			User.class.getName(), RandomTestUtil.randomLong());
		cdnCacheTagBuilder.addCollection(classNameId, groupId);
		cdnCacheTagBuilder.addCollection(classNameId, groupId);
		cdnCacheTagBuilder.addOverflow(groupId);

		Assert.assertEquals(
			Arrays.asList(
				cacheTagNamespace + "c" + companyId,
				cacheTagNamespace + "s" + groupId,
				cacheTagNamespace + "p" + plid,
				StringBundler.concat(
					cacheTagNamespace, "l", groupId, "-", classNameId),
				cacheTagNamespace + "x" + groupId),
			new ArrayList<>(cdnCacheTagBuilder.build()));
	}

}