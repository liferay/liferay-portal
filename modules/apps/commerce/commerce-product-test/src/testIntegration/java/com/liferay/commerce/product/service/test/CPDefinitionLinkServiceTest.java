/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.product.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CPDefinitionLink;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.service.CPDefinitionLinkLocalService;
import com.liferay.commerce.product.service.CPDefinitionLinkService;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.runner.RunWith;

/**
 * @author Andrea Sbarra
 */
@RunWith(Arquillian.class)
public class CPDefinitionLinkServiceTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_commerceCatalog1 = _addCommerceCatalog();

		_cpDefinition = CPTestUtil.addCPDefinition(
			_commerceCatalog1.getGroupId());

		_commerceCatalog2 = _addCommerceCatalog();

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			_commerceCatalog1.getCompanyId(), CommerceCatalog.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_commerceCatalog1.getCommerceCatalogId()),
			_role.getRoleId(), new String[] {ActionKeys.UPDATE});

		_user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(_role.getRoleId(), _user);
	}

	@Test
	@TestInfo("LPD-120842")
	public void testAddCPDefinitionLink() throws Exception {
		CPDefinition cpDefinition1 = CPTestUtil.addCPDefinition(
			_commerceCatalog1.getGroupId());
		CPDefinition cpDefinition2 = CPTestUtil.addCPDefinition(
			_commerceCatalog2.getGroupId());

		String type = RandomTestUtil.randomString();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			CPDefinitionLink cpDefinitionLink = _addCPDefinitionLink(
				cpDefinition1, type);

			Assert.assertEquals(
				cpDefinition1.getCProductId(),
				cpDefinitionLink.getCProductId());

			_assertMustHavePermission(
				_commerceCatalog2,
				() -> _addCPDefinitionLink(cpDefinition2, type));
		}
	}

	@Test
	@TestInfo("LPD-120842")
	public void testUpdateCPDefinitionLinks() throws Exception {
		CPDefinition cpDefinition1 = CPTestUtil.addCPDefinition(
			_commerceCatalog1.getGroupId());
		CPDefinition cpDefinition2 = CPTestUtil.addCPDefinition(
			_commerceCatalog2.getGroupId());

		String type = RandomTestUtil.randomString();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_updateCPDefinitionLinks(type, cpDefinition1.getCPDefinitionId());

			_assertMustHavePermission(
				_commerceCatalog2,
				() -> _updateCPDefinitionLinks(
					type, cpDefinition1.getCPDefinitionId(),
					cpDefinition2.getCPDefinitionId()));
		}

		Assert.assertEquals(
			1,
			_cpDefinitionLinkLocalService.getCPDefinitionLinksCount(
				_cpDefinition.getCPDefinitionId(), type));
	}

	private CPDefinitionLink _addCPDefinitionLink(
			CPDefinition cpDefinition, String type)
		throws Exception {

		return _cpDefinitionLinkService.addCPDefinitionLink(
			_cpDefinition.getCPDefinitionId(), cpDefinition.getCProductId(), 1,
			1, 2026, 1, 1, 0, 0, 0, 0, 0, true, 0, type,
			ServiceContextTestUtil.getServiceContext(
				_commerceCatalog1.getGroupId()));
	}

	private CommerceCatalog _addCommerceCatalog() throws Exception {
		return CommerceTestUtil.addCommerceCatalog(
			TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
			TestPropsValues.getUserId(), RandomTestUtil.randomString());
	}

	private void _assertMustHavePermission(
		CommerceCatalog commerceCatalog, ThrowingRunnable throwingRunnable) {

		PrincipalException.MustHavePermission principalException =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class, throwingRunnable);

		Assert.assertEquals(
			commerceCatalog.getCommerceCatalogId(),
			principalException.resourceId);
	}

	private void _updateCPDefinitionLinks(String type, long... cpDefinitionIds)
		throws Exception {

		_cpDefinitionLinkService.updateCPDefinitionLinks(
			_cpDefinition.getCPDefinitionId(), cpDefinitionIds, type,
			ServiceContextTestUtil.getServiceContext(
				_commerceCatalog1.getGroupId()));
	}

	private CommerceCatalog _commerceCatalog1;
	private CommerceCatalog _commerceCatalog2;
	private CPDefinition _cpDefinition;

	@Inject
	private CPDefinitionLinkLocalService _cpDefinitionLinkLocalService;

	@Inject
	private CPDefinitionLinkService _cpDefinitionLinkService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private Role _role;
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}