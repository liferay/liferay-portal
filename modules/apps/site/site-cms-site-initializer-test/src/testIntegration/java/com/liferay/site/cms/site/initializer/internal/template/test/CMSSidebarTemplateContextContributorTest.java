/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.template.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.template.TemplateContextContributor;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.SessionClicks;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Mario Leandro
 */
@RunWith(Arquillian.class)
public class CMSSidebarTemplateContextContributorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_bodyCssClass = RandomTestUtil.randomString();

		_group = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		_layout = LayoutTestUtil.addTypeContentLayout(_group);

		_user = UserTestUtil.addUser();
	}

	@FeatureFlag("LPD-88120")
	@Test
	public void testPrepare() throws Exception {
		Assert.assertEquals(
			_bodyCssClass, _prepare(_getMockHttpServletRequest()));

		_setMasterLayout("cms-master");

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest();

		Assert.assertEquals(
			_bodyCssClass + " cms-unified-sidebar",
			_prepare(mockHttpServletRequest));

		SessionClicks.put(
			mockHttpServletRequest, "com.liferay.application.list_sidebarState",
			"open");

		Assert.assertEquals(
			_bodyCssClass + " cms-unified-sidebar cms-sidebar-open",
			_prepare(mockHttpServletRequest));

		mockHttpServletRequest.setParameter("p_l_mode", Constants.EDIT);

		Assert.assertEquals(
			_bodyCssClass + " cms-unified-sidebar-edit",
			_prepare(mockHttpServletRequest));
	}

	@Test
	public void testPrepareWithoutFeatureFlag() throws Exception {
		_setMasterLayout("cms-master");

		Assert.assertEquals(
			_bodyCssClass, _prepare(_getMockHttpServletRequest()));
	}

	private MockHttpServletRequest _getMockHttpServletRequest()
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLayout(_layout);
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setSignedIn(true);
		themeDisplay.setUser(_user);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockHttpServletRequest;
	}

	private String _prepare(MockHttpServletRequest mockHttpServletRequest) {
		Map<String, Object> contextObjects = HashMapBuilder.<String, Object>put(
			"bodyCssClass", _bodyCssClass
		).build();

		_templateContextContributor.prepare(
			contextObjects, mockHttpServletRequest);

		return (String)contextObjects.get("bodyCssClass");
	}

	private void _setMasterLayout(String layoutPageTemplateEntryKey)
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.fetchLayoutPageTemplateEntry(
				_group.getGroupId(), layoutPageTemplateEntryKey);

		_layout = _layoutLocalService.updateMasterLayoutPageTemplateEntry(
			_layout.getGroupId(), _layout.isPrivateLayout(),
			_layout.getLayoutId(),
			layoutPageTemplateEntry.getExternalReferenceCode(), null);
	}

	private String _bodyCssClass;

	@Inject
	private CompanyLocalService _companyLocalService;

	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	private Layout _layout;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.template.CMSSidebarTemplateContextContributor"
	)
	private TemplateContextContributor _templateContextContributor;

	@DeleteAfterTestRun
	private User _user;

}