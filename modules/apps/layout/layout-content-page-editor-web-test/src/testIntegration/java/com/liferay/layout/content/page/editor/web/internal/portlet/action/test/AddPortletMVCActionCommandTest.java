/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.journal.constants.JournalPortletKeys;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalServiceUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.structure.FragmentStyledLayoutStructureItem;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.LayoutStructureItem;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.model.PortletItem;
import com.liferay.portal.kernel.model.PortletPreferences;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.PortletItemLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.Sync;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import java.util.List;
import java.util.Locale;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
@Sync
public class AddPortletMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testProcessAddPortlet() throws Exception {
		_testProcessAddPortlet();
		_testProcessAddPortletWithInvalidPortletId();
		_testProcessAddPortletWithParentItemId();
		_testProcessAddPortletWithPortletItem();
		_testProcessAddPortletWithPortletItemFromDifferentGroup();
		_testProcessAddPortletWithPortletItemFromDifferentPortlet();
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
			Layout layout)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG, null);
		mockLiferayPortletActionRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_RESPONSE,
			new MockLiferayPortletActionResponse());
		mockLiferayPortletActionRequest.setAttribute(WebKeys.LAYOUT, layout);
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(layout));

		mockLiferayPortletActionRequest.addParameter(
			"segmentsExperienceId",
			String.valueOf(
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid())));

		return mockLiferayPortletActionRequest;
	}

	private ThemeDisplay _getThemeDisplay(Layout layout) throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(layout.getCompanyId()));
		themeDisplay.setLayout(layout);

		LayoutSet layoutSet = layout.getLayoutSet();

		themeDisplay.setLayoutSet(layoutSet);

		themeDisplay.setLayoutTypePortlet(
			(LayoutTypePortlet)layout.getLayoutType());
		themeDisplay.setLocale(
			_portal.getSiteDefaultLocale(layout.getGroupId()));
		themeDisplay.setLookAndFeel(layoutSet.getTheme(), null);
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setPlid(layout.getPlid());
		themeDisplay.setRealUser(TestPropsValues.getUser());
		themeDisplay.setScopeGroupId(layout.getGroupId());
		themeDisplay.setSiteGroupId(layout.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		return themeDisplay;
	}

	private void _testProcessAddPortlet() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		List<FragmentEntryLink> originalFragmentEntryLinks =
			_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
				group.getGroupId(), layout.getPlid());

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest(layout);

		mockLiferayPortletActionRequest.addParameter(
			"portletId", JournalPortletKeys.JOURNAL);

		JSONObject jsonObject = ReflectionTestUtil.invoke(
			_mvcActionCommand, "_processAddPortlet",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());

		List<FragmentEntryLink> actualFragmentEntryLinks =
			_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
				group.getGroupId(), layout.getPlid());

		Assert.assertEquals(
			actualFragmentEntryLinks.toString(),
			originalFragmentEntryLinks.size() + 1,
			actualFragmentEntryLinks.size());

		JSONObject fragmentEntryLinkJSONObject = jsonObject.getJSONObject(
			"fragmentEntryLink");

		Assert.assertNotNull(fragmentEntryLinkJSONObject);

		Assert.assertTrue(
			fragmentEntryLinkJSONObject.has("fragmentEntryLinkId"));

		long fragmentEntryLinkId = fragmentEntryLinkJSONObject.getLong(
			"fragmentEntryLinkId");

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				fragmentEntryLinkId);

		Assert.assertNotNull(fragmentEntryLink);

		String editableValues = fragmentEntryLink.getEditableValues();

		Assert.assertTrue(editableValues.contains(JournalPortletKeys.JOURNAL));

		Locale defaultLocale = _portal.getSiteDefaultLocale(group);

		String expectedTitle = _portal.getPortletTitle(
			JournalPortletKeys.JOURNAL, defaultLocale);

		Assert.assertEquals(
			expectedTitle, fragmentEntryLinkJSONObject.getString("name"));
	}

	private void _testProcessAddPortletWithInvalidPortletId() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(
			GroupTestUtil.addGroup());

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest(layout);

		mockLiferayPortletActionRequest.addParameter(
			"portletId", RandomTestUtil.randomString());

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> ReflectionTestUtil.invoke(
				_mvcActionCommand, "_processAddPortlet",
				new Class<?>[] {ActionRequest.class, ActionResponse.class},
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse()));
	}

	private void _testProcessAddPortletWithParentItemId() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			LayoutPageTemplateStructureLocalServiceUtil.
				fetchLayoutPageTemplateStructure(
					group.getGroupId(), layout.getPlid());

		LayoutStructure mainLayoutStructure = LayoutStructure.of(
			layoutPageTemplateStructure.getDefaultSegmentsExperienceData());

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest(layout);

		mockLiferayPortletActionRequest.addParameter(
			"parentItemId", mainLayoutStructure.getMainItemId());
		mockLiferayPortletActionRequest.addParameter(
			"portletId", JournalPortletKeys.JOURNAL);
		mockLiferayPortletActionRequest.addParameter("position", "0");

		JSONObject jsonObject = ReflectionTestUtil.invoke(
			_mvcActionCommand, "_processAddPortlet",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());

		JSONObject layoutDataJSONObject = jsonObject.getJSONObject(
			"layoutData");

		LayoutStructure layoutStructure = LayoutStructure.of(
			layoutDataJSONObject.toString());

		JSONObject fragmentEntryLinkJSONObject = jsonObject.getJSONObject(
			"fragmentEntryLink");

		long fragmentEntryLinkId = fragmentEntryLinkJSONObject.getLong(
			"fragmentEntryLinkId");

		LayoutStructureItem layoutStructureItem =
			layoutStructure.getLayoutStructureItemByFragmentEntryLinkId(
				fragmentEntryLinkId);

		Assert.assertNotNull(layoutStructureItem);
		Assert.assertTrue(
			layoutStructureItem instanceof FragmentStyledLayoutStructureItem);

		FragmentStyledLayoutStructureItem fragmentStyledLayoutStructureItem =
			(FragmentStyledLayoutStructureItem)layoutStructureItem;

		Assert.assertEquals(
			fragmentEntryLinkId,
			fragmentStyledLayoutStructureItem.getFragmentEntryLinkId());

		Assert.assertEquals(
			mainLayoutStructure.getMainItemId(),
			fragmentStyledLayoutStructureItem.getParentItemId());

		LayoutStructureItem rootLayoutStructureItem =
			layoutStructure.getMainLayoutStructureItem();

		Assert.assertEquals(
			fragmentStyledLayoutStructureItem.getItemId(),
			rootLayoutStructureItem.getChildrenItemId(0));
	}

	private void _testProcessAddPortletWithPortletItem() throws Exception {
		Group group = GroupTestUtil.addGroup();

		_testProcessAddPortletWithPortletItem(
			true, LayoutTestUtil.addTypeContentLayout(group), group,
			JournalPortletKeys.JOURNAL);
	}

	private void _testProcessAddPortletWithPortletItem(
			boolean expectedPortletPreferencesCopied, Layout layout,
			Group portletItemGroup, String portletItemPortletId)
		throws Exception {

		PortletItem portletItem = _portletItemLocalService.updatePortletItem(
			TestPropsValues.getUserId(), portletItemGroup.getGroupId(),
			RandomTestUtil.randomString(), portletItemPortletId,
			PortletPreferences.class.getName());

		String name = RandomTestUtil.randomString();
		String value = RandomTestUtil.randomString();

		_portletPreferencesLocalService.updatePreferences(
			portletItem.getPortletItemId(),
			PortletKeys.PREFS_OWNER_TYPE_ARCHIVED, 0,
			JournalPortletKeys.JOURNAL,
			StringBundler.concat(
				"<portlet-preferences><preference><name>", name,
				"</name><value>", value,
				"</value></preference></portlet-preferences>"));

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest(layout);

		mockLiferayPortletActionRequest.addParameter(
			"portletId", JournalPortletKeys.JOURNAL);
		mockLiferayPortletActionRequest.addParameter(
			"portletItemId", String.valueOf(portletItem.getPortletItemId()));

		ReflectionTestUtil.invoke(
			_mvcActionCommand, "_processAddPortlet",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());

		jakarta.portlet.PortletPreferences portletPreferences =
			_portletPreferencesLocalService.getPreferences(
				layout.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
				JournalPortletKeys.JOURNAL);

		if (expectedPortletPreferencesCopied) {
			Assert.assertEquals(value, portletPreferences.getValue(name, null));
		}
		else {
			Assert.assertNull(portletPreferences.getValue(name, null));
		}
	}

	private void _testProcessAddPortletWithPortletItemFromDifferentGroup()
		throws Exception {

		_testProcessAddPortletWithPortletItem(
			false,
			LayoutTestUtil.addTypeContentLayout(GroupTestUtil.addGroup()),
			GroupTestUtil.addGroup(), JournalPortletKeys.JOURNAL);
	}

	private void _testProcessAddPortletWithPortletItemFromDifferentPortlet()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		_testProcessAddPortletWithPortletItem(
			false, LayoutTestUtil.addTypeContentLayout(group), group,
			RandomTestUtil.randomString());
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject(filter = "mvc.command.name=/layout_content_page_editor/add_portlet")
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private Portal _portal;

	@Inject
	private PortletItemLocalService _portletItemLocalService;

	@Inject
	private PortletPreferencesLocalService _portletPreferencesLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}