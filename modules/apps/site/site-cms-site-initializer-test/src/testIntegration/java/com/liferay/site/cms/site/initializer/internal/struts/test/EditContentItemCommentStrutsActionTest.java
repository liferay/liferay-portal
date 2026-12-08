/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.struts.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.constants.DepotRolesConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.mentions.constants.MentionsPortletKeys;
import com.liferay.message.boards.model.MBDiscussion;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.comment.Comment;
import com.liferay.portal.kernel.comment.CommentManager;
import com.liferay.portal.kernel.exception.NoSuchModelException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroup;
import com.liferay.portal.kernel.model.UserNotificationDeliveryConstants;
import com.liferay.portal.kernel.model.UserNotificationEvent;
import com.liferay.portal.kernel.model.WorkflowDefinitionLink;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserGroupLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.UserNotificationEventLocalService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.struts.StrutsAction;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserGroupTestUtil;
import com.liferay.portal.kernel.test.util.UserNotificationEventTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowInstance;
import com.liferay.portal.kernel.workflow.WorkflowInstanceManager;
import com.liferay.portal.kernel.workflow.WorkflowTask;
import com.liferay.portal.kernel.workflow.WorkflowTaskManager;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.test.rule.SynchronousMailTestRule;

import java.io.Serializable;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Mikel Lorza
 */
