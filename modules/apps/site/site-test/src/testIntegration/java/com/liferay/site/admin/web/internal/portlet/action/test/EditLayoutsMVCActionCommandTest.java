/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.admin.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.LayoutSetPrototype;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import java.util.ArrayList;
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
public class EditLayoutsMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_layoutSetPrototype = LayoutTestUtil.addLayoutSetPrototype(
			RandomTestUtil.randomString());

		_role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR,
			LayoutSetPrototype.class.getName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), ActionKeys.VIEW);
	}

	@Test
	public void testDoProcessAction() throws Exception {
		_testDoProcessActionWithPrivateLayoutSetPrototype();
		_testDoProcessActionWithPublicLayoutSetPrototype();
		_testDoProcessActionWithoutLayoutSetPrototype();
	}

	private Group _addGroup() throws Exception {
		Group group = GroupTestUtil.addGroup();

		_groups.add(group);

		return group;
	}

	private void _assertLayoutSet(
			LayoutSetPrototype expectedLayoutSetPrototype,
			boolean expectedLayoutSetPrototypeLinkEnabled, Group group,
			boolean privateLayout)
		throws Exception {

		LayoutSet layoutSet = _layoutSetLocalService.getLayoutSet(
			group.getGroupId(), privateLayout);

		Assert.assertEquals(
			expectedLayoutSetPrototypeLinkEnabled,
			layoutSet.isLayoutSetPrototypeLinkEnabled());
		Assert.assertEquals(
			(expectedLayoutSetPrototype == null) ? StringPool.BLANK :
				expectedLayoutSetPrototype.getUuid(),
			GetterUtil.getString(layoutSet.getLayoutSetPrototypeUuid()));
	}

	private void _processAction(
			Group group, long privateLayoutSetPrototypeId,
			long publicLayoutSetPrototypeId)
		throws Exception {

		User user = UserTestUtil.addGroupAdminUser(group);

		_users.add(user);

		_roleLocalService.addUserRole(user.getUserId(), _role);

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter(
			"liveGroupId", String.valueOf(group.getGroupId()));
		mockLiferayPortletActionRequest.addParameter(
			"privateLayoutSetPrototypeId",
			String.valueOf(privateLayoutSetPrototypeId));
		mockLiferayPortletActionRequest.addParameter(
			"privateLayoutSetPrototypeLinkEnabled", "true");
		mockLiferayPortletActionRequest.addParameter(
			"publicLayoutSetPrototypeId",
			String.valueOf(publicLayoutSetPrototypeId));
		mockLiferayPortletActionRequest.addParameter(
			"publicLayoutSetPrototypeLinkEnabled", "true");

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(group.getCompanyId()));
		themeDisplay.setScopeGroupId(group.getGroupId());
		themeDisplay.setSiteGroupId(group.getGroupId());
		themeDisplay.setUser(user);

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			ReflectionTestUtil.invoke(
				_mvcActionCommand, "doProcessAction",
				new Class<?>[] {ActionRequest.class, ActionResponse.class},
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse());
		}
	}

	private void _testDoProcessActionWithPrivateLayoutSetPrototype()
		throws Exception {

		Group group = _addGroup();

		_processAction(group, _layoutSetPrototype.getLayoutSetPrototypeId(), 0);

		_assertLayoutSet(_layoutSetPrototype, true, group, true);
		_assertLayoutSet(null, false, group, false);
	}

	private void _testDoProcessActionWithPublicLayoutSetPrototype()
		throws Exception {

		Group group = _addGroup();

		_processAction(group, 0, _layoutSetPrototype.getLayoutSetPrototypeId());

		_assertLayoutSet(_layoutSetPrototype, true, group, false);
		_assertLayoutSet(null, false, group, true);
	}

	private void _testDoProcessActionWithoutLayoutSetPrototype()
		throws Exception {

		Group group = _addGroup();

		_processAction(group, 0, 0);

		_assertLayoutSet(null, false, group, false);
		_assertLayoutSet(null, false, group, true);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private final List<Group> _groups = new ArrayList<>();

	@Inject
	private LayoutSetLocalService _layoutSetLocalService;

	@DeleteAfterTestRun
	private LayoutSetPrototype _layoutSetPrototype;

	@Inject(filter = "mvc.command.name=/site_admin/edit_layouts")
	private MVCActionCommand _mvcActionCommand;

	@DeleteAfterTestRun
	private Role _role;

	@Inject
	private RoleLocalService _roleLocalService;

	@DeleteAfterTestRun
	private final List<User> _users = new ArrayList<>();

}