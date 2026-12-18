/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.fips.internal.instance.lifecycle.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.expando.kernel.model.ExpandoColumn;
import com.liferay.expando.kernel.service.ExpandoColumnLocalService;
import com.liferay.portal.instance.lifecycle.PortalInstanceLifecycleListener;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.RememberMeToken;
import com.liferay.portal.kernel.model.Ticket;
import com.liferay.portal.kernel.model.TicketConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.module.util.BundleUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.RememberMeTokenLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.TicketLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.BundleContextTestUtil;
import com.liferay.portal.kernel.test.util.FIPSModeTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.lang.reflect.Constructor;

import java.util.Date;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;

/**
 * @author Manuele Castro
 */
@RunWith(Arquillian.class)
public class FIPSCleanupPortalInstanceLifecycleListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		User user = _userLocalService.getUser(TestPropsValues.getUserId());

		_password = user.getPassword();

		user.setPassword("{}");

		_userLocalService.updateUser(user);
	}

	@After
	public void tearDown() throws Exception {
		User user = _userLocalService.getUser(TestPropsValues.getUserId());

		user.setPassword(_password);

		_userLocalService.updateUser(user);
	}

	@Test
	public void testPortalInstanceRegistered() throws Exception {
		ExpandoColumn expandoColumn =
			_expandoColumnLocalService.getDefaultTableColumn(
				TestPropsValues.getCompanyId(), Company.class.getName(),
				"fipsRememberMeTokensAndTicketsDeleted");

		if (expandoColumn != null) {
			_expandoColumnLocalService.deleteColumn(expandoColumn);
		}

		User user = TestPropsValues.getUser();

		Ticket emailAddressTicket = _addTicket(
			TicketConstants.TYPE_EMAIL_ADDRESS, user);
		Ticket impersonateTicket = _addTicket(
			TicketConstants.TYPE_IMPERSONATE, user);
		Ticket onDemandAdminLoginTicket = _addTicket(
			TicketConstants.TYPE_ON_DEMAND_ADMIN_LOGIN, user);
		Ticket onDemandUserLoginTicket = _addTicket(
			TicketConstants.TYPE_ON_DEMAND_USER_LOGIN, user);
		Ticket passwordTicket = _addTicket(TicketConstants.TYPE_PASSWORD, user);

		RememberMeToken rememberMeToken = _addRememberMeToken(user);

		List<JSONObject> jsonObjects =
			FIPSModeTestUtil.getAuditLogFieldsJSONObjects(
				TestPropsValues.getCompanyId(),
				"remember-me-tokens-and-tickets-deleted");

		int size = jsonObjects.size();

		_portalInstanceRegistered();

		Assert.assertNotNull(
			_ticketLocalService.fetchTicket(emailAddressTicket.getTicketId()));
		Assert.assertNull(
			_ticketLocalService.fetchTicket(impersonateTicket.getTicketId()));
		Assert.assertNull(
			_ticketLocalService.fetchTicket(
				onDemandAdminLoginTicket.getTicketId()));
		Assert.assertNull(
			_ticketLocalService.fetchTicket(
				onDemandUserLoginTicket.getTicketId()));
		Assert.assertNull(
			_ticketLocalService.fetchTicket(passwordTicket.getTicketId()));
		Assert.assertNull(
			_rememberMeTokenLocalService.fetchRememberMeToken(
				rememberMeToken.getRememberMeTokenId()));

		jsonObjects = FIPSModeTestUtil.getAuditLogFieldsJSONObjects(
			TestPropsValues.getCompanyId(),
			"remember-me-tokens-and-tickets-deleted");

		JSONObject jsonObject = jsonObjects.get(size);

		Assert.assertEquals(
			1, jsonObject.getLong("deleted-remember-me-tokens-count"));
		Assert.assertEquals(4, jsonObject.getLong("deleted-tickets-count"));

		Assert.assertEquals(
			jsonObjects.toString(), size + 1, jsonObjects.size());

		rememberMeToken = _addRememberMeToken(user);

		_portalInstanceRegistered();

		Assert.assertNotNull(
			_rememberMeTokenLocalService.fetchRememberMeToken(
				rememberMeToken.getRememberMeTokenId()));
	}

	private RememberMeToken _addRememberMeToken(User user) throws Exception {
		return _rememberMeTokenLocalService.addRememberMeToken(
			user.getCompanyId(), user.getUserId(),
			new Date(System.currentTimeMillis() + Time.DAY),
			value -> {
			});
	}

	private Ticket _addTicket(int type, User user) {
		return _ticketLocalService.addTicket(
			user.getCompanyId(), User.class.getName(), user.getUserId(), type,
			user.getEmailAddress(), null,
			new Date(System.currentTimeMillis() + Time.DAY),
			new ServiceContext());
	}

	private void _portalInstanceRegistered() throws Exception {
		Bundle bundle = BundleUtil.getBundle(
			BundleContextTestUtil.getBundleContext(
				FIPSCleanupPortalInstanceLifecycleListenerTest.class),
			"com.liferay.portal.security.fips.impl");

		Class<?> clazz = bundle.loadClass(_CLASS_NAME);

		Constructor<?> constructor = clazz.getConstructor();

		PortalInstanceLifecycleListener portalInstanceLifecycleListener =
			(PortalInstanceLifecycleListener)constructor.newInstance();

		ReflectionTestUtil.setFieldValue(
			portalInstanceLifecycleListener, "_rememberMeTokenLocalService",
			_rememberMeTokenLocalService);
		ReflectionTestUtil.setFieldValue(
			portalInstanceLifecycleListener, "_ticketLocalService",
			_ticketLocalService);

		portalInstanceLifecycleListener.portalInstanceRegistered(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
	}

	private static final String _CLASS_NAME =
		"com.liferay.portal.security.fips.internal.instance.lifecycle." +
			"FIPSCleanupPortalInstanceLifecycleListener";

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private ExpandoColumnLocalService _expandoColumnLocalService;

	private String _password;

	@Inject
	private RememberMeTokenLocalService _rememberMeTokenLocalService;

	@Inject
	private TicketLocalService _ticketLocalService;

	@Inject
	private UserLocalService _userLocalService;

}