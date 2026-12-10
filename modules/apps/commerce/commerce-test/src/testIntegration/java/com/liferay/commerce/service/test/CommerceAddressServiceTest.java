/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.service.test;

import com.liferay.account.constants.AccountActionKeys;
import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.account.test.util.CommerceAccountTestUtil;
import com.liferay.commerce.constants.CommerceAddressConstants;
import com.liferay.commerce.constants.CommerceOrderActionKeys;
import com.liferay.commerce.constants.CommerceOrderConstants;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.model.CommerceAddress;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.service.CommerceChannelRelLocalService;
import com.liferay.commerce.service.CommerceAddressService;
import com.liferay.commerce.service.CommerceOrderLocalService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.model.Address;
import com.liferay.portal.kernel.model.Contact;
import com.liferay.portal.kernel.model.Country;
import com.liferay.portal.kernel.model.ListTypeConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.AddressLocalService;
import com.liferay.portal.kernel.service.CountryLocalService;
import com.liferay.portal.kernel.service.ListTypeLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.CountryTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Tancredi Covioli
 */
@RunWith(Arquillian.class)
public class CommerceAddressServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_accountEntry = CommerceAccountTestUtil.getPersonAccountEntry(
			TestPropsValues.getUserId());

		_country = _countryLocalService.fetchCountryByNumber(
			TestPropsValues.getCompanyId(), "000");

		if (_country == null) {
			_country = _countryLocalService.addCountry(
				null, CountryTestUtil.randomA2(TestPropsValues.getCompanyId()),
				CountryTestUtil.randomA3(TestPropsValues.getCompanyId()), true,
				true, null, RandomTestUtil.randomString(), "000",
				RandomTestUtil.randomDouble(), true, false, false,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));
		}

		_commerceAddress = _addCommerceAddress(
			_accountEntry.getAccountEntryId(), _country.getCountryId());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, AccountEntry.class.getName(), ResourceConstants.SCOPE_GROUP,
			String.valueOf(_accountEntry.getAccountEntryGroupId()),
			AccountActionKeys.MANAGE_ADDRESSES);

		_user = UserTestUtil.addUser(TestPropsValues.getCompanyId());

		_userLocalService.addRoleUser(role.getRoleId(), _user.getUserId());
	}

	@Test
	public void testAddCommerceAddress() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_addCommerceAddress(
				_accountEntry.getAccountEntryId(), _country.getCountryId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertAccountEntryPermission(principalException);
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_addCommerceAddress(
				_accountEntry.getAccountEntryId(), _country.getCountryId());
		}

		AccountEntry accountEntry = _addGuestAccountEntry();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_addCommerceAddress(
				accountEntry.getAccountEntryId(), _country.getCountryId());
		}
	}

	@Test
	public void testDeleteCommerceAddress() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_commerceAddressService.deleteCommerceAddress(
				_commerceAddress.getCommerceAddressId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertAccountEntryPermission(principalException);
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_commerceAddressService.deleteCommerceAddress(
				_commerceAddress.getCommerceAddressId());
		}

		AccountEntry accountEntry = _addGuestAccountEntry();

		CommerceAddress commerceAddress = _addCommerceAddress(
			accountEntry.getAccountEntryId(), _country.getCountryId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_commerceAddressService.deleteCommerceAddress(
				commerceAddress.getCommerceAddressId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			Assert.assertEquals(
				accountEntry.getAccountEntryId(),
				principalException.resourceId);
		}

		User ownerUser = UserTestUtil.addUser(TestPropsValues.getCompanyId());
		User memberUser = UserTestUtil.addUser(TestPropsValues.getCompanyId());

		CommerceOrder commerceOrder = _addCommerceOrder(ownerUser, memberUser);

		CommerceAddress commerceOrderCommerceAddress = null;

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				ownerUser)) {

			commerceOrderCommerceAddress = _addCommerceAddress(
				CommerceOrder.class.getName(),
				commerceOrder.getCommerceOrderId(), _country.getCountryId(),
				CommerceAddressConstants.ADDRESS_TYPE_BILLING_AND_SHIPPING);
		}

		_placeCommerceOrder(commerceOrder);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				memberUser)) {

			_commerceAddressService.deleteCommerceAddress(
				commerceOrderCommerceAddress.getCommerceAddressId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertCommerceOrderPermission(commerceOrder, principalException);
		}

		Address address = _addAddress(ownerUser);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_commerceAddressService.deleteCommerceAddress(
				address.getAddressId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertUserPermission(ownerUser, principalException);
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				ownerUser)) {

			_commerceAddressService.deleteCommerceAddress(
				address.getAddressId());
		}
	}

	@Test
	public void testFetchCommerceAddress() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_commerceAddressService.fetchCommerceAddress(
				_commerceAddress.getCommerceAddressId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertAccountEntryPermission(principalException);
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_commerceAddressService.fetchCommerceAddress(
				_commerceAddress.getCommerceAddressId());
		}

		AccountEntry accountEntry = _addGuestAccountEntry();

		CommerceAddress commerceAddress = _addCommerceAddress(
			accountEntry.getAccountEntryId(), _country.getCountryId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_commerceAddressService.fetchCommerceAddress(
				commerceAddress.getCommerceAddressId());
		}
	}

	@Test
	public void testFetchCommerceAddressByExternalReferenceCode()
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_commerceAddressService.fetchCommerceAddressByExternalReferenceCode(
				_commerceAddress.getExternalReferenceCode(),
				_commerceAddress.getCompanyId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertAccountEntryPermission(principalException);
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_commerceAddressService.fetchCommerceAddressByExternalReferenceCode(
				_commerceAddress.getExternalReferenceCode(),
				_commerceAddress.getCompanyId());
		}

		AccountEntry accountEntry = _addGuestAccountEntry();

		CommerceAddress commerceAddress = _addCommerceAddress(
			accountEntry.getAccountEntryId(), _country.getCountryId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_commerceAddressService.fetchCommerceAddressByExternalReferenceCode(
				commerceAddress.getExternalReferenceCode(),
				commerceAddress.getCompanyId());
		}
	}

	@Test
	public void testGetBillingCommerceAddresses() throws Exception {
		CommerceAddress commerceAddress1 = _addCommerceAddress(
			_accountEntry.getAccountEntryId(), _country.getCountryId(),
			CommerceAddressConstants.ADDRESS_TYPE_BILLING);
		CommerceAddress commerceAddress2 = _addCommerceAddress(
			_accountEntry.getAccountEntryId(), _country.getCountryId(),
			CommerceAddressConstants.ADDRESS_TYPE_BILLING);
		CommerceAddress commerceAddress3 = _addCommerceAddress(
			_accountEntry.getAccountEntryId(), _country.getCountryId(),
			CommerceAddressConstants.ADDRESS_TYPE_SHIPPING);

		CommerceChannel commerceChannel1 = _addCommerceChannel();
		CommerceChannel commerceChannel2 = _addCommerceChannel();

		_commerceChannelRelLocalService.addCommerceChannelRel(
			Address.class.getName(), commerceAddress1.getCommerceAddressId(),
			commerceChannel1.getCommerceChannelId(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));
		_commerceChannelRelLocalService.addCommerceChannelRel(
			Address.class.getName(), _commerceAddress.getCommerceAddressId(),
			commerceChannel2.getCommerceChannelId(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));

		long[] commerceAddressIds = _getBillingCommerceAddressIds(
			commerceChannel1.getCommerceChannelId());

		Assert.assertFalse(
			ArrayUtil.contains(
				commerceAddressIds, _commerceAddress.getCommerceAddressId()));
		Assert.assertTrue(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress1.getCommerceAddressId()));
		Assert.assertTrue(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress2.getCommerceAddressId()));
		Assert.assertFalse(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress3.getCommerceAddressId()));

		commerceAddressIds = _getBillingCommerceAddressIds(
			commerceChannel2.getCommerceChannelId());

		Assert.assertTrue(
			ArrayUtil.contains(
				commerceAddressIds, _commerceAddress.getCommerceAddressId()));
		Assert.assertFalse(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress1.getCommerceAddressId()));
		Assert.assertTrue(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress2.getCommerceAddressId()));

		commerceAddressIds = _getBillingCommerceAddressIds(0);

		Assert.assertFalse(
			ArrayUtil.contains(
				commerceAddressIds, _commerceAddress.getCommerceAddressId()));
		Assert.assertFalse(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress1.getCommerceAddressId()));
		Assert.assertTrue(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress2.getCommerceAddressId()));

		_commerceChannelRelLocalService.deleteCommerceChannelRels(
			Address.class.getName(), commerceAddress1.getCommerceAddressId());

		commerceAddressIds = _getBillingCommerceAddressIds(
			commerceChannel2.getCommerceChannelId());

		Assert.assertTrue(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress1.getCommerceAddressId()));
	}

	@Test
	public void testGetCommerceAddress() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_commerceAddressService.getCommerceAddress(
				_commerceAddress.getCommerceAddressId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertAccountEntryPermission(principalException);
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_commerceAddressService.getCommerceAddress(
				_commerceAddress.getCommerceAddressId());
		}

		User user = UserTestUtil.addUser(TestPropsValues.getCompanyId());

		AccountEntry accountEntry =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString() + "@liferay.com",
				RandomTestUtil.randomString(), new long[] {user.getUserId()},
				null,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));

		CommerceAddress commerceAddress = _addCommerceAddress(
			accountEntry.getAccountEntryId(), _country.getCountryId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_commerceAddressService.getCommerceAddress(
				commerceAddress.getCommerceAddressId());
		}

		AccountEntry guestAccountEntry = _addGuestAccountEntry();

		CommerceAddress guestCommerceAddress = _addCommerceAddress(
			guestAccountEntry.getAccountEntryId(), _country.getCountryId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_commerceAddressService.getCommerceAddress(
				guestCommerceAddress.getCommerceAddressId());
		}

		User ownerUser = UserTestUtil.addUser(TestPropsValues.getCompanyId());
		User memberUser = UserTestUtil.addUser(TestPropsValues.getCompanyId());

		CommerceOrder commerceOrder = _addCommerceOrder(ownerUser, memberUser);

		CommerceAddress commerceOrderCommerceAddress = null;

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				ownerUser)) {

			commerceOrderCommerceAddress = _addCommerceAddress(
				CommerceOrder.class.getName(),
				commerceOrder.getCommerceOrderId(), _country.getCountryId(),
				CommerceAddressConstants.ADDRESS_TYPE_BILLING_AND_SHIPPING);
		}

		_placeCommerceOrder(commerceOrder);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				memberUser)) {

			_commerceAddressService.getCommerceAddress(
				commerceOrderCommerceAddress.getCommerceAddressId());
		}

		Address address = _addAddress(ownerUser);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				ownerUser)) {

			_commerceAddressService.getCommerceAddress(address.getAddressId());
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_commerceAddressService.getCommerceAddress(address.getAddressId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertUserPermission(ownerUser, principalException);
		}
	}

	@Test
	public void testGetCommerceAddressesByCompanyId() throws Exception {
		User user = UserTestUtil.addUser(TestPropsValues.getCompanyId());

		Address address = _addAddress(user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_commerceAddressService.getCommerceAddressesByCompanyId(
				TestPropsValues.getCompanyId(), Contact.class.getName(),
				user.getContactId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertUserPermission(user, principalException);
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			List<CommerceAddress> commerceAddresses =
				_commerceAddressService.getCommerceAddressesByCompanyId(
					TestPropsValues.getCompanyId(), Contact.class.getName(),
					user.getContactId());

			CommerceAddress commerceAddress = commerceAddresses.get(0);

			Assert.assertEquals(
				address.getAddressId(), commerceAddress.getCommerceAddressId());

			Assert.assertEquals(
				commerceAddresses.toString(), 1, commerceAddresses.size());
		}
	}

	@Test
	public void testGetOrAddEmptyCommerceAddress() throws Exception {
		String externalReferenceCode = RandomTestUtil.randomString();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()));
			SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			_commerceAddressService.getOrAddEmptyCommerceAddress(
				externalReferenceCode, AccountEntry.class.getName(),
				_accountEntry.getAccountEntryId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertAccountEntryPermission(principalException);
		}

		Assert.assertNull(
			_commerceAddressService.fetchCommerceAddressByExternalReferenceCode(
				externalReferenceCode, TestPropsValues.getCompanyId()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user);
			SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			CommerceAddress commerceAddress =
				_commerceAddressService.getOrAddEmptyCommerceAddress(
					externalReferenceCode, AccountEntry.class.getName(),
					_accountEntry.getAccountEntryId());

			Assert.assertEquals(
				WorkflowConstants.STATUS_EMPTY, commerceAddress.getStatus());
		}
	}

	@Test
	public void testGetShippingCommerceAddresses() throws Exception {
		CommerceAddress commerceAddress1 = _addCommerceAddress(
			_accountEntry.getAccountEntryId(), _country.getCountryId(),
			CommerceAddressConstants.ADDRESS_TYPE_SHIPPING);
		CommerceAddress commerceAddress2 = _addCommerceAddress(
			_accountEntry.getAccountEntryId(), _country.getCountryId(),
			CommerceAddressConstants.ADDRESS_TYPE_SHIPPING);
		CommerceAddress commerceAddress3 = _addCommerceAddress(
			_accountEntry.getAccountEntryId(), _country.getCountryId(),
			CommerceAddressConstants.ADDRESS_TYPE_BILLING);

		CommerceChannel commerceChannel1 = _addCommerceChannel();
		CommerceChannel commerceChannel2 = _addCommerceChannel();

		_commerceChannelRelLocalService.addCommerceChannelRel(
			Address.class.getName(), commerceAddress1.getCommerceAddressId(),
			commerceChannel1.getCommerceChannelId(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));
		_commerceChannelRelLocalService.addCommerceChannelRel(
			Address.class.getName(), _commerceAddress.getCommerceAddressId(),
			commerceChannel2.getCommerceChannelId(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));

		long[] commerceAddressIds = _getShippingCommerceAddressIds(
			commerceChannel1.getCommerceChannelId());

		Assert.assertFalse(
			ArrayUtil.contains(
				commerceAddressIds, _commerceAddress.getCommerceAddressId()));
		Assert.assertTrue(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress1.getCommerceAddressId()));
		Assert.assertTrue(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress2.getCommerceAddressId()));
		Assert.assertFalse(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress3.getCommerceAddressId()));

		commerceAddressIds = _getShippingCommerceAddressIds(
			commerceChannel2.getCommerceChannelId());

		Assert.assertTrue(
			ArrayUtil.contains(
				commerceAddressIds, _commerceAddress.getCommerceAddressId()));
		Assert.assertFalse(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress1.getCommerceAddressId()));
		Assert.assertTrue(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress2.getCommerceAddressId()));

		commerceAddressIds = _getShippingCommerceAddressIds(0);

		Assert.assertFalse(
			ArrayUtil.contains(
				commerceAddressIds, _commerceAddress.getCommerceAddressId()));
		Assert.assertFalse(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress1.getCommerceAddressId()));
		Assert.assertTrue(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress2.getCommerceAddressId()));

		_commerceChannelRelLocalService.deleteCommerceChannelRels(
			Address.class.getName(), commerceAddress1.getCommerceAddressId());

		commerceAddressIds = _getShippingCommerceAddressIds(
			commerceChannel2.getCommerceChannelId());

		Assert.assertTrue(
			ArrayUtil.contains(
				commerceAddressIds, commerceAddress1.getCommerceAddressId()));
	}

	@Test
	public void testUpdateCommerceAddress() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_updateCommerceAddress(
				RandomTestUtil.randomString(), _commerceAddress);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertAccountEntryPermission(principalException);
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_updateCommerceAddress(
				RandomTestUtil.randomString(), _commerceAddress);
		}

		AccountEntry accountEntry = _addGuestAccountEntry();

		CommerceAddress commerceAddress = _addCommerceAddress(
			accountEntry.getAccountEntryId(), _country.getCountryId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(TestPropsValues.getCompanyId()))) {

			_updateCommerceAddress(
				RandomTestUtil.randomString(), commerceAddress);
		}

		User ownerUser = UserTestUtil.addUser(TestPropsValues.getCompanyId());
		User memberUser = UserTestUtil.addUser(TestPropsValues.getCompanyId());

		CommerceOrder commerceOrder = _addCommerceOrder(ownerUser, memberUser);

		CommerceAddress commerceOrderCommerceAddress = null;

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				ownerUser)) {

			commerceOrderCommerceAddress = _addCommerceAddress(
				CommerceOrder.class.getName(),
				commerceOrder.getCommerceOrderId(), _country.getCountryId(),
				CommerceAddressConstants.ADDRESS_TYPE_BILLING_AND_SHIPPING);

			_updateCommerceAddress(
				RandomTestUtil.randomString(), commerceOrderCommerceAddress);
		}

		_placeCommerceOrder(commerceOrder);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				memberUser)) {

			_updateCommerceAddress(
				RandomTestUtil.randomString(), commerceOrderCommerceAddress);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertCommerceOrderPermission(commerceOrder, principalException);
		}
	}

	private Address _addAddress(User user) throws Exception {
		return _addressLocalService.addAddress(
			null, user.getUserId(), Contact.class.getName(),
			user.getContactId(), _country.getCountryId(),
			_listTypeLocalService.getListTypeId(
				user.getCompanyId(), "personal",
				ListTypeConstants.CONTACT_ADDRESS),
			0, RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			false, RandomTestUtil.randomString(), false,
			RandomTestUtil.randomString(), null, null, null,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext());
	}

	private CommerceAddress _addCommerceAddress(
			long accountEntryId, long countryId)
		throws Exception {

		return _addCommerceAddress(
			accountEntryId, countryId,
			CommerceAddressConstants.ADDRESS_TYPE_BILLING_AND_SHIPPING);
	}

	private CommerceAddress _addCommerceAddress(
			long accountEntryId, long countryId, int type)
		throws Exception {

		return _addCommerceAddress(
			AccountEntry.class.getName(), accountEntryId, countryId, type);
	}

	private CommerceAddress _addCommerceAddress(
			String className, long classPK, long countryId, int type)
		throws Exception {

		return _commerceAddressService.addCommerceAddress(
			StringPool.BLANK, className, classPK, countryId, 0,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), StringPool.BLANK, type,
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));
	}

	private CommerceChannel _addCommerceChannel() throws Exception {
		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(
				TestPropsValues.getCompanyId());

		return CommerceTestUtil.addCommerceChannel(
			TestPropsValues.getGroupId(), commerceCurrency.getCode());
	}

	private CommerceOrder _addCommerceOrder(User ownerUser, User memberUser)
		throws Exception {

		AccountEntry accountEntry =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString() + "@liferay.com",
				RandomTestUtil.randomString(),
				new long[] {ownerUser.getUserId(), memberUser.getUserId()},
				null,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_GROUP,
			String.valueOf(accountEntry.getAccountEntryGroupId()),
			CommerceOrderActionKeys.VIEW_COMMERCE_ORDERS);

		_userLocalService.addRoleUser(role.getRoleId(), memberUser.getUserId());

		CommerceChannel commerceChannel = _addCommerceChannel();

		return _commerceOrderLocalService.addCommerceOrder(
			ownerUser.getUserId(), commerceChannel.getGroupId(),
			accountEntry.getAccountEntryId(),
			commerceChannel.getCommerceCurrencyCode(), 0);
	}

	private AccountEntry _addGuestAccountEntry() throws Exception {
		return _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, TestPropsValues.getUserId(),
			AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT,
			RandomTestUtil.randomString(), null, null, StringPool.BLANK, null,
			null, AccountConstants.ACCOUNT_ENTRY_TYPE_GUEST,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));
	}

	private void _assertAccountEntryPermission(
		PrincipalException.MustHavePermission principalException) {

		Assert.assertEquals(
			_accountEntry.getAccountEntryId(), principalException.resourceId);
		Assert.assertEquals(
			AccountEntry.class.getName(), principalException.resourceName);
	}

	private void _assertCommerceOrderPermission(
		CommerceOrder commerceOrder,
		PrincipalException.MustHavePermission principalException) {

		Assert.assertEquals(
			commerceOrder.getCommerceOrderId(), principalException.resourceId);
		Assert.assertEquals(
			CommerceOrder.class.getName(), principalException.resourceName);
	}

	private void _assertUserPermission(
		User user, PrincipalException.MustHavePermission principalException) {

		Assert.assertEquals(user.getUserId(), principalException.resourceId);
		Assert.assertEquals(
			User.class.getName(), principalException.resourceName);
	}

	private long[] _getBillingCommerceAddressIds(long commerceChannelId)
		throws Exception {

		return TransformUtil.transformToLongArray(
			_commerceAddressService.getBillingCommerceAddresses(
				commerceChannelId, AccountEntry.class.getName(),
				_accountEntry.getAccountEntryId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS),
			CommerceAddress::getCommerceAddressId);
	}

	private long[] _getShippingCommerceAddressIds(long commerceChannelId)
		throws Exception {

		return TransformUtil.transformToLongArray(
			_commerceAddressService.getShippingCommerceAddresses(
				commerceChannelId, AccountEntry.class.getName(),
				_accountEntry.getAccountEntryId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS),
			CommerceAddress::getCommerceAddressId);
	}

	private void _placeCommerceOrder(CommerceOrder commerceOrder) {
		commerceOrder.setOrderStatus(
			CommerceOrderConstants.ORDER_STATUS_PENDING);
		commerceOrder.setStatus(WorkflowConstants.STATUS_APPROVED);

		_commerceOrderLocalService.updateCommerceOrder(commerceOrder);
	}

	private CommerceAddress _updateCommerceAddress(
			String city, CommerceAddress commerceAddress)
		throws Exception {

		return _commerceAddressService.updateCommerceAddress(
			commerceAddress.getExternalReferenceCode(),
			commerceAddress.getCommerceAddressId(), _country.getCountryId(), 0,
			city, RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			commerceAddress.getSubtype(),
			CommerceAddressConstants.ADDRESS_TYPE_BILLING_AND_SHIPPING,
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));
	}

	private AccountEntry _accountEntry;

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AddressLocalService _addressLocalService;

	private CommerceAddress _commerceAddress;

	@Inject
	private CommerceAddressService _commerceAddressService;

	@Inject
	private CommerceChannelRelLocalService _commerceChannelRelLocalService;

	@Inject
	private CommerceOrderLocalService _commerceOrderLocalService;

	private Country _country;

	@Inject
	private CountryLocalService _countryLocalService;

	@Inject
	private ListTypeLocalService _listTypeLocalService;

	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}