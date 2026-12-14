/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.roles.admin.change.tracking.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.constants.CTConstants;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTEntryLocalService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.sql.dsl.Column;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.sql.dsl.base.BaseTable;
import com.liferay.petra.sql.dsl.expression.Expression;
import com.liferay.petra.sql.dsl.query.DSLQuery;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.exception.NoSuchRoleException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Groups_RolesTable;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroup;
import com.liferay.portal.kernel.model.Users_RolesTable;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.LiferayActionRequest;
import com.liferay.portal.kernel.portlet.LiferayStateAwareResponse;
import com.liferay.portal.kernel.portlet.bridges.mvc.constants.MVCRenderConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.servlet.PortletServlet;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserGroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portlet.ActionRequestFactory;
import com.liferay.portlet.test.MockLiferayPortletContext;
import com.liferay.roles.admin.constants.RolesAdminPortletKeys;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.service.SegmentsEntryRoleLocalService;
import com.liferay.segments.test.util.SegmentsTestUtil;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.Event;
import jakarta.portlet.Portlet;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Cheryl Tang
 */
@RunWith(Arquillian.class)
public class RolesAdminPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_ctCollection = _ctCollectionLocalService.addCTCollection(
			null, TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			0, RandomTestUtil.randomString(), null);
		_group = GroupTestUtil.addGroup();
		_layout = _layoutLocalService.getLayout(TestPropsValues.getPlid());

		_role = _roleLocalService.getRole(
			_group.getCompanyId(), "Publications User");
		_userGroup = UserGroupTestUtil.addUserGroup(_group.getGroupId());
	}

	@After
	public void tearDown() throws Exception {
		_ctCollectionLocalService.deleteCTCollection(_ctCollection);

		GroupTestUtil.deleteGroup(_group);
	}

	@Test
	public void testCopyRole() throws Exception {
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			LiferayActionRequest liferayActionRequest =
				_getLiferayActionRequest(
					"copyRole",
					HashMapBuilder.put(
						"roleId", String.valueOf(role.getRoleId())
					).put(
						"roleName", RandomTestUtil.randomString()
					).build());

			_portlet.processAction(
				liferayActionRequest,
				new CustomMockLiferayPortletActionResponse());

			Assert.assertTrue(
				SessionErrors.contains(
					liferayActionRequest,
					PrincipalException.MustHavePermission.class));
		}
	}

	@Test
	public void testEditRoleAssignments() throws Exception {
		_testEditRoleAssignmentsForSegmentsEntries();
		_testEditRoleAssignmentsForUserGroups();
		_testEditRoleAssignmentsForUsers();
	}

	@Test
	public void testRender() throws Exception {
		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(
				"/edit_role.jsp", RandomTestUtil.randomLong());

		_portlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		Assert.assertTrue(
			SessionErrors.contains(
				mockLiferayPortletRenderRequest,
				NoSuchRoleException.class.getName()));

		mockLiferayPortletRenderRequest = _getMockLiferayPortletRenderRequest(
			"/select_assignees.jsp", _role.getRoleId());

		_portlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		Assert.assertTrue(
			SessionErrors.isEmpty(mockLiferayPortletRenderRequest));

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			mockLiferayPortletRenderRequest =
				_getMockLiferayPortletRenderRequest(
					"/edit_role_assignments.jsp", _role.getRoleId());

			_portlet.render(
				mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse());

			Assert.assertTrue(
				SessionErrors.contains(
					mockLiferayPortletRenderRequest,
					PrincipalException.MustHavePermission.class.getName()));

			mockLiferayPortletRenderRequest =
				_getMockLiferayPortletRenderRequest(
					"/select_assignees.jsp", _role.getRoleId());

			_portlet.render(
				mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse());

			Assert.assertTrue(
				SessionErrors.contains(
					mockLiferayPortletRenderRequest,
					PrincipalException.MustHavePermission.class.getName()));
		}
	}

	private void _assertNoCTEntry() throws Exception {
		Assert.assertEquals(
			0,
			_ctEntryLocalService.getCTCollectionCTEntriesCount(
				_ctCollection.getCtCollectionId()));
	}

	private LiferayActionRequest _editRoleAssignments(
			String parameterName, Role role, SegmentsEntry segmentsEntry,
			User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			LiferayActionRequest liferayActionRequest =
				_getLiferayActionRequest(
					"editRoleAssignments",
					HashMapBuilder.put(
						parameterName,
						String.valueOf(segmentsEntry.getSegmentsEntryId())
					).put(
						"roleId", String.valueOf(role.getRoleId())
					).build());

			_portlet.processAction(
				liferayActionRequest,
				new CustomMockLiferayPortletActionResponse());

			return liferayActionRequest;
		}
	}

	private DSLQuery _getDSLQuery(
		Expression<?> selectExpression, BaseTable<?> table,
		String rightPKColumnName, long leftPrimaryKey, long rightPrimaryKey,
		long ctCollectionId) {

		Column<?, Long> leftColumn = table.getColumn("roleId", Long.class);
		Column<?, Long> rightColumn = table.getColumn(
			rightPKColumnName, Long.class);
		Column<?, Long> ctCollectionIdColumn = table.getColumn(
			"ctCollectionId", Long.class);
		Column<?, Long> companyIdColumn = table.getColumn(
			"companyId", Long.class);

		return DSLQueryFactoryUtil.selectDistinct(
			selectExpression
		).from(
			table
		).where(
			leftColumn.eq(
				leftPrimaryKey
			).and(
				rightColumn.eq(
					rightPrimaryKey
				).and(
					ctCollectionIdColumn.eq(ctCollectionId)
				).and(
					companyIdColumn.eq(_ctCollection.getCompanyId())
				)
			)
		);
	}

	private LiferayActionRequest _getLiferayActionRequest(
			String actionName, Map<String, String> params)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter(
			ActionRequest.ACTION_NAME, actionName);

		for (Map.Entry<String, String> entry : params.entrySet()) {
			mockLiferayPortletActionRequest.addParameter(
				entry.getKey(), entry.getValue());
		}

		mockLiferayPortletActionRequest.setAttribute(
			PortletServlet.PORTLET_SERVLET_REQUEST,
			mockLiferayPortletActionRequest.getHttpServletRequest());
		mockLiferayPortletActionRequest.setAttribute(WebKeys.LAYOUT, _layout);
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.PORTLET_ID, RolesAdminPortletKeys.ROLES_ADMIN);

		ThemeDisplay themeDisplay = _getThemeDisplay();

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.USER_ID, themeDisplay.getUserId());

		LiferayActionRequest liferayActionRequest = ActionRequestFactory.create(
			mockLiferayPortletActionRequest.getHttpServletRequest(),
			_portletLocalService.getPortletById(
				RolesAdminPortletKeys.ROLES_ADMIN),
			null, null, null, null, null, TestPropsValues.getPlid());

		liferayActionRequest.setPortletRequestDispatcherRequest(
			mockLiferayPortletActionRequest.getHttpServletRequest());

		return liferayActionRequest;
	}

	private MockLiferayPortletRenderRequest _getMockLiferayPortletRenderRequest(
		String mvcPath, long roleId) {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX +
					"/error.jsp",
			new MockLiferayPortletContext("/error.jsp"));
		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX + mvcPath,
			new MockLiferayPortletContext(mvcPath));

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletRenderRequest.setParameter("mvcPath", mvcPath);
		mockLiferayPortletRenderRequest.setParameter(
			"roleId", String.valueOf(roleId));

		return mockLiferayPortletRenderRequest;
	}

	private ThemeDisplay _getThemeDisplay() throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLayout(_layout);
		themeDisplay.setLayoutSet(_layout.getLayoutSet());
		themeDisplay.setLayoutTypePortlet(
			(LayoutTypePortlet)_layout.getLayoutType());

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		themeDisplay.setPermissionChecker(permissionChecker);

		themeDisplay.setScopeGroupId(TestPropsValues.getGroupId());
		themeDisplay.setSiteGroupId(TestPropsValues.getGroupId());
		themeDisplay.setUser(permissionChecker.getUser());

		return themeDisplay;
	}

	private void _processAction(
			String actionName, CTCollection ctCollection,
			Map<String, String> params)
		throws Exception {

		LiferayActionRequest liferayActionRequest = _getLiferayActionRequest(
			actionName, params);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_portlet.processAction(
				liferayActionRequest,
				new CustomMockLiferayPortletActionResponse());
		}
	}

	private void _testEditRoleAssignmentsForSegmentsEntries() throws Exception {
		Role role1 = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role1, Role.class.getName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			ActionKeys.ASSIGN_MEMBERS);

		User user1 = UserTestUtil.addUser();

		_roleLocalService.addUserRole(user1.getUserId(), role1);

		Role role2 = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());
		User user2 = UserTestUtil.addUser();

		LiferayActionRequest liferayActionRequest = _editRoleAssignments(
			"addSegmentsEntryIds", role2, segmentsEntry, user2);

		Assert.assertTrue(
			SessionErrors.contains(
				liferayActionRequest,
				PrincipalException.MustHavePermission.class));

		Assert.assertFalse(
			_segmentsEntryRoleLocalService.hasSegmentEntryRole(
				segmentsEntry.getSegmentsEntryId(), role2.getRoleId()));

		liferayActionRequest = _editRoleAssignments(
			"addSegmentsEntryIds", role2, segmentsEntry, user1);

		Assert.assertTrue(SessionErrors.isEmpty(liferayActionRequest));

		Assert.assertTrue(
			_segmentsEntryRoleLocalService.hasSegmentEntryRole(
				segmentsEntry.getSegmentsEntryId(), role2.getRoleId()));

		liferayActionRequest = _editRoleAssignments(
			"removeSegmentsEntryIds", role2, segmentsEntry, user2);

		Assert.assertTrue(
			SessionErrors.contains(
				liferayActionRequest,
				PrincipalException.MustHavePermission.class));

		Assert.assertTrue(
			_segmentsEntryRoleLocalService.hasSegmentEntryRole(
				segmentsEntry.getSegmentsEntryId(), role2.getRoleId()));

		liferayActionRequest = _editRoleAssignments(
			"removeSegmentsEntryIds", role2, segmentsEntry, user1);

		Assert.assertTrue(SessionErrors.isEmpty(liferayActionRequest));

		Assert.assertFalse(
			_segmentsEntryRoleLocalService.hasSegmentEntryRole(
				segmentsEntry.getSegmentsEntryId(), role2.getRoleId()));
	}

	private void _testEditRoleAssignmentsForUserGroups() throws Exception {
		Groups_RolesTable groups_rolesTable = Groups_RolesTable.INSTANCE;

		Column<Groups_RolesTable, Long> groupIdColumn =
			groups_rolesTable.groupId;

		long groupId = _userGroup.getGroupId();
		long roleId = _role.getRoleId();

		_processAction(
			"editRoleAssignments", _ctCollection,
			HashMapBuilder.put(
				"addGroupIds", String.valueOf(groupId)
			).put(
				"roleId", String.valueOf(roleId)
			).build());

		_assertNoCTEntry();

		List<Object> results = _roleLocalService.dslQuery(
			_getDSLQuery(
				groupIdColumn, groups_rolesTable, "groupId", roleId, groupId,
				CTConstants.CT_COLLECTION_ID_PRODUCTION));

		Assert.assertEquals(results.toString(), 1, results.size());

		_processAction(
			"editRoleAssignments", _ctCollection,
			HashMapBuilder.put(
				"removeGroupIds", String.valueOf(groupId)
			).put(
				"roleId", String.valueOf(roleId)
			).build());

		_assertNoCTEntry();

		results = _roleLocalService.dslQuery(
			_getDSLQuery(
				groupIdColumn, groups_rolesTable, "groupId", roleId, groupId,
				CTConstants.CT_COLLECTION_ID_PRODUCTION));

		Assert.assertEquals(results.toString(), 0, results.size());
	}

	private void _testEditRoleAssignmentsForUsers() throws Exception {
		Users_RolesTable users_rolesTable = Users_RolesTable.INSTANCE;

		Column<Users_RolesTable, Long> userIdColumn = users_rolesTable.userId;

		long roleId = _role.getRoleId();
		long userId = TestPropsValues.getUserId();

		_processAction(
			"editRoleAssignments", _ctCollection,
			HashMapBuilder.put(
				"addUserIds", String.valueOf(userId)
			).put(
				"roleId", String.valueOf(roleId)
			).build());

		_assertNoCTEntry();

		List<Object> results = _roleLocalService.dslQuery(
			_getDSLQuery(
				userIdColumn, users_rolesTable, "userId", roleId, userId,
				CTConstants.CT_COLLECTION_ID_PRODUCTION));

		Assert.assertEquals(results.toString(), 1, results.size());

		_processAction(
			"editRoleAssignments", _ctCollection,
			HashMapBuilder.put(
				"removeUserIds", String.valueOf(userId)
			).put(
				"roleId", String.valueOf(roleId)
			).build());

		_assertNoCTEntry();

		results = _roleLocalService.dslQuery(
			_getDSLQuery(
				userIdColumn, users_rolesTable, "userId", roleId, userId,
				CTConstants.CT_COLLECTION_ID_PRODUCTION));

		Assert.assertEquals(results.toString(), 0, results.size());
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	private CTCollection _ctCollection;

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject
	private CTEntryLocalService _ctEntryLocalService;

	private Group _group;
	private Layout _layout;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject(
		filter = "component.name=com.liferay.roles.admin.web.internal.portlet.RolesAdminPortlet"
	)
	private Portlet _portlet;

	@Inject
	private PortletLocalService _portletLocalService;

	private Role _role;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SegmentsEntryRoleLocalService _segmentsEntryRoleLocalService;

	@DeleteAfterTestRun
	private UserGroup _userGroup;

	private class CustomMockLiferayPortletActionResponse
		extends MockLiferayPortletActionResponse
		implements LiferayStateAwareResponse {

		@Override
		public List<Event> getEvents() {
			return Collections.emptyList();
		}

		@Override
		public String getRedirectLocation() {
			return StringPool.BLANK;
		}

		@Override
		public boolean isCalledSetRenderParameter() {
			return false;
		}

	}

}