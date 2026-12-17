/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.data.set.url;

import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Juanjo Fernandez
 */
public class FDSAPIURLUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetTokenNames() {
		Assert.assertEquals(
			Collections.emptySet(),
			FDSAPIURLUtil.getTokenNames("/o/app/endpoint"));
		Assert.assertEquals(
			Collections.emptySet(),
			FDSAPIURLUtil.getTokenNames("/o/app/{siteId/endpoint"));
		Assert.assertEquals(
			SetUtil.fromArray("endpointId", "siteId"),
			FDSAPIURLUtil.getTokenNames(
				"/o/app/{siteId}/endpoint/{endpointId}/{siteId}"));
		Assert.assertEquals(
			Collections.emptySet(), FDSAPIURLUtil.getTokenNames(null));
	}

	@Test
	public void testHasTokens() {
		Assert.assertFalse(FDSAPIURLUtil.hasTokens("/o/app/endpoint"));
		Assert.assertFalse(FDSAPIURLUtil.hasTokens("/o/app/siteId}/endpoint"));
		Assert.assertFalse(FDSAPIURLUtil.hasTokens("/o/app/{siteId/endpoint"));
		Assert.assertTrue(FDSAPIURLUtil.hasTokens("/o/app/{siteId}/endpoint"));
		Assert.assertTrue(
			FDSAPIURLUtil.hasTokens("/o/app/{siteId}/endpoint/{endpointId}"));
		Assert.assertFalse(FDSAPIURLUtil.hasTokens(null));
	}

}