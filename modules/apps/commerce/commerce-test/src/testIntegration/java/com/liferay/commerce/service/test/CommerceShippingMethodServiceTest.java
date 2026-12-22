/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.exception.NoSuchShippingMethodException;
import com.liferay.commerce.model.CommerceShippingMethod;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.service.CommerceShippingMethodLocalService;
import com.liferay.commerce.service.CommerceShippingMethodService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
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
import com.liferay.portal.kernel.workflow.WorkflowConstants;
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
public class CommerceShippingMethodServiceTest {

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

		_commerceShippingMethod1 = CommerceTestUtil.addCommerceShippingMethod(
			TestPropsValues.getUserId(), _commerceChannel1.getGroupId());

		_commerceChannel2 = CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), commerceCurrency.getCode());

		_commerceShippingMethod2 = CommerceTestUtil.addCommerceShippingMethod(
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
				_commerceShippingMethodService.addCommerceAddressRestriction(
					_commerceChannel1.getGroupId(),
					_commerceShippingMethod1.getCommerceShippingMethodId(),
					RandomTestUtil.randomLong()));

			Assert.assertThrows(
				NoSuchShippingMethodException.class,
				() ->
					_commerceShippingMethodService.
						addCommerceAddressRestriction(
							_commerceChannel1.getGroupId(),
							_commerceShippingMethod2.
								getCommerceShippingMethodId(),
							RandomTestUtil.randomLong()));
		}

		Assert.assertEquals(
			0,
			_commerceShippingMethodService.getCommerceAddressRestrictionsCount(
				_commerceShippingMethod2.getCommerceShippingMethodId()));
	}

	@Test
	@TestInfo("LPD-123211")
	public void testGetOrAddEmptyCommerceShippingMethod() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user);
			SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			String externalReferenceCode = RandomTestUtil.randomString();

			PrincipalException.MustHavePermission principalException =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() ->
						_commerceShippingMethodService.
							getOrAddEmptyCommerceShippingMethod(
								externalReferenceCode,
								RandomTestUtil.randomString(),
								_commerceChannel2.getGroupId()));

			Assert.assertEquals(
				_commerceChannel2.getCommerceChannelId(),
				principalException.resourceId);

			Assert.assertNull(
				_commerceShippingMethodLocalService.
					fetchCommerceShippingMethodByExternalReferenceCode(
						externalReferenceCode, _user.getCompanyId()));

			CommerceShippingMethod commerceShippingMethod =
				_commerceShippingMethodService.
					getOrAddEmptyCommerceShippingMethod(
						externalReferenceCode, RandomTestUtil.randomString(),
						_commerceChannel1.getGroupId());

			Assert.assertEquals(
				WorkflowConstants.STATUS_EMPTY,
				commerceShippingMethod.getStatus());
		}
	}

	@Test
	@TestInfo("LPD-117032")
	public void testUpdateCommerceShippingMethod() throws Exception {
		CommerceShippingMethod commerceShippingMethod1 =
			_createCommerceShippingMethod(
				_commerceShippingMethod1.getCommerceShippingMethodId(),
				_commerceShippingMethod1.getEngineKey(),
				_commerceChannel1.getGroupId());
		CommerceShippingMethod commerceShippingMethod2 =
			_createCommerceShippingMethod(
				_commerceShippingMethod2.getCommerceShippingMethodId(),
				RandomTestUtil.randomString(), _commerceChannel1.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			CommerceShippingMethod updatedCommerceShippingMethod =
				_commerceShippingMethodService.updateCommerceShippingMethod(
					commerceShippingMethod1);

			Assert.assertEquals(
				commerceShippingMethod1.getName(),
				updatedCommerceShippingMethod.getName());

			commerceShippingMethod1.setGroupId(_commerceChannel2.getGroupId());

			Assert.assertThrows(
				NoSuchShippingMethodException.class,
				() ->
					_commerceShippingMethodService.updateCommerceShippingMethod(
						commerceShippingMethod1));

			PrincipalException.MustHavePermission principalException =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() ->
						_commerceShippingMethodService.
							updateCommerceShippingMethod(
								commerceShippingMethod2));

			Assert.assertEquals(
				_commerceChannel2.getCommerceChannelId(),
				principalException.resourceId);
		}

		CommerceShippingMethod commerceShippingMethod3 =
			_commerceShippingMethodLocalService.getCommerceShippingMethod(
				_commerceShippingMethod2.getCommerceShippingMethodId());

		Assert.assertEquals(
			_commerceShippingMethod2.getName(),
			commerceShippingMethod3.getName());
	}

	private CommerceShippingMethod _createCommerceShippingMethod(
		long commerceShippingMethodId, String engineKey, long groupId) {

		CommerceShippingMethod commerceShippingMethod =
			_commerceShippingMethodLocalService.createCommerceShippingMethod(
				commerceShippingMethodId);

		commerceShippingMethod.setGroupId(groupId);
		commerceShippingMethod.setNameMap(
			RandomTestUtil.randomLocaleStringMap());
		commerceShippingMethod.setEngineKey(engineKey);
		commerceShippingMethod.setNew(false);

		commerceShippingMethod.resetOriginalValues();

		return commerceShippingMethod;
	}

	private CommerceChannel _commerceChannel1;
	private CommerceChannel _commerceChannel2;
	private CommerceShippingMethod _commerceShippingMethod1;
	private CommerceShippingMethod _commerceShippingMethod2;

	@Inject
	private CommerceShippingMethodLocalService
		_commerceShippingMethodLocalService;

	@Inject
	private CommerceShippingMethodService _commerceShippingMethodService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}