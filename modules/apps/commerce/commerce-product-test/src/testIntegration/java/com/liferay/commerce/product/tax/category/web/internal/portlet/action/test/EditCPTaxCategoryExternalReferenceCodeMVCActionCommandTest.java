/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.product.tax.category.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.product.model.CPTaxCategory;
import com.liferay.commerce.product.service.CPTaxCategoryLocalService;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockPortletSession;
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
import org.junit.runner.RunWith;

/**
 * @author Andrea Sbarra
 */
@RunWith(Arquillian.class)
public class EditCPTaxCategoryExternalReferenceCodeMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_cpTaxCategory = _cpTaxCategoryLocalService.addCPTaxCategory(
			RandomTestUtil.randomString(),
			RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(),
			ServiceContextTestUtil.getServiceContext());

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		_user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(_role.getRoleId(), _user);
	}

	@Test
	@TestInfo("LPD-120793")
	public void testProcessAction() throws Exception {
		String externalReferenceCode =
			_cpTaxCategory.getExternalReferenceCode();

		_setResourcePermissions(ActionKeys.VIEW);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertTrue(
				SessionErrors.contains(
					_processAction(RandomTestUtil.randomString()),
					PrincipalException.MustHavePermission.class));
		}

		_cpTaxCategory = _cpTaxCategoryLocalService.getCPTaxCategory(
			_cpTaxCategory.getCPTaxCategoryId());

		Assert.assertEquals(
			externalReferenceCode, _cpTaxCategory.getExternalReferenceCode());

		externalReferenceCode = RandomTestUtil.randomString();

		_setResourcePermissions(ActionKeys.UPDATE, ActionKeys.VIEW);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertTrue(
				SessionErrors.isEmpty(_processAction(externalReferenceCode)));
		}

		_cpTaxCategory = _cpTaxCategoryLocalService.getCPTaxCategory(
			_cpTaxCategory.getCPTaxCategoryId());

		Assert.assertEquals(
			externalReferenceCode, _cpTaxCategory.getExternalReferenceCode());
	}

	private MockLiferayPortletActionRequest _processAction(
			String externalReferenceCode)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setParameter(
			"cpTaxCategoryId",
			String.valueOf(_cpTaxCategory.getCPTaxCategoryId()));
		mockLiferayPortletActionRequest.setParameter(
			"externalReferenceCode", externalReferenceCode);
		mockLiferayPortletActionRequest.setPortletSession(
			new MockPortletSession());

		_mvcActionCommand.processAction(
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());

		return mockLiferayPortletActionRequest;
	}

	private void _setResourcePermissions(String... actionIds) throws Exception {
		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), CPTaxCategory.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_cpTaxCategory.getCPTaxCategoryId()),
			_role.getRoleId(), actionIds);
	}

	private CPTaxCategory _cpTaxCategory;

	@Inject
	private CPTaxCategoryLocalService _cpTaxCategoryLocalService;

	@Inject(
		filter = "mvc.command.name=/cp_tax_category/edit_cp_tax_category_external_reference_code",
		type = MVCActionCommand.class
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private Role _role;
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}