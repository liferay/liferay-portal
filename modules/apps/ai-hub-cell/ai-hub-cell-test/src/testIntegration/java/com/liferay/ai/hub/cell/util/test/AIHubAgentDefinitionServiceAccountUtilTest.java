/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.util.test;

import com.liferay.ai.hub.cell.client.AIHubClient;
import com.liferay.ai.hub.cell.util.AIHubAgentDefinitionServiceAccountUtil;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.NoSuchUserException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserConstants;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Calendar;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Stefano Motta
 */
@FeatureFlags(
	featureFlags = {@FeatureFlag("LPD-62272"), @FeatureFlag("LPD-108682")}
)
@RunWith(Arquillian.class)
public class AIHubAgentDefinitionServiceAccountUtilTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testGetExternalReferenceCode() {
		String externalReferenceCode = RandomTestUtil.randomString();

		Assert.assertEquals(
			"AI_HUB_AGENT_DEFINITION_" + externalReferenceCode,
			AIHubAgentDefinitionServiceAccountUtil.getExternalReferenceCode(
				externalReferenceCode));
	}

	@Test
	public void testGetServiceAccountUser() throws Exception {
		String externalReferenceCode1 = RandomTestUtil.randomString();

		try {
			AIHubAgentDefinitionServiceAccountUtil.getServiceAccountUser(
				externalReferenceCode1, TestPropsValues.getCompanyId());

			Assert.fail();
		}
		catch (NoSuchUserException noSuchUserException) {
			Assert.assertNotNull(noSuchUserException);
		}

		User user1 = _userLocalService.updateExternalReferenceCode(
			UserTestUtil.addUser(),
			"AI_HUB_AGENT_DEFINITION_" + externalReferenceCode1);

		try {
			AIHubAgentDefinitionServiceAccountUtil.getServiceAccountUser(
				externalReferenceCode1, TestPropsValues.getCompanyId());

			Assert.fail();
		}
		catch (PortalException portalException) {
			Assert.assertEquals(
				"User " + user1.getUserId() + " is not a service account",
				portalException.getMessage());
		}

		String externalReferenceCode2 = RandomTestUtil.randomString();
		String screenName = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		User user2 = _userLocalService.updateExternalReferenceCode(
			_userLocalService.addUser(
				TestPropsValues.getUserId(), TestPropsValues.getCompanyId(),
				true, null, null, false, screenName,
				screenName + "@liferay.com", LocaleUtil.getDefault(),
				RandomTestUtil.randomString(), StringPool.BLANK,
				RandomTestUtil.randomString(), 0, 0, true, Calendar.JANUARY, 1,
				1970, StringPool.BLANK, UserConstants.TYPE_SERVICE_ACCOUNT,
				null, null, null, null, false, new ServiceContext()),
			"AI_HUB_AGENT_DEFINITION_" + externalReferenceCode2);

		Assert.assertEquals(
			user2,
			AIHubAgentDefinitionServiceAccountUtil.getServiceAccountUser(
				externalReferenceCode2, TestPropsValues.getCompanyId()));

		_userLocalService.updateStatus(
			user2.getUserId(), WorkflowConstants.STATUS_INACTIVE,
			new ServiceContext());

		try {
			AIHubAgentDefinitionServiceAccountUtil.getServiceAccountUser(
				externalReferenceCode2, TestPropsValues.getCompanyId());

			Assert.fail();
		}
		catch (PortalException portalException) {
			Assert.assertEquals(
				"Service account " + user2.getUserId() + " is inactive",
				portalException.getMessage());
		}
	}

	@Test
	public void testIsEnabled() throws Exception {
		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-62272")) {

			Assert.assertFalse(
				AIHubAgentDefinitionServiceAccountUtil.isEnabled(
					_getAIHubClient(true), TestPropsValues.getCompanyId()));
		}

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-108682")) {

			Assert.assertFalse(
				AIHubAgentDefinitionServiceAccountUtil.isEnabled(
					_getAIHubClient(true), TestPropsValues.getCompanyId()));
		}

		Assert.assertFalse(
			AIHubAgentDefinitionServiceAccountUtil.isEnabled(
				_getAIHubClient(false), TestPropsValues.getCompanyId()));
		Assert.assertTrue(
			AIHubAgentDefinitionServiceAccountUtil.isEnabled(
				_getAIHubClient(true), TestPropsValues.getCompanyId()));
	}

	private AIHubClient _getAIHubClient(boolean configured) {
		return (AIHubClient)ProxyUtil.newProxyInstance(
			AIHubClient.class.getClassLoader(),
			new Class<?>[] {AIHubClient.class},
			(proxy, method, args) -> configured);
	}

	@Inject
	private UserLocalService _userLocalService;

}