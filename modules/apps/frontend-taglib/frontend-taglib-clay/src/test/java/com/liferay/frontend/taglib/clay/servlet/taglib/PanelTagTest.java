/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.taglib.clay.servlet.taglib;

import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockPageContext;

/**
 * @author Brian Wulbern
 */
public class PanelTagTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-118221")
	public void testProcessStartTag() throws Exception {
		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(Mockito.mock(Portal.class));

		String displayTitle = RandomTestUtil.randomString();

		PanelTag panelTag = new PanelTag();

		panelTag.setDisplayTitle("Customer's Contract & " + displayTitle);
		panelTag.setShowCollapseIcon(false);

		MockPageContext mockPageContext = new MockPageContext();

		panelTag.setPageContext(mockPageContext);

		panelTag.processStartTag();

		String content = mockPageContext.getContentAsString();

		Assert.assertTrue(
			content.contains(
				"<span class=\"panel-title\">Customer&#39;s Contract &amp; " +
					displayTitle + "</span>"));

		panelTag = new PanelTag();

		panelTag.setDisplayTitle("<b>" + displayTitle + "</b>");
		panelTag.setShowCollapseIcon(false);

		mockPageContext = new MockPageContext();

		panelTag.setPageContext(mockPageContext);

		panelTag.processStartTag();

		content = mockPageContext.getContentAsString();

		Assert.assertFalse(content.contains("<b>"));
		Assert.assertTrue(
			content.contains(
				"<span class=\"panel-title\">&lt;b&gt;" + displayTitle +
					"&lt;/b&gt;</span>"));
	}

}