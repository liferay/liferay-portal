/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.servlet.filter.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.URLCodec;
import com.liferay.portal.kernel.webdav.methods.Method;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.Filter;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class FaroFilterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testProcessFilter() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(Method.GET, "/web/guest/add-workspace");

		String queryString = "corpProjectUuid=" + RandomTestUtil.randomString();

		mockHttpServletRequest.setQueryString(queryString);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_filter.doFilter(
			mockHttpServletRequest, mockHttpServletResponse,
			new MockFilterChain());

		String redirect = URLCodec.encodeURL(
			"/web/guest/add-workspace?" + queryString);

		Assert.assertEquals(
			_portal.getPortalURL(mockHttpServletRequest) +
				"/c/portal/login?redirect=" + redirect,
			mockHttpServletResponse.getRedirectedUrl());
	}

	@Inject(filter = "servlet-filter-name=Faro Filter", type = Filter.class)
	private Filter _filter;

	@Inject
	private Portal _portal;

}