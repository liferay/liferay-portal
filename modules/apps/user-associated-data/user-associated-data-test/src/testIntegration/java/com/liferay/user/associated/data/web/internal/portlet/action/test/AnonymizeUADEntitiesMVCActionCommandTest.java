/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.user.associated.data.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.blogs.service.BlogsEntryLocalService;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.user.associated.data.anonymizer.UADAnonymousUserProvider;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import java.util.Date;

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
public class AnonymizeUADEntitiesMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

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
	@TestInfo("LPD-121621")
	public void testDoProcessAction() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_companyAdminUser,
				PermissionCheckerFactoryUtil.create(_companyAdminUser))) {

			BlogsEntry blogsEntry1 = _addBlogsEntry(
				GroupTestUtil.addGroup(), TestPropsValues.getUser());
			User user1 = UserTestUtil.addUser(_company);

			Assert.assertThrows(
				PrincipalException.class,
				() -> _processAction(blogsEntry1, user1));

			BlogsEntry blogsEntry2 = _blogsEntryLocalService.getBlogsEntry(
				blogsEntry1.getEntryId());

			Assert.assertEquals(
				TestPropsValues.getUserId(), blogsEntry2.getUserId());

			Group group = GroupTestUtil.addGroup(
				_company.getCompanyId(), _companyAdminUser.getUserId(),
				GroupConstants.DEFAULT_PARENT_GROUP_ID);

			BlogsEntry blogsEntry3 = _addBlogsEntry(group, _companyAdminUser);

			Assert.assertThrows(
				PrincipalException.class,
				() -> _processAction(blogsEntry3, user1));

			BlogsEntry blogsEntry4 = _blogsEntryLocalService.getBlogsEntry(
				blogsEntry3.getEntryId());

			Assert.assertEquals(
				_companyAdminUser.getUserId(), blogsEntry4.getUserId());

			BlogsEntry blogsEntry5 = _addBlogsEntry(group, user1);
			BlogsEntry blogsEntry6 = _addBlogsEntry(group, user1);

			_processAction(blogsEntry5, user1);

			BlogsEntry blogsEntry7 = _blogsEntryLocalService.getBlogsEntry(
				blogsEntry5.getEntryId());
			User user2 = _uadAnonymousUserProvider.getAnonymousUser(
				_company.getCompanyId());

			Assert.assertEquals(user2.getUserId(), blogsEntry7.getUserId());

			BlogsEntry blogsEntry8 = _blogsEntryLocalService.getBlogsEntry(
				blogsEntry6.getEntryId());

			Assert.assertEquals(user1.getUserId(), blogsEntry8.getUserId());
		}
	}

	private BlogsEntry _addBlogsEntry(Group group, User user) throws Exception {
		return _blogsEntryLocalService.addEntry(
			user.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), new Date(),
			ServiceContextTestUtil.getServiceContext(
				group.getCompanyId(), group.getGroupId(), user.getUserId()));
	}

	private void _processAction(BlogsEntry blogsEntry, User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(_company);
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setUser(_companyAdminUser);

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletActionRequest.setParameter(
			"p_u_i_d", String.valueOf(user.getUserId()));
		mockLiferayPortletActionRequest.setParameter(
			"primaryKey__com-liferay-blogs-model-BlogsEntry",
			String.valueOf(blogsEntry.getEntryId()));
		mockLiferayPortletActionRequest.setParameter(
			"uadRegistryKey__com-liferay-blogs-model-BlogsEntry",
			BlogsEntry.class.getName());

		ReflectionTestUtil.invoke(
			_mvcActionCommand, "doProcessAction",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());
	}

	private static Company _company;
	private static User _companyAdminUser;

	@Inject
	private static CompanyLocalService _companyLocalService;

	@Inject
	private BlogsEntryLocalService _blogsEntryLocalService;

	@Inject(
		filter = "mvc.command.name=/user_associated_data/anonymize_uad_entities"
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private UADAnonymousUserProvider _uadAnonymousUserProvider;

}