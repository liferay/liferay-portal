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
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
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

import jakarta.portlet.ResourceRequest;
import jakarta.portlet.ResourceResponse;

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
public class InfoPanelMVCResourceCommandTest {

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
	public void testDoServeResource() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_companyAdminUser,
				PermissionCheckerFactoryUtil.create(_companyAdminUser))) {

			User user1 = UserTestUtil.addUser(_company);

			_assertDoServeResource(
				_addBlogsEntry(
					GroupTestUtil.addGroup(), TestPropsValues.getUser()),
				user1);

			Group group = GroupTestUtil.addGroup(
				_company.getCompanyId(), _companyAdminUser.getUserId(),
				GroupConstants.DEFAULT_PARENT_GROUP_ID);

			_assertDoServeResource(
				_addBlogsEntry(group, _companyAdminUser), user1);
		}
	}

	private BlogsEntry _addBlogsEntry(Group group, User user) throws Exception {
		return _blogsEntryLocalService.addEntry(
			user.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), new Date(),
			ServiceContextTestUtil.getServiceContext(
				group.getCompanyId(), group.getGroupId(), user.getUserId()));
	}

	private void _assertDoServeResource(BlogsEntry blogsEntry, User user) {
		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(_company);
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setUser(_companyAdminUser);

		mockLiferayResourceRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayResourceRequest.setParameter(
			"p_u_i_d", String.valueOf(user.getUserId()));
		mockLiferayResourceRequest.setParameter(
			"rowIdscom-liferay-blogs-model-BlogsEntry",
			String.valueOf(blogsEntry.getEntryId()));
		mockLiferayResourceRequest.setParameter(
			"uadRegistryKey__com-liferay-blogs-model-BlogsEntry",
			BlogsEntry.class.getName());

		Assert.assertThrows(
			PrincipalException.class,
			() -> ReflectionTestUtil.invoke(
				_mvcResourceCommand, "doServeResource",
				new Class<?>[] {ResourceRequest.class, ResourceResponse.class},
				mockLiferayResourceRequest, new MockLiferayResourceResponse()));
	}

	private static Company _company;
	private static User _companyAdminUser;

	@Inject
	private static CompanyLocalService _companyLocalService;

	@Inject
	private BlogsEntryLocalService _blogsEntryLocalService;

	@Inject(filter = "mvc.command.name=/user_associated_data/info_panel")
	private MVCResourceCommand _mvcResourceCommand;

}