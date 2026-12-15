/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.configuration.manager.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.site.configuration.manager.SitemapConfigurationManager;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jonathan McCann
 */
@RunWith(Arquillian.class)
public class SitemapConfigurationManagerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testGetCompanySitemapGroupIds() throws Exception {
		Group otherCompanyGroup = _groupLocalService.createGroup(
			RandomTestUtil.nextLong());

		otherCompanyGroup.setCompanyId(RandomTestUtil.nextLong());

		_groupLocalService.addGroup(otherCompanyGroup);

		Group group = GroupTestUtil.addGroup();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"com.liferay.site.internal.configuration." +
							"SitemapCompanyConfiguration",
						HashMapDictionaryBuilder.<String, Object>put(
							"companySitemapGroupIds",
							new String[] {
								String.valueOf(group.getGroupId()),
								String.valueOf(otherCompanyGroup.getGroupId())
							}
						).build())) {

			Assert.assertArrayEquals(
				new Long[] {group.getGroupId()},
				_sitemapConfigurationManager.getCompanySitemapGroupIds(
					TestPropsValues.getCompanyId()));
		}
	}

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private SitemapConfigurationManager _sitemapConfigurationManager;

}