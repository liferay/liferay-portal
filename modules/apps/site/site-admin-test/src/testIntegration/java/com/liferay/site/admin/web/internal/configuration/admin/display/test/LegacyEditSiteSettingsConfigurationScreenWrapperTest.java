/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.admin.web.internal.configuration.admin.display.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.configuration.admin.display.ConfigurationScreen;
import com.liferay.frontend.taglib.form.navigator.FormNavigatorEntry;
import com.liferay.frontend.taglib.form.navigator.constants.FormNavigatorConstants;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Locale;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Jonathan McCann
 */
@RunWith(Arquillian.class)
public class LegacyEditSiteSettingsConfigurationScreenWrapperTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		Bundle bundle = FrameworkUtil.getBundle(
			LegacyEditSiteSettingsConfigurationScreenWrapperTest.class);

		_bundleContext = bundle.getBundleContext();

		_serviceTrackerMap = ServiceTrackerMapFactory.openSingleValueMap(
			_bundleContext, ConfigurationScreen.class, null,
			(serviceReference, emitter) -> {
				ConfigurationScreen configurationScreen =
					_bundleContext.getService(serviceReference);

				emitter.emit(configurationScreen.getKey());
			});
	}

	@After
	public void tearDown() {
		if (_serviceRegistration != null) {
			_serviceRegistration.unregister();
		}

		_serviceTrackerMap.close();
	}

	@FeatureFlag("LPD-115523")
	@Test
	public void testIsVisible() throws Exception {
		Assert.assertFalse(_isVisible());

		_registerFormNavigatorEntry(false);

		Assert.assertFalse(_isVisible());

		_serviceRegistration.unregister();

		_registerFormNavigatorEntry(true);

		Assert.assertTrue(_isVisible());
	}

	@FeatureFlag(enable = false, value = "LPD-115523")
	@Test
	public void testIsVisibleWhenFeatureFlagIsDisabled() throws Exception {
		_registerFormNavigatorEntry(true);

		Assert.assertFalse(_isVisible());
	}

	private boolean _isVisible() throws Exception {
		ServiceContext serviceContext = new ServiceContext();

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		serviceContext.setRequest(mockHttpServletRequest);

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		try {
			ConfigurationScreen configurationScreen =
				_serviceTrackerMap.getService("site-configuration-other");

			return configurationScreen.isVisible();
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private void _registerFormNavigatorEntry(boolean visible) {
		String key = RandomTestUtil.randomString();

		_serviceRegistration = _bundleContext.registerService(
			FormNavigatorEntry.class,
			new FormNavigatorEntry<Group>() {

				@Override
				public String getCategoryKey() {
					return FormNavigatorConstants.CATEGORY_KEY_SITES_GENERAL;
				}

				@Override
				public String getFormNavigatorId() {
					return FormNavigatorConstants.FORM_NAVIGATOR_ID_SITES;
				}

				@Override
				public String getKey() {
					return key;
				}

				@Override
				public String getLabel(Locale locale) {
					return key;
				}

				@Override
				public void include(
					HttpServletRequest httpServletRequest,
					HttpServletResponse httpServletResponse) {
				}

				@Override
				public boolean isVisible(User user, Group group) {
					return visible;
				}

			},
			null);
	}

	private BundleContext _bundleContext;

	@DeleteAfterTestRun
	private Group _group;

	private ServiceRegistration<FormNavigatorEntry> _serviceRegistration;
	private ServiceTrackerMap<String, ConfigurationScreen> _serviceTrackerMap;

}