@FeatureFlag("LPD-104086")
@RunWith(Arquillian.class)
public class EditContentItemCommentStrutsActionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE,
			SynchronousMailTestRule.INSTANCE);

	@Test
	public void testExecute() throws Exception {
		_testExecuteWithAnotherObjectEntry();
		_testExecuteWithJSONContentType();
		_testExecuteWithMentionedUserGroups();
		_testExecuteWithMentionedUserWithoutViewPermission();
		_testExecuteWithMentionedUsers();
		_testExecuteWithWorkflow();
	}

	private DepotEntry _addDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());
	}

	private ObjectEntry _addObjectEntry(DepotEntry depotEntry)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_WEB_CONTENT", depotEntry.getCompanyId());
		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				getObjectEntryFolderByExternalReferenceCode(
					"L_CONTENTS", depotEntry.getGroupId(),
					depotEntry.getCompanyId());

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			depotEntry.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			objectEntryFolder.getObjectEntryFolderId(),
			LocaleUtil.toLanguageId(LocaleUtil.getDefault()),
			HashMapBuilder.<String, Serializable>put(
				"content_i18n",
				HashMapBuilder.put(
					LocaleUtil.toLanguageId(LocaleUtil.getDefault()),
					RandomTestUtil.randomString()
				).build()
			).put(
				"title_i18n",
				HashMapBuilder.put(
					LocaleUtil.toLanguageId(LocaleUtil.getDefault()),
					RandomTestUtil.randomString()
				).build()
			).build(),
			ServiceContextTestUtil.getServiceContext(
				depotEntry.getGroupId(), TestPropsValues.getUserId()));

		_removeResourcePermissions(
			objectDefinition, objectEntry,
			DepotRolesConstants.ASSET_LIBRARY_MEMBER);
		_removeResourcePermissions(
			objectDefinition, objectEntry, RoleConstants.USER);

		return objectEntry;
	}

	private Role _addViewRole(ObjectEntry objectEntry, User user)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry.getObjectEntryId()), role.getRoleId(),
			new String[] {ActionKeys.VIEW});

		_userLocalService.addRoleUser(role.getRoleId(), user);

		return role;
	}

	private void _approveWorkflowTask(long commentId) throws Exception {
		List<WorkflowInstance> workflowInstances =
			_workflowInstanceManager.getWorkflowInstances(
				TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
				MBDiscussion.class.getName(), commentId, false, -1, -1, null);

		WorkflowInstance workflowInstance = workflowInstances.get(0);

		List<WorkflowTask> workflowTasks =
			_workflowTaskManager.getWorkflowTasksByWorkflowInstance(
				TestPropsValues.getCompanyId(), null,
				workflowInstance.getWorkflowInstanceId(), false, 0, 1, null);

		WorkflowTask workflowTask = workflowTasks.get(0);

		_workflowTaskManager.assignWorkflowTaskToUser(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			workflowTask.getWorkflowTaskId(), TestPropsValues.getUserId(), null,
			null, workflowInstance.getWorkflowContext());

		_workflowTaskManager.completeWorkflowTask(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			workflowTask.getWorkflowTaskId(), "approve", null,
			workflowInstance.getWorkflowContext());
	}

	private JSONObject _execute(
			String body, long commentId, Layout layout, ObjectEntry objectEntry,
			User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			ContentLayoutTestUtil.getMockHttpServletRequest(
				_companyLocalService.getCompany(TestPropsValues.getCompanyId()),
				layout.getGroup(), layout);

		mockHttpServletRequest.setParameter("body", body);

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		ThemeDisplay themeDisplay =
			(ThemeDisplay)mockHttpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		mockHttpServletRequest.setParameter(
			"className", objectDefinition.getClassName());

		mockHttpServletRequest.setParameter(
			"classPK", String.valueOf(objectEntry.getObjectEntryId()));
		mockHttpServletRequest.setParameter(
			"commentId", String.valueOf(commentId));
		mockHttpServletRequest.setRequestURI(layout.getFriendlyURL());

		PermissionChecker permissionChecker =
			PermissionCheckerFactoryUtil.create(user);

		themeDisplay.setPermissionChecker(permissionChecker);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, permissionChecker)) {

			_editContentItemCommentStrutsAction.execute(
				mockHttpServletRequest, mockHttpServletResponse);
		}

		return _jsonFactory.createJSONObject(
			mockHttpServletResponse.getContentAsString());
	}

	private String _getMentionHTML(User user) {
		return StringBundler.concat(
			"<span class=\"mention mention-user-",
			user.getExternalReferenceCode(), "\">@", user.getFullName(),
			"</span>");
	}

	private String _getMentionHTML(UserGroup userGroup) {
		return StringBundler.concat(
			"<span class=\"mention mention-usergroup-",
			userGroup.getExternalReferenceCode(), "\">@", userGroup.getName(),
			"</span>");
	}

	private int _getMentionsUserNotificationEventsCount(long userId) {
		return _userNotificationEventLocalService.
			getUserNotificationEventsCount(
				userId, MentionsPortletKeys.MENTIONS,
				UserNotificationDeliveryConstants.TYPE_WEBSITE, true, false);
	}

	private void _removeResourcePermissions(
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			String roleName)
		throws Exception {

		Role role = _roleLocalService.getRole(
			objectEntry.getCompanyId(), roleName);

		_resourcePermissionLocalService.setResourcePermissions(
			objectEntry.getCompanyId(), objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry.getObjectEntryId()), role.getRoleId(),
			new String[0]);
	}

	private void _testExecuteWithAnotherObjectEntry() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry1 = _addObjectEntry(depotEntry);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry1.getObjectDefinitionId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		long commentId = _commentManager.addComment(
			null, TestPropsValues.getUserId(), layout.getGroupId(),
			objectDefinition.getClassName(), objectEntry1.getObjectEntryId(),
			StringPool.BLANK, null, RandomTestUtil.randomString(),
			className -> serviceContext);

		User user = UserTestUtil.addUser();

		Role role = _addViewRole(objectEntry1, user);

		ObjectEntry objectEntry2 = _addObjectEntry(depotEntry);

		String mentionHTML = _getMentionHTML(user);

		JSONObject jsonObject = _execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				mentionHTML, "</p>"),
			commentId, layout, objectEntry2, TestPropsValues.getUser());

		String body = jsonObject.getString("body");

		Assert.assertTrue(body.contains(mentionHTML));

		Comment comment = _commentManager.fetchComment(commentId);

		Assert.assertEquals(
			objectEntry1.getObjectEntryId(), comment.getClassPK());

		List<UserNotificationEvent> userNotificationEvents =
			UserNotificationEventTestUtil.getUserNotificationEvents(
				user.getUserId());

		UserNotificationEvent userNotificationEvent =
			userNotificationEvents.get(0);

		JSONObject payloadJSONObject = _jsonFactory.createJSONObject(
			userNotificationEvent.getPayload());

		Assert.assertEquals(
			objectDefinition.getClassName(),
			payloadJSONObject.getString("discussionClassName"));
		Assert.assertEquals(
			objectEntry1.getObjectEntryId(),
			payloadJSONObject.getLong("discussionClassPK"));
		Assert.assertEquals(
			String.valueOf(objectEntry1.getObjectEntryId()),
			HttpComponentsUtil.getParameter(
				payloadJSONObject.getString("entryURL"), "objectEntryId",
				false));

		Assert.assertEquals(
			userNotificationEvents.toString(), 1,
			userNotificationEvents.size());

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry1);
		_objectEntryLocalService.deleteObjectEntry(objectEntry2);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user);
	}

	private void _testExecuteWithJSONContentType() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.US);
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(TestPropsValues.getUser()));
		themeDisplay.setUser(TestPropsValues.getUser());

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockHttpServletRequest.setParameter(
			"commentId", String.valueOf(RandomTestUtil.nextLong()));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.site.cms.site.initializer.internal.struts." +
					"EditContentItemCommentStrutsAction",
				LoggerTestUtil.ERROR)) {

			_editContentItemCommentStrutsAction.execute(
				mockHttpServletRequest, mockHttpServletResponse);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Throwable throwable = logEntry.getThrowable();

			Assert.assertEquals(
				NoSuchModelException.class, throwable.getClass());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		Assert.assertEquals(
			ContentTypes.APPLICATION_JSON,
			mockHttpServletResponse.getContentType());
	}

	private void _testExecuteWithMentionedUserGroups() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(depotEntry);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		long commentId = _commentManager.addComment(
			null, TestPropsValues.getUserId(), layout.getGroupId(),
			objectDefinition.getClassName(), objectEntry.getObjectEntryId(),
			StringPool.BLANK, null, RandomTestUtil.randomString(),
			className -> serviceContext);

		User user1 = UserTestUtil.addUser();

		Role role = _addViewRole(objectEntry, user1);

		User user2 = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user2);

		User user3 = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user3);

		UserGroup userGroup1 = UserGroupTestUtil.addUserGroup();

		_userGroupLocalService.addGroupUserGroup(
			depotEntry.getGroupId(), userGroup1);
		_userLocalService.addUserGroupUsers(
			userGroup1.getUserGroupId(),
			new long[] {user1.getUserId(), user2.getUserId()});

		UserGroup userGroup2 = UserGroupTestUtil.addUserGroup();

		_userGroupLocalService.addGroupUserGroup(
			depotEntry.getGroupId(), userGroup2);
		_userLocalService.addUserGroupUsers(
			userGroup2.getUserGroupId(),
			new long[] {user2.getUserId(), user3.getUserId()});

		_execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(user1), "</p>"),
			commentId, layout, objectEntry, TestPropsValues.getUser());

		_execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(user1), StringPool.SPACE,
				_getMentionHTML(userGroup1), "</p>"),
			commentId, layout, objectEntry, TestPropsValues.getUser());

		Assert.assertEquals(
			1, _getMentionsUserNotificationEventsCount(user1.getUserId()));
		Assert.assertEquals(
			1, _getMentionsUserNotificationEventsCount(user2.getUserId()));
		Assert.assertEquals(
			0, _getMentionsUserNotificationEventsCount(user3.getUserId()));

		_execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(user1), StringPool.SPACE,
				_getMentionHTML(userGroup1), StringPool.SPACE,
				_getMentionHTML(userGroup2), "</p>"),
			commentId, layout, objectEntry, TestPropsValues.getUser());

		Assert.assertEquals(
			1, _getMentionsUserNotificationEventsCount(user1.getUserId()));
		Assert.assertEquals(
			1, _getMentionsUserNotificationEventsCount(user2.getUserId()));
		Assert.assertEquals(
			1, _getMentionsUserNotificationEventsCount(user3.getUserId()));

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user1);
		_userLocalService.deleteUser(user2);
		_userLocalService.deleteUser(user3);
	}

	private void _testExecuteWithMentionedUserWithoutViewPermission()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(depotEntry);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		long commentId = _commentManager.addComment(
			null, TestPropsValues.getUserId(), layout.getGroupId(),
			objectDefinition.getClassName(), objectEntry.getObjectEntryId(),
			StringPool.BLANK, null, RandomTestUtil.randomString(),
			className -> serviceContext);

		User user1 = UserTestUtil.addUser();

		Role role = _addViewRole(objectEntry, user1);

		User user2 = UserTestUtil.addUser();

		String text = RandomTestUtil.randomString();

		JSONObject jsonObject = _execute(
			StringBundler.concat(
				"<p>", text, StringPool.SPACE, _getMentionHTML(user1),
				StringPool.SPACE, _getMentionHTML(user2), "</p>"),
			commentId, layout, objectEntry, TestPropsValues.getUser());

		String expectedBody = StringBundler.concat(
			"<p>", text, StringPool.SPACE, _getMentionHTML(user1), " @",
			user2.getFullName(), "</p>");

		Assert.assertEquals(expectedBody, jsonObject.getString("body"));

		Comment comment = _commentManager.fetchComment(commentId);

		Assert.assertEquals(expectedBody, comment.getBody());

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user1);
		_userLocalService.deleteUser(user2);
	}

	private void _testExecuteWithMentionedUsers() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(depotEntry);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		long commentId = _commentManager.addComment(
			null, TestPropsValues.getUserId(), layout.getGroupId(),
			objectDefinition.getClassName(), objectEntry.getObjectEntryId(),
			StringPool.BLANK, null, RandomTestUtil.randomString(),
			className -> serviceContext);

		User user1 = UserTestUtil.addUser();

		Role role = _addViewRole(objectEntry, user1);

		_execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(user1), "</p>"),
			commentId, layout, objectEntry, TestPropsValues.getUser());

		Assert.assertEquals(
			1,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user1.getUserId()));

		User user2 = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user2);

		_execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(user1), StringPool.SPACE,
				_getMentionHTML(user2), "</p>"),
			commentId, layout, objectEntry, TestPropsValues.getUser());

		Assert.assertEquals(
			1,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user1.getUserId()));
		Assert.assertEquals(
			1,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user2.getUserId()));

		_execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(user1), "</p>"),
			commentId, layout, objectEntry, TestPropsValues.getUser());

		Assert.assertEquals(
			1,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user1.getUserId()));
		Assert.assertEquals(
			1,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user2.getUserId()));

		_execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(user1), StringPool.SPACE,
				_getMentionHTML(user2), "</p>"),
			commentId, layout, objectEntry, TestPropsValues.getUser());

		Assert.assertEquals(
			1,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user1.getUserId()));
		Assert.assertEquals(
			2,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user2.getUserId()));

		_userLocalService.deleteRoleUser(role.getRoleId(), user1);

		String text = RandomTestUtil.randomString();

		JSONObject jsonObject = _execute(
			StringBundler.concat(
				"<p>", text, StringPool.SPACE, _getMentionHTML(user1),
				StringPool.SPACE, _getMentionHTML(user2), "</p>"),
			commentId, layout, objectEntry, TestPropsValues.getUser());

		Assert.assertEquals(
			StringBundler.concat(
				"<p>", text, " @", user1.getFullName(), StringPool.SPACE,
				_getMentionHTML(user2), "</p>"),
			jsonObject.getString("body"));

		Assert.assertEquals(
			1,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user1.getUserId()));
		Assert.assertEquals(
			2,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user2.getUserId()));

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user1);
		_userLocalService.deleteUser(user2);
	}

	private void _testExecuteWithWorkflow() throws Exception {
		WorkflowDefinitionLink workflowDefinitionLink =
			_workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
				TestPropsValues.getUserId(), TestPropsValues.getCompanyId(), 0,
				MBDiscussion.class.getName(), 0, 0, "Single Approver", 1);

		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(depotEntry);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		long commentId = _commentManager.addComment(
			null, TestPropsValues.getUserId(), layout.getGroupId(),
			objectDefinition.getClassName(), objectEntry.getObjectEntryId(),
			StringPool.BLANK, null, RandomTestUtil.randomString(),
			className -> serviceContext);

		_approveWorkflowTask(commentId);

		User user1 = UserTestUtil.addUser();

		Role role = _addViewRole(objectEntry, user1);

		_execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(user1), "</p>"),
			commentId, layout, objectEntry, TestPropsValues.getUser());

		Assert.assertEquals(
			0,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user1.getUserId()));

		_approveWorkflowTask(commentId);

		List<UserNotificationEvent> userNotificationEvents =
			UserNotificationEventTestUtil.getUserNotificationEvents(
				user1.getUserId());

		UserNotificationEvent userNotificationEvent =
			userNotificationEvents.get(0);

		JSONObject payloadJSONObject = _jsonFactory.createJSONObject(
			userNotificationEvent.getPayload());

		Assert.assertEquals(
			objectDefinition.getClassName(),
			payloadJSONObject.getString("discussionClassName"));
		Assert.assertEquals(
			objectEntry.getObjectEntryId(),
			payloadJSONObject.getLong("discussionClassPK"));

		Assert.assertEquals(
			userNotificationEvents.toString(), 1,
			userNotificationEvents.size());

		User user2 = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user2);

		_execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(user1), StringPool.SPACE,
				_getMentionHTML(user2), "</p>"),
			commentId, layout, objectEntry, TestPropsValues.getUser());

		_approveWorkflowTask(commentId);

		Assert.assertEquals(
			1,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user1.getUserId()));
		Assert.assertEquals(
			1,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user2.getUserId()));

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user1);
		_userLocalService.deleteUser(user2);
		_workflowDefinitionLinkLocalService.deleteWorkflowDefinitionLink(
			workflowDefinitionLink);
	}

	@Inject
	private CommentManager _commentManager;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject(filter = "path=/cms/edit_content_item_comment")
	private StrutsAction _editContentItemCommentStrutsAction;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserGroupLocalService _userGroupLocalService;

	@Inject
	private UserLocalService _userLocalService;

	@Inject
	private UserNotificationEventLocalService
		_userNotificationEventLocalService;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

	@Inject
	private WorkflowInstanceManager _workflowInstanceManager;

	@Inject
	private WorkflowTaskManager _workflowTaskManager;

}