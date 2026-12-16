/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.navigation.menu.web.internal.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.site.navigation.constants.SiteNavigationConstants;
import com.liferay.site.navigation.model.SiteNavigationMenu;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Lourdes Fernández Besada
 */
public class SiteNavigationMenuCDNCacheTagsContributorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-115753")
	public void testContribute() throws Exception {
		_testContribute(
			false, false, null, SiteNavigationConstants.TYPE_DEFAULT);
		_testContribute(
			false, true, SiteNavigationConstants.TYPE_DEFAULT,
			SiteNavigationConstants.TYPE_DEFAULT);
		_testContribute(
			false, true, SiteNavigationConstants.TYPE_DEFAULT, null);
		_testContribute(
			true, false, null, SiteNavigationConstants.TYPE_PRIMARY);
		_testContribute(
			true, true, SiteNavigationConstants.TYPE_DEFAULT,
			SiteNavigationConstants.TYPE_PRIMARY);
		_testContribute(
			true, true, SiteNavigationConstants.TYPE_PRIMARY,
			SiteNavigationConstants.TYPE_DEFAULT);
		_testContribute(
			true, true, SiteNavigationConstants.TYPE_PRIMARY,
			SiteNavigationConstants.TYPE_PRIMARY);
		_testContribute(true, true, SiteNavigationConstants.TYPE_PRIMARY, null);
	}

	@Test
	@TestInfo("LPD-115753")
	public void testGetCDNPurgeMode() {
		_testGetCDNPurgeMode(
			CDNPurgeMode.SKIP, null, SiteNavigationConstants.TYPE_DEFAULT);
		_testGetCDNPurgeMode(
			CDNPurgeMode.SOFT, SiteNavigationConstants.TYPE_DEFAULT,
			SiteNavigationConstants.TYPE_DEFAULT);
		_testGetCDNPurgeMode(
			CDNPurgeMode.SOFT, SiteNavigationConstants.TYPE_DEFAULT,
			SiteNavigationConstants.TYPE_PRIMARY);
		_testGetCDNPurgeMode(
			CDNPurgeMode.SOFT, SiteNavigationConstants.TYPE_DEFAULT, null);
		_testGetCDNPurgeMode(
			CDNPurgeMode.SOFT, SiteNavigationConstants.TYPE_PRIMARY,
			SiteNavigationConstants.TYPE_DEFAULT);
		_testGetCDNPurgeMode(
			CDNPurgeMode.SOFT, SiteNavigationConstants.TYPE_PRIMARY,
			SiteNavigationConstants.TYPE_PRIMARY);
		_testGetCDNPurgeMode(
			CDNPurgeMode.SOFT, SiteNavigationConstants.TYPE_PRIMARY, null);
		_testGetCDNPurgeMode(
			CDNPurgeMode.SOFT, null, SiteNavigationConstants.TYPE_PRIMARY);
	}

	private SiteNavigationMenu _mockSiteNavigationMenu(
		long groupId, long siteNavigationMenuId, Integer type) {

		if (type == null) {
			return null;
		}

		SiteNavigationMenu siteNavigationMenu = Mockito.mock(
			SiteNavigationMenu.class);

		Mockito.when(
			siteNavigationMenu.getGroupId()
		).thenReturn(
			groupId
		);

		Mockito.when(
			siteNavigationMenu.getModelClassName()
		).thenReturn(
			SiteNavigationMenu.class.getName()
		);

		Mockito.when(
			siteNavigationMenu.getPrimaryKeyObj()
		).thenReturn(
			siteNavigationMenuId
		);

		Mockito.when(
			siteNavigationMenu.getSiteNavigationMenuId()
		).thenReturn(
			siteNavigationMenuId
		);

		Mockito.when(
			siteNavigationMenu.getType()
		).thenReturn(
			type
		);

		return siteNavigationMenu;
	}

	private void _testContribute(
			boolean expectGroupTag, boolean expectSpecificTag,
			Integer originalType, Integer type)
		throws Exception {

		CDNCacheTagBuilder cdnCacheTagBuilder = Mockito.mock(
			CDNCacheTagBuilder.class);

		long groupId = RandomTestUtil.randomLong();
		long siteNavigationMenuId = RandomTestUtil.randomLong();

		SiteNavigationMenu originalSiteNavigationMenu = _mockSiteNavigationMenu(
			groupId, siteNavigationMenuId, originalType);
		SiteNavigationMenu siteNavigationMenu = _mockSiteNavigationMenu(
			groupId, siteNavigationMenuId, type);

		_siteNavigationMenuCDNCacheTagsContributor.contribute(
			cdnCacheTagBuilder, siteNavigationMenu, originalSiteNavigationMenu);

		Mockito.verify(
			cdnCacheTagBuilder, Mockito.times(expectSpecificTag ? 1 : 0)
		).add(
			SiteNavigationMenu.class.getName(), siteNavigationMenuId
		);

		Mockito.verify(
			cdnCacheTagBuilder, Mockito.times(expectGroupTag ? 1 : 0)
		).add(
			Group.class.getName(), groupId
		);
	}

	private void _testGetCDNPurgeMode(
		CDNPurgeMode expectedCDNPurgeMode, Integer originalType, Integer type) {

		long groupId = RandomTestUtil.randomLong();
		long siteNavigationMenuId = RandomTestUtil.randomLong();

		Assert.assertEquals(
			expectedCDNPurgeMode,
			_siteNavigationMenuCDNCacheTagsContributor.getCDNPurgeMode(
				_mockSiteNavigationMenu(groupId, siteNavigationMenuId, type),
				_mockSiteNavigationMenu(
					groupId, siteNavigationMenuId, originalType)));
	}

	private final SiteNavigationMenuCDNCacheTagsContributor
		_siteNavigationMenuCDNCacheTagsContributor =
			new SiteNavigationMenuCDNCacheTagsContributor();

}