/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.ByteArrayOutputStream;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Víctor Galán
 */
@RunWith(Arquillian.class)
public class GetLayoutFriendlyURLMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testServeResource() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group, true, false);

		_testServeResource(group, layout);
		_testServeResourceWithoutPermissions(group, layout);
	}

	private ThemeDisplay _getThemeDisplay(Group group, Layout layout)
		throws Exception {

		return ContentLayoutTestUtil.getThemeDisplay(
			_companyLocalService.getCompany(group.getCompanyId()), group,
			layout);
	}

	private JSONObject _serveResource(Layout layout, ThemeDisplay themeDisplay)
		throws Exception {

		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		mockLiferayResourceRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);
		mockLiferayResourceRequest.setParameter(
			"groupId", String.valueOf(layout.getGroupId()));
		mockLiferayResourceRequest.setParameter(
			"layoutId", String.valueOf(layout.getLayoutId()));
		mockLiferayResourceRequest.setParameter(
			"privateLayout", String.valueOf(layout.isPrivateLayout()));

		MockLiferayResourceResponse mockLiferayResourceResponse =
			new MockLiferayResourceResponse();

		_mvcResourceCommand.serveResource(
			mockLiferayResourceRequest, mockLiferayResourceResponse);

		ByteArrayOutputStream byteArrayOutputStream =
			(ByteArrayOutputStream)
				mockLiferayResourceResponse.getPortletOutputStream();

		return JSONFactoryUtil.createJSONObject(
			byteArrayOutputStream.toString());
	}

	private void _testServeResource(Group group, Layout layout)
		throws Exception {

		ThemeDisplay themeDisplay = _getThemeDisplay(group, layout);

		JSONObject jsonObject = _serveResource(layout, themeDisplay);

		Assert.assertFalse(jsonObject.has("error"));
		Assert.assertEquals(
			_portal.getLayoutRelativeURL(layout, themeDisplay),
			jsonObject.getString("friendlyURL"));
	}

	private void _testServeResourceWithoutPermissions(
			Group group, Layout layout)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser())) {

			ThemeDisplay themeDisplay = _getThemeDisplay(group, layout);

			JSONObject jsonObject = _serveResource(layout, themeDisplay);

			Assert.assertEquals(
				_language.get(
					themeDisplay.getRequest(), "the-page-could-not-be-found"),
				jsonObject.getString("error"));
			Assert.assertFalse(jsonObject.has("friendlyURL"));
		}
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private Language _language;

	@Inject(
		filter = "mvc.command.name=/layout_content_page_editor/get_layout_friendly_url"
	)
	private MVCResourceCommand _mvcResourceCommand;

	@Inject
	private Portal _portal;

}