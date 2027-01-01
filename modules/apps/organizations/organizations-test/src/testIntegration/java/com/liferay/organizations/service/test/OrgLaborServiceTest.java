/**
 * SPDX-FileCopyrightText: (c) 2027 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.organizations.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.model.ListType;
import com.liferay.portal.kernel.model.ListTypeConstants;
import com.liferay.portal.kernel.model.OrgLabor;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.ListTypeLocalService;
import com.liferay.portal.kernel.service.OrgLaborService;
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
public class OrgLaborServiceTest {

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
			ListTypeConstants.ORGANIZATION_SERVICE);
		_organization = OrganizationTestUtil.addOrganization();
	}

	@Test
	public void testAddOrgLaborWithDifferentCompany() throws Exception {
		try {
			_orgLabor = _orgLaborService.addOrgLabor(
				_organization.getOrganizationId(), _listType.getListTypeId(), 0,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);

			Assert.fail();
		}
		catch (PrincipalException principalException) {
			Assert.assertSame(
				PrincipalException.class, principalException.getClass());
		}
	}

	@Test
	public void testUpdateOrgLaborWithDifferentCompany() throws Exception {
		_orgLabor = OrganizationTestUtil.addOrgLabor(_organization);

		try {
			_orgLaborService.updateOrgLabor(
				_orgLabor.getOrgLaborId(), _listType.getListTypeId(), 0, 0, 0,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);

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
	private OrgLabor _orgLabor;

	@Inject
	private OrgLaborService _orgLaborService;

	@DeleteAfterTestRun
	private Organization _organization;

}