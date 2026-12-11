/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.service.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.constants.AccountRoleConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryUserRelLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.account.test.util.CommerceAccountTestUtil;
import com.liferay.commerce.constants.CommerceAddressConstants;
import com.liferay.commerce.constants.CommerceOrderActionKeys;
import com.liferay.commerce.constants.CommerceOrderConstants;
import com.liferay.commerce.constants.CommerceOrderPaymentConstants;
import com.liferay.commerce.context.CommerceContext;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.exception.CommerceOrderPaymentMethodException;
import com.liferay.commerce.exception.NoSuchAddressException;
import com.liferay.commerce.model.CommerceAddress;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.payment.model.CommercePaymentMethodGroupRel;
import com.liferay.commerce.payment.service.CommercePaymentMethodGroupRelLocalService;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.service.CommerceChannelLocalService;
import com.liferay.commerce.service.CommerceAddressLocalService;
import com.liferay.commerce.service.CommerceOrderLocalService;
import com.liferay.commerce.service.CommerceOrderService;
import com.liferay.commerce.test.util.CommerceInventoryTestUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.commerce.test.util.context.TestCommerceContext;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Country;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.BigDecimalUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.ByteArrayInputStream;

import java.math.BigDecimal;

import java.util.Arrays;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Crescenzo Rega
 */
@RunWith(Arquillian.class)
public class CommerceOrderServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@BeforeClass
	public static void setUpClass() throws Exception {
		_commerceCurrency = CommerceCurrencyTestUtil.addCommerceCurrency(
			TestPropsValues.getCompanyId());

		_commerceChannel = CommerceTestUtil.addCommerceChannel(
			TestPropsValues.getGroupId(), _commerceCurrency.getCode());

		_commerceOrder = _commerceOrderLocalService.addCommerceOrder(
			TestPropsValues.getUserId(), _commerceChannel.getGroupId(),
			AccountConstants.ACCOUNT_ENTRY_ID_GUEST,
			_commerceCurrency.getCode(), 0);

		_company = CompanyTestUtil.addCompany(true);
	}

	@Test
	public void testAddCommerceOrder() throws Exception {
		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR);
		User user1 = UserTestUtil.addUser();

		_roleLocalService.addUserRole(user1.getUserId(), role);

		AccountEntry businessAccountEntry =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, PermissionCheckerFactoryUtil.create(user1))) {

			_commerceOrderService.addCommerceOrder(
				_commerceChannel.getGroupId(),
				businessAccountEntry.getAccountEntryId(),
				_commerceCurrency.getCode(), 0);

			Assert.fail();
		}
		catch (Exception exception) {
			_assertMessage(
				CommerceOrderActionKeys.ADD_COMMERCE_ORDER,
				exception.getMessage(), user1.getUserId());
		}

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.ADD_COMMERCE_ORDER);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, PermissionCheckerFactoryUtil.create(user1))) {

			_commerceOrderService.addCommerceOrder(
				_commerceChannel.getGroupId(),
				businessAccountEntry.getAccountEntryId(),
				_commerceCurrency.getCode(), 0);
		}

		User user2 = UserTestUtil.addUser();

		AccountEntry personAccountEntry =
			CommerceAccountTestUtil.getPersonAccountEntry(user2.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, PermissionCheckerFactoryUtil.create(user1))) {

			_commerceOrderService.addCommerceOrder(
				_commerceChannel.getGroupId(),
				personAccountEntry.getAccountEntryId(),
				_commerceCurrency.getCode(), 0);

			Assert.fail();
		}
		catch (Exception exception) {
			_assertMessage(
				ActionKeys.UPDATE, exception.getMessage(), user1.getUserId());
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user2, PermissionCheckerFactoryUtil.create(user2))) {

			_commerceOrderService.addCommerceOrder(
				_commerceChannel.getGroupId(),
				personAccountEntry.getAccountEntryId(),
				_commerceCurrency.getCode(), 0);
		}

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_ALL_ACCOUNTS);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, PermissionCheckerFactoryUtil.create(user1))) {

			_commerceOrderService.addCommerceOrder(
				_commerceChannel.getGroupId(),
				personAccountEntry.getAccountEntryId(),
				_commerceCurrency.getCode(), 0);
		}

		int count =
			_commerceOrderLocalService.
				getCommerceOrdersCountByCommerceAccountId(
					businessAccountEntry.getAccountEntryId());

		User guestUser = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				guestUser, PermissionCheckerFactoryUtil.create(guestUser))) {

			CommerceOrder commerceOrder =
				_commerceOrderService.addCommerceOrder(
					_commerceChannel.getGroupId(),
					businessAccountEntry.getAccountEntryId(),
					_commerceCurrency.getCode(), 0);

			Assert.assertEquals(
				AccountConstants.ACCOUNT_ENTRY_ID_GUEST,
				commerceOrder.getCommerceAccountId());
		}

		Assert.assertEquals(
			count,
			_commerceOrderLocalService.
				getCommerceOrdersCountByCommerceAccountId(
					businessAccountEntry.getAccountEntryId()));
	}

	@Test
	public void testAddOrUpdateCommerceOrder() throws Exception {
		_testAddOrUpdateCommerceOrderWithAccountRole(
			AccountRoleConstants.REQUIRED_ROLE_NAME_ACCOUNT_ADMINISTRATOR);
		_testAddOrUpdateCommerceOrderWithAccountRole(
			AccountRoleConstants.ROLE_NAME_ACCOUNT_BUYER);
		_testAddOrUpdateCommerceOrderWithGuestUser();
		_testAddOrUpdateCommerceOrderWithManageCommerceOrderPaymentMethodsPermission();
		_testAddOrUpdateCommerceOrderWithRegularRole();
		_testAddOrUpdateCommerceOrderWithSupplierRole();
	}

	@Test
	@TestInfo("LPD-115724")
	public void testDeleteAttachmentFileEntry() throws Exception {
		CommerceOrder commerceOrder = _addCommerceOrder(
			RandomTestUtil.randomString(),
			CommerceOrderConstants.ORDER_STATUS_OPEN);

		FileEntry fileEntry = _commerceOrderLocalService.addAttachmentFileEntry(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			commerceOrder.getCommerceOrderId(), RandomTestUtil.randomString(),
			new ByteArrayInputStream(RandomTestUtil.randomBytes()));

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceOrderService.deleteAttachmentFileEntry(
				fileEntry.getFileEntryId(), commerceOrder.getCommerceOrderId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertMessage(
				ActionKeys.UPDATE, principalException.getMessage(),
				user.getUserId());
		}

		AccountEntry accountEntry = _accountEntryLocalService.getAccountEntry(
			commerceOrder.getCommerceAccountId());

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			accountEntry.getAccountEntryId(), user.getUserId());

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_ACCOUNT_BUYER);

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), accountEntry.getAccountEntryGroupId(),
			role.getRoleId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceOrderService.deleteAttachmentFileEntry(
				fileEntry.getFileEntryId(), commerceOrder.getCommerceOrderId());
		}

		Assert.assertNull(
			_dlAppLocalService.fetchFileEntry(fileEntry.getFileEntryId()));
	}

	@Test
	public void testDeleteCommerceOrder() throws Exception {
		CommerceOrder commerceOrder1 =
			_commerceOrderLocalService.addCommerceOrder(
				TestPropsValues.getUserId(), _commerceChannel.getGroupId(),
				AccountConstants.ACCOUNT_ENTRY_ID_GUEST,
				_commerceCurrency.getCode(), 0);

		User user = UserTestUtil.addCompanyAdminUser(_company);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceOrderService.deleteCommerceOrder(
				commerceOrder1.getCommerceOrderId());

			Assert.fail();
		}
		catch (Exception exception) {
			_assertMessage(
				ActionKeys.DELETE, exception.getMessage(), user.getUserId());
		}

		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDERS);

		user = UserTestUtil.addUser();

		_roleLocalService.addUserRole(user.getUserId(), role);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceOrderService.deleteCommerceOrder(
				commerceOrder1.getCommerceOrderId());

			Assert.fail();
		}
		catch (Exception exception) {
			_assertMessage(
				ActionKeys.DELETE, exception.getMessage(), user.getUserId());
		}

		CommerceOrder commerceOrder2 = _addCommerceOrder(
			RandomTestUtil.randomString(),
			CommerceOrderConstants.ORDER_STATUS_PENDING);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceOrderService.deleteCommerceOrder(
				commerceOrder2.getCommerceOrderId());

			Assert.fail();
		}
		catch (Exception exception) {
			_assertMessage(
				ActionKeys.DELETE, exception.getMessage(), user.getUserId());
		}

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.DELETE_COMMERCE_ORDERS);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceOrderService.deleteCommerceOrder(
				commerceOrder1.getCommerceOrderId());
			_commerceOrderService.deleteCommerceOrder(
				commerceOrder2.getCommerceOrderId());
		}

		Assert.assertNull(
			_commerceOrderLocalService.fetchCommerceOrder(
				commerceOrder1.getCommerceOrderId()));
		Assert.assertNull(
			_commerceOrderLocalService.fetchCommerceOrder(
				commerceOrder2.getCommerceOrderId()));
	}

	@Test
	public void testGetCommerceOrder() throws Exception {
		User user = UserTestUtil.addCompanyAdminUser(_company);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceOrderService.getCommerceOrder(
				_commerceOrder.getCommerceOrderId());

			Assert.fail();
		}
		catch (Exception exception) {
			_assertMessage(
				ActionKeys.VIEW, exception.getMessage(), user.getUserId());
		}

		_commerceOrderService.getCommerceOrder(
			_commerceOrder.getCommerceOrderId());
	}

	@Test
	@TestInfo("LPD-118948")
	public void testGetPendingCommerceOrders() throws Exception {
		User user1 = UserTestUtil.addUser();

		CommerceOrder commerceOrder = _addCommerceOrder(
			CommerceOrderConstants.ORDER_STATUS_OPEN, user1);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, PermissionCheckerFactoryUtil.create(user1))) {

			Assert.assertEquals(
				Arrays.asList(commerceOrder),
				_commerceOrderService.getPendingCommerceOrders(
					_commerceChannel.getGroupId(),
					commerceOrder.getCommerceAccountId(), StringPool.BLANK,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS));
		}

		User user2 = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user2, PermissionCheckerFactoryUtil.create(user2))) {

			_commerceOrderService.getPendingCommerceOrders(
				_commerceChannel.getGroupId(),
				commerceOrder.getCommerceAccountId(), StringPool.BLANK,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertMessage(
				ActionKeys.VIEW, principalException.getMessage(),
				user2.getUserId());
		}

		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_ALL_ACCOUNTS);

		_roleLocalService.addUserRole(user2.getUserId(), role);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user2, PermissionCheckerFactoryUtil.create(user2))) {

			Assert.assertEquals(
				Arrays.asList(commerceOrder),
				_commerceOrderService.getPendingCommerceOrders(
					_commerceChannel.getGroupId(),
					commerceOrder.getCommerceAccountId(), StringPool.BLANK,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS));
		}
	}

	@Test
	@TestInfo("LPD-118948")
	public void testGetPlacedCommerceOrders() throws Exception {
		User user1 = UserTestUtil.addUser();

		CommerceOrder commerceOrder = _addCommerceOrder(
			CommerceOrderConstants.ORDER_STATUS_PENDING, user1);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, PermissionCheckerFactoryUtil.create(user1))) {

			Assert.assertEquals(
				Arrays.asList(commerceOrder),
				_commerceOrderService.getPlacedCommerceOrders(
					_commerceChannel.getGroupId(),
					commerceOrder.getCommerceAccountId(), StringPool.BLANK,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS));
		}

		User user2 = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user2, PermissionCheckerFactoryUtil.create(user2))) {

			_commerceOrderService.getPlacedCommerceOrders(
				_commerceChannel.getGroupId(),
				commerceOrder.getCommerceAccountId(), StringPool.BLANK,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertMessage(
				ActionKeys.VIEW, principalException.getMessage(),
				user2.getUserId());
		}

		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_ALL_ACCOUNTS);

		_roleLocalService.addUserRole(user2.getUserId(), role);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user2, PermissionCheckerFactoryUtil.create(user2))) {

			Assert.assertEquals(
				Arrays.asList(commerceOrder),
				_commerceOrderService.getPlacedCommerceOrders(
					_commerceChannel.getGroupId(),
					commerceOrder.getCommerceAccountId(), StringPool.BLANK,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS));
		}
	}

	@Test
	@TestInfo("LPD-119781")
	public void testMergeGuestCommerceOrder() throws Exception {
		User user1 = UserTestUtil.addUser();
		User user2 = UserTestUtil.addUser();

		AccountEntry accountEntry =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null, StringPool.BLANK,
				new long[] {user1.getUserId(), user2.getUserId()}, null,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));

		Role role1 = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_ACCOUNT_BUYER);

		_userGroupRoleLocalService.addUserGroupRole(
			user1.getUserId(), accountEntry.getAccountEntryGroupId(),
			role1.getRoleId());
		_userGroupRoleLocalService.addUserGroupRole(
			user2.getUserId(), accountEntry.getAccountEntryGroupId(),
			role1.getRoleId());

		CommerceOrder commerceOrder1 =
			_commerceOrderLocalService.addCommerceOrder(
				user2.getUserId(), _commerceChannel.getGroupId(),
				accountEntry.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		commerceOrder1.setOrderStatus(
			CommerceOrderConstants.ORDER_STATUS_PENDING);

		commerceOrder1 = _commerceOrderLocalService.updateCommerceOrder(
			commerceOrder1);

		CommerceOrder commerceOrder2 =
			_commerceOrderLocalService.addCommerceOrder(
				user1.getUserId(), _commerceChannel.getGroupId(),
				accountEntry.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, PermissionCheckerFactoryUtil.create(user1))) {

			_commerceOrderService.mergeGuestCommerceOrder(
				commerceOrder1.getCommerceOrderId(),
				commerceOrder2.getCommerceOrderId(), null,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			Assert.assertArrayEquals(
				new String[] {ActionKeys.DELETE}, principalException.actionId);
		}

		Assert.assertNotNull(
			_commerceOrderLocalService.fetchCommerceOrder(
				commerceOrder1.getCommerceOrderId()));

		User guestUser = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());

		CommerceOrder guestCommerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				guestUser.getUserId(), _commerceChannel.getGroupId(),
				AccountConstants.ACCOUNT_ENTRY_ID_GUEST,
				_commerceCurrency.getCode(), 0);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, PermissionCheckerFactoryUtil.create(user1))) {

			_commerceOrderService.mergeGuestCommerceOrder(
				guestCommerceOrder.getCommerceOrderId(),
				commerceOrder2.getCommerceOrderId(), null,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			Assert.assertArrayEquals(
				new String[] {ActionKeys.DELETE}, principalException.actionId);
		}

		Assert.assertNotNull(
			_commerceOrderLocalService.fetchCommerceOrder(
				guestCommerceOrder.getCommerceOrderId()));

		Role role2 = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role2, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.DELETE_COMMERCE_ORDERS);
		RoleTestUtil.addResourcePermission(
			role2, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDERS);

		_roleLocalService.addUserRole(user1.getUserId(), role2);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, PermissionCheckerFactoryUtil.create(user1))) {

			_commerceOrderService.mergeGuestCommerceOrder(
				guestCommerceOrder.getCommerceOrderId(),
				commerceOrder2.getCommerceOrderId(), null,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));
		}

		Assert.assertNull(
			_commerceOrderLocalService.fetchCommerceOrder(
				guestCommerceOrder.getCommerceOrderId()));
	}

	@Test
	@TestInfo("LPD-119800")
	public void testReorderCommerceOrder() throws Exception {
		CommerceOrder commerceOrder1 = _addCommerceOrder(
			StringPool.BLANK, CommerceOrderConstants.ORDER_STATUS_PENDING);
		User user = UserTestUtil.addUser();

		CommerceContext commerceContext = new TestCommerceContext(
			commerceOrder1.getAccountEntry(), _commerceCurrency,
			_commerceChannel, user, null, null);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceOrderService.reorderCommerceOrder(
				commerceOrder1.getCommerceOrderId(), commerceContext);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertMessage(
				ActionKeys.VIEW, principalException.getMessage(),
				user.getUserId());
		}

		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.VIEW_COMMERCE_ORDERS);

		_roleLocalService.addUserRole(user.getUserId(), role);

		int count =
			_commerceOrderLocalService.
				getCommerceOrdersCountByCommerceAccountId(
					commerceOrder1.getCommerceAccountId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceOrderService.reorderCommerceOrder(
				commerceOrder1.getCommerceOrderId(), commerceContext);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertMessage(
				CommerceOrderActionKeys.ADD_COMMERCE_ORDER,
				principalException.getMessage(), user.getUserId());
		}

		Assert.assertEquals(
			count,
			_commerceOrderLocalService.
				getCommerceOrdersCountByCommerceAccountId(
					commerceOrder1.getCommerceAccountId()));

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.ADD_COMMERCE_ORDER);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			CommerceOrder commerceOrder2 =
				_commerceOrderService.reorderCommerceOrder(
					commerceOrder1.getCommerceOrderId(), commerceContext);

			Assert.assertEquals(
				commerceOrder1.getCommerceAccountId(),
				commerceOrder2.getCommerceAccountId());
			Assert.assertEquals(
				CommerceOrderConstants.ORDER_STATUS_OPEN,
				commerceOrder2.getOrderStatus());
			Assert.assertEquals(user.getUserId(), commerceOrder2.getUserId());
		}
	}

	@Test
	@TestInfo("LPD-119281")
	public void testUpdateBillingAddress() throws Exception {
		User user = UserTestUtil.addUser();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId());

		AccountEntry accountEntry1 =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null, StringPool.BLANK, new long[] {user.getUserId()}, null,
				serviceContext);

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_ACCOUNT_BUYER);

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), accountEntry1.getAccountEntryGroupId(),
			role.getRoleId());

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				TestPropsValues.getUserId(), _commerceChannel.getGroupId(),
				accountEntry1.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		AccountEntry accountEntry2 =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null, StringPool.BLANK, new long[] {user.getUserId()}, null,
				serviceContext);
		Country country = CommerceInventoryTestUtil.addCountry(serviceContext);

		CommerceAddress commerceAddress1 = _addCommerceAddress(
			accountEntry2, country, serviceContext);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceOrderService.updateBillingAddress(
				commerceOrder.getCommerceOrderId(),
				commerceAddress1.getCommerceAddressId());

			Assert.fail();
		}
		catch (NoSuchAddressException noSuchAddressException) {
			commerceOrder = _commerceOrderLocalService.getCommerceOrder(
				commerceOrder.getCommerceOrderId());

			Assert.assertNotEquals(
				commerceAddress1.getCommerceAddressId(),
				commerceOrder.getBillingAddressId());
		}

		commerceOrder.setBillingAddressId(
			commerceAddress1.getCommerceAddressId());

		commerceOrder = _commerceOrderLocalService.updateCommerceOrder(
			commerceOrder);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			commerceOrder = _commerceOrderService.updateBillingAddress(
				commerceOrder.getCommerceOrderId(), country.getCountryId(), 0,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				StringPool.BLANK, RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), serviceContext);
		}

		CommerceAddress commerceAddress2 =
			_commerceAddressLocalService.getCommerceAddress(
				commerceAddress1.getCommerceAddressId());

		Assert.assertEquals(
			commerceAddress1.getName(), commerceAddress2.getName());
		Assert.assertEquals(
			commerceAddress1.getStreet1(), commerceAddress2.getStreet1());

		CommerceAddress commerceAddress3 =
			_commerceAddressLocalService.getCommerceAddress(
				commerceOrder.getBillingAddressId());

		Assert.assertEquals(
			CommerceOrder.class.getName(), commerceAddress3.getClassName());
		Assert.assertEquals(
			commerceOrder.getCommerceOrderId(), commerceAddress3.getClassPK());
	}

	@Test
	public void testUpdateCommerceOrder() throws Exception {
		_testUpdateCommerceOrderWithAccountBuyerRole();
		_testUpdateCommerceOrderWithCommerceAddress();
		_testUpdateCommerceOrderWithInvalidCommercePaymentMethodKey();
		_testUpdateCommerceOrderWithManageCommerceOrderPaymentMethodsPermission();
		_testUpdateCommerceOrderWithRegularRole();
	}

	@Test
	public void testUpdateCommercePaymentMethodKey() throws Exception {
		_testUpdateCommercePaymentMethodKeyWithInvalidCommercePaymentMethodKey();
		_testUpdateCommercePaymentMethodKeyWithManageCommerceOrderPaymentMethodsPermission();
	}

	@Test
	@TestInfo("LPD-119281")
	public void testUpdateShippingAddress() throws Exception {
		User user = UserTestUtil.addUser();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId());

		AccountEntry accountEntry1 =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null, StringPool.BLANK, new long[] {user.getUserId()}, null,
				serviceContext);

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_ACCOUNT_BUYER);

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), accountEntry1.getAccountEntryGroupId(),
			role.getRoleId());

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				TestPropsValues.getUserId(), _commerceChannel.getGroupId(),
				accountEntry1.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		AccountEntry accountEntry2 =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null, StringPool.BLANK, new long[] {user.getUserId()}, null,
				serviceContext);
		Country country = CommerceInventoryTestUtil.addCountry(serviceContext);

		CommerceAddress commerceAddress1 = _addCommerceAddress(
			accountEntry2, country, serviceContext);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceOrderService.updateShippingAddress(
				commerceOrder.getCommerceOrderId(),
				commerceAddress1.getCommerceAddressId());

			Assert.fail();
		}
		catch (NoSuchAddressException noSuchAddressException) {
			commerceOrder = _commerceOrderLocalService.getCommerceOrder(
				commerceOrder.getCommerceOrderId());

			Assert.assertNotEquals(
				commerceAddress1.getCommerceAddressId(),
				commerceOrder.getShippingAddressId());
		}

		commerceOrder.setShippingAddressId(
			commerceAddress1.getCommerceAddressId());

		commerceOrder = _commerceOrderLocalService.updateCommerceOrder(
			commerceOrder);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			commerceOrder = _commerceOrderService.updateShippingAddress(
				commerceOrder.getCommerceOrderId(), country.getCountryId(), 0,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), StringPool.BLANK,
				RandomTestUtil.randomString(), serviceContext);
		}

		CommerceAddress commerceAddress2 =
			_commerceAddressLocalService.getCommerceAddress(
				commerceAddress1.getCommerceAddressId());

		Assert.assertEquals(
			commerceAddress1.getName(), commerceAddress2.getName());
		Assert.assertEquals(
			commerceAddress1.getStreet1(), commerceAddress2.getStreet1());

		CommerceAddress commerceAddress3 =
			_commerceAddressLocalService.getCommerceAddress(
				commerceOrder.getShippingAddressId());

		Assert.assertEquals(
			CommerceOrder.class.getName(), commerceAddress3.getClassName());
		Assert.assertEquals(
			commerceOrder.getCommerceOrderId(), commerceAddress3.getClassPK());
	}

	@Test
	public void testUpdateTermsAndConditions() throws Exception {
		CommerceOrder commerceOrder = _addCommerceOrder(
			RandomTestUtil.randomString(),
			CommerceOrderConstants.ORDER_STATUS_OPEN);
		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceOrderService.updateTermsAndConditions(
				commerceOrder.getCommerceOrderId(), 0, 0,
				RandomTestUtil.randomString());

			Assert.fail();
		}
		catch (Exception exception) {
			_assertMessage(
				ActionKeys.UPDATE, exception.getMessage(), user.getUserId());
		}

		AccountEntry accountEntry = _accountEntryLocalService.getAccountEntry(
			commerceOrder.getCommerceAccountId());

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			accountEntry.getAccountEntryId(), user.getUserId());

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_ACCOUNT_BUYER);

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), accountEntry.getAccountEntryGroupId(),
			role.getRoleId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			Assert.assertEquals(
				commerceOrder,
				_commerceOrderService.updateTermsAndConditions(
					commerceOrder.getCommerceOrderId(), 0, 0,
					RandomTestUtil.randomString()));
		}
	}

	private CommerceAddress _addCommerceAddress(
			AccountEntry accountEntry, Country country,
			ServiceContext serviceContext)
		throws Exception {

		return _commerceAddressLocalService.addCommerceAddress(
			StringPool.BLANK, AccountEntry.class.getName(),
			accountEntry.getAccountEntryId(), country.getCountryId(), 0,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), StringPool.BLANK,
			CommerceAddressConstants.ADDRESS_TYPE_BILLING_AND_SHIPPING,
			RandomTestUtil.randomString(), serviceContext);
	}

	private CommerceOrder _addCommerceOrder(int orderStatus, User user)
		throws Exception {

		AccountEntry accountEntry = _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, TestPropsValues.getUserId(),
			AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT,
			RandomTestUtil.randomString(), null, null, null, null,
			StringPool.BLANK, AccountConstants.ACCOUNT_ENTRY_TYPE_PERSON,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			accountEntry.getAccountEntryId(), user.getUserId());

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				user.getUserId(), _commerceChannel.getGroupId(),
				accountEntry.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		commerceOrder.setOrderStatus(orderStatus);

		return _commerceOrderLocalService.updateCommerceOrder(commerceOrder);
	}

	private CommerceOrder _addCommerceOrder(
			String commercePaymentMethodKey, int orderStatus)
		throws Exception {

		AccountEntry accountEntry =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				TestPropsValues.getUserId(), _commerceChannel.getGroupId(),
				accountEntry.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		commerceOrder.setCommercePaymentMethodKey(commercePaymentMethodKey);
		commerceOrder.setOrderStatus(orderStatus);

		return _commerceOrderLocalService.updateCommerceOrder(commerceOrder);
	}

	private CommercePaymentMethodGroupRel _addCommercePaymentMethodGroupRel()
		throws Exception {

		return _commercePaymentMethodGroupRelLocalService.
			addCommercePaymentMethodGroupRel(
				TestPropsValues.getUserId(), _commerceChannel.getGroupId(),
				RandomTestUtil.randomLocaleStringMap(),
				RandomTestUtil.randomLocaleStringMap(), true, null,
				RandomTestUtil.randomString(), RandomTestUtil.randomDouble(),
				null);
	}

	private CommerceOrder _addOrUpdateCommerceOrder(
			CommerceOrder commerceOrder, String externalReferenceCode,
			User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			return _commerceOrderService.addOrUpdateCommerceOrder(
				externalReferenceCode, commerceOrder.getGroupId(), 0,
				commerceOrder.getCommerceAccountId(),
				_commerceCurrency.getCode(), 0, 0, 0, StringPool.BLANK,
				StringPool.BLANK, StringPool.BLANK,
				CommerceOrderConstants.ORDER_STATUS_PENDING,
				CommerceOrderPaymentConstants.STATUS_COMPLETED,
				StringPool.BLANK,
				BigDecimal.valueOf(RandomTestUtil.randomDouble()),
				StringPool.BLANK,
				BigDecimal.valueOf(RandomTestUtil.randomDouble()),
				BigDecimal.valueOf(RandomTestUtil.randomDouble()),
				BigDecimal.valueOf(RandomTestUtil.randomDouble()),
				BigDecimal.valueOf(RandomTestUtil.randomDouble()),
				BigDecimal.ONE,
				BigDecimal.valueOf(RandomTestUtil.randomDouble()), null,
				ServiceContextTestUtil.getServiceContext(
					commerceOrder.getGroupId(), user.getUserId()));
		}
	}

	private void _assertAddOrUpdateCommerceOrder(
			CommerceOrder commerceOrder, String externalReferenceCode,
			User user)
		throws Exception {

		CommerceOrder addOrUpdateCommerceOrder = _addOrUpdateCommerceOrder(
			commerceOrder, externalReferenceCode, user);

		Assert.assertEquals(
			CommerceOrderConstants.ORDER_STATUS_PENDING,
			addOrUpdateCommerceOrder.getOrderStatus());
		Assert.assertEquals(
			CommerceOrderPaymentConstants.STATUS_COMPLETED,
			addOrUpdateCommerceOrder.getPaymentStatus());
		Assert.assertTrue(
			BigDecimalUtil.eq(
				BigDecimal.ONE, addOrUpdateCommerceOrder.getTotal()));
	}

	private void _assertAddOrUpdateCommerceOrderNotAllowed(
			String actionId, CommerceOrder commerceOrder,
			String externalReferenceCode, User user)
		throws Exception {

		int count =
			_commerceOrderLocalService.
				getCommerceOrdersCountByCommerceAccountId(
					commerceOrder.getCommerceAccountId());

		try {
			_addOrUpdateCommerceOrder(
				commerceOrder, externalReferenceCode, user);

			Assert.fail();
		}
		catch (Exception exception) {
			_assertMessage(actionId, exception.getMessage(), user.getUserId());
		}

		Assert.assertEquals(
			count,
			_commerceOrderLocalService.
				getCommerceOrdersCountByCommerceAccountId(
					commerceOrder.getCommerceAccountId()));
	}

	private void _assertMessage(
		CommerceAddress commerceAddress, CommerceOrder commerceOrder,
		String message) {

		Assert.assertEquals(
			StringBundler.concat(
				"Commerce address ", commerceAddress.getCommerceAddressId(),
				" does not belong to commerce account ",
				commerceOrder.getCommerceAccountId(), " or commerce order ",
				commerceOrder.getCommerceOrderId()),
			message);
	}

	private void _assertMessage(String actionId, String message, long userId) {
		Assert.assertTrue(
			message.contains(
				StringBundler.concat(
					"User ", userId, " must have ", actionId,
					" permission for")));
	}

	private void _assertUpdateCommerceOrderNotAllowed(
			String actionId, CommerceOrder commerceOrder, BigDecimal subtotal,
			BigDecimal total, User user)
		throws Exception {

		try {
			_updateCommerceOrder(commerceOrder, subtotal, total, user);

			Assert.fail();
		}
		catch (Exception exception) {
			_assertMessage(actionId, exception.getMessage(), user.getUserId());
		}
	}

	private void _assertUpdateCommerceOrderNotAllowed(
			String actionId, CommerceOrder commerceOrder, User user)
		throws Exception {

		try {
			_updateCommerceOrder(commerceOrder, user);

			Assert.fail();
		}
		catch (Exception exception) {
			_assertMessage(actionId, exception.getMessage(), user.getUserId());
		}
	}

	private void _assertUpdateCommerceOrderWithPricesNotAllowed(
			String actionId, CommerceOrder commerceOrder, BigDecimal total,
			User user)
		throws Exception {

		try {
			_updateCommerceOrderWithPrices(commerceOrder, total, user);

			Assert.fail();
		}
		catch (Exception exception) {
			_assertMessage(actionId, exception.getMessage(), user.getUserId());
		}
	}

	private void _testAddOrUpdateCommerceOrderWithAccountRole(String roleName)
		throws Exception {

		User user = UserTestUtil.addUser();

		AccountEntry accountEntry =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null, StringPool.BLANK, new long[] {user.getUserId()}, null,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), roleName);

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), accountEntry.getAccountEntryGroupId(),
			role.getRoleId());

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				user.getUserId(), _commerceChannel.getGroupId(),
				accountEntry.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		_assertAddOrUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES,
			commerceOrder, commerceOrder.getExternalReferenceCode(), user);
		_assertAddOrUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES,
			commerceOrder, RandomTestUtil.randomString(), user);
	}

	private void _testAddOrUpdateCommerceOrderWithGuestUser() throws Exception {
		User user = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());

		_assertAddOrUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES,
			_commerceOrder, _commerceOrder.getExternalReferenceCode(), user);
		_assertAddOrUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES,
			_commerceOrder, RandomTestUtil.randomString(), user);
	}

	private void _testAddOrUpdateCommerceOrderWithManageCommerceOrderPaymentMethodsPermission()
		throws Exception {

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel =
			_addCommercePaymentMethodGroupRel();

		CommerceOrder commerceOrder = _addCommerceOrder(
			commercePaymentMethodGroupRel.getPaymentIntegrationKey(),
			CommerceOrderConstants.ORDER_STATUS_PENDING);

		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDERS);
		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES);
		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PRICES);

		User user = UserTestUtil.addUser();

		_roleLocalService.addUserRole(user.getUserId(), role);

		_assertAddOrUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_METHODS,
			commerceOrder, commerceOrder.getExternalReferenceCode(), user);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_METHODS);

		_assertAddOrUpdateCommerceOrder(
			commerceOrder, commerceOrder.getExternalReferenceCode(), user);
	}

	private void _testAddOrUpdateCommerceOrderWithRegularRole()
		throws Exception {

		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR);
		User user = UserTestUtil.addUser();

		_roleLocalService.addUserRole(user.getUserId(), role);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.ADD_COMMERCE_ORDER);

		AccountEntry accountEntry =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				user.getUserId(), _commerceChannel.getGroupId(),
				accountEntry.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		_assertAddOrUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES,
			commerceOrder, commerceOrder.getExternalReferenceCode(), user);
		_assertAddOrUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES,
			commerceOrder, RandomTestUtil.randomString(), user);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES);

		_assertAddOrUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PRICES, commerceOrder,
			commerceOrder.getExternalReferenceCode(), user);
		_assertAddOrUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PRICES, commerceOrder,
			RandomTestUtil.randomString(), user);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PRICES);

		_assertAddOrUpdateCommerceOrder(
			commerceOrder, commerceOrder.getExternalReferenceCode(), user);
		_assertAddOrUpdateCommerceOrder(
			commerceOrder, RandomTestUtil.randomString(), user);
	}

	private void _testAddOrUpdateCommerceOrderWithSupplierRole()
		throws Exception {

		AccountEntry supplierAccountEntry =
			_accountEntryLocalService.addAccountEntry(
				StringPool.BLANK, TestPropsValues.getUserId(),
				AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				null, RandomTestUtil.randomString() + "@liferay.com", null,
				RandomTestUtil.randomString(),
				AccountConstants.ACCOUNT_ENTRY_TYPE_SUPPLIER,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));
		User user = UserTestUtil.addUser();

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			supplierAccountEntry.getAccountEntryId(), user.getUserId());

		Role accountSupplierRole = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_ACCOUNT_SUPPLIER);

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), supplierAccountEntry.getAccountEntryGroupId(),
			accountSupplierRole.getRoleId());

		_roleLocalService.addUserRole(
			user.getUserId(),
			_roleLocalService.getRole(
				TestPropsValues.getCompanyId(),
				AccountRoleConstants.ROLE_NAME_SUPPLIER));

		CommerceChannel commerceChannel = CommerceTestUtil.addCommerceChannel(
			TestPropsValues.getGroupId(), _commerceCurrency.getCode());

		commerceChannel.setAccountEntryId(
			supplierAccountEntry.getAccountEntryId());

		commerceChannel = _commerceChannelLocalService.updateCommerceChannel(
			commerceChannel);

		AccountEntry accountEntry =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				TestPropsValues.getUserId(), commerceChannel.getGroupId(),
				accountEntry.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		_assertAddOrUpdateCommerceOrder(
			commerceOrder, commerceOrder.getExternalReferenceCode(), user);
	}

	private void _testUpdateCommerceOrderWithAccountBuyerRole()
		throws Exception {

		User user = UserTestUtil.addUser();

		AccountEntry accountEntry =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null, StringPool.BLANK, new long[] {user.getUserId()}, null,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_ACCOUNT_BUYER);

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), accountEntry.getAccountEntryGroupId(),
			role.getRoleId());

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				user.getUserId(), _commerceChannel.getGroupId(),
				accountEntry.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		commerceOrder.setPaymentStatus(
			CommerceOrderPaymentConstants.STATUS_COMPLETED);

		_assertUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES,
			commerceOrder, user);

		long commerceOrderId = commerceOrder.getCommerceOrderId();

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrderId);

		commerceOrder.setTotal(
			BigDecimal.valueOf(RandomTestUtil.randomDouble()));

		_assertUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PRICES, commerceOrder,
			user);

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrderId);

		_assertUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PRICES, commerceOrder,
			commerceOrder.getSubtotal(),
			BigDecimal.valueOf(RandomTestUtil.randomDouble()), user);
		_assertUpdateCommerceOrderWithPricesNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PRICES, commerceOrder,
			BigDecimal.valueOf(RandomTestUtil.randomDouble()), user);

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrderId);

		commerceOrder.setOrderStatus(
			CommerceOrderConstants.ORDER_STATUS_PENDING);

		commerceOrder = _updateCommerceOrder(commerceOrder, user);

		Assert.assertEquals(
			CommerceOrderConstants.ORDER_STATUS_PENDING,
			commerceOrder.getOrderStatus());
	}

	private void _testUpdateCommerceOrderWithCommerceAddress()
		throws Exception {

		User user = UserTestUtil.addUser();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId());

		AccountEntry accountEntry1 =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null, StringPool.BLANK, new long[] {user.getUserId()}, null,
				serviceContext);

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_ACCOUNT_BUYER);

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), accountEntry1.getAccountEntryGroupId(),
			role.getRoleId());

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				user.getUserId(), _commerceChannel.getGroupId(),
				accountEntry1.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		AccountEntry accountEntry2 =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null, StringPool.BLANK, new long[] {user.getUserId()}, null,
				serviceContext);
		Country country = CommerceInventoryTestUtil.addCountry(serviceContext);

		CommerceAddress commerceAddress1 = _addCommerceAddress(
			accountEntry2, country, serviceContext);

		commerceOrder.setBillingAddressId(
			commerceAddress1.getCommerceAddressId());

		try {
			_updateCommerceOrder(commerceOrder, user);

			Assert.fail();
		}
		catch (NoSuchAddressException noSuchAddressException) {
			_assertMessage(
				commerceAddress1, commerceOrder,
				noSuchAddressException.getMessage());
		}

		long commerceOrderId = commerceOrder.getCommerceOrderId();

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrderId);

		commerceOrder.setShippingAddressId(
			commerceAddress1.getCommerceAddressId());

		try {
			_updateCommerceOrder(
				commerceOrder, commerceOrder.getSubtotal(),
				commerceOrder.getTotal(), user);

			Assert.fail();
		}
		catch (NoSuchAddressException noSuchAddressException) {
			_assertMessage(
				commerceAddress1, commerceOrder,
				noSuchAddressException.getMessage());
		}

		CommerceAddress commerceAddress2 = _addCommerceAddress(
			accountEntry1, country, serviceContext);

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrderId);

		commerceOrder.setBillingAddressId(
			commerceAddress2.getCommerceAddressId());
		commerceOrder.setShippingAddressId(
			commerceAddress2.getCommerceAddressId());

		commerceOrder = _updateCommerceOrder(commerceOrder, user);

		Assert.assertEquals(
			commerceAddress2.getCommerceAddressId(),
			commerceOrder.getBillingAddressId());
		Assert.assertEquals(
			commerceAddress2.getCommerceAddressId(),
			commerceOrder.getShippingAddressId());
	}

	private void _testUpdateCommerceOrderWithInvalidCommercePaymentMethodKey()
		throws Exception {

		User user = UserTestUtil.addUser();

		AccountEntry accountEntry =
			CommerceAccountTestUtil.getPersonAccountEntry(user.getUserId());

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				user.getUserId(), _commerceChannel.getGroupId(),
				accountEntry.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			String commercePaymentMethodKey = RandomTestUtil.randomString();

			AssertUtils.assertFailure(
				CommerceOrderPaymentMethodException.class,
				"Invalid payment method key " + commercePaymentMethodKey,
				() -> _commerceOrderService.updateCommerceOrder(
					commerceOrder.getExternalReferenceCode(),
					commerceOrder.getCommerceOrderId(),
					commerceOrder.getBillingAddressId(),
					commerceOrder.getCommerceShippingMethodId(),
					commerceOrder.getShippingAddressId(),
					commerceOrder.getAdvanceStatus(), commercePaymentMethodKey,
					commerceOrder.getName(),
					commerceOrder.getPurchaseOrderNumber(),
					commerceOrder.getShippingAmount(),
					commerceOrder.getShippingOptionName(),
					commerceOrder.getSubtotal(), commerceOrder.getTotal()));
		}
	}

	private void _testUpdateCommerceOrderWithManageCommerceOrderPaymentMethodsPermission()
		throws Exception {

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel1 =
			_addCommercePaymentMethodGroupRel();

		CommerceOrder commerceOrder = _addCommerceOrder(
			commercePaymentMethodGroupRel1.getPaymentIntegrationKey(),
			CommerceOrderConstants.ORDER_STATUS_PENDING);

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel2 =
			_addCommercePaymentMethodGroupRel();

		commerceOrder.setCommercePaymentMethodKey(
			commercePaymentMethodGroupRel2.getPaymentIntegrationKey());

		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDERS);

		User user = UserTestUtil.addUser();

		_roleLocalService.addUserRole(user.getUserId(), role);

		_assertUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_METHODS,
			commerceOrder, commerceOrder.getSubtotal(),
			commerceOrder.getTotal(), user);
		_assertUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_METHODS,
			commerceOrder, user);
		_assertUpdateCommerceOrderWithPricesNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_METHODS,
			commerceOrder, commerceOrder.getTotal(), user);

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrder.getCommerceOrderId());

		Assert.assertEquals(
			commercePaymentMethodGroupRel1.getPaymentIntegrationKey(),
			commerceOrder.getCommercePaymentMethodKey());

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_METHODS);

		commerceOrder.setCommercePaymentMethodKey(
			commercePaymentMethodGroupRel2.getPaymentIntegrationKey());

		commerceOrder = _updateCommerceOrder(commerceOrder, user);

		Assert.assertEquals(
			commercePaymentMethodGroupRel2.getPaymentIntegrationKey(),
			commerceOrder.getCommercePaymentMethodKey());

		commerceOrder.setCommercePaymentMethodKey(
			commercePaymentMethodGroupRel1.getPaymentIntegrationKey());

		commerceOrder = _updateCommerceOrder(
			commerceOrder, commerceOrder.getSubtotal(),
			commerceOrder.getTotal(), user);

		Assert.assertEquals(
			commercePaymentMethodGroupRel1.getPaymentIntegrationKey(),
			commerceOrder.getCommercePaymentMethodKey());

		commerceOrder.setCommercePaymentMethodKey(
			commercePaymentMethodGroupRel2.getPaymentIntegrationKey());

		commerceOrder = _updateCommerceOrderWithPrices(
			commerceOrder, commerceOrder.getTotal(), user);

		Assert.assertEquals(
			commercePaymentMethodGroupRel2.getPaymentIntegrationKey(),
			commerceOrder.getCommercePaymentMethodKey());
	}

	private void _testUpdateCommerceOrderWithRegularRole() throws Exception {
		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR);
		User user = UserTestUtil.addUser();

		_roleLocalService.addUserRole(user.getUserId(), role);

		AccountEntry accountEntry =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				null,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				user.getUserId(), _commerceChannel.getGroupId(),
				accountEntry.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		_updateCommerceOrder(
			commerceOrder, commerceOrder.getSubtotal(),
			commerceOrder.getTotal(), user);
		_updateCommerceOrderWithPrices(
			commerceOrder, commerceOrder.getTotal(), user);

		_assertUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PRICES, commerceOrder,
			commerceOrder.getSubtotal(),
			BigDecimal.valueOf(RandomTestUtil.randomDouble()), user);
		_assertUpdateCommerceOrderWithPricesNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PRICES, commerceOrder,
			BigDecimal.valueOf(RandomTestUtil.randomDouble()), user);

		long commerceOrderId = commerceOrder.getCommerceOrderId();

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrderId);

		commerceOrder.setPaymentStatus(
			CommerceOrderPaymentConstants.STATUS_COMPLETED);

		_assertUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES,
			commerceOrder, user);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES);

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrderId);

		commerceOrder.setPaymentStatus(
			CommerceOrderPaymentConstants.STATUS_COMPLETED);

		commerceOrder = _updateCommerceOrder(commerceOrder, user);

		Assert.assertEquals(
			CommerceOrderPaymentConstants.STATUS_COMPLETED,
			commerceOrder.getPaymentStatus());

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrderId);

		_assertUpdateCommerceOrderNotAllowed(
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PRICES, commerceOrder,
			commerceOrder.getSubtotal(),
			BigDecimal.valueOf(RandomTestUtil.randomDouble()), user);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PRICES);

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrderId);

		_updateCommerceOrder(
			commerceOrder, commerceOrder.getSubtotal(),
			BigDecimal.valueOf(RandomTestUtil.randomDouble()), user);
		_updateCommerceOrderWithPrices(
			commerceOrder, BigDecimal.valueOf(RandomTestUtil.randomDouble()),
			user);

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrderId);

		commerceOrder.setTotal(BigDecimal.valueOf(5));

		commerceOrder = _updateCommerceOrder(commerceOrder, user);

		Assert.assertTrue(
			BigDecimalUtil.eq(BigDecimal.valueOf(5), commerceOrder.getTotal()));
	}

	private void _testUpdateCommercePaymentMethodKeyWithInvalidCommercePaymentMethodKey()
		throws Exception {

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				TestPropsValues.getUserId(), _commerceChannel.getGroupId(),
				AccountConstants.ACCOUNT_ENTRY_ID_GUEST,
				_commerceCurrency.getCode(), 0);

		long commerceOrderId = commerceOrder.getCommerceOrderId();

		String commercePaymentMethodKey = RandomTestUtil.randomString();

		AssertUtils.assertFailure(
			CommerceOrderPaymentMethodException.class,
			"Invalid payment method key " + commercePaymentMethodKey,
			() -> _commerceOrderService.updateCommercePaymentMethodKey(
				commerceOrderId, commercePaymentMethodKey));

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel =
			_commercePaymentMethodGroupRelLocalService.
				addCommercePaymentMethodGroupRel(
					TestPropsValues.getUserId(), _commerceChannel.getGroupId(),
					RandomTestUtil.randomLocaleStringMap(),
					RandomTestUtil.randomLocaleStringMap(), true, null,
					commercePaymentMethodKey, RandomTestUtil.randomDouble(),
					null);

		commerceOrder = _commerceOrderService.updateCommercePaymentMethodKey(
			commerceOrderId, commercePaymentMethodKey);

		Assert.assertEquals(
			commercePaymentMethodKey,
			commerceOrder.getCommercePaymentMethodKey());

		commerceOrder = _commerceOrderService.updateCommercePaymentMethodKey(
			commerceOrderId, StringPool.BLANK);

		Assert.assertEquals(
			StringPool.BLANK, commerceOrder.getCommercePaymentMethodKey());

		_commercePaymentMethodGroupRelLocalService.setActive(
			commercePaymentMethodGroupRel.getCommercePaymentMethodGroupRelId(),
			false);

		AssertUtils.assertFailure(
			CommerceOrderPaymentMethodException.class,
			"Invalid payment method key " + commercePaymentMethodKey,
			() -> _commerceOrderService.updateCommercePaymentMethodKey(
				commerceOrderId, commercePaymentMethodKey));
	}

	private void _testUpdateCommercePaymentMethodKeyWithManageCommerceOrderPaymentMethodsPermission()
		throws Exception {

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel1 =
			_addCommercePaymentMethodGroupRel();

		CommerceOrder commerceOrder1 = _addCommerceOrder(
			commercePaymentMethodGroupRel1.getPaymentIntegrationKey(),
			CommerceOrderConstants.ORDER_STATUS_OPEN);
		CommerceOrder commerceOrder2 = _addCommerceOrder(
			commercePaymentMethodGroupRel1.getPaymentIntegrationKey(),
			CommerceOrderConstants.ORDER_STATUS_PENDING);

		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDERS);

		User user = UserTestUtil.addUser();

		_roleLocalService.addUserRole(user.getUserId(), role);

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel2 =
			_addCommercePaymentMethodGroupRel();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			commerceOrder1 =
				_commerceOrderService.updateCommercePaymentMethodKey(
					commerceOrder1.getCommerceOrderId(),
					commercePaymentMethodGroupRel2.getPaymentIntegrationKey());

			Assert.assertEquals(
				commercePaymentMethodGroupRel2.getPaymentIntegrationKey(),
				commerceOrder1.getCommercePaymentMethodKey());

			_commerceOrderService.updateCommercePaymentMethodKey(
				commerceOrder2.getCommerceOrderId(),
				commercePaymentMethodGroupRel2.getPaymentIntegrationKey());

			Assert.fail();
		}
		catch (Exception exception) {
			_assertMessage(
				CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_METHODS,
				exception.getMessage(), user.getUserId());
		}

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_METHODS);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			commerceOrder2 =
				_commerceOrderService.updateCommercePaymentMethodKey(
					commerceOrder2.getCommerceOrderId(),
					commercePaymentMethodGroupRel2.getPaymentIntegrationKey());

			Assert.assertEquals(
				commercePaymentMethodGroupRel2.getPaymentIntegrationKey(),
				commerceOrder2.getCommercePaymentMethodKey());
		}
	}

	private CommerceOrder _updateCommerceOrder(
			CommerceOrder commerceOrder, BigDecimal subtotal, BigDecimal total,
			User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			return _commerceOrderService.updateCommerceOrder(
				commerceOrder.getExternalReferenceCode(),
				commerceOrder.getCommerceOrderId(),
				commerceOrder.getBillingAddressId(),
				commerceOrder.getCommerceShippingMethodId(),
				commerceOrder.getShippingAddressId(),
				commerceOrder.getAdvanceStatus(),
				commerceOrder.getCommercePaymentMethodKey(),
				commerceOrder.getName(), commerceOrder.getPurchaseOrderNumber(),
				commerceOrder.getShippingAmount(),
				commerceOrder.getShippingOptionName(), subtotal, total);
		}
	}

	private CommerceOrder _updateCommerceOrder(
			CommerceOrder commerceOrder, User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			return _commerceOrderService.updateCommerceOrder(commerceOrder);
		}
	}

	private CommerceOrder _updateCommerceOrderWithPrices(
			CommerceOrder commerceOrder, BigDecimal total, User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			return _commerceOrderService.updateCommerceOrder(
				commerceOrder.getExternalReferenceCode(),
				commerceOrder.getCommerceOrderId(),
				commerceOrder.getBillingAddressId(),
				commerceOrder.getCommerceShippingMethodId(),
				commerceOrder.getShippingAddressId(),
				commerceOrder.getAdvanceStatus(),
				commerceOrder.getCommercePaymentMethodKey(),
				commerceOrder.getName(), commerceOrder.getPurchaseOrderNumber(),
				commerceOrder.getShippingAmount(),
				commerceOrder.getShippingOptionName(),
				commerceOrder.getShippingWithTaxAmount(),
				commerceOrder.getSubtotal(),
				commerceOrder.getSubtotalWithTaxAmount(),
				commerceOrder.getTaxAmount(), total,
				commerceOrder.getTotalDiscountAmount(),
				commerceOrder.getTotalWithTaxAmount());
		}
	}

	private static CommerceChannel _commerceChannel;
	private static CommerceCurrency _commerceCurrency;
	private static CommerceOrder _commerceOrder;

	@Inject
	private static CommerceOrderLocalService _commerceOrderLocalService;

	private static Company _company;

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	@Inject
	private CommerceAddressLocalService _commerceAddressLocalService;

	@Inject
	private CommerceChannelLocalService _commerceChannelLocalService;

	@Inject
	private CommerceOrderService _commerceOrderService;

	@Inject
	private CommercePaymentMethodGroupRelLocalService
		_commercePaymentMethodGroupRelLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}