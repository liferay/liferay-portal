/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.product.navigation.control.menu.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.utility.page.model.LayoutUtilityPageEntry;
import com.liferay.layout.utility.page.service.LayoutUtilityPageEntryLocalService;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.launch.LaunchSetMode;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.product.navigation.control.menu.ProductNavigationControlMenuEntry;

import jakarta.servlet.http.HttpServletRequest;

import java.io.Serializable;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Lourdes Fernández Besada
 */
@FeatureFlag("LPD-72278")
@RunWith(Arquillian.class)
public class DraftLayoutSelectorProductNavigationControlMenuEntryTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());
		_group = GroupTestUtil.addGroup(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(), 0);
	}

	@Test
	@TestInfo("LPD-116938")
	public void testGetDraftLayoutsJSONArray() throws Exception {
		String backURL = RandomTestUtil.randomString();

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = _layoutLocalService.fetchDraftLayout(
			layout.getPlid());

		String redirect = RandomTestUtil.randomString();

		String draftLayoutEditURL = _getEditURL(backURL, draftLayout, redirect);

		String draftLayoutLabel = LanguageUtil.get(
			LocaleUtil.getDefault(), "main");

		String launchSetName = RandomTestUtil.randomString();

		ObjectEntry launchSetObjectEntry = _addLaunchSetObjectEntry(
			launchSetName);

		Layout launchSetDraftLayout = LayoutTestUtil.addLaunchSetDraftLayout(
			launchSetObjectEntry.getObjectEntryId(), layout);

		_testGetDraftLayoutsJSONArray(
			JSONUtil.putAll(
				_getExpectedDraftLayoutJSONObject(
					false, false, draftLayoutEditURL, draftLayoutLabel, 0),
				_getExpectedDraftLayoutJSONObject(
					true, false, null, launchSetName,
					launchSetDraftLayout.getLaunchSetId())),
			_getMockHttpServletRequest(
				backURL, launchSetDraftLayout, Constants.EDIT, redirect,
				TestPropsValues.getUser()));

		String launchSetDraftLayoutEditURL = _getEditURL(
			backURL, launchSetDraftLayout, redirect);

		_testGetDraftLayoutsJSONArray(
			JSONUtil.putAll(
				_getExpectedDraftLayoutJSONObject(
					true, false, null, draftLayoutLabel, 0),
				_getExpectedDraftLayoutJSONObject(
					false, false, launchSetDraftLayoutEditURL, launchSetName,
					launchSetDraftLayout.getLaunchSetId())),
			_getMockHttpServletRequest(
				backURL, draftLayout, Constants.EDIT, redirect,
				TestPropsValues.getUser()));

		_testGetDraftLayoutsJSONArray(
			JSONUtil.putAll(
				_getExpectedDraftLayoutJSONObject(
					true, false, null, draftLayoutLabel, 0),
				_getExpectedDraftLayoutJSONObject(
					false, true, null,
					LanguageUtil.get(
						LocaleUtil.getDefault(), "restricted-launch"),
					launchSetDraftLayout.getLaunchSetId())),
			_getMockHttpServletRequest(
				backURL, draftLayout, Constants.EDIT, redirect,
				UserTestUtil.addUser()));
	}

	@Test
	@TestInfo("LPD-116938")
	public void testIsRelevant() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(layout, TestPropsValues.getUser());

		Assert.assertFalse(
			_productNavigationControlMenuEntry.isRelevant(
				mockHttpServletRequest));

		_testIsRelevant(false, mockHttpServletRequest, Constants.PREVIEW);
		_testIsRelevant(false, mockHttpServletRequest, Constants.VIEW);
		_testIsRelevant(true, mockHttpServletRequest, Constants.EDIT);
	}

	@Test
	@TestInfo("LPD-116938")
	public void testIsShow() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		_testIsShow(false, layout, Constants.EDIT);

		Layout draftLayout = _layoutLocalService.fetchDraftLayout(
			layout.getPlid());

		_testIsShow(false, draftLayout, Constants.EDIT);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group.getGroupId(), LayoutPageTemplateEntryTypeConstants.BASIC,
				WorkflowConstants.STATUS_DRAFT);

		_testIsShow(
			false,
			_layoutLocalService.fetchDraftLayout(
				layoutPageTemplateEntry.getPlid()),
			Constants.EDIT);

		layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
				WorkflowConstants.STATUS_DRAFT);

		_testIsShow(
			false,
			_layoutLocalService.fetchDraftLayout(
				layoutPageTemplateEntry.getPlid()),
			Constants.EDIT);

		LayoutUtilityPageEntry layoutUtilityPageEntry =
			_layoutUtilityPageEntryLocalService.addLayoutUtilityPageEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(), 0, 0,
				true, RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), null, null,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		_testIsShow(
			false,
			_layoutLocalService.fetchDraftLayout(
				layoutUtilityPageEntry.getPlid()),
			Constants.EDIT);

		Layout launchSetDraftLayout = LayoutTestUtil.addLaunchSetDraftLayout(
			RandomTestUtil.randomLong(), layout);

		_testIsShow(false, draftLayout, Constants.PREVIEW);
		_testIsShow(false, launchSetDraftLayout, Constants.PREVIEW);

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-72278")) {

			_testIsShow(false, draftLayout, Constants.EDIT);
			_testIsShow(false, launchSetDraftLayout, Constants.EDIT);
		}

		_testIsShow(true, draftLayout, Constants.EDIT);
		_testIsShow(true, launchSetDraftLayout, Constants.EDIT);
	}

	private ObjectEntry _addLaunchSetObjectEntry(String name) throws Exception {
		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "LaunchSet");

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		return _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), 0,
			LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()),
			HashMapBuilder.<String, Serializable>put(
				"description", RandomTestUtil.randomString()
			).put(
				"name", name
			).build(),
			serviceContext);
	}

	private String _getEditURL(String backURL, Layout layout, String redirect)
		throws Exception {

		ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
			_company, _group, layout);

		String editURL = HttpComponentsUtil.addParameters(
			_portal.getLayoutFullURL(layout, themeDisplay), "p_l_back_url",
			backURL, "redirect", redirect);

		if (layout.getLaunchSetId() > 0) {
			editURL = HttpComponentsUtil.addParameters(
				editURL, "p_launch_set_id", layout.getLaunchSetId(),
				"p_launch_set_mode", LaunchSetMode.EDIT.getValue());
		}

		return HttpComponentsUtil.addParameters(
			editURL, "p_l_mode", Constants.EDIT);
	}

	private JSONObject _getExpectedDraftLayoutJSONObject(
		boolean active, boolean disabled, String href, String label,
		long launchSetId) {

		return JSONUtil.put(
			"active", active
		).put(
			"disabled", disabled
		).put(
			"href", () -> href
		).put(
			"label", label
		).put(
			"launchSetId", launchSetId
		);
	}

	private MockHttpServletRequest _getMockHttpServletRequest(
			Layout layout, String mode, User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(layout, user);

		mockHttpServletRequest.setParameter("p_l_mode", mode);

		return mockHttpServletRequest;
	}

	private MockHttpServletRequest _getMockHttpServletRequest(
			Layout layout, User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			ContentLayoutTestUtil.getMockHttpServletRequest(
				_company, _group, layout);

		ThemeDisplay themeDisplay =
			(ThemeDisplay)mockHttpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setUser(user);

		return mockHttpServletRequest;
	}

	private MockHttpServletRequest _getMockHttpServletRequest(
			String backURL, Layout layout, String mode, String redirect,
			User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(layout, mode, user);

		mockHttpServletRequest.setParameter("p_l_back_url", backURL);
		mockHttpServletRequest.setParameter("redirect", redirect);

		return mockHttpServletRequest;
	}

	private void _testGetDraftLayoutsJSONArray(
		JSONArray expectedDraftLayoutsJSONArray,
		HttpServletRequest httpServletRequest) {

		JSONArray draftLayoutsJSONArray = ReflectionTestUtil.invoke(
			_productNavigationControlMenuEntry, "_getDraftLayoutsJSONArray",
			new Class<?>[] {HttpServletRequest.class}, httpServletRequest);

		Assert.assertEquals(
			expectedDraftLayoutsJSONArray.toString(),
			draftLayoutsJSONArray.toString());
	}

	private void _testIsRelevant(
		boolean expected, MockHttpServletRequest mockHttpServletRequest,
		String mode) {

		mockHttpServletRequest.setParameter("p_l_mode", mode);

		Assert.assertEquals(
			expected,
			_productNavigationControlMenuEntry.isRelevant(
				mockHttpServletRequest));
	}

	private void _testIsShow(boolean expected, Layout layout, String mode)
		throws Exception {

		Assert.assertEquals(
			expected,
			_productNavigationControlMenuEntry.isShow(
				_getMockHttpServletRequest(
					layout, mode, TestPropsValues.getUser())));
	}

	private Company _company;

	@Inject
	private CompanyLocalService _companyLocalService;

	private Group _group;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutUtilityPageEntryLocalService
		_layoutUtilityPageEntryLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private Portal _portal;

	@Inject(
		filter = "component.name=com.liferay.layout.content.page.editor.web.internal.product.navigation.control.menu.DraftLayoutSelectorProductNavigationControlMenuEntry"
	)
	private ProductNavigationControlMenuEntry
		_productNavigationControlMenuEntry;

}