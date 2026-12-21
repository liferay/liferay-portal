/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.taglib.internal.struts.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.struts.StrutsAction;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class FindLayoutsStrutsActionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo({"LPD-119255", "LPD-121675"})
	public void testExecute() throws Exception {
		_testExecuteContentType();
		_testExecuteIncludeDraftLayouts();
	}

	private void _testExecuteContentType() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		Group group = GroupTestUtil.addGroup();

		mockHttpServletRequest.setParameter(
			"groupId", String.valueOf(group.getGroupId()));

		mockHttpServletRequest.setParameter(
			"keywords", RandomTestUtil.randomString());

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_findLayoutsStrutsAction.execute(
			mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertEquals(
			ContentTypes.APPLICATION_JSON,
			mockHttpServletResponse.getContentType());
	}

	private void _testExecuteIncludeDraftLayouts() throws Exception {
		Group group = GroupTestUtil.addGroup();
		String name = RandomTestUtil.randomString();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group, name);

		Assert.assertFalse(layout.isPublished());

		_testExecuteIncludeDraftLayouts(
			new String[] {layout.getName(LocaleUtil.getDefault())}, group, name,
			TestPropsValues.getUser());

		_testExecuteIncludeDraftLayouts(
			new String[0], group, name, UserTestUtil.addUser());
	}

	private void _testExecuteIncludeDraftLayouts(
			String[] expectedNames, Group group, String keywords, User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			MockHttpServletRequest mockHttpServletRequest =
				new MockHttpServletRequest();

			ThemeDisplay themeDisplay = new ThemeDisplay();

			themeDisplay.setLanguageId(
				LanguageUtil.getLanguageId(LocaleUtil.getDefault()));
			themeDisplay.setPermissionChecker(
				PermissionThreadLocal.getPermissionChecker());
			themeDisplay.setScopeGroupId(group.getGroupId());
			themeDisplay.setSiteGroupId(group.getGroupId());
			themeDisplay.setUser(user);

			mockHttpServletRequest.setAttribute(
				WebKeys.THEME_DISPLAY, themeDisplay);

			mockHttpServletRequest.setParameter(
				"groupId", String.valueOf(group.getGroupId()));
			mockHttpServletRequest.setParameter("includeDraftLayouts", "true");
			mockHttpServletRequest.setParameter("keywords", keywords);

			MockHttpServletResponse mockHttpServletResponse =
				new MockHttpServletResponse();

			_findLayoutsStrutsAction.execute(
				mockHttpServletRequest, mockHttpServletResponse);

			JSONObject jsonObject = _jsonFactory.createJSONObject(
				mockHttpServletResponse.getContentAsString());

			JSONArray jsonArray = jsonObject.getJSONArray("layouts");

			for (int i = 0; i < expectedNames.length; i++) {
				JSONObject layoutJSONObject = jsonArray.getJSONObject(i);

				Assert.assertEquals(
					expectedNames[i], layoutJSONObject.getString("name"));
			}

			Assert.assertEquals(
				jsonArray.toString(), expectedNames.length, jsonArray.length());
		}
	}

	@Inject(filter = "path=/portal/find_layouts")
	private StrutsAction _findLayoutsStrutsAction;

	@Inject
	private JSONFactory _jsonFactory;

}