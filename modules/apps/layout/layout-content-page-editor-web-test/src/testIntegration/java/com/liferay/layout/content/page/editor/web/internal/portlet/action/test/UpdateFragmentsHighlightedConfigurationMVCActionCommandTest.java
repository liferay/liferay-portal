/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.content.page.editor.constants.ContentPageEditorPortletKeys;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.DesignLibraryTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.structure.DropZoneLayoutStructureItem;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.PortalPreferences;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.portlet.ActionRequest;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lourdes Fernández Besada
 */
@RunWith(Arquillian.class)
public class UpdateFragmentsHighlightedConfigurationMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_company = _companyLocalService.getCompany(_group.getCompanyId());

		_layout = LayoutTestUtil.addTypeContentLayout(_group);
	}

	@FeatureFlag("LPD-57283")
	@Test
	@TestInfo("LPD-108820")
	public void testUpdateFragmentsHighlightedConfiguration() throws Exception {
		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			_group.getCompanyId(), true, "LPD-57283");

		User user = UserTestUtil.addGroupAdminUser(_group);

		_testUpdateFragmentsHighlightedConfiguration(user);
		_testUpdateFragmentsHighlightedConfigurationWithDesignLibraryMasterLayout(
			user);
	}

	@Test
	@TestInfo("LPS-158746")
	public void testUpdateFragmentsHighlightedConfigurationAssertOwnerByUser()
		throws Exception {

		try {
			User user1 = UserTestUtil.addGroupAdminUser(_group);

			ServiceContextThreadLocal.pushServiceContext(
				ServiceContextTestUtil.getServiceContext(
					_group, user1.getUserId()));

			_assertUpdateHighlightedFragment(
				new String[] {"BASIC_COMPONENT-heading"},
				"BASIC_COMPONENT-heading", true, user1);

			User user2 = UserTestUtil.addGroupAdminUser(_group);

			ServiceContextThreadLocal.pushServiceContext(
				ServiceContextTestUtil.getServiceContext(
					_group, user2.getUserId()));

			_assertUpdateHighlightedFragment(
				new String[] {"BASIC_COMPONENT-html"}, "BASIC_COMPONENT-html",
				true, user2);

			_assertUpdateHighlightedFragment(
				new String[0], "BASIC_COMPONENT-html", false, user2);

			ServiceContextThreadLocal.pushServiceContext(
				ServiceContextTestUtil.getServiceContext(
					_group, user1.getUserId()));

			_assertUpdateHighlightedFragment(
				new String[] {
					"BASIC_COMPONENT-heading", "BASIC_COMPONENT-html"
				},
				"BASIC_COMPONENT-html", true, user1);
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private void _assertUpdateHighlightedFragment(
			String[] expectedHighlightedFragmentEntryKeys,
			String fragmentEntryKey, boolean highlighted,
			String[] highlightedFragmentEntryKeys, User user)
		throws Exception {

		PortalPreferences portalPreferences =
			PortletPreferencesFactoryUtil.getPortalPreferences(
				user.getUserId(), true);

		portalPreferences.setValues(
			ContentPageEditorPortletKeys.CONTENT_PAGE_EDITOR_PORTLET,
			"highlightedFragmentEntryKeys", highlightedFragmentEntryKeys);

		_assertUpdateHighlightedFragment(
			expectedHighlightedFragmentEntryKeys, fragmentEntryKey, highlighted,
			user);
	}

	private void _assertUpdateHighlightedFragment(
			String[] expectedHighlightedFragmentEntryKeys,
			String fragmentEntryKey, boolean highlighted, User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest(user);

		mockLiferayPortletActionRequest.addParameter(
			"fragmentEntryKey", fragmentEntryKey);
		mockLiferayPortletActionRequest.addParameter(
			"highlighted", String.valueOf(highlighted));

		JSONObject jsonObject = ReflectionTestUtil.invoke(
			_mvcActionCommand, "_updateFragmentsHighlightedConfiguration",
			new Class<?>[] {ActionRequest.class},
			mockLiferayPortletActionRequest);

		Assert.assertTrue(jsonObject.has("highlightedFragments"));
		Assert.assertFalse(jsonObject.has("error"));

		JSONArray highlightedFragmentsJSONArray = jsonObject.getJSONArray(
			"highlightedFragments");

		for (int i = 0; i < highlightedFragmentsJSONArray.length(); i++) {
			JSONObject fragmentEntryJSONObject =
				highlightedFragmentsJSONArray.getJSONObject(i);

			Assert.assertTrue(
				ArrayUtil.contains(
					expectedHighlightedFragmentEntryKeys,
					fragmentEntryJSONObject.getString("fragmentEntryKey")));
		}

		Assert.assertEquals(
			expectedHighlightedFragmentEntryKeys.length,
			highlightedFragmentsJSONArray.length());
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
			User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_RESPONSE,
			new MockLiferayPortletActionResponse());
		mockLiferayPortletActionRequest.setAttribute(WebKeys.LAYOUT, _layout);
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(user));

		return mockLiferayPortletActionRequest;
	}

	private ThemeDisplay _getThemeDisplay(User user) throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(_company);
		themeDisplay.setLayout(_layout);
		themeDisplay.setLayoutSet(_layout.getLayoutSet());
		themeDisplay.setLayoutTypePortlet(
			(LayoutTypePortlet)_layout.getLayoutType());
		themeDisplay.setLocale(PortalUtil.getSiteDefaultLocale(_group));

		LayoutSet layoutSet = _group.getPublicLayoutSet();

		themeDisplay.setLookAndFeel(layoutSet.getTheme(), null);

		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setPlid(_layout.getPlid());
		themeDisplay.setRealUser(user);
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setSignedIn(true);
		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setUser(user);

		return themeDisplay;
	}

	private void _testUpdateFragmentsHighlightedConfiguration(User user)
		throws Exception {

		_assertUpdateHighlightedFragment(
			new String[0], "BASIC_COMPONENT-heading", false,
			new String[] {"BASIC_COMPONENT-heading"}, user);
		_assertUpdateHighlightedFragment(
			new String[] {"BASIC_COMPONENT-heading", "BASIC_COMPONENT-html"},
			"BASIC_COMPONENT-html", true,
			new String[] {"BASIC_COMPONENT-heading"}, user);
		_assertUpdateHighlightedFragment(
			new String[] {"BASIC_COMPONENT-heading"}, "BASIC_COMPONENT-heading",
			true, new String[0], user);
		_assertUpdateHighlightedFragment(
			new String[] {"BASIC_COMPONENT-heading"}, "BASIC_COMPONENT-html",
			false,
			new String[] {"BASIC_COMPONENT-heading", "BASIC_COMPONENT-html"},
			user);
	}

	private void
			_testUpdateFragmentsHighlightedConfigurationWithDesignLibraryMasterLayout(
				User user)
		throws Exception {

		Group designLibraryGroup = DesignLibraryTestUtil.addDesignLibraryGroup(
			_group.getGroupId(), true);

		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				designLibraryGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					designLibraryGroup.getGroupId(),
					masterLayoutPageTemplateEntry.getPlid());

		LayoutStructure layoutStructure = LayoutStructure.of(
			layoutPageTemplateStructure.getDefaultSegmentsExperienceData());

		DropZoneLayoutStructureItem dropZoneLayoutStructureItem =
			(DropZoneLayoutStructureItem)
				layoutStructure.getDropZoneLayoutStructureItem();

		dropZoneLayoutStructureItem.setAllowNewFragmentEntries(false);
		dropZoneLayoutStructureItem.setFragmentEntriesJSONArray(
			JSONUtil.putAll(
				JSONUtil.put(
					"fragmentEntryRendererKey", "BASIC_COMPONENT-heading")));

		_layoutPageTemplateStructureLocalService.
			updateLayoutPageTemplateStructureData(
				TestPropsValues.getUserId(), designLibraryGroup.getGroupId(),
				masterLayoutPageTemplateEntry.getPlid(),
				layoutStructure.toString());

		_layout = LayoutTestUtil.updateMasterLayoutPageTemplateEntryERC(
			_layout, masterLayoutPageTemplateEntry.getExternalReferenceCode(),
			designLibraryGroup.getExternalReferenceCode());

		_assertUpdateHighlightedFragment(
			new String[0], "BASIC_COMPONENT-html", true, new String[0], user);
		_assertUpdateHighlightedFragment(
			new String[] {"BASIC_COMPONENT-heading"}, "BASIC_COMPONENT-heading",
			true, new String[0], user);
	}

	private Company _company;

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group;

	private Layout _layout;

	@Inject
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Inject(
		filter = "mvc.command.name=/layout_content_page_editor/update_fragments_highlighted_configuration"
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}