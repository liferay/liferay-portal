/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.web.internal.display.context;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.LiferayPortletURL;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Adolfo Pérez
 */
public class ExportImportProcessDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		Mockito.when(
			_liferayPortletResponse.createRenderURL()
		).thenReturn(
			_liferayPortletURL
		);

		Mockito.when(
			_liferayPortletURL.toString()
		).thenReturn(
			_DEFAULT_BACK_URL
		);

		Mockito.when(
			_portal.escapeRedirect(StringPool.BLANK)
		).thenReturn(
			StringPool.BLANK
		);

		Mockito.when(
			_portal.escapeRedirect(_LOCAL_BACK_URL)
		).thenReturn(
			_LOCAL_BACK_URL
		);

		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(_portal);
	}

	@Test
	@TestInfo("LPD-119840")
	public void testGetBackURL() {
		_testGetBackURL(null, _DEFAULT_BACK_URL);
		_testGetBackURL(_LOCAL_BACK_URL, _LOCAL_BACK_URL);
		_testGetBackURL("javascript:alert(document.domain)", _DEFAULT_BACK_URL);
	}

	private void _testGetBackURL(String backURL, String expectedBackURL) {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		if (backURL != null) {
			mockHttpServletRequest.setParameter("backURL", backURL);
		}

		ExportImportProcessDisplayContext exportImportProcessDisplayContext =
			new ExportImportProcessDisplayContext(
				"/export_import/view_export_layouts", Mockito.mock(Group.class),
				RandomTestUtil.randomLong(), mockHttpServletRequest,
				_liferayPortletResponse, RandomTestUtil.randomLong(),
				RandomTestUtil.randomBoolean());

		Assert.assertEquals(
			expectedBackURL, exportImportProcessDisplayContext.getBackURL());
	}

	private static final String _DEFAULT_BACK_URL =
		"http://localhost:8080/group/guest/~/control_panel/manage" +
			"?p_p_id=export";

	private static final String _LOCAL_BACK_URL =
		"/group/guest/~/control_panel/manage";

	private final LiferayPortletResponse _liferayPortletResponse = Mockito.mock(
		LiferayPortletResponse.class);
	private final LiferayPortletURL _liferayPortletURL = Mockito.mock(
		LiferayPortletURL.class);
	private final Portal _portal = Mockito.mock(Portal.class);

}