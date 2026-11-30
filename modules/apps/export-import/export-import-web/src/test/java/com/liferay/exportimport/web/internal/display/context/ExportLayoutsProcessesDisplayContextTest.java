/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.web.internal.display.context;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Brian Wulbern
 */
public class ExportLayoutsProcessesDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-118201")
	public void testGetSearchContainerId() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setParameter(
			"searchContainerId",
			"<b>" + RandomTestUtil.randomString() + "</b>");

		LiferayPortletResponse liferayPortletResponse = Mockito.mock(
			LiferayPortletResponse.class);

		Portlet portlet = Mockito.mock(Portlet.class);

		Mockito.when(
			portlet.getPortletId()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			liferayPortletResponse.getPortlet()
		).thenReturn(
			portlet
		);

		ExportLayoutsProcessesDisplayContext
			exportLayoutsProcessesDisplayContext =
				new ExportLayoutsProcessesDisplayContext(
					mockHttpServletRequest, liferayPortletResponse);

		Assert.assertEquals(
			StringPool.BLANK,
			exportLayoutsProcessesDisplayContext.getSearchContainerId());

		mockHttpServletRequest.setParameter(
			"searchContainerId", "exportLayoutProcesses");

		exportLayoutsProcessesDisplayContext =
			new ExportLayoutsProcessesDisplayContext(
				mockHttpServletRequest, liferayPortletResponse);

		Assert.assertEquals(
			"exportLayoutProcesses",
			exportLayoutsProcessesDisplayContext.getSearchContainerId());
	}

}