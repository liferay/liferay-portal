/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.product.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.product.constants.CPActionKeys;
import com.liferay.commerce.product.constants.CPConstants;
import com.liferay.commerce.product.model.CPSpecificationOption;
import com.liferay.commerce.product.service.CPSpecificationOptionListTypeDefinitionRelLocalService;
import com.liferay.commerce.product.service.CPSpecificationOptionListTypeDefinitionRelService;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.service.ListTypeDefinitionLocalService;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Andrea Sbarra
 */
@RunWith(Arquillian.class)
public class CPSpecificationOptionListTypeDefinitionRelServiceTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		_user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(_role.getRoleId(), _user);
	}

	@Test
	@TestInfo("LPD-120980")
	public void testAddCPSpecificationOptionListTypeDefinitionRel()
		throws Exception {

		CPSpecificationOption cpSpecificationOption =
			CPTestUtil.addCPSpecificationOption(
				TestPropsValues.getGroupId(), false);

		ListTypeDefinition listTypeDefinition =
			_listTypeDefinitionLocalService.addListTypeDefinition(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				false, Collections.emptyList(), new ServiceContext());

		_addResourcePermission(
			CPConstants.RESOURCE_NAME_PRODUCT,
			CPActionKeys.ADD_COMMERCE_PRODUCT_SPECIFICATION_OPTION);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			PrincipalException.MustHavePermission principalException =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() ->
						_cpSpecificationOptionListTypeDefinitionRelService.
							addCPSpecificationOptionListTypeDefinitionRel(
								cpSpecificationOption.
									getCPSpecificationOptionId(),
								listTypeDefinition.getListTypeDefinitionId()));

			Assert.assertEquals(
				cpSpecificationOption.getCPSpecificationOptionId(),
				principalException.resourceId);
		}

		Assert.assertFalse(
			_cpSpecificationOptionListTypeDefinitionRelLocalService.
				hasCPSpecificationOptionListTypeDefinitionRel(
					cpSpecificationOption.getCPSpecificationOptionId(),
					listTypeDefinition.getListTypeDefinitionId()));

		_addResourcePermission(
			CPSpecificationOption.class.getName(), ActionKeys.UPDATE);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_cpSpecificationOptionListTypeDefinitionRelService.
				addCPSpecificationOptionListTypeDefinitionRel(
					cpSpecificationOption.getCPSpecificationOptionId(),
					listTypeDefinition.getListTypeDefinitionId());
		}

		Assert.assertTrue(
			_cpSpecificationOptionListTypeDefinitionRelLocalService.
				hasCPSpecificationOptionListTypeDefinitionRel(
					cpSpecificationOption.getCPSpecificationOptionId(),
					listTypeDefinition.getListTypeDefinitionId()));
	}

	private void _addResourcePermission(String name, String actionId)
		throws Exception {

		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(), name,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), _role.getRoleId(),
			actionId);
	}

	@Inject
	private CPSpecificationOptionListTypeDefinitionRelLocalService
		_cpSpecificationOptionListTypeDefinitionRelLocalService;

	@Inject
	private CPSpecificationOptionListTypeDefinitionRelService
		_cpSpecificationOptionListTypeDefinitionRelService;

	@Inject
	private ListTypeDefinitionLocalService _listTypeDefinitionLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private Role _role;
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}
