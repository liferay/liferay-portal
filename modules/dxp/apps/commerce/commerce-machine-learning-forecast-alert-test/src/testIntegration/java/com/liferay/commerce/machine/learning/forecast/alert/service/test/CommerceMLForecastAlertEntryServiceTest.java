/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.machine.learning.forecast.alert.service.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryUserRelLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.machine.learning.forecast.alert.constants.CommerceMLForecastAlertActionKeys;
import com.liferay.commerce.machine.learning.forecast.alert.constants.CommerceMLForecastAlertConstants;
import com.liferay.commerce.machine.learning.forecast.alert.model.CommerceMLForecastAlertEntry;
import com.liferay.commerce.machine.learning.forecast.alert.service.CommerceMLForecastAlertEntryLocalService;
import com.liferay.commerce.machine.learning.forecast.alert.service.CommerceMLForecastAlertEntryService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Date;
import java.util.List;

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
public class CommerceMLForecastAlertEntryServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_user1 = UserTestUtil.addUser();

		_commerceMLForecastAlertEntry1 = _addCommerceMLForecastAlertEntry(
			_user1);

		_user2 = UserTestUtil.addUser();

		_commerceMLForecastAlertEntry2 = _addCommerceMLForecastAlertEntry(
			_user2);

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			role.getCompanyId(), CommerceMLForecastAlertConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(role.getCompanyId()), role.getRoleId(),
			new String[] {
				CommerceMLForecastAlertActionKeys.MANAGE_ALERT_STATUS,
				CommerceMLForecastAlertActionKeys.VIEW_ALERTS
			});

		_userLocalService.addRoleUser(role.getRoleId(), _user1.getUserId());
	}

	@Test
	@TestInfo("LPD-121326")
	public void testGetAboveThresholdCommerceMLForecastAlertEntries()
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user1)) {

			_assertCommerceMLForecastAlertEntries(
				_commerceMLForecastAlertEntryService.
					getAboveThresholdCommerceMLForecastAlertEntries(
						_user1.getCompanyId(), _user1.getUserId(),
						CommerceMLForecastAlertConstants.STATUS_NEW, -1, -1,
						-1));

			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_commerceMLForecastAlertEntryService.
						getAboveThresholdCommerceMLForecastAlertEntries(
							_user2.getCompanyId(), _user2.getUserId(),
							CommerceMLForecastAlertConstants.STATUS_NEW, -1, -1,
							-1));
		}
	}

	@Test
	@TestInfo("LPD-121326")
	public void testGetAboveThresholdCommerceMLForecastAlertEntriesCount()
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user1)) {

			Assert.assertEquals(
				1,
				_commerceMLForecastAlertEntryService.
					getAboveThresholdCommerceMLForecastAlertEntriesCount(
						_user1.getCompanyId(), _user1.getUserId(),
						CommerceMLForecastAlertConstants.STATUS_NEW, -1));

			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_commerceMLForecastAlertEntryService.
						getAboveThresholdCommerceMLForecastAlertEntriesCount(
							_user2.getCompanyId(), _user2.getUserId(),
							CommerceMLForecastAlertConstants.STATUS_NEW, -1));
		}
	}

	@Test
	@TestInfo("LPD-121326")
	public void testGetBelowThresholdCommerceMLForecastAlertEntries()
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user1)) {

			_assertCommerceMLForecastAlertEntries(
				_commerceMLForecastAlertEntryService.
					getBelowThresholdCommerceMLForecastAlertEntries(
						_user1.getCompanyId(), _user1.getUserId(),
						CommerceMLForecastAlertConstants.STATUS_NEW, 0, -1,
						-1));

			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_commerceMLForecastAlertEntryService.
						getBelowThresholdCommerceMLForecastAlertEntries(
							_user2.getCompanyId(), _user2.getUserId(),
							CommerceMLForecastAlertConstants.STATUS_NEW, 0, -1,
							-1));
		}
	}

	@Test
	@TestInfo("LPD-121326")
	public void testGetBelowThresholdCommerceMLForecastAlertEntriesCount()
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user1)) {

			Assert.assertEquals(
				1,
				_commerceMLForecastAlertEntryService.
					getBelowThresholdCommerceMLForecastAlertEntriesCount(
						_user1.getCompanyId(), _user1.getUserId(),
						CommerceMLForecastAlertConstants.STATUS_NEW, 0));

			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_commerceMLForecastAlertEntryService.
						getBelowThresholdCommerceMLForecastAlertEntriesCount(
							_user2.getCompanyId(), _user2.getUserId(),
							CommerceMLForecastAlertConstants.STATUS_NEW, 0));
		}
	}

	@Test
	@TestInfo("LPD-121326")
	public void testGetCommerceMLForecastAlertEntries() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user1)) {

			_assertCommerceMLForecastAlertEntries(
				_commerceMLForecastAlertEntryService.
					getCommerceMLForecastAlertEntries(
						_user1.getCompanyId(), _user1.getUserId(),
						CommerceMLForecastAlertConstants.STATUS_NEW, -1, -1));

			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_commerceMLForecastAlertEntryService.
						getCommerceMLForecastAlertEntries(
							_user2.getCompanyId(), _user2.getUserId(),
							CommerceMLForecastAlertConstants.STATUS_NEW, -1,
							-1));
		}
	}

	@Test
	@TestInfo("LPD-121326")
	public void testGetCommerceMLForecastAlertEntriesCount() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user1)) {

			Assert.assertEquals(
				1,
				_commerceMLForecastAlertEntryService.
					getCommerceMLForecastAlertEntriesCount(
						_user1.getCompanyId(), _user1.getUserId(),
						CommerceMLForecastAlertConstants.STATUS_NEW));

			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_commerceMLForecastAlertEntryService.
						getCommerceMLForecastAlertEntriesCount(
							_user2.getCompanyId(), _user2.getUserId(),
							CommerceMLForecastAlertConstants.STATUS_NEW));
		}
	}

	@Test
	@TestInfo("LPD-121326")
	public void testUpdateStatus() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user1)) {

			CommerceMLForecastAlertEntry commerceMLForecastAlertEntry =
				_commerceMLForecastAlertEntryService.updateStatus(
					_commerceMLForecastAlertEntry1.
						getCommerceMLForecastAlertEntryId(),
					CommerceMLForecastAlertConstants.STATUS_ARCHIVE);

			Assert.assertEquals(
				CommerceMLForecastAlertConstants.STATUS_ARCHIVE,
				commerceMLForecastAlertEntry.getStatus());

			Assert.assertThrows(
				PrincipalException.class,
				() -> _commerceMLForecastAlertEntryService.updateStatus(
					_commerceMLForecastAlertEntry2.
						getCommerceMLForecastAlertEntryId(),
					CommerceMLForecastAlertConstants.STATUS_ARCHIVE));
		}

		CommerceMLForecastAlertEntry commerceMLForecastAlertEntry =
			_commerceMLForecastAlertEntryLocalService.
				getCommerceMLForecastAlertEntry(
					_commerceMLForecastAlertEntry2.
						getCommerceMLForecastAlertEntryId());

		Assert.assertEquals(
			CommerceMLForecastAlertConstants.STATUS_NEW,
			commerceMLForecastAlertEntry.getStatus());
		Assert.assertEquals(
			_user2.getUserId(), commerceMLForecastAlertEntry.getUserId());
	}

	private CommerceMLForecastAlertEntry _addCommerceMLForecastAlertEntry(
			User user)
		throws Exception {

		AccountEntry accountEntry = _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, TestPropsValues.getUserId(),
			AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT,
			RandomTestUtil.randomString(), null, null, null, null,
			StringPool.BLANK, AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext());

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			accountEntry.getAccountEntryId(), user.getUserId());

		return _commerceMLForecastAlertEntryLocalService.
			addOrUpdateCommerceMLForecastAlertEntry(
				user.getCompanyId(), user.getUserId(),
				accountEntry.getAccountEntryId(), new Date(),
				RandomTestUtil.randomFloat(), RandomTestUtil.randomFloat(),
				-0.5F);
	}

	private void _assertCommerceMLForecastAlertEntries(
		List<CommerceMLForecastAlertEntry> commerceMLForecastAlertEntries) {

		CommerceMLForecastAlertEntry commerceMLForecastAlertEntry =
			commerceMLForecastAlertEntries.get(0);

		Assert.assertEquals(
			_commerceMLForecastAlertEntry1.getCommerceMLForecastAlertEntryId(),
			commerceMLForecastAlertEntry.getCommerceMLForecastAlertEntryId());

		Assert.assertEquals(
			commerceMLForecastAlertEntries.toString(), 1,
			commerceMLForecastAlertEntries.size());
	}

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	private CommerceMLForecastAlertEntry _commerceMLForecastAlertEntry1;
	private CommerceMLForecastAlertEntry _commerceMLForecastAlertEntry2;

	@Inject
	private CommerceMLForecastAlertEntryLocalService
		_commerceMLForecastAlertEntryLocalService;

	@Inject
	private CommerceMLForecastAlertEntryService
		_commerceMLForecastAlertEntryService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private User _user1;
	private User _user2;

	@Inject
	private UserLocalService _userLocalService;

}