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
import com.liferay.object.constants.ObjectPortletKeys;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.test.util.ObjectEntryTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.comment.Comment;
import com.liferay.portal.kernel.comment.CommentManager;
import com.liferay.portal.kernel.exception.NoSuchClassNameException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.ClassName;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroup;
import com.liferay.portal.kernel.model.UserNotificationDeliveryConstants;
import com.liferay.portal.kernel.model.UserNotificationEvent;
import com.liferay.portal.kernel.notifications.UserNotificationDefinition;
import com.liferay.portal.kernel.notifications.UserNotificationFeedEntry;
import com.liferay.portal.kernel.notifications.UserNotificationManagerUtil;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserGroupLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.UserNotificationDeliveryLocalService;
import com.liferay.portal.kernel.service.UserNotificationEventLocalService;
import com.liferay.portal.kernel.struts.StrutsAction;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserGroupTestUtil;
import com.liferay.portal.kernel.test.util.UserNotificationEventTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.mail.MailMessage;
import com.liferay.portal.test.mail.MailServiceTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.test.rule.SynchronousMailTestRule;
import com.liferay.subscription.model.Subscription;
import com.liferay.subscription.service.SubscriptionLocalService;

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
 * @author Jan Brychta
 */
@RunWith(Arquillian.class)
public class AddContentItemCommentStrutsActionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE,
			SynchronousMailTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-119854")
	public void testExecute() throws Exception {
		_testExecuteDeletesNotificationOfDeletedContent();
		_testExecuteDoesNotCreateAssetSubscription();
		_testExecuteDoesNotDuplicateSubscription();
		_testExecuteDoesNotNotifySubscriberWhoOptedOut();
		_testExecuteDoesNotNotifySubscriberWithoutViewPermission();
		_testExecuteDoesNotSubscribeFolderSubscriberToCommentThread();
		_testExecuteKeepsAssetAndCommentSubscriptionsIndependent();
		_testExecuteNotifiesCommentThreadAuthor();
		_testExecuteNotifiesCommentThreadSubscribers();
		_testExecuteSubscribesCommenterToCommentThread();
		_testExecuteSubscribesEachThreadSeparately();
		_testExecuteSubscribesReplierToCommentThread();
		_testExecuteWithJSONContentType();
		_testExecuteWithMentionedAuthor();
		_testExecuteWithMentionedUser();
		_testExecuteWithMentionedUserGroup();
		_testExecuteWithMentionedUserGroupInCompanyScopedObjectEntry();
		_testExecuteWithMentionedUserGroupWithoutSpaceMembership();
		_testExecuteWithMentionedUserGroups();
		_testExecuteWithMentionedUserInObjectEntryGroup();
		_testExecuteWithMentionedUserOutsideSpace();
		_testExecuteWithMentionedUserWithoutViewPermission();
		_testExecuteWithMentionedUsers();
		_testExecuteWithoutModelResource();
	}

	private DepotEntry _addDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());
	}

	private ObjectEntry _addObjectEntry(DepotEntry depotEntry, String title)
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
					LocaleUtil.toLanguageId(LocaleUtil.getDefault()), title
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

	private JSONObject _execute(
			String body, Layout layout, ObjectEntry objectEntry, User user)
		throws Exception {

		return _execute(body, layout, objectEntry, user, 0);
	}

	private JSONObject _execute(
			String body, Layout layout, ObjectEntry objectEntry, User user,
			long parentCommentId)
		throws Exception {

		MockHttpServletResponse mockHttpServletResponse = _executeAction(
			body, layout, objectEntry, user, parentCommentId);

		return _jsonFactory.createJSONObject(
			mockHttpServletResponse.getContentAsString());
	}

	private MockHttpServletResponse _executeAction(
			String body, Layout layout, ObjectEntry objectEntry, User user)
		throws Exception {

		return _executeAction(body, layout, objectEntry, user, 0);
	}

	private MockHttpServletResponse _executeAction(
			String body, Layout layout, ObjectEntry objectEntry, User user,
			long parentCommentId)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		return _executeAction(
			body, objectDefinition.getClassName(),
			objectEntry.getObjectEntryId(), layout, user, parentCommentId);
	}

	private MockHttpServletResponse _executeAction(
			String body, String className, long classPK, Layout layout,
			User user, long parentCommentId)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			ContentLayoutTestUtil.getMockHttpServletRequest(
				_companyLocalService.getCompany(TestPropsValues.getCompanyId()),
				layout.getGroup(), layout);

		ThemeDisplay themeDisplay =
			(ThemeDisplay)mockHttpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		mockHttpServletRequest.setParameter("body", body);
		mockHttpServletRequest.setParameter("className", className);
		mockHttpServletRequest.setParameter("classPK", String.valueOf(classPK));
		mockHttpServletRequest.setParameter(
			"parentCommentId", String.valueOf(parentCommentId));
		mockHttpServletRequest.setRequestURI(layout.getFriendlyURL());

		PermissionChecker permissionChecker =
			PermissionCheckerFactoryUtil.create(user);

		themeDisplay.setPermissionChecker(permissionChecker);

		themeDisplay.setUser(user);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, permissionChecker)) {

			_addContentItemCommentStrutsAction.execute(
				mockHttpServletRequest, mockHttpServletResponse);
		}

		return mockHttpServletResponse;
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

	private long _getRootCommentId(long commentId) {
		Comment comment = _commentManager.fetchComment(commentId);

		while (true) {
			Comment parentComment = _commentManager.fetchComment(
				comment.getParentCommentId());

			if (parentComment.isRoot()) {
				break;
			}

			comment = parentComment;
		}

		return comment.getCommentId();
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

	private void _testExecuteDeletesNotificationOfDeletedContent()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			depotEntry, RandomTestUtil.randomString());

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		JSONObject rootJSONObject = _execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser());

		long rootCommentId = _getRootCommentId(
			rootJSONObject.getLong("commentId"));

		User subscriberUser = UserTestUtil.addUser();

		Role subscriberRole = _addViewRole(objectEntry, subscriberUser);

		_subscriptionLocalService.addSubscription(
			subscriberUser.getUserId(), layout.getGroupId(),
			Comment.class.getName(), rootCommentId);

		_execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser(), rootCommentId);

		List<UserNotificationEvent> userNotificationEvents =
			UserNotificationEventTestUtil.getUserNotificationEvents(
				subscriberUser.getUserId());

		UserNotificationEvent userNotificationEvent =
			userNotificationEvents.get(0);

		UserNotificationManagerUtil.interpret(
			StringPool.BLANK, userNotificationEvent,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertNotNull(
			_userNotificationEventLocalService.fetchUserNotificationEvent(
				userNotificationEvent.getUserNotificationEventId()));

		_objectEntryLocalService.deleteObjectEntry(objectEntry);

		UserNotificationManagerUtil.interpret(
			StringPool.BLANK, userNotificationEvent,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertNull(
			_userNotificationEventLocalService.fetchUserNotificationEvent(
				userNotificationEvent.getUserNotificationEventId()));

		Assert.assertEquals(
			userNotificationEvents.toString(), 1,
			userNotificationEvents.size());

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_roleLocalService.deleteRole(subscriberRole);
		_userLocalService.deleteUser(subscriberUser);
	}

	private void _testExecuteDoesNotCreateAssetSubscription() throws Exception {
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectDefinition);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		_execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser());

		Assert.assertNull(
			_subscriptionLocalService.fetchSubscription(
				TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
				objectDefinition.getClassName(),
				objectEntry.getObjectEntryId()));

		_layoutLocalService.deleteLayout(layout);
		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	private void _testExecuteDoesNotDuplicateSubscription() throws Exception {
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectDefinition);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		JSONObject jsonObject = _execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser());

		long commentId = jsonObject.getLong("commentId");

		_execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser(), commentId);

		List<Subscription> subscriptions =
			_subscriptionLocalService.getSubscriptions(
				TestPropsValues.getCompanyId(), Comment.class.getName(),
				_getRootCommentId(commentId));

		Assert.assertEquals(subscriptions.toString(), 1, subscriptions.size());

		_layoutLocalService.deleteLayout(layout);
		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	private void _testExecuteDoesNotNotifySubscriberWhoOptedOut()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			depotEntry, RandomTestUtil.randomString());

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		JSONObject rootJSONObject = _execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser());

		long rootCommentId = _getRootCommentId(
			rootJSONObject.getLong("commentId"));

		User subscriberUser = UserTestUtil.addUser();

		Role subscriberRole = _addViewRole(objectEntry, subscriberUser);

		_subscriptionLocalService.addSubscription(
			subscriberUser.getUserId(), layout.getGroupId(),
			Comment.class.getName(), rootCommentId);

		_userNotificationDeliveryLocalService.addUserNotificationDelivery(
			subscriberUser.getUserId(), ObjectPortletKeys.CMS_OBJECT_ENTRY, 0,
			UserNotificationDefinition.NOTIFICATION_TYPE_ADD_ENTRY,
			UserNotificationDeliveryConstants.TYPE_WEBSITE, false);

		_execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser(), rootCommentId);

		Assert.assertEquals(
			0,
			UserNotificationEventTestUtil.getUserNotificationEvents(
				subscriberUser.getUserId()
			).size());

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_roleLocalService.deleteRole(subscriberRole);
		_userLocalService.deleteUser(subscriberUser);
	}

	private void _testExecuteDoesNotNotifySubscriberWithoutViewPermission()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			depotEntry, RandomTestUtil.randomString());

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		JSONObject rootJSONObject = _execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser());

		long rootCommentId = _getRootCommentId(
			rootJSONObject.getLong("commentId"));

		User subscriberUser = UserTestUtil.addUser();

		_subscriptionLocalService.addSubscription(
			subscriberUser.getUserId(), layout.getGroupId(),
			Comment.class.getName(), rootCommentId);

		_execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser(), rootCommentId);

		Assert.assertEquals(
			0,
			UserNotificationEventTestUtil.getUserNotificationEvents(
				subscriberUser.getUserId()
			).size());

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_userLocalService.deleteUser(subscriberUser);
	}

	private void _testExecuteDoesNotSubscribeFolderSubscriberToCommentThread()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			depotEntry, RandomTestUtil.randomString());

		User user = UserTestUtil.addUser();

		_subscriptionLocalService.addSubscription(
			user.getUserId(), depotEntry.getGroupId(),
			ObjectEntryFolder.class.getName(),
			objectEntry.getObjectEntryFolderId());

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		JSONObject jsonObject = _execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser());

		long commentId = jsonObject.getLong("commentId");

		List<Subscription> subscriptions =
			_subscriptionLocalService.getSubscriptions(
				TestPropsValues.getCompanyId(), Comment.class.getName(),
				_getRootCommentId(commentId));

		Subscription subscription = subscriptions.get(0);

		Assert.assertEquals(
			subscriptions.toString(), TestPropsValues.getUserId(),
			subscription.getUserId());

		Assert.assertEquals(subscriptions.toString(), 1, subscriptions.size());

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_userLocalService.deleteUser(user);
	}

	private void _testExecuteKeepsAssetAndCommentSubscriptionsIndependent()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectDefinition);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		_subscriptionLocalService.addSubscription(
			TestPropsValues.getUserId(), layout.getGroupId(),
			objectDefinition.getClassName(), objectEntry.getObjectEntryId());

		JSONObject jsonObject = _execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser());

		long rootCommentId = _getRootCommentId(jsonObject.getLong("commentId"));

		_subscriptionLocalService.deleteSubscription(
			TestPropsValues.getUserId(), objectDefinition.getClassName(),
			objectEntry.getObjectEntryId());

		Assert.assertNotNull(
			_subscriptionLocalService.fetchSubscription(
				TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
				Comment.class.getName(), rootCommentId));

		_subscriptionLocalService.addSubscription(
			TestPropsValues.getUserId(), layout.getGroupId(),
			objectDefinition.getClassName(), objectEntry.getObjectEntryId());

		_subscriptionLocalService.deleteSubscription(
			TestPropsValues.getUserId(), Comment.class.getName(),
			rootCommentId);

		Assert.assertNotNull(
			_subscriptionLocalService.fetchSubscription(
				TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
				objectDefinition.getClassName(),
				objectEntry.getObjectEntryId()));

		_layoutLocalService.deleteLayout(layout);
		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	private void _testExecuteNotifiesCommentThreadAuthor() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		String title = RandomTestUtil.randomString();

		ObjectEntry objectEntry = _addObjectEntry(depotEntry, title);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		User authorUser = UserTestUtil.addUser();

		Role authorRole = _addViewRole(objectEntry, authorUser);

		RoleTestUtil.addResourcePermission(
			authorRole, objectEntry.getModelClassName(),
			ResourceConstants.SCOPE_GROUP,
			String.valueOf(depotEntry.getGroupId()), ActionKeys.ADD_DISCUSSION);

		JSONObject rootJSONObject = _execute(
			RandomTestUtil.randomString(), layout, objectEntry, authorUser);

		User replierUser = TestPropsValues.getUser();

		_execute(
			RandomTestUtil.randomString(), layout, objectEntry, replierUser,
			_getRootCommentId(rootJSONObject.getLong("commentId")));

		List<UserNotificationEvent> userNotificationEvents =
			UserNotificationEventTestUtil.getUserNotificationEvents(
				authorUser.getUserId());

		UserNotificationFeedEntry userNotificationFeedEntry =
			UserNotificationManagerUtil.interpret(
				StringPool.BLANK, userNotificationEvents.get(0),
				ServiceContextTestUtil.getServiceContext());

		String body = userNotificationFeedEntry.getBody();

		Assert.assertTrue(
			body,
			body.contains(
				StringBundler.concat(
					replierUser.getFullName(), " replied to your comment on ",
					title, ".")));

		Assert.assertEquals(
			userNotificationEvents.toString(), 1,
			userNotificationEvents.size());

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_roleLocalService.deleteRole(authorRole);
		_userLocalService.deleteUser(authorUser);
	}

	private void _testExecuteNotifiesCommentThreadSubscribers()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry();

		String title = RandomTestUtil.randomString();

		ObjectEntry objectEntry = _addObjectEntry(depotEntry, title);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		JSONObject rootJSONObject = _execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser());

		long rootCommentId = _getRootCommentId(
			rootJSONObject.getLong("commentId"));

		User subscriberUser = UserTestUtil.addUser();

		Role subscriberRole = _addViewRole(objectEntry, subscriberUser);

		_subscriptionLocalService.addSubscription(
			subscriberUser.getUserId(), layout.getGroupId(),
			Comment.class.getName(), rootCommentId);

		User replierUser = UserTestUtil.addUser();

		Role replierRole = _addViewRole(objectEntry, replierUser);

		RoleTestUtil.addResourcePermission(
			replierRole, objectEntry.getModelClassName(),
			ResourceConstants.SCOPE_GROUP,
			String.valueOf(depotEntry.getGroupId()), ActionKeys.ADD_DISCUSSION);

		_subscriptionLocalService.addSubscription(
			replierUser.getUserId(), layout.getGroupId(),
			Comment.class.getName(), rootCommentId);

		_execute(
			RandomTestUtil.randomString(), layout, objectEntry, replierUser,
			rootCommentId);

		List<UserNotificationEvent> userNotificationEvents =
			UserNotificationEventTestUtil.getUserNotificationEvents(
				subscriberUser.getUserId());

		UserNotificationEvent userNotificationEvent =
			userNotificationEvents.get(0);

		JSONObject payloadJSONObject = _jsonFactory.createJSONObject(
			userNotificationEvent.getPayload());

		Assert.assertEquals(title, payloadJSONObject.getString("entryTitle"));

		UserNotificationFeedEntry userNotificationFeedEntry =
			UserNotificationManagerUtil.interpret(
				StringPool.BLANK, userNotificationEvent,
				ServiceContextTestUtil.getServiceContext());

		String body = userNotificationFeedEntry.getBody();

		Assert.assertTrue(
			body,
			body.contains(
				StringBundler.concat(
					replierUser.getFullName(),
					" replied in a thread you follow on ", title, ".")));

		Assert.assertEquals(
			userNotificationEvents.toString(), 1,
			userNotificationEvents.size());

		Assert.assertEquals(
			0,
			UserNotificationEventTestUtil.getUserNotificationEvents(
				replierUser.getUserId()
			).size());

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_roleLocalService.deleteRole(replierRole);
		_roleLocalService.deleteRole(subscriberRole);
		_userLocalService.deleteUser(replierUser);
		_userLocalService.deleteUser(subscriberUser);
	}

	private void _testExecuteSubscribesCommenterToCommentThread()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectDefinition);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		JSONObject jsonObject = _execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser());

		long commentId = jsonObject.getLong("commentId");

		List<Subscription> subscriptions =
			_subscriptionLocalService.getSubscriptions(
				TestPropsValues.getCompanyId(), Comment.class.getName(),
				_getRootCommentId(commentId));

		Subscription subscription = subscriptions.get(0);

		Assert.assertEquals(
			subscriptions.toString(), TestPropsValues.getUserId(),
			subscription.getUserId());

		Assert.assertEquals(subscriptions.toString(), 1, subscriptions.size());

		_layoutLocalService.deleteLayout(layout);
		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	private void _testExecuteSubscribesEachThreadSeparately() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			depotEntry, RandomTestUtil.randomString());

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		User user2 = UserTestUtil.addUser();

		Role role2 = _addViewRole(objectEntry, user2);

		RoleTestUtil.addResourcePermission(
			role2, objectEntry.getModelClassName(),
			ResourceConstants.SCOPE_GROUP,
			String.valueOf(depotEntry.getGroupId()), ActionKeys.ADD_DISCUSSION);

		User user3 = UserTestUtil.addUser();

		Role role3 = _addViewRole(objectEntry, user3);

		RoleTestUtil.addResourcePermission(
			role3, objectEntry.getModelClassName(),
			ResourceConstants.SCOPE_GROUP,
			String.valueOf(depotEntry.getGroupId()), ActionKeys.ADD_DISCUSSION);

		JSONObject threadAJSONObject = _execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser());

		long threadACommentId = threadAJSONObject.getLong("commentId");

		JSONObject threadBJSONObject = _execute(
			RandomTestUtil.randomString(), layout, objectEntry, user2);

		long threadBCommentId = threadBJSONObject.getLong("commentId");

		_execute(
			RandomTestUtil.randomString(), layout, objectEntry, user3,
			threadACommentId);

		long rootThreadACommentId = _getRootCommentId(threadACommentId);
		long rootThreadBCommentId = _getRootCommentId(threadBCommentId);

		Assert.assertNotEquals(rootThreadACommentId, rootThreadBCommentId);

		List<Subscription> threadASubscriptions =
			_subscriptionLocalService.getSubscriptions(
				TestPropsValues.getCompanyId(), Comment.class.getName(),
				rootThreadACommentId);

		Assert.assertEquals(
			threadASubscriptions.toString(), 2, threadASubscriptions.size());

		List<Subscription> threadBSubscriptions =
			_subscriptionLocalService.getSubscriptions(
				TestPropsValues.getCompanyId(), Comment.class.getName(),
				rootThreadBCommentId);

		Subscription threadBSubscription = threadBSubscriptions.get(0);

		Assert.assertEquals(
			threadBSubscriptions.toString(), user2.getUserId(),
			threadBSubscription.getUserId());

		Assert.assertEquals(
			threadBSubscriptions.toString(), 1, threadBSubscriptions.size());

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_roleLocalService.deleteRole(role2);
		_roleLocalService.deleteRole(role3);
		_userLocalService.deleteUser(user2);
		_userLocalService.deleteUser(user3);
	}

	private void _testExecuteSubscribesReplierToCommentThread()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			depotEntry, RandomTestUtil.randomString());

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		User user = UserTestUtil.addUser();

		Role role = _addViewRole(objectEntry, user);

		RoleTestUtil.addResourcePermission(
			role, objectEntry.getModelClassName(),
			ResourceConstants.SCOPE_GROUP,
			String.valueOf(depotEntry.getGroupId()), ActionKeys.ADD_DISCUSSION);

		JSONObject jsonObject = _execute(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser());

		long commentId = jsonObject.getLong("commentId");

		_execute(
			RandomTestUtil.randomString(), layout, objectEntry, user,
			commentId);

		List<Subscription> subscriptions =
			_subscriptionLocalService.getSubscriptions(
				TestPropsValues.getCompanyId(), Comment.class.getName(),
				_getRootCommentId(commentId));

		Assert.assertEquals(subscriptions.toString(), 2, subscriptions.size());

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user);
	}

	private void _testExecuteWithJSONContentType() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			depotEntry, RandomTestUtil.randomString());

		MockHttpServletResponse mockHttpServletResponse = _executeAction(
			RandomTestUtil.randomString(), layout, objectEntry,
			TestPropsValues.getUser());

		String contentType = GetterUtil.getString(
			mockHttpServletResponse.getContentType());

		Assert.assertTrue(
			contentType.startsWith(ContentTypes.APPLICATION_JSON));

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
	}

	private void _testExecuteWithMentionedAuthor() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			depotEntry, RandomTestUtil.randomString());

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		int userNotificationEventsCount =
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				TestPropsValues.getUserId());

		_execute(
			_getMentionHTML(TestPropsValues.getUser()), layout, objectEntry,
			TestPropsValues.getUser());

		Assert.assertEquals(
			userNotificationEventsCount,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				TestPropsValues.getUserId()));

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
	}

	private void _testExecuteWithMentionedUser() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		String title = RandomTestUtil.randomString();

		ObjectEntry objectEntry = _addObjectEntry(depotEntry, title);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		String screenName = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		User user1 = UserTestUtil.addUser(
			RandomTestUtil.randomString(), LocaleUtil.getDefault(), screenName,
			RandomTestUtil.randomString(), null);

		Role role1 = _addViewRole(objectEntry, user1);

		User user2 = UserTestUtil.addUser(screenName);

		Role role2 = _addViewRole(objectEntry, user2);

		JSONObject jsonObject = _execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(user1), "</p>"),
			layout, objectEntry, TestPropsValues.getUser());

		List<UserNotificationEvent> userNotificationEvents =
			UserNotificationEventTestUtil.getUserNotificationEvents(
				user1.getUserId());

		UserNotificationEvent userNotificationEvent =
			userNotificationEvents.get(0);

		JSONObject payloadJSONObject = _jsonFactory.createJSONObject(
			userNotificationEvent.getPayload());

		Assert.assertEquals(
			jsonObject.getLong("commentId"),
			payloadJSONObject.getLong("classPK"));

		String entryURL = payloadJSONObject.getString("entryURL");

		String path = HttpComponentsUtil.getPath(entryURL);

		Assert.assertTrue(
			path.endsWith(GroupConstants.CMS_FRIENDLY_URL + "/view-asset"));

		Assert.assertEquals(
			jsonObject.getString("commentId"),
			HttpComponentsUtil.getParameter(entryURL, "messageId", false));
		Assert.assertEquals(
			String.valueOf(objectEntry.getObjectEntryId()),
			HttpComponentsUtil.getParameter(entryURL, "objectEntryId", false));

		UserNotificationFeedEntry userNotificationFeedEntry =
			UserNotificationManagerUtil.interpret(
				StringPool.BLANK, userNotificationEvent,
				ServiceContextTestUtil.getServiceContext());

		String body = userNotificationFeedEntry.getBody();

		Assert.assertEquals(
			userNotificationEvents.toString(), 1,
			userNotificationEvents.size());

		User author = TestPropsValues.getUser();

		Assert.assertTrue(
			body.contains(
				StringBundler.concat(
					author.getFullName(), " mentioned you in a comment on ",
					title, ".")));

		payloadJSONObject.remove("discussionClassName");
		payloadJSONObject.remove("discussionClassPK");

		userNotificationEvent =
			_userNotificationEventLocalService.addUserNotificationEvent(
				user1.getUserId(), userNotificationEvent.getType(),
				System.currentTimeMillis(),
				userNotificationEvent.getDeliveryType(), 0,
				payloadJSONObject.toString(), false,
				ServiceContextTestUtil.getServiceContext());

		userNotificationFeedEntry = UserNotificationManagerUtil.interpret(
			StringPool.BLANK, userNotificationEvent,
			ServiceContextTestUtil.getServiceContext());

		body = userNotificationFeedEntry.getBody();

		Assert.assertTrue(
			body.contains(
				StringBundler.concat(
					author.getFullName(), " mentioned you in a comment on ",
					title, ".")));

		Assert.assertEquals(
			0,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user2.getUserId()));

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_roleLocalService.deleteRole(role1);
		_roleLocalService.deleteRole(role2);
		_userLocalService.deleteUser(user1);
		_userLocalService.deleteUser(user2);
	}

	private void _testExecuteWithMentionedUserGroup() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		String title = RandomTestUtil.randomString();

		ObjectEntry objectEntry = _addObjectEntry(depotEntry, title);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userGroupLocalService.addGroupUserGroup(
			depotEntry.getGroupId(), userGroup);

		User author = UserTestUtil.addUser();

		Role authorRole = _addViewRole(objectEntry, author);

		RoleTestUtil.addResourcePermission(
			authorRole, objectEntry.getModelClassName(),
			ResourceConstants.SCOPE_GROUP,
			String.valueOf(depotEntry.getGroupId()), ActionKeys.ADD_DISCUSSION);

		User user1 = UserTestUtil.addUser();

		Role role1 = _addViewRole(objectEntry, user1);

		User user2 = UserTestUtil.addUser();

		User user3 = UserTestUtil.addUser();

		Role role3 = _addViewRole(objectEntry, user3);

		_userLocalService.updateStatus(
			user3.getUserId(), WorkflowConstants.STATUS_INACTIVE,
			ServiceContextTestUtil.getServiceContext());

		_userLocalService.addUserGroupUsers(
			userGroup.getUserGroupId(),
			new long[] {
				author.getUserId(), user1.getUserId(), user2.getUserId(),
				user3.getUserId()
			});

		String body = StringBundler.concat(
			"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
			_getMentionHTML(userGroup), "</p>");

		JSONObject jsonObject = _execute(body, layout, objectEntry, author);

		Assert.assertEquals(body, jsonObject.getString("body"));

		List<UserNotificationEvent> userNotificationEvents =
			_userNotificationEventLocalService.getUserNotificationEvents(
				user1.getUserId(), MentionsPortletKeys.MENTIONS, 0, true);

		UserNotificationFeedEntry userNotificationFeedEntry =
			UserNotificationManagerUtil.interpret(
				StringPool.BLANK, userNotificationEvents.get(0),
				ServiceContextTestUtil.getServiceContext());

		String userNotificationFeedEntryBody =
			userNotificationFeedEntry.getBody();

		Assert.assertTrue(
			userNotificationFeedEntryBody.contains(
				StringBundler.concat(
					author.getFullName(), " mentioned ", userGroup.getName(),
					" in a comment on ", title, ".")));

		Assert.assertEquals(
			userNotificationEvents.toString(), 1,
			userNotificationEvents.size());

		MailMessage mailMessage = MailServiceTestUtil.getLastMailMessage();

		String to = mailMessage.getFirstHeaderValue("To");

		Assert.assertTrue(to.contains(user1.getEmailAddress()));

		Assert.assertEquals(
			StringBundler.concat(
				author.getFullName(), " Mentioned ", userGroup.getName(),
				" in a Comment"),
			mailMessage.getFirstHeaderValue("Subject"));

		String mailMessageBody = mailMessage.getBody();

		Assert.assertTrue(
			mailMessageBody.contains(
				StringBundler.concat(
					author.getFullName(), " mentioned ", userGroup.getName(),
					" in the following comment:")));

		Assert.assertEquals(
			0, _getMentionsUserNotificationEventsCount(author.getUserId()));
		Assert.assertEquals(
			0, _getMentionsUserNotificationEventsCount(user2.getUserId()));
		Assert.assertEquals(
			0, _getMentionsUserNotificationEventsCount(user3.getUserId()));

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_roleLocalService.deleteRole(authorRole);
		_roleLocalService.deleteRole(role1);
		_roleLocalService.deleteRole(role3);
		_userLocalService.deleteUser(author);
		_userLocalService.deleteUser(user1);
		_userLocalService.deleteUser(user2);
		_userLocalService.deleteUser(user3);
	}

	private void _testExecuteWithMentionedUserGroupInCompanyScopedObjectEntry()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectDefinition);

		Group group = GroupTestUtil.addGroup();

		group.setClassNameId(
			PortalUtil.getClassNameId(objectDefinition.getClassName()));
		group.setClassPK(objectEntry.getObjectEntryId());

		group = _groupLocalService.updateGroup(group);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userGroupLocalService.addGroupUserGroup(group.getGroupId(), userGroup);

		User user = UserTestUtil.addUser();

		Role role = _addViewRole(objectEntry, user);

		_userLocalService.addUserGroupUser(userGroup.getUserGroupId(), user);

		String body = StringBundler.concat(
			"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
			_getMentionHTML(userGroup), "</p>");

		JSONObject jsonObject = _execute(
			body, layout, objectEntry, TestPropsValues.getUser());

		Assert.assertEquals(body, jsonObject.getString("body"));

		Assert.assertEquals(
			1, _getMentionsUserNotificationEventsCount(user.getUserId()));

		_groupLocalService.deleteGroup(group);
		_layoutLocalService.deleteLayout(layout);
		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user);
	}

	private void _testExecuteWithMentionedUserGroupWithoutSpaceMembership()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			depotEntry, RandomTestUtil.randomString());

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		User user = UserTestUtil.addUser();

		Role role = _addViewRole(objectEntry, user);

		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userLocalService.addUserGroupUser(userGroup.getUserGroupId(), user);

		String text = RandomTestUtil.randomString();

		JSONObject jsonObject = _execute(
			StringBundler.concat(
				"<p>", text, StringPool.SPACE, _getMentionHTML(userGroup),
				"</p>"),
			layout, objectEntry, TestPropsValues.getUser());

		Assert.assertEquals(
			StringBundler.concat(
				"<p>", text, " @", userGroup.getName(), "</p>"),
			jsonObject.getString("body"));

		Assert.assertEquals(
			0, _getMentionsUserNotificationEventsCount(user.getUserId()));

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user);
	}

	private void _testExecuteWithMentionedUserGroups() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			depotEntry, RandomTestUtil.randomString());

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		User user1 = UserTestUtil.addUser();

		Role role1 = _addViewRole(objectEntry, user1);

		User user2 = UserTestUtil.addUser();

		Role role2 = _addViewRole(objectEntry, user2);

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
			new long[] {user1.getUserId(), user2.getUserId()});

		_execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(userGroup1), StringPool.SPACE,
				_getMentionHTML(user2), StringPool.SPACE,
				_getMentionHTML(userGroup2), "</p>"),
			layout, objectEntry, TestPropsValues.getUser());

		Assert.assertEquals(
			1, _getMentionsUserNotificationEventsCount(user1.getUserId()));

		List<UserNotificationEvent> userNotificationEvents =
			_userNotificationEventLocalService.getUserNotificationEvents(
				user2.getUserId(), MentionsPortletKeys.MENTIONS, 0, true);

		UserNotificationEvent userNotificationEvent =
			userNotificationEvents.get(0);

		JSONObject payloadJSONObject = _jsonFactory.createJSONObject(
			userNotificationEvent.getPayload());

		Assert.assertFalse(payloadJSONObject.has("userGroupName"));

		Assert.assertEquals(
			userNotificationEvents.toString(), 1,
			userNotificationEvents.size());

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_roleLocalService.deleteRole(role1);
		_roleLocalService.deleteRole(role2);
		_userLocalService.deleteUser(user1);
		_userLocalService.deleteUser(user2);
	}

	private void _testExecuteWithMentionedUserInObjectEntryGroup()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectDefinition);

		Group group = GroupTestUtil.addGroup();

		group.setClassNameId(
			PortalUtil.getClassNameId(objectDefinition.getClassName()));
		group.setClassPK(objectEntry.getObjectEntryId());

		group = _groupLocalService.updateGroup(group);

		User user = UserTestUtil.addUser(group.getGroupId());

		Role role = _addViewRole(objectEntry, user);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		JSONObject jsonObject = _execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(user), "</p>"),
			layout, objectEntry, TestPropsValues.getUser());

		List<UserNotificationEvent> userNotificationEvents =
			UserNotificationEventTestUtil.getUserNotificationEvents(
				user.getUserId());

		UserNotificationEvent userNotificationEvent =
			userNotificationEvents.get(0);

		JSONObject payloadJSONObject = _jsonFactory.createJSONObject(
			userNotificationEvent.getPayload());

		String entryURL = payloadJSONObject.getString("entryURL");

		String path = HttpComponentsUtil.getPath(entryURL);

		Assert.assertTrue(path.endsWith(group.getFriendlyURL()));

		Assert.assertEquals(
			jsonObject.getString("commentId"),
			HttpComponentsUtil.getParameter(entryURL, "messageId", false));

		Assert.assertEquals(
			userNotificationEvents.toString(), 1,
			userNotificationEvents.size());

		_groupLocalService.deleteGroup(group);
		_layoutLocalService.deleteLayout(layout);
		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user);
	}

	private void _testExecuteWithMentionedUserOutsideSpace() throws Exception {
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectDefinition);

		User user = UserTestUtil.addUser();

		Role role = _addViewRole(objectEntry, user);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		_execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(user), "</p>"),
			layout, objectEntry, TestPropsValues.getUser());

		List<UserNotificationEvent> userNotificationEvents =
			UserNotificationEventTestUtil.getUserNotificationEvents(
				user.getUserId());

		UserNotificationEvent userNotificationEvent =
			userNotificationEvents.get(0);

		JSONObject payloadJSONObject = _jsonFactory.createJSONObject(
			userNotificationEvent.getPayload());

		String entryURL = payloadJSONObject.getString("entryURL");

		String path = HttpComponentsUtil.getPath(entryURL);

		Assert.assertTrue(
			path.endsWith(
				GroupConstants.CMS_FRIENDLY_URL + "/edit_content_item"));

		Assert.assertEquals(
			StringPool.BLANK,
			HttpComponentsUtil.getParameter(entryURL, "p_l_mode", false));

		Assert.assertEquals(
			userNotificationEvents.toString(), 1,
			userNotificationEvents.size());

		_layoutLocalService.deleteLayout(layout);
		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user);
	}

	private void _testExecuteWithMentionedUserWithoutViewPermission()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			depotEntry, RandomTestUtil.randomString());

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		User user = UserTestUtil.addUser();

		String text = RandomTestUtil.randomString();

		JSONObject jsonObject = _execute(
			StringBundler.concat(
				"<p>", text, StringPool.SPACE, _getMentionHTML(user), "</p>"),
			layout, objectEntry, TestPropsValues.getUser());

		Assert.assertEquals(
			StringBundler.concat("<p>", text, " @", user.getFullName(), "</p>"),
			jsonObject.getString("body"));

		Assert.assertEquals(
			0,
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user.getUserId()));

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_userLocalService.deleteUser(user);
	}

	private void _testExecuteWithMentionedUsers() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			depotEntry, RandomTestUtil.randomString());

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		User user1 = UserTestUtil.addUser();

		Role role1 = _addViewRole(objectEntry, user1);

		User user2 = UserTestUtil.addUser();

		Role role2 = _addViewRole(objectEntry, user2);

		_execute(
			StringBundler.concat(
				"<p>", RandomTestUtil.randomString(), StringPool.SPACE,
				_getMentionHTML(user1), StringPool.SPACE,
				_getMentionHTML(user2), "</p>"),
			layout, objectEntry, TestPropsValues.getUser());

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
		_roleLocalService.deleteRole(role1);
		_roleLocalService.deleteRole(role2);
		_userLocalService.deleteUser(user1);
		_userLocalService.deleteUser(user2);
	}

	private void _testExecuteWithoutModelResource() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			depotEntry, RandomTestUtil.randomString());

		ClassName className = _classNameLocalService.addClassName(
			RandomTestUtil.randomString());
		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		NoSuchClassNameException noSuchClassNameException = Assert.assertThrows(
			NoSuchClassNameException.class,
			() -> _executeAction(
				RandomTestUtil.randomString(), className.getValue(),
				objectEntry.getObjectEntryId(), layout,
				TestPropsValues.getUser(), 0));

		Assert.assertEquals(
			"No model resource exists for class name " + className.getValue(),
			noSuchClassNameException.getMessage());

		Assert.assertEquals(
			0,
			_commentManager.getCommentsCount(
				className.getValue(), objectEntry.getObjectEntryId()));

		_classNameLocalService.deleteClassName(className);

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
		_layoutLocalService.deleteLayout(layout);
		_objectEntryLocalService.deleteObjectEntry(objectEntry);
	}

	@Inject(filter = "path=/cms/add_content_item_comment")
	private StrutsAction _addContentItemCommentStrutsAction;

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@Inject
	private CommentManager _commentManager;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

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
	private SubscriptionLocalService _subscriptionLocalService;

	@Inject
	private UserGroupLocalService _userGroupLocalService;

	@Inject
	private UserLocalService _userLocalService;

	@Inject
	private UserNotificationDeliveryLocalService
		_userNotificationDeliveryLocalService;

	@Inject
	private UserNotificationEventLocalService
		_userNotificationEventLocalService;

}