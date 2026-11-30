/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.util;

import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.search.web.internal.facet.display.context.BucketDisplayContext;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Rodrigo Guedes de Souza
 */
public class BucketDisplayContextUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testFetchOrder() {
		Assert.assertNull(BucketDisplayContextUtil.fetchOrder(false, null));

		String order = RandomTestUtil.randomString();

		Assert.assertEquals(
			order, BucketDisplayContextUtil.fetchOrder(false, order));
		Assert.assertEquals(
			"key:asc", BucketDisplayContextUtil.fetchOrder(true, order));
	}

	@Test
	public void testHideFrequencies() {
		BucketDisplayContext bucketDisplayContext = new BucketDisplayContext();

		bucketDisplayContext.setFrequency(RandomTestUtil.randomInt());
		bucketDisplayContext.setFrequencyVisible(true);
		bucketDisplayContext.setPopularity(RandomTestUtil.randomInt());

		BucketDisplayContextUtil.hideFrequencies(
			Collections.singletonList(bucketDisplayContext));

		Assert.assertEquals(0, bucketDisplayContext.getFrequency());
		Assert.assertFalse(bucketDisplayContext.isFrequencyVisible());
		Assert.assertEquals(1, bucketDisplayContext.getPopularity());
	}

}