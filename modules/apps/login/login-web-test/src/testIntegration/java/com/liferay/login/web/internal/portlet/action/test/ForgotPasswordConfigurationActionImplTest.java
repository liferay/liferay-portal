/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.login.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.login.web.constants.LoginPortletKeys;
import com.liferay.portal.kernel.portlet.ConfigurationAction;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactoryUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.PortletPreferences;
import jakarta.portlet.PortletRequest;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Regisson Aguiar
 */
@RunWith(Arquillian.class)
public class ForgotPasswordConfigurationActionImplTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testPostProcess() throws Exception {
		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter(
			"discardLegacyKey",
			new String[] {
				"emailPasswordResetSubject,emailPasswordResetBody",
				"emailPasswordSentSubject,emailPasswordSentBody"
			});

		String languageId = LocaleUtil.toLanguageId(LocaleUtil.getDefault());
		PortletPreferences portletPreferences =
			PortletPreferencesFactoryUtil.fromDefaultXML(null);

		portletPreferences.setValue(
			"emailPasswordResetSubject_" + languageId,
			RandomTestUtil.randomString());
		portletPreferences.setValue(
			"emailPasswordResetBody_" + languageId,
			RandomTestUtil.randomString());
		portletPreferences.setValue(
			"emailPasswordSentSubject_" + languageId,
			RandomTestUtil.randomString());
		portletPreferences.setValue(
			"emailPasswordSentBody_" + languageId,
			RandomTestUtil.randomString());

		ReflectionTestUtil.invoke(
			_configurationAction, "postProcess",
			new Class<?>[] {
				long.class, PortletRequest.class, PortletPreferences.class
			},
			TestPropsValues.getCompanyId(), mockLiferayPortletActionRequest,
			portletPreferences);

		Assert.assertEquals(
			Collections.emptyMap(), portletPreferences.getMap());
	}

	@Inject(filter = "jakarta.portlet.name=" + LoginPortletKeys.FORGOT_PASSWORD)
	private ConfigurationAction _configurationAction;

}