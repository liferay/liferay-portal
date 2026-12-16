/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.admin.constants.LayoutAdminPortletKeys;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.portlet.PortletConfigFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletException;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Balázs Sáfrány-Kovalik
 */
@RunWith(Arquillian.class)
public class EditMarkdownMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	@TestInfo("LPD-114540")
	public void testProcessAction() throws Exception {
		_testProcessAction();
		_testProcessActionWithFeatureFlagDisabled();
		_testProcessActionWithPrivateLayout();
		_testProcessActionWithTypePortletLayout();
		_testProcessActionWithTypeUtilityLayout();
	}

	private void _assertProcessActionFails(Layout layout) throws Exception {
		Exception exception = Assert.assertThrows(
			PortletException.class, () -> _processAction(layout, true));

		Assert.assertTrue(exception.getCause() instanceof PortalException);

		Assert.assertFalse(
			_isMarkdownEnabled(
				_layoutLocalService.getLayout(layout.getPlid())));
	}

	private boolean _isMarkdownEnabled(Layout layout) {
		return GetterUtil.getBoolean(
			layout.getTypeSettingsProperty(
				LayoutTypeSettingsConstants.KEY_MARKDOWN_ENABLED));
	}

	private void _processAction(Layout layout, boolean markdownEnabled)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG,
			PortletConfigFactoryUtil.create(
				_portletLocalService.getPortletById(
					LayoutAdminPortletKeys.GROUP_PAGES),
				null));
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.PORTLET_ID, LayoutAdminPortletKeys.GROUP_PAGES);

		ThemeDisplay themeDisplay = new ThemeDisplay();

		Layout controlPanelLayout = LayoutTestUtil.addTypePortletLayout(_group);

		themeDisplay.setCompany(
			_companyLocalService.getCompany(controlPanelLayout.getCompanyId()));
		themeDisplay.setLayout(controlPanelLayout);
		themeDisplay.setLayoutSet(controlPanelLayout.getLayoutSet());
		themeDisplay.setLayoutTypePortlet(
			(LayoutTypePortlet)controlPanelLayout.getLayoutType());

		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setPlid(controlPanelLayout.getPlid());
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletActionRequest.setParameter(
			"markdownEnabled", String.valueOf(markdownEnabled));
		mockLiferayPortletActionRequest.setParameter(
			"plid", String.valueOf(layout.getPlid()));
		mockLiferayPortletActionRequest.setParameter(
			"redirect", RandomTestUtil.randomString());

		_mvcActionCommand.processAction(
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());
	}

	private void _testProcessAction() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		_processAction(layout, true);

		layout = _layoutLocalService.getLayout(layout.getPlid());

		Assert.assertTrue(_isMarkdownEnabled(layout));

		draftLayout = _layoutLocalService.getLayout(draftLayout.getPlid());

		Assert.assertFalse(_isMarkdownEnabled(draftLayout));

		_processAction(layout, false);

		layout = _layoutLocalService.getLayout(layout.getPlid());

		Assert.assertFalse(_isMarkdownEnabled(layout));

		_assertProcessActionFails(draftLayout);
	}

	private void _testProcessActionWithFeatureFlagDisabled() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-100037")) {

			_assertProcessActionFails(layout);
		}
	}

	private void _testProcessActionWithPrivateLayout() throws Exception {
		_assertProcessActionFails(
			LayoutTestUtil.addTypeContentLayout(_group, true, false));
	}

	private void _testProcessActionWithTypePortletLayout() throws Exception {
		_assertProcessActionFails(LayoutTestUtil.addTypePortletLayout(_group));
	}

	private void _testProcessActionWithTypeUtilityLayout() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		serviceContext.setAttribute(
			"layout.instanceable.allowed", Boolean.TRUE);

		_assertProcessActionFails(
			_layoutLocalService.addLayout(
				null, TestPropsValues.getUserId(), _group.getGroupId(), false,
				LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
				RandomTestUtil.randomString(), StringPool.BLANK,
				StringPool.BLANK, LayoutConstants.TYPE_UTILITY, false,
				StringPool.BLANK, serviceContext));
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	private Group _group;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject(
		filter = "mvc.command.name=/layout/edit_markdown",
		type = MVCActionCommand.class
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private PortletLocalService _portletLocalService;

}