/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.account.internal.search.spi.model.permission.test;

import com.liferay.account.constants.AccountActionKeys;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.retriever.AccountUserRetriever;
import com.liferay.account.service.test.util.AccountEntryArgs;
import com.liferay.account.service.test.util.AccountEntryTestUtil;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.OrganizationConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.search.BaseModelSearchResult;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.OrganizationTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.LinkedHashMap;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Drew Brokke
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class UserSearchPermissionFilterContributorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testContribute() throws Exception {
		_testContributeWithManageAccountsPermission();
		_testContributeWithManageSuborganizationsAccountsPermission();
	}

	private User _addUser(Organization organization) throws Exception {
		User user = UserTestUtil.addUser();

		_userLocalService.addOrganizationUser(
			organization.getOrganizationId(), user);

		return user;
	}

	private int _searchAccountUsersCount(long accountEntryId, User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			BaseModelSearchResult<User> userBaseModelSearchResult =
				_accountUserRetriever.searchAccountUsers(
					new long[] {accountEntryId}, null, new LinkedHashMap<>(),
					WorkflowConstants.STATUS_APPROVED, QueryUtil.ALL_POS,
					QueryUtil.ALL_POS, "screen-name", false);

			return userBaseModelSearchResult.getLength();
		}
	}

	private void _testContributeWithManageAccountsPermission()
		throws Exception {

		Organization organization = OrganizationTestUtil.addOrganization();

		AccountEntry accountEntry = AccountEntryTestUtil.addAccountEntry(
			AccountEntryArgs.withOrganizations(organization),
			AccountEntryArgs.withUsers(UserTestUtil.addUser()));
		User user = _addUser(organization);

		Assert.assertEquals(
			0,
			_searchAccountUsersCount(accountEntry.getAccountEntryId(), user));

		Role organizationRole = RoleTestUtil.addRole(
			RoleConstants.TYPE_ORGANIZATION);

		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(), Organization.class.getName(),
			ResourceConstants.SCOPE_GROUP_TEMPLATE,
			String.valueOf(
				OrganizationConstants.DEFAULT_PARENT_ORGANIZATION_ID),
			organizationRole.getRoleId(), AccountActionKeys.MANAGE_ACCOUNTS);

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), organization.getGroupId(),
			organizationRole.getRoleId());

		Assert.assertEquals(
			1,
			_searchAccountUsersCount(accountEntry.getAccountEntryId(), user));
	}

	private void _testContributeWithManageSuborganizationsAccountsPermission()
		throws Exception {

		Organization organization = OrganizationTestUtil.addOrganization();

		Organization suborganization1 = OrganizationTestUtil.addOrganization(
			organization.getOrganizationId(), RandomTestUtil.randomString(),
			false);

		AccountEntry accountEntry1 = AccountEntryTestUtil.addAccountEntry(
			AccountEntryArgs.withOrganizations(suborganization1),
			AccountEntryArgs.withUsers(_addUser(suborganization1)));

		User user = _addUser(organization);

		Assert.assertEquals(
			0,
			_searchAccountUsersCount(accountEntry1.getAccountEntryId(), user));

		Role organizationRole = RoleTestUtil.addRole(
			RoleConstants.TYPE_ORGANIZATION);

		RoleTestUtil.addResourcePermission(
			organizationRole, AccountEntry.class.getName(),
			ResourceConstants.SCOPE_GROUP_TEMPLATE,
			String.valueOf(GroupConstants.DEFAULT_PARENT_GROUP_ID),
			AccountActionKeys.VIEW_USERS);
		RoleTestUtil.addResourcePermission(
			organizationRole, Organization.class.getName(),
			ResourceConstants.SCOPE_GROUP_TEMPLATE,
			String.valueOf(GroupConstants.DEFAULT_PARENT_GROUP_ID),
			AccountActionKeys.MANAGE_SUBORGANIZATIONS_ACCOUNTS);

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), organization.getGroupId(),
			organizationRole.getRoleId());

		Assert.assertEquals(
			1,
			_searchAccountUsersCount(accountEntry1.getAccountEntryId(), user));

		Organization suborganization2 = OrganizationTestUtil.addOrganization(
			suborganization1.getOrganizationId(), RandomTestUtil.randomString(),
			false);

		AccountEntry accountEntry2 = AccountEntryTestUtil.addAccountEntry(
			AccountEntryArgs.withOrganizations(suborganization2),
			AccountEntryArgs.withUsers(UserTestUtil.addUser()));

		Assert.assertEquals(
			1,
			_searchAccountUsersCount(accountEntry2.getAccountEntryId(), user));
	}

	@Inject
	private AccountUserRetriever _accountUserRetriever;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}