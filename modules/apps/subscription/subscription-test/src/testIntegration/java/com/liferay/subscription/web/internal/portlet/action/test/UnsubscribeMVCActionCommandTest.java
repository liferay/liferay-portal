/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.subscription.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Ticket;
import com.liferay.portal.kernel.model.TicketConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.TicketLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.subscription.exception.NoSuchSubscriptionException;
import com.liferay.subscription.model.Subscription;
import com.liferay.subscription.service.SubscriptionLocalService;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Luis Ortiz
 */
@RunWith(Arquillian.class)
public class UnsubscribeMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testProcessAction() throws Exception {
		_group = GroupTestUtil.addGroup();
		_user = UserTestUtil.addUser();

		Subscription subscription = _subscriptionLocalService.addSubscription(
			_user.getUserId(), _group.getGroupId(),
			"com.liferay.blogs.model.BlogsEntry", _group.getGroupId());

		_ticket = _ticketLocalService.addTicket(
			_group.getCompanyId(), Subscription.class.getName(),
			subscription.getSubscriptionId(), TicketConstants.TYPE_SUBSCRIPTION,
			null, null, null, ServiceContextTestUtil.getServiceContext());

		Company company = _companyLocalService.getCompany(
			_group.getCompanyId());

		String unsubscribeURL = StringBundler.concat(
			Http.HTTP_WITH_SLASH, company.getVirtualHostname(), ":",
			PortalUtil.getPortalServerPort(false), "/c/portal/unsubscribe?key=",
			_ticket.getKey(), "&userId=", _user.getUserId());

		HttpResponse<String> httpResponse = _send(unsubscribeURL);

		String body = httpResponse.body();

		Assert.assertTrue(
			body.contains(
				_language.format(
					LocaleUtil.getDefault(), "blog-at-x",
					_group.getDescriptiveName(LocaleUtil.getDefault()))));
		Assert.assertTrue(body.contains(_user.getEmailAddress()));

		Assert.assertNull(
			_subscriptionLocalService.fetchSubscription(
				subscription.getSubscriptionId()));

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.subscription.web.internal.portlet.action." +
					"UnsubscribeMVCActionCommand",
				LoggerTestUtil.ERROR)) {

			HttpResponse<String> alreadyUnsubscribedHttpResponse = _send(
				unsubscribeURL);

			body = alreadyUnsubscribedHttpResponse.body();

			Assert.assertTrue(
				body.contains(
					_language.get(
						LocaleUtil.getDefault(),
						"you-are-already-unsubscribed")));
			Assert.assertFalse(body.contains(_user.getEmailAddress()));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertTrue(
				logEntry.getThrowable() instanceof NoSuchSubscriptionException);

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		HttpResponse<String> unsubscribedHttpResponse = _send(
			HttpComponentsUtil.addParameter(
				HttpComponentsUtil.setParameter(
					String.valueOf(httpResponse.uri()), "p_p_lifecycle", "0"),
				"_com_liferay_subscription_web_internal_portlet_" +
					"UnsubscribePortlet_mvcPath",
				"/unsubscribe/unsubscribed.jsp"));

		body = unsubscribedHttpResponse.body();

		Assert.assertFalse(body.contains(_user.getEmailAddress()));
	}

	private HttpResponse<String> _send(String urlString) throws Exception {
		return _httpClient.send(
			HttpRequest.newBuilder(
			).uri(
				URI.create(urlString)
			).build(),
			HttpResponse.BodyHandlers.ofString());
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group;

	private final HttpClient _httpClient = HttpClient.newBuilder(
	).cookieHandler(
		new CookieManager()
	).followRedirects(
		HttpClient.Redirect.NORMAL
	).build();

	@Inject
	private Language _language;

	@Inject
	private SubscriptionLocalService _subscriptionLocalService;

	@DeleteAfterTestRun
	private Ticket _ticket;

	@Inject
	private TicketLocalService _ticketLocalService;

	@DeleteAfterTestRun
	private User _user;

}