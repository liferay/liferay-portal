/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.payment.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.payment.exception.NoSuchPaymentMethodGroupRelException;
import com.liferay.commerce.payment.model.CommercePaymentMethodGroupRel;
import com.liferay.commerce.payment.service.CommercePaymentMethodGroupRelLocalService;
import com.liferay.commerce.payment.service.CommercePaymentMethodGroupRelService;
import com.liferay.commerce.product.model.CommerceChannel;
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
public class CommercePaymentMethodGroupRelServiceTest {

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

		_commercePaymentMethodGroupRel1 =
			CommerceTestUtil.addCommercePaymentMethodGroupRel(
				TestPropsValues.getUserId(), _commerceChannel1.getGroupId());

		_commerceChannel2 = CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), commerceCurrency.getCode());

		_commercePaymentMethodGroupRel2 =
			CommerceTestUtil.addCommercePaymentMethodGroupRel(
				TestPropsValues.getUserId(), _commerceChannel2.getGroupId());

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
	@TestInfo("LPD-119801")
	public void testAddCommerceAddressRestriction() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertNotNull(
				_commercePaymentMethodGroupRelService.
					addCommerceAddressRestriction(
						_commerceChannel1.getGroupId(),
						_commercePaymentMethodGroupRel1.
							getCommercePaymentMethodGroupRelId(),
						RandomTestUtil.randomLong()));

			Assert.assertThrows(
				NoSuchPaymentMethodGroupRelException.class,
				() ->
					_commercePaymentMethodGroupRelService.
						addCommerceAddressRestriction(
							_commerceChannel1.getGroupId(),
							_commercePaymentMethodGroupRel2.
								getCommercePaymentMethodGroupRelId(),
							RandomTestUtil.randomLong()));
		}

		Assert.assertEquals(
			0,
			_commercePaymentMethodGroupRelService.
				getCommerceAddressRestrictionsCount(
					_commercePaymentMethodGroupRel2.
						getCommercePaymentMethodGroupRelId()));
	}

	@Test
	@TestInfo("LPD-117033")
	public void testUpdateCommercePaymentMethodGroupRel() throws Exception {
		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel1 =
			_createCommercePaymentMethodGroupRel(
				_commercePaymentMethodGroupRel1.
					getCommercePaymentMethodGroupRelId(),
				_commerceChannel1.getGroupId(),
				_commercePaymentMethodGroupRel1.getPaymentIntegrationKey());
		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel2 =
			_createCommercePaymentMethodGroupRel(
				_commercePaymentMethodGroupRel2.
					getCommercePaymentMethodGroupRelId(),
				_commerceChannel1.getGroupId(), RandomTestUtil.randomString());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			CommercePaymentMethodGroupRel updatedCommercePaymentMethodGroupRel =
				_commercePaymentMethodGroupRelService.
					updateCommercePaymentMethodGroupRel(
						commercePaymentMethodGroupRel1);

			Assert.assertEquals(
				commercePaymentMethodGroupRel1.getName(),
				updatedCommercePaymentMethodGroupRel.getName());

			commercePaymentMethodGroupRel1.setGroupId(
				_commerceChannel2.getGroupId());

			Assert.assertThrows(
				NoSuchPaymentMethodGroupRelException.class,
				() ->
					_commercePaymentMethodGroupRelService.
						updateCommercePaymentMethodGroupRel(
							commercePaymentMethodGroupRel1));

			PrincipalException.MustHavePermission principalException =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() ->
						_commercePaymentMethodGroupRelService.
							updateCommercePaymentMethodGroupRel(
								commercePaymentMethodGroupRel2));

			Assert.assertEquals(
				_commerceChannel2.getCommerceChannelId(),
				principalException.resourceId);
		}

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel3 =
			_commercePaymentMethodGroupRelLocalService.
				getCommercePaymentMethodGroupRel(
					_commercePaymentMethodGroupRel2.
						getCommercePaymentMethodGroupRelId());

		Assert.assertEquals(
			_commercePaymentMethodGroupRel2.getName(),
			commercePaymentMethodGroupRel3.getName());
	}

	private CommercePaymentMethodGroupRel _createCommercePaymentMethodGroupRel(
		long commercePaymentMethodGroupRelId, long groupId,
		String paymentIntegrationKey) {

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel =
			_commercePaymentMethodGroupRelLocalService.
				createCommercePaymentMethodGroupRel(
					commercePaymentMethodGroupRelId);

		commercePaymentMethodGroupRel.setGroupId(groupId);
		commercePaymentMethodGroupRel.setNameMap(
			RandomTestUtil.randomLocaleStringMap());
		commercePaymentMethodGroupRel.setPaymentIntegrationKey(
			paymentIntegrationKey);
		commercePaymentMethodGroupRel.setNew(false);

		commercePaymentMethodGroupRel.resetOriginalValues();

		return commercePaymentMethodGroupRel;
	}

	private CommerceChannel _commerceChannel1;
	private CommerceChannel _commerceChannel2;
	private CommercePaymentMethodGroupRel _commercePaymentMethodGroupRel1;
	private CommercePaymentMethodGroupRel _commercePaymentMethodGroupRel2;

	@Inject
	private CommercePaymentMethodGroupRelLocalService
		_commercePaymentMethodGroupRelLocalService;

	@Inject
	private CommercePaymentMethodGroupRelService
		_commercePaymentMethodGroupRelService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}