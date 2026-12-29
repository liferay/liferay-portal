/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.account.service.test;

import com.liferay.account.constants.AccountActionKeys;
import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryService;
import com.liferay.account.service.test.util.AccountEntryArgs;
import com.liferay.account.service.test.util.AccountEntryTestUtil;
import com.liferay.account.service.test.util.UserRoleTestUtil;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.model.Address;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.ListTypeConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.AddressLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ListTypeLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Danny Situ
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class AccountEntryServiceTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@BeforeClass
	public static void setUpClass() throws Exception {
		_company = CompanyTestUtil.addCompany();

		_companyAdminUser = UserTestUtil.addCompanyAdminUser(_company);
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		_companyLocalService.deleteCompany(_company);
	}

	@Test
	public void testAddAccountEntry() throws Exception {
		User user = UserTestUtil.addUser();

		UserRoleTestUtil.addResourcePermission(
			AccountActionKeys.ADD_ACCOUNT_ENTRY, PortletKeys.PORTAL,
			user.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			AccountEntry accountEntry = _addAccountEntry(
				RandomTestUtil.randomString());

			Assert.assertEquals(
				user.getCompanyId(), accountEntry.getCompanyId());
			Assert.assertEquals(user.getUserId(), accountEntry.getUserId());
		}
	}

	@Test
	public void testAddOrUpdateAccountEntry() throws Exception {
		AccountEntry accountEntry1 = AccountEntryTestUtil.addAccountEntry(
			AccountEntryArgs.withExternalReferenceCode(
				RandomTestUtil.randomString()),
			AccountEntryArgs.withOwner(_companyAdminUser));

		User user = UserTestUtil.addUser();

		UserRoleTestUtil.addResourcePermission(
			AccountActionKeys.ADD_ACCOUNT_ENTRY, PortletKeys.PORTAL,
			user.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			AccountEntry accountEntry2 = _addOrUpdateAccountEntry(
				accountEntry1.getExternalReferenceCode(),
				RandomTestUtil.randomString());

			Assert.assertNotEquals(
				accountEntry1.getAccountEntryId(),
				accountEntry2.getAccountEntryId());
			Assert.assertEquals(
				user.getCompanyId(), accountEntry2.getCompanyId());
			Assert.assertEquals(user.getUserId(), accountEntry2.getUserId());
		}

		AccountEntry accountEntry3 = _accountEntryLocalService.getAccountEntry(
			accountEntry1.getAccountEntryId());

		Assert.assertEquals(accountEntry1.getName(), accountEntry3.getName());

		AccountEntry accountEntry4 = AccountEntryTestUtil.addAccountEntry(
			AccountEntryArgs.withExternalReferenceCode(
				RandomTestUtil.randomString()));
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			accountEntry4.getCompanyId(), AccountEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(accountEntry4.getAccountEntryId()), role.getRoleId(),
			new String[] {ActionKeys.UPDATE});

		user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			String name = RandomTestUtil.randomString();

			AccountEntry accountEntry5 = _addOrUpdateAccountEntry(
				accountEntry4.getExternalReferenceCode(), name);

			Assert.assertEquals(
				accountEntry4.getAccountEntryId(),
				accountEntry5.getAccountEntryId());
			Assert.assertEquals(name, accountEntry5.getName());
		}
	}

	@Test
	public void testGetOrAddEmptyAccountEntry() throws Exception {
		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			// With permissions

			User user = UserTestUtil.addUser();

			UserRoleTestUtil.addResourcePermission(
				AccountActionKeys.ADD_ACCOUNT_ENTRY, PortletKeys.PORTAL,
				user.getUserId());

			try (ContextUserReplace contextUserReplace = new ContextUserReplace(
					user, PermissionCheckerFactoryUtil.create(user))) {

				AccountEntry accountEntry =
					_accountEntryService.getOrAddEmptyAccountEntry(
						RandomTestUtil.randomString(),
						RandomTestUtil.randomString(),
						AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS);

				Assert.assertNotNull(accountEntry);
			}

			// Without permissions

			user = UserTestUtil.addUser();

			try (ContextUserReplace contextUserReplace = new ContextUserReplace(
					user, PermissionCheckerFactoryUtil.create(user))) {

				_accountEntryService.getOrAddEmptyAccountEntry(
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS);

				Assert.fail();
			}
			catch (PrincipalException.MustHavePermission principalException) {
				Assert.assertNotNull(principalException);
			}
		}
	}

	@Test
	public void testUpdateInvalidAddressId() throws Exception {
		AccountEntry accountEntry1 = AccountEntryTestUtil.addAccountEntry();

		Address address = _addressLocalService.addAddress(
			null, accountEntry1.getUserId(), AccountEntry.class.getName(),
			accountEntry1.getAccountEntryId(), 0,
			_listTypeLocalService.getListTypeId(
				accountEntry1.getCompanyId(), "personal",
				ListTypeConstants.CONTACT_ADDRESS),
			0, RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			false, RandomTestUtil.randomString(), false,
			RandomTestUtil.randomString(), null, null, null, null, "1234567890",
			ServiceContextTestUtil.getServiceContext());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_companyAdminUser,
				PermissionCheckerFactoryUtil.create(_companyAdminUser))) {

			AccountEntry accountEntry2 = AccountEntryTestUtil.addAccountEntry(
				AccountEntryArgs.withOwner(_companyAdminUser));

			accountEntry2.setDefaultBillingAddressId(address.getAddressId());
			accountEntry2.setDefaultShippingAddressId(address.getAddressId());

			_accountEntryService.updateAccountEntry(accountEntry2);

			Assert.fail();
		}
		catch (Exception exception) {
			String message = exception.getMessage();

			Assert.assertTrue(
				message.contains(
					"User " + _companyAdminUser.getUserId() +
						" must have VIEW permission"));
		}
	}

	private AccountEntry _addAccountEntry(String externalReferenceCode)
		throws Exception {

		return _accountEntryService.addAccountEntry(
			externalReferenceCode,
			AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			null, null, RandomTestUtil.randomString(),
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext());
	}

	private AccountEntry _addOrUpdateAccountEntry(
			String externalReferenceCode, String name)
		throws Exception {

		return _accountEntryService.addOrUpdateAccountEntry(
			externalReferenceCode,
			AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT, name,
			RandomTestUtil.randomString(), null, null, null,
			RandomTestUtil.randomString(),
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext());
	}

	private static Company _company;
	private static User _companyAdminUser;

	@Inject
	private static CompanyLocalService _companyLocalService;

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AccountEntryService _accountEntryService;

	@Inject
	private AddressLocalService _addressLocalService;

	@Inject
	private ListTypeLocalService _listTypeLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private UserLocalService _userLocalService;

}