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
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ContactLocalService;
import com.liferay.portal.kernel.service.ContactService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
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

	private static Company _company;
	private static User _companyAdminUser;

	@Inject
	private static CompanyLocalService _companyLocalService;

	@Inject
	private ContactLocalService _contactLocalService;

	@Inject
	private ContactService _contactService;

}