/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.v7_4_x.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.PasswordPolicy;
import com.liferay.portal.kernel.model.Ticket;
import com.liferay.portal.kernel.model.TicketConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.OrganizationLocalService;
import com.liferay.portal.kernel.service.PasswordPolicyLocalService;
import com.liferay.portal.kernel.service.TicketLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.OrganizationTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.v7_4_x.TicketExpirationDateUpgradeProcess;
import com.liferay.portlet.passwordpoliciesadmin.util.test.PasswordPolicyTestUtil;

import java.util.Date;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lucas Miranda
 */
@RunWith(Arquillian.class)
public class TicketExpirationDateUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testUpgrade() throws Exception {
		_user = UserTestUtil.addUser();

		Ticket emailAddressTicket = _addTicket(
			TicketConstants.TYPE_EMAIL_ADDRESS);
		Ticket passwordTicket = _addTicket(TicketConstants.TYPE_PASSWORD);

		_runUpgrade();

		emailAddressTicket = _ticketLocalService.getTicket(
			emailAddressTicket.getTicketId());

		Assert.assertNull(emailAddressTicket.getExpirationDate());

		PasswordPolicy passwordPolicy =
			_passwordPolicyLocalService.getDefaultPasswordPolicy(
				_user.getCompanyId());

		_assertExpirationDate(
			passwordPolicy.getResetTicketMaxAge(), passwordTicket);
	}

	@Test
	public void testUpgradeWithOrganizationPasswordPolicy() throws Exception {
		_organization = OrganizationTestUtil.addOrganization();
		_passwordPolicy = _addPasswordPolicy(RandomTestUtil.randomInt(1, 1000));

		_organizationLocalService.addPasswordPolicyOrganizations(
			_passwordPolicy.getPasswordPolicyId(),
			new long[] {_organization.getOrganizationId()});

		_user = UserTestUtil.addUser();

		_userLocalService.addOrganizationUsers(
			_organization.getOrganizationId(), new long[] {_user.getUserId()});

		Ticket ticket = _addTicket(TicketConstants.TYPE_PASSWORD);

		_runUpgrade();

		_assertExpirationDate(_passwordPolicy.getResetTicketMaxAge(), ticket);
	}

	@Test
	public void testUpgradeWithUserPasswordPolicy() throws Exception {
		_passwordPolicy = _addPasswordPolicy(RandomTestUtil.randomInt(1, 1000));
		_user = UserTestUtil.addUser();

		_userLocalService.addPasswordPolicyUsers(
			_passwordPolicy.getPasswordPolicyId(),
			new long[] {_user.getUserId()});

		Ticket ticket = _addTicket(TicketConstants.TYPE_PASSWORD);

		_runUpgrade();

		_assertExpirationDate(_passwordPolicy.getResetTicketMaxAge(), ticket);
	}

	@Test
	public void testUpgradeWithZeroResetTicketMaxAge() throws Exception {
		_passwordPolicy = _addPasswordPolicy(0);
		_user = UserTestUtil.addUser();

		_userLocalService.addPasswordPolicyUsers(
			_passwordPolicy.getPasswordPolicyId(),
			new long[] {_user.getUserId()});

		Ticket ticket = _addTicket(TicketConstants.TYPE_PASSWORD);

		_runUpgrade();

		ticket = _ticketLocalService.getTicket(ticket.getTicketId());

		Assert.assertNull(ticket.getExpirationDate());
	}

	private PasswordPolicy _addPasswordPolicy(long resetTicketMaxAge)
		throws Exception {

		PasswordPolicy passwordPolicy =
			PasswordPolicyTestUtil.addPasswordPolicy(
				ServiceContextTestUtil.getServiceContext());

		passwordPolicy.setResetTicketMaxAge(resetTicketMaxAge);

		return _passwordPolicyLocalService.updatePasswordPolicy(passwordPolicy);
	}

	private Ticket _addTicket(int type) throws Exception {
		return _ticketLocalService.addTicket(
			_user.getCompanyId(), User.class.getName(), _user.getUserId(), type,
			null, null, null, ServiceContextTestUtil.getServiceContext());
	}

	private void _assertExpirationDate(long resetTicketMaxAge, Ticket ticket)
		throws Exception {

		ticket = _ticketLocalService.getTicket(ticket.getTicketId());

		Date createDate = ticket.getCreateDate();

		Assert.assertEquals(
			new Date(createDate.getTime() + (resetTicketMaxAge * 1000)),
			ticket.getExpirationDate());
	}

	private void _runUpgrade() throws Exception {
		UpgradeProcess upgradeProcess =
			new TicketExpirationDateUpgradeProcess();

		upgradeProcess.upgrade();

		_multiVMPool.clear();
	}

	@Inject
	private MultiVMPool _multiVMPool;

	@DeleteAfterTestRun
	private Organization _organization;

	@Inject
	private OrganizationLocalService _organizationLocalService;

	@DeleteAfterTestRun
	private PasswordPolicy _passwordPolicy;

	@Inject
	private PasswordPolicyLocalService _passwordPolicyLocalService;

	@Inject
	private TicketLocalService _ticketLocalService;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}