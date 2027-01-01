/**
 * SPDX-FileCopyrightText: (c) 2027 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.website.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.model.ListType;
import com.liferay.portal.kernel.model.ListTypeConstants;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.Website;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.ListTypeLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.WebsiteService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.OrganizationTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Shuyang Zhou
 */
@RunWith(Arquillian.class)
public class WebsiteServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_listType = _listTypeLocalService.addListType(
			RandomTestUtil.nextLong(), RandomTestUtil.randomString(),
			ListTypeConstants.ORGANIZATION_WEBSITE);
		_organization = OrganizationTestUtil.addOrganization();
	}

	@Test
	public void testAddWebsiteWithDifferentCompany() throws Exception {
		try {
			_websiteService.addWebsite(
				null, Organization.class.getName(),
				_organization.getOrganizationId(),
				"http://" + RandomTestUtil.randomString() + ".com",
				_listType.getListTypeId(), false, new ServiceContext());

			Assert.fail();
		}
		catch (PrincipalException principalException) {
			Assert.assertSame(
				PrincipalException.class, principalException.getClass());
		}
	}

	@Test
	public void testUpdateWebsiteWithDifferentCompany() throws Exception {
		Website website = OrganizationTestUtil.addWebsite(_organization);

		try {
			_websiteService.updateWebsite(
				website.getExternalReferenceCode(), website.getWebsiteId(),
				website.getUrl(), _listType.getListTypeId(),
				website.isPrimary());

			Assert.fail();
		}
		catch (PrincipalException principalException) {
			Assert.assertSame(
				PrincipalException.class, principalException.getClass());
		}
	}

	@DeleteAfterTestRun
	private ListType _listType;

	@Inject
	private ListTypeLocalService _listTypeLocalService;

	@DeleteAfterTestRun
	private Organization _organization;

	@Inject
	private WebsiteService _websiteService;

}