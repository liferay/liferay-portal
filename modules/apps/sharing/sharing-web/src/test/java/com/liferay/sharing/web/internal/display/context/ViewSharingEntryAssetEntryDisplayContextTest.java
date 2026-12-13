/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.sharing.web.internal.display.context;

import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.portlet.PortletURL;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Brian Wulbern
 */
public class ViewSharingEntryAssetEntryDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-119845")
	public void testGetRedirect() {
		LiferayPortletResponse liferayPortletResponse = Mockito.mock(
			LiferayPortletResponse.class);

		String defaultURL = RandomTestUtil.randomString();

		PortletURL portletURL = Mockito.mock(PortletURL.class);

		Mockito.when(
			portletURL.toString()
		).thenReturn(
			defaultURL
		);

		Mockito.when(
			liferayPortletResponse.createRenderURL()
		).thenReturn(
			portletURL
		);

		PortalUtil portalUtil = new PortalUtil();

		String localRedirect = RandomTestUtil.randomString();

		Portal portal = Mockito.mock(Portal.class);

		Mockito.when(
			portal.escapeRedirect(localRedirect)
		).thenReturn(
			localRedirect
		);

		portalUtil.setPortal(portal);

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setParameter("redirect", localRedirect);

		ViewSharingEntryAssetEntryDisplayContext
			viewSharingEntryAssetEntryDisplayContext =
				new ViewSharingEntryAssetEntryDisplayContext(
					null, mockLiferayPortletRenderRequest,
					liferayPortletResponse, null, null);

		Assert.assertEquals(
			localRedirect,
			viewSharingEntryAssetEntryDisplayContext.getRedirect());

		mockLiferayPortletRenderRequest.setParameter(
			"redirect", RandomTestUtil.randomString());

		Assert.assertEquals(
			defaultURL, viewSharingEntryAssetEntryDisplayContext.getRedirect());
	}

}