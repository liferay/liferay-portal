/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.struts;

import com.liferay.object.constants.ObjectPortletKeys;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.portal.kernel.comment.Comment;
import com.liferay.portal.kernel.comment.CommentManager;
import com.liferay.portal.kernel.comment.DiscussionPermission;
import com.liferay.portal.kernel.exception.NoSuchClassNameException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.ClassName;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.notifications.UserNotificationDefinition;
import com.liferay.portal.kernel.security.permission.ResourceActions;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.servlet.ServletResponseUtil;
import com.liferay.portal.kernel.struts.StrutsAction;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.site.cms.site.initializer.internal.util.CommentReplySubscriptionSender;
import com.liferay.site.cms.site.initializer.internal.util.CommentUtil;
import com.liferay.subscription.service.SubscriptionLocalService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;
import java.util.function.Function;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Víctor Galán
 */
@Component(
	property = "path=/cms/add_content_item_comment",
	service = StrutsAction.class
)
public class AddContentItemCommentStrutsAction implements StrutsAction {

	@Override
	public String execute(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws Exception {

		String className1 = ParamUtil.getString(
			httpServletRequest, "className", null);

		if (className1 == null) {
			long classNameId = ParamUtil.getLong(
				httpServletRequest, "classNameId");

			ClassName className2 = _classNameLocalService.getClassName(
				classNameId);

			className1 = className2.getClassName();
		}

		List<String> modelResourceActions =
			_resourceActions.getModelResourceActions(className1);

		if (modelResourceActions.isEmpty()) {
			throw new NoSuchClassNameException(
				"No model resource exists for class name " + className1);
		}

		long classPK = ParamUtil.getLong(httpServletRequest, "classPK");

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		_discussionPermission.checkAddPermission(
			themeDisplay.getPermissionChecker(), themeDisplay.getCompanyId(),
			themeDisplay.getScopeGroupId(), className1, classPK);

		User user = themeDisplay.getUser();

		Function<String, ServiceContext> serviceContextFunction =
			CommentUtil.getServiceContextFunction(
				className1, classPK, null, httpServletRequest);

		String body = CommentUtil.getSanitizedBody(
			ParamUtil.getString(httpServletRequest, "body"), className1,
			classPK, _discussionPermission, themeDisplay);
		long parentCommentId = ParamUtil.getLong(
			httpServletRequest, "parentCommentId");

		long commentId = 0;

		if (parentCommentId == 0) {
			commentId = _commentManager.addComment(
				null, user.getUserId(), themeDisplay.getScopeGroupId(),
				className1, classPK, user.getFullName(), null, body,
				serviceContextFunction);
		}
		else {
			commentId = _commentManager.addComment(
				null, user.getUserId(), className1, classPK, user.getFullName(),
				parentCommentId, null, body, serviceContextFunction);
		}

		Comment comment = _commentManager.fetchComment(commentId);

		Comment rootComment = _getRootComment(comment);

		_subscriptionLocalService.addSubscription(
			user.getUserId(), themeDisplay.getScopeGroupId(),
			Comment.class.getName(), rootComment.getCommentId());

		if (parentCommentId != 0) {
			try {
				_notifyCommentThreadSubscribers(
					className1, classPK, comment, rootComment, user,
					themeDisplay);
			}
			catch (Exception exception) {
				_log.error(exception);
			}
		}

		httpServletResponse.setContentType(ContentTypes.APPLICATION_JSON);

		ServletResponseUtil.write(
			httpServletResponse,
			JSONUtil.toString(
				CommentUtil.getCommentJSONObject(
					comment, _discussionPermission, httpServletRequest)));

		return null;
	}

	private Comment _getRootComment(Comment comment) throws Exception {
		Comment rootComment = comment;

		while (true) {
			Comment parentComment = _commentManager.fetchComment(
				rootComment.getParentCommentId());

			if (parentComment == null) {
				throw new PortalException(
					"No comment exists with the primary key " +
						rootComment.getParentCommentId());
			}

			if (parentComment.isRoot()) {
				break;
			}

			rootComment = parentComment;
		}

		return rootComment;
	}

	private void _notifyCommentThreadSubscribers(
			String className, long classPK, Comment comment,
			Comment rootComment, User user, ThemeDisplay themeDisplay)
		throws Exception {

		ObjectEntry objectEntry = _objectEntryLocalService.getObjectEntry(
			classPK);

		CommentReplySubscriptionSender commentReplySubscriptionSender =
			new CommentReplySubscriptionSender();

		commentReplySubscriptionSender.setClassName(className);
		commentReplySubscriptionSender.setClassPK(classPK);
		commentReplySubscriptionSender.setCurrentUserId(user.getUserId());
		commentReplySubscriptionSender.setEntryTitle(
			objectEntry.getTitleValue(objectEntry.getDefaultLanguageId()));
		commentReplySubscriptionSender.setEntryURL(
			CommentUtil.getContentURL(classPK, themeDisplay));
		commentReplySubscriptionSender.setGroupId(
			themeDisplay.getScopeGroupId());
		commentReplySubscriptionSender.setMailId(
			"comment_reply", rootComment.getCommentId(),
			comment.getCommentId());
		commentReplySubscriptionSender.setNotificationType(
			UserNotificationDefinition.NOTIFICATION_TYPE_ADD_ENTRY);
		commentReplySubscriptionSender.setPortletId(
			ObjectPortletKeys.CMS_OBJECT_ENTRY);
		commentReplySubscriptionSender.setRootCommentUserId(
			rootComment.getUserId());
		commentReplySubscriptionSender.setUniqueMailId(false);

		commentReplySubscriptionSender.addPersistedSubscribers(
			Comment.class.getName(), rootComment.getCommentId());

		commentReplySubscriptionSender.flushNotificationsAsync();
	}

	private static final Log _log = LogFactoryUtil.getLog(
		AddContentItemCommentStrutsAction.class);

	@Reference
	private ClassNameLocalService _classNameLocalService;

	@Reference
	private CommentManager _commentManager;

	@Reference
	private DiscussionPermission _discussionPermission;

	@Reference
	private ObjectEntryLocalService _objectEntryLocalService;

	@Reference
	private ResourceActions _resourceActions;

	@Reference
	private SubscriptionLocalService _subscriptionLocalService;

}