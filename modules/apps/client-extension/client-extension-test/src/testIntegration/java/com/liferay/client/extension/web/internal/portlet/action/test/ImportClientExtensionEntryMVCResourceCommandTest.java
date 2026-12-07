/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.client.extension.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.security.auth.AuthTokenUtil;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.PortletException;

import jakarta.servlet.http.Part;

import java.io.PrintWriter;
import java.io.StringWriter;

import java.util.Collection;
import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class ImportClientExtensionEntryMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo("LPD-119278")
	public void testServeResource() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		AuthTokenUtil.getToken(mockHttpServletRequest);

		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest(mockHttpServletRequest) {

				@Override
				public Collection<Part> getParts() {
					return Collections.emptyList();
				}

			};

		mockLiferayResourceRequest.setParameter(
			"p_auth", RandomTestUtil.randomString());

		PortletException portletException = Assert.assertThrows(
			PortletException.class,
			() -> _mvcResourceCommand.serveResource(
				mockLiferayResourceRequest, new MockLiferayResourceResponse()));

		Assert.assertTrue(
			portletException.getCause() instanceof
				PrincipalException.MustHaveValidCSRFToken);

		mockLiferayResourceRequest.setParameter(
			"p_auth", AuthTokenUtil.getToken(mockHttpServletRequest));

		StringWriter stringWriter = new StringWriter();

		_mvcResourceCommand.serveResource(
			mockLiferayResourceRequest,
			new MockLiferayResourceResponse() {

				@Override
				public PrintWriter getWriter() {
					return new PrintWriter(stringWriter);
				}

			});

		Assert.assertEquals("{\"error\":false}", stringWriter.toString());
	}

	@Inject(
		filter = "mvc.command.name=/client_extension_admin/import_client_extension_entry"
	)
	private MVCResourceCommand _mvcResourceCommand;

}