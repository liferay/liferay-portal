/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.planner.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.batch.planner.model.BatchPlannerPlan;
import com.liferay.batch.planner.service.BatchPlannerPlanLocalService;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.security.auth.AuthTokenUtil;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletException;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Jose Luis Navarro
 */
@RunWith(Arquillian.class)
public class SubmitBatchPlannerPlanMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-119275")
	public void testServeResource() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		AuthTokenUtil.getToken(mockHttpServletRequest);

		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest(mockHttpServletRequest);

		mockLiferayResourceRequest.setParameter("externalType", "JSON");
		mockLiferayResourceRequest.setParameter("fieldName", "id");
		mockLiferayResourceRequest.setParameter(
			"internalClassNameKey",
			"com.liferay.headless.admin.user.dto.v1_0.UserAccount");
		mockLiferayResourceRequest.setParameter(
			"p_auth", RandomTestUtil.randomString());

		int batchPlannerPlansCount =
			_batchPlannerPlanLocalService.getBatchPlannerPlansCount();

		_assertMustHaveValidCSRFToken(
			mockLiferayResourceRequest, Constants.EXPORT);
		_assertMustHaveValidCSRFToken(
			mockLiferayResourceRequest, Constants.IMPORT);

		Assert.assertEquals(
			batchPlannerPlansCount,
			_batchPlannerPlanLocalService.getBatchPlannerPlansCount());

		mockLiferayResourceRequest.setParameter(
			Constants.CMD, Constants.EXPORT);
		mockLiferayResourceRequest.setParameter(
			"p_auth", AuthTokenUtil.getToken(mockHttpServletRequest));

		ByteArrayOutputStream byteArrayOutputStream =
			new ByteArrayOutputStream();

		_mvcResourceCommand.serveResource(
			mockLiferayResourceRequest,
			new MockLiferayResourceResponse() {

				@Override
				public OutputStream getPortletOutputStream() {
					return byteArrayOutputStream;
				}

			});

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			byteArrayOutputStream.toString());

		BatchPlannerPlan batchPlannerPlan =
			_batchPlannerPlanLocalService.getBatchPlannerPlan(
				jsonObject.getLong("externalReferenceCode"));

		Assert.assertTrue(batchPlannerPlan.isExport());
	}

	private void _assertMustHaveValidCSRFToken(
			MockLiferayResourceRequest mockLiferayResourceRequest, String cmd)
		throws Exception {

		mockLiferayResourceRequest.setParameter(Constants.CMD, cmd);

		PortletException portletException = Assert.assertThrows(
			PortletException.class,
			() -> _mvcResourceCommand.serveResource(
				mockLiferayResourceRequest, new MockLiferayResourceResponse()));

		Assert.assertTrue(
			portletException.getCause() instanceof
				PrincipalException.MustHaveValidCSRFToken);
	}

	@Inject
	private BatchPlannerPlanLocalService _batchPlannerPlanLocalService;

	@Inject(
		filter = "mvc.command.name=/batch_planner/submit_batch_planner_plan"
	)
	private MVCResourceCommand _mvcResourceCommand;

}