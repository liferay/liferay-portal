/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.seo.model.LayoutSEOEntry;
import com.liferay.layout.seo.service.LayoutSEOEntryService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Víctor Galán
 */
@RunWith(Arquillian.class)
public class LayoutSEOEntryServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testUpdateLayoutSEOEntry() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		_testUpdateLayoutSEOEntry(group, layout);
		_testUpdateLayoutSEOEntryWithoutPermissions(group, layout);
	}

	private User _addUser(String actionId, Layout layout) throws Exception {
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			layout.getCompanyId(), Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(layout.getPlid()), role.getRoleId(),
			new String[] {actionId, ActionKeys.VIEW});

		User user = UserTestUtil.addUser();

		_roleLocalService.addUserRole(user.getUserId(), role);

		return user;
	}

	private void _testUpdateLayoutSEOEntry(Group group, Layout layout)
		throws Exception {

		String canonicalURL =
			"http://" + RandomTestUtil.randomString() + ".com";

		LayoutSEOEntry layoutSEOEntry = _updateLayoutSEOEntry(
			canonicalURL, group, layout, _addUser(ActionKeys.UPDATE, layout));

		Assert.assertEquals(
			canonicalURL, layoutSEOEntry.getCanonicalURL(LocaleUtil.US));
	}

	private void _testUpdateLayoutSEOEntryWithoutPermissions(
			Group group, Layout layout)
		throws Exception {

		User user = _addUser(ActionKeys.UPDATE_LAYOUT_CONTENT, layout);

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> _updateLayoutSEOEntry(
				"http://" + RandomTestUtil.randomString() + ".com", group,
				layout, user));
	}

	private LayoutSEOEntry _updateLayoutSEOEntry(
			String canonicalURL, Group group, Layout layout, User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			return _layoutSEOEntryService.updateLayoutSEOEntry(
				group.getGroupId(), layout.isPrivateLayout(),
				layout.getLayoutId(), true,
				Collections.singletonMap(LocaleUtil.US, canonicalURL),
				ServiceContextTestUtil.getServiceContext(
					group.getGroupId(), user.getUserId()));
		}
	}

	@Inject
	private LayoutSEOEntryService _layoutSEOEntryService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

}