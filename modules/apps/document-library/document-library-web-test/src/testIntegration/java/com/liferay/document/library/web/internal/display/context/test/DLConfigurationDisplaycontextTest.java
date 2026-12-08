/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.constants.DLPortletKeys;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.portlet.ConfigurationAction;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.RenderRequest;
import jakarta.portlet.RenderResponse;

import jakarta.servlet.http.HttpServletRequest;

import java.lang.reflect.Constructor;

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
public class DLConfigurationDisplaycontextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo("LPD-119246")
	public void testGetTitle() throws Exception {
		Class<?> clazz = _configurationAction.getClass();

		ClassLoader classLoader = clazz.getClassLoader();

		Class<?> dlConfigurationDisplaycontextClass = classLoader.loadClass(
			"com.liferay.document.library.web.internal.display.context." +
				"DLConfigurationDisplaycontext");

		Constructor<?> constructor =
			dlConfigurationDisplaycontextClass.getConstructor(
				HttpServletRequest.class, RenderRequest.class,
				RenderResponse.class);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setParameter(
			"navigation", "<" + RandomTestUtil.randomString() + ">");

		Object dlConfigurationDisplaycontext = constructor.newInstance(
			mockHttpServletRequest, mockLiferayPortletRenderRequest, null);

		Assert.assertEquals(
			"email-from",
			ReflectionTestUtil.invoke(
				dlConfigurationDisplaycontext, "getNavigation",
				new Class<?>[0]));
		Assert.assertEquals(
			LanguageUtil.get(mockHttpServletRequest, "email-from"),
			ReflectionTestUtil.invoke(
				dlConfigurationDisplaycontext, "getTitle", new Class<?>[0]));
	}

	@Inject(
		filter = "jakarta.portlet.name=" + DLPortletKeys.DOCUMENT_LIBRARY_ADMIN
	)
	private ConfigurationAction _configurationAction;

}