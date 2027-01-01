/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.contacts.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.dao.orm.DynamicQuery;
import com.liferay.portal.kernel.dao.orm.RestrictionsFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Contact;
import com.liferay.portal.kernel.model.ListType;
import com.liferay.portal.kernel.model.ListTypeConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ContactLocalService;
import com.liferay.portal.kernel.service.ContactService;
import com.liferay.portal.kernel.service.ListTypeLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class ContactServiceTest {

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
	public void testAddContact() throws Exception {
		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			Contact contact = _contactService.addContact(
				user.getUserId(), Contact.class.getName(), user.getContactId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(), 0,
				0, RandomTestUtil.randomBoolean(), 0, 1, 1970,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString());

			Assert.assertEquals(user.getCompanyId(), contact.getCompanyId());
			Assert.assertEquals(user.getUserId(), contact.getUserId());

			Assert.assertThrows(
				PrincipalException.class,
				() -> _contactService.addContact(
					_companyAdminUser.getUserId(), Contact.class.getName(),
					user.getContactId(), RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(), 0, 0,
					RandomTestUtil.randomBoolean(), 0, 1, 1970,
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString()));
		}

		_testAddContactWithDifferentCompany();
	}

	@Test
	public void testGetCompanyContactsCount() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_companyAdminUser,
				PermissionCheckerFactoryUtil.create(_companyAdminUser))) {

			DynamicQuery dynamicQuery = _contactLocalService.dynamicQuery();

			dynamicQuery.add(
				RestrictionsFactoryUtil.eq(
					"companyId", _company.getCompanyId()));

			Assert.assertEquals(
				_contactLocalService.dynamicQueryCount(dynamicQuery),
				_contactService.getCompanyContactsCount(
					_company.getCompanyId()));

			Assert.assertThrows(
				PrincipalException.MustBeOmniadmin.class,
				() -> _contactService.getCompanyContactsCount(
					TestPropsValues.getCompanyId()));
		}

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			Assert.assertThrows(
				PrincipalException.MustBeOmniadmin.class,
				() -> _contactService.getCompanyContactsCount(
					_company.getCompanyId()));
			Assert.assertThrows(
				PrincipalException.MustBeOmniadmin.class,
				() -> _contactService.getCompanyContactsCount(
					TestPropsValues.getCompanyId()));
		}
	}

	@Test
	public void testUpdateContactWithDifferentCompany() throws Exception {
		_user = UserTestUtil.addUser();

		ListType prefixListType = _addListType(
			ListTypeConstants.CONTACT_PREFIX);
		ListType suffixListType = _addListType(
			ListTypeConstants.CONTACT_SUFFIX);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				TestPropsValues.getUser())) {

			try {
				_updateContact(prefixListType.getListTypeId(), 0);

				Assert.fail();
			}
			catch (PrincipalException principalException) {
				Assert.assertSame(
					PrincipalException.class, principalException.getClass());
			}

			try {
				_updateContact(0, suffixListType.getListTypeId());

				Assert.fail();
			}
			catch (PrincipalException principalException) {
				Assert.assertSame(
					PrincipalException.class, principalException.getClass());
			}
		}
	}

	private Contact _addContact(long prefixListTypeId, long suffixListTypeId)
		throws Exception {

		User user = TestPropsValues.getUser();

		return _contactService.addContact(
			user.getUserId(), Contact.class.getName(), user.getContactId(),
			null, null, null, null, prefixListTypeId, suffixListTypeId, true,
			Calendar.JANUARY, 1, 1970, null, null, null, null, null, null);
	}

	private ListType _addListType(String type) {
		ListType listType = _listTypeLocalService.addListType(
			RandomTestUtil.nextLong(), RandomTestUtil.randomString(), type);

		_listTypes.add(listType);

		return listType;
	}

	private void _testAddContactWithDifferentCompany() throws Exception {
		ListType prefixListType = _addListType(
			ListTypeConstants.CONTACT_PREFIX);
		ListType suffixListType = _addListType(
			ListTypeConstants.CONTACT_SUFFIX);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				TestPropsValues.getUser())) {

			try {
				_contact = _addContact(prefixListType.getListTypeId(), 0);

				Assert.fail();
			}
			catch (PrincipalException principalException) {
				Assert.assertSame(
					PrincipalException.class, principalException.getClass());
			}

			try {
				_contact = _addContact(0, suffixListType.getListTypeId());

				Assert.fail();
			}
			catch (PrincipalException principalException) {
				Assert.assertSame(
					PrincipalException.class, principalException.getClass());
			}
		}
	}

	private void _updateContact(long prefixListTypeId, long suffixListTypeId)
		throws Exception {

		_contactService.updateContact(
			_user.getContactId(), null, null, null, null, prefixListTypeId,
			suffixListTypeId, true, Calendar.JANUARY, 1, 1970, null, null, null,
			null, null, null);
	}

	private static Company _company;
	private static User _companyAdminUser;

	@Inject
	private static CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Contact _contact;

	@Inject
	private ContactLocalService _contactLocalService;

	@Inject
	private ContactService _contactService;

	@Inject
	private ListTypeLocalService _listTypeLocalService;

	@DeleteAfterTestRun
	private final List<ListType> _listTypes = new ArrayList<>();

	@DeleteAfterTestRun
	private User _user;

}