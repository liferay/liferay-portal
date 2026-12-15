/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.tax.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.tax.exception.NoSuchTaxMethodException;
import com.liferay.commerce.tax.model.CommerceTaxMethod;
import com.liferay.commerce.tax.service.CommerceTaxMethodLocalService;
import com.liferay.commerce.tax.service.CommerceTaxMethodService;
import com.liferay.commerce.test.util.CommerceTaxTestUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.portal.kernel.model.Group;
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
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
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
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class CommerceTaxMethodServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		Group group = GroupTestUtil.addGroup();

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(group.getCompanyId());

		_commerceChannel1 = CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), commerceCurrency.getCode());

		_commerceTaxMethod1 = CommerceTaxTestUtil.addFixedTaxCommerceTaxMethod(
			TestPropsValues.getUserId(), _commerceChannel1.getGroupId(), true);

		_commerceChannel2 = CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), commerceCurrency.getCode());

		_commerceTaxMethod2 = CommerceTaxTestUtil.addFixedTaxCommerceTaxMethod(
			TestPropsValues.getUserId(), _commerceChannel2.getGroupId(), true);

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			role.getCompanyId(), CommerceChannel.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_commerceChannel1.getCommerceChannelId()),
			role.getRoleId(), new String[] {ActionKeys.UPDATE});

		_user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), _user.getUserId());
	}

	@Test
	@TestInfo("LPD-117031")
	public void testUpdateCommerceTaxMethod() throws Exception {
		CommerceTaxMethod commerceTaxMethod1 = _createCommerceTaxMethod(
			_commerceTaxMethod1.getCommerceTaxMethodId(),
			_commerceTaxMethod1.getEngineKey(), _commerceChannel1.getGroupId());
		CommerceTaxMethod commerceTaxMethod2 = _createCommerceTaxMethod(
			_commerceTaxMethod2.getCommerceTaxMethodId(),
			RandomTestUtil.randomString(), _commerceChannel1.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			CommerceTaxMethod updatedCommerceTaxMethod =
				_commerceTaxMethodService.updateCommerceTaxMethod(
					commerceTaxMethod1);

			Assert.assertEquals(
				commerceTaxMethod1.getName(),
				updatedCommerceTaxMethod.getName());

			commerceTaxMethod1.setGroupId(_commerceChannel2.getGroupId());

			Assert.assertThrows(
				NoSuchTaxMethodException.class,
				() -> _commerceTaxMethodService.updateCommerceTaxMethod(
					commerceTaxMethod1));

			PrincipalException.MustHavePermission principalException =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _commerceTaxMethodService.updateCommerceTaxMethod(
						commerceTaxMethod2));

			Assert.assertEquals(
				_commerceChannel2.getCommerceChannelId(),
				principalException.resourceId);
		}

		CommerceTaxMethod commerceTaxMethod3 =
			_commerceTaxMethodLocalService.getCommerceTaxMethod(
				_commerceTaxMethod2.getCommerceTaxMethodId());

		Assert.assertEquals(
			_commerceTaxMethod2.getName(), commerceTaxMethod3.getName());
	}

	private CommerceTaxMethod _createCommerceTaxMethod(
		long commerceTaxMethodId, String engineKey, long groupId) {

		CommerceTaxMethod commerceTaxMethod =
			_commerceTaxMethodLocalService.createCommerceTaxMethod(
				commerceTaxMethodId);

		commerceTaxMethod.setGroupId(groupId);
		commerceTaxMethod.setNameMap(RandomTestUtil.randomLocaleStringMap());
		commerceTaxMethod.setEngineKey(engineKey);
		commerceTaxMethod.setNew(false);

		commerceTaxMethod.resetOriginalValues();

		return commerceTaxMethod;
	}

	private CommerceChannel _commerceChannel1;
	private CommerceChannel _commerceChannel2;
	private CommerceTaxMethod _commerceTaxMethod1;
	private CommerceTaxMethod _commerceTaxMethod2;

	@Inject
	private CommerceTaxMethodLocalService _commerceTaxMethodLocalService;

	@Inject
	private CommerceTaxMethodService _commerceTaxMethodService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}