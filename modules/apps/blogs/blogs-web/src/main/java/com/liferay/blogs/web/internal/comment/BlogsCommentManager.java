/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.blogs.web.internal.comment;

import com.liferay.blogs.model.BlogsEntry;
import com.liferay.portal.kernel.comment.CommentManager;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;

import java.util.Objects;

/**
 * @author Akhash Ramprakash
 */
public class BlogsCommentManager {

	public BlogsCommentManager(
		ModelResourcePermission<BlogsEntry> blogsEntryModelResourcePermission,
		CommentManager commentManager) {

		_blogsEntryModelResourcePermission = blogsEntryModelResourcePermission;
		_commentManager = commentManager;
	}

	public int getCommentsCount(String className, long classPK)
		throws PortalException {

		if (!Objects.equals(className, BlogsEntry.class.getName()) ||
			!_blogsEntryModelResourcePermission.contains(
				PermissionThreadLocal.getPermissionChecker(), classPK,
				ActionKeys.VIEW)) {

			return 0;
		}

		return _commentManager.getCommentsCount(className, classPK);
	}

	private final ModelResourcePermission<BlogsEntry>
		_blogsEntryModelResourcePermission;
	private final CommentManager _commentManager;

}