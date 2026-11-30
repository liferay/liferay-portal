/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.web.internal.application.list.test;

import com.liferay.application.list.PanelApp;
import com.liferay.application.list.PanelAppRegistry;
import com.liferay.application.list.constants.PanelCategoryKeys;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactory;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Adolfo Pérez
 */
@RunWith(Arquillian.class)
public class RemoteEnvironmentsPanelAppTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CONTROL_PANEL);
	}

	@Test
	public void testGetIcon() {
		Assert.assertEquals("nodes", _panelApp.getIcon());
	}

	@Test
	public void testGetPanelApps() {
		List<PanelApp> panelApps = _panelAppRegistry.getPanelApps(
			PanelCategoryKeys.CONTROL_PANEL_INSTANCE);

		Assert.assertTrue(panelApps.contains(_panelApp));
	}

	@Test
	public void testGetPortletId() {
		Assert.assertEquals(
			"com_liferay_exportimport_web_internal_portlet_" +
				"RemoteEnvironmentsPortlet",
			_panelApp.getPortletId());
	}

	@Test
	public void testIsShow() throws Exception {
		_testIsShowWithFeatureFlagDisabled();
		_testIsShowWithFeatureFlagEnabled();
		_testIsShowWithRegularUser();
	}

	private boolean _isShow(User user, boolean featureFlagEnabled)
		throws Exception {

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					featureFlagEnabled, "LPD-71352")) {

			return _panelApp.isShow(
				_permissionCheckerFactory.create(user), _group);
		}
	}

	private void _testIsShowWithFeatureFlagDisabled() throws Exception {
		Assert.assertFalse(_isShow(TestPropsValues.getUser(), false));
	}

	private void _testIsShowWithFeatureFlagEnabled() throws Exception {
		Assert.assertTrue(_isShow(TestPropsValues.getUser(), true));
	}

	private void _testIsShowWithRegularUser() throws Exception {
		_user = UserTestUtil.addUser();

		Assert.assertFalse(_isShow(_user, true));
	}

	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject(
		filter = "component.name=com.liferay.exportimport.web.internal.application.list.RemoteEnvironmentsPanelApp"
	)
	private PanelApp _panelApp;

	@Inject
	private PanelAppRegistry _panelAppRegistry;

	@Inject
	private PermissionCheckerFactory _permissionCheckerFactory;

	@DeleteAfterTestRun
	private User _user;

}