/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.internal.events.test;

import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.events.EventsProcessorUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Lianne Louie
 */
@RunWith(Arquillian.class)
public class CommerceContextPostActionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testRun() throws Exception {
		Group group = GroupTestUtil.addGroup();

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(group.getCompanyId());

		CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), commerceCurrency.getCode());

		LayoutTestUtil.addTypePortletLayout(group);

		MockHttpServletRequest mockHttpServletRequest1 =
			new MockHttpServletRequest();

		mockHttpServletRequest1.setAttribute(
			WebKeys.CURRENT_URL,
			StringPool.SLASH + RandomTestUtil.randomString());
		mockHttpServletRequest1.setAttribute(
			WebKeys.VIRTUAL_HOST_LAYOUT_SET, group.getPublicLayoutSet());

		EventsProcessorUtil.process(
			PropsKeys.SERVLET_SERVICE_EVENTS_PRE,
			PropsValues.SERVLET_SERVICE_EVENTS_PRE, mockHttpServletRequest1,
			new MockHttpServletResponse());

		mockHttpServletRequest1.close();

		User user = UserTestUtil.addUser();

		AssertUtils.assertFailure(
			IllegalStateException.class, "Request is not active anymore",
			() -> _accountEntryLocalService.getUserAccountEntries(
				user.getUserId(), null, null, null, null, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS));

		MockHttpServletRequest mockHttpServletRequest2 =
			new MockHttpServletRequest();

		mockHttpServletRequest2.setAttribute(
			WebKeys.CURRENT_URL,
			StringPool.SLASH + RandomTestUtil.randomString());
		mockHttpServletRequest2.setAttribute(
			WebKeys.VIRTUAL_HOST_LAYOUT_SET, group.getPublicLayoutSet());

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		EventsProcessorUtil.process(
			PropsKeys.SERVLET_SERVICE_EVENTS_PRE,
			PropsValues.SERVLET_SERVICE_EVENTS_PRE, mockHttpServletRequest2,
			mockHttpServletResponse);
		EventsProcessorUtil.process(
			PropsKeys.SERVLET_SERVICE_EVENTS_POST,
			PropsValues.SERVLET_SERVICE_EVENTS_POST, mockHttpServletRequest2,
			mockHttpServletResponse);

		mockHttpServletRequest2.close();

		Assert.assertEquals(
			Collections.emptyList(),
			_accountEntryLocalService.getUserAccountEntries(
				user.getUserId(), null, null, null, null, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS));
	}

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

}