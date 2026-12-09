/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.ScopeUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.service.SegmentsExperienceService;
import com.liferay.segments.test.util.SegmentsTestUtil;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import java.util.Collections;
import java.util.Iterator;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Sarai Díaz
 */
@RunWith(Arquillian.class)
public class DuplicateSegmentsExperienceMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = _groupLocalService.getGroup(TestPropsValues.getGroupId());

		_layout = LayoutTestUtil.addTypeContentLayout(_group);

		ServiceContextThreadLocal.pushServiceContext(new ServiceContext());
	}

	@After
	public void tearDown() {
		ServiceContextThreadLocal.popServiceContext();
	}

	@Test
	public void testDuplicateSegmentsExperience() throws Exception {
		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		SegmentsExperience segmentsExperience =
			_segmentsExperienceService.addSegmentsExperience(
				null, _group.getGroupId(),
				segmentsEntry.getExternalReferenceCode(), null,
				_layout.getPlid(),
				Collections.singletonMap(
					LocaleUtil.getSiteDefault(), "Experience"),
				true, new UnicodeProperties(true),
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		FragmentEntryLink sourceFragmentEntryLink =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				"{}", _layout, segmentsExperience.getSegmentsExperienceId());

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter(
			"segmentsExperienceId",
			String.valueOf(segmentsExperience.getSegmentsExperienceId()));

		JSONObject jsonObject = ReflectionTestUtil.invoke(
			_mvcActionCommand, "doTransactionalCommand",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());

		JSONObject segmentsExperienceJSONObject = jsonObject.getJSONObject(
			"segmentsExperience");

		Assert.assertEquals(
			segmentsExperience.isActive(),
			segmentsExperienceJSONObject.getBoolean("active"));
		Assert.assertEquals(
			"Copy of Experience",
			segmentsExperienceJSONObject.getString("name"));
		Assert.assertEquals(
			segmentsExperience.getPriority() - 1,
			segmentsExperienceJSONObject.getInt("priority"));
		Assert.assertEquals(
			segmentsExperience.getSegmentsEntryERC(),
			segmentsExperienceJSONObject.getString("segmentsEntryERC"));
		Assert.assertEquals(
			segmentsExperience.getSegmentsEntryScopeERC(),
			segmentsExperienceJSONObject.getString("segmentsEntryScopeERC"));
		Assert.assertTrue(
			segmentsExperienceJSONObject.getLong("segmentsExperienceId") > 0);

		_assertFragmentEntryLinks(
			jsonObject.getJSONObject("fragmentEntryLinks"),
			sourceFragmentEntryLink);
	}

	private void _assertFragmentEntryLinks(
			JSONObject fragmentEntryLinksJSONObject,
			FragmentEntryLink sourceFragmentEntryLink)
		throws Exception {

		Assert.assertNotNull(fragmentEntryLinksJSONObject);
		Assert.assertEquals(
			fragmentEntryLinksJSONObject.toString(), 1,
			fragmentEntryLinksJSONObject.length());

		Iterator<String> iterator = fragmentEntryLinksJSONObject.keys();

		FragmentEntryLink targetFragmentEntryLink =
			_fragmentEntryLinkLocalService.getFragmentEntryLink(
				GetterUtil.getLong(iterator.next()));

		Assert.assertTrue(
			Validator.isNull(
				targetFragmentEntryLink.getOriginalFragmentEntryLinkERC()));
		Assert.assertEquals(
			sourceFragmentEntryLink.getFragmentEntryERC(),
			targetFragmentEntryLink.getFragmentEntryERC());

		Long groupId1 = ScopeUtil.getItemGroupId(
			sourceFragmentEntryLink.getCompanyId(),
			sourceFragmentEntryLink.getFragmentEntryScopeERC(),
			sourceFragmentEntryLink.getGroupId());
		Long groupId2 = ScopeUtil.getItemGroupId(
			targetFragmentEntryLink.getCompanyId(),
			targetFragmentEntryLink.getFragmentEntryScopeERC(),
			targetFragmentEntryLink.getGroupId());

		Assert.assertEquals(groupId1, groupId2);

		Assert.assertEquals(
			sourceFragmentEntryLink.getHtml(),
			targetFragmentEntryLink.getHtml());
	}

	private MockLiferayPortletActionRequest
			_getMockLiferayPortletActionRequest()
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay());

		return mockLiferayPortletActionRequest;
	}

	private ThemeDisplay _getThemeDisplay() throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(_group.getCompanyId()));
		themeDisplay.setLayout(_layout);
		themeDisplay.setLayoutSet(_layout.getLayoutSet());
		themeDisplay.setLocale(LocaleUtil.US);
		themeDisplay.setPlid(_layout.getPlid());
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		return themeDisplay;
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	private Layout _layout;

	@Inject(
		filter = "mvc.command.name=/layout_content_page_editor/duplicate_segments_experience"
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private SegmentsExperienceService _segmentsExperienceService;

}