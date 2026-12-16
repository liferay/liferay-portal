/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.knowledge.base.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.knowledge.base.constants.KBActionKeys;
import com.liferay.knowledge.base.constants.KBArticleConstants;
import com.liferay.knowledge.base.model.KBArticle;
import com.liferay.knowledge.base.model.KBComment;
import com.liferay.knowledge.base.service.KBCommentLocalService;
import com.liferay.knowledge.base.service.KBCommentService;
import com.liferay.knowledge.base.test.util.KBTestUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class KBCommentServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-115722")
	public void testDeleteKBComment() throws Exception {
		Group group = GroupTestUtil.addGroup();

		User user1 = UserTestUtil.addUser(group.getGroupId());

		KBArticle kbArticle = KBTestUtil.addKBArticle(group.getGroupId());

		KBComment kbComment = _kbCommentLocalService.addKBComment(
			user1.getUserId(), PortalUtil.getClassNameId(KBArticle.class),
			kbArticle.getResourcePrimKey(), RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		User user2 = UserTestUtil.addUser();

		KBComment user2KBComment = _kbCommentLocalService.createKBComment(
			kbComment.getKbCommentId());

		user2KBComment.setUserId(user2.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user2)) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _kbCommentService.deleteKBComment(user2KBComment));
		}

		Assert.assertNotNull(
			_kbCommentLocalService.fetchKBComment(kbComment.getKbCommentId()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1)) {

			_kbCommentService.deleteKBComment(kbComment);
		}

		Assert.assertNull(
			_kbCommentLocalService.fetchKBComment(kbComment.getKbCommentId()));
	}

	@Test
	@TestInfo("LPD-118958")
	public void testGetKBComments() throws Exception {

		// Knowledge base article from a different group

		_group1 = GroupTestUtil.addGroup();

		_user = UserTestUtil.addGroupAdminUser(_group1);

		_group2 = GroupTestUtil.addGroup();

		KBArticle kbArticle = KBTestUtil.addKBArticle(_group2.getGroupId());

		KBComment kbComment = KBTestUtil.addKBComment(
			kbArticle.getKbArticleId());

		_assertGetKBComments(kbComment, false);

		// Knowledge base article from a different group with update permission

		Role role = _roleLocalService.getRole(
			kbArticle.getCompanyId(), RoleConstants.USER);

		_resourcePermissionLocalService.setResourcePermissions(
			role.getCompanyId(), KBArticle.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(kbArticle.getResourcePrimKey()), role.getRoleId(),
			new String[] {KBActionKeys.UPDATE});

		_assertGetKBComments(kbComment, true);

		// Knowledge base article from the same group

		kbArticle = KBTestUtil.addKBArticle(_group1.getGroupId());

		_assertGetKBComments(
			KBTestUtil.addKBComment(kbArticle.getKbArticleId()), true);
	}

	private void _assertGetKBComments(KBComment kbComment, boolean visible)
		throws Exception {

		List<KBComment> expectedKBComments = Collections.emptyList();

		if (visible) {
			expectedKBComments = Collections.singletonList(kbComment);
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertEquals(
				expectedKBComments,
				_kbCommentService.getKBComments(
					_group1.getGroupId(), KBArticleConstants.getClassName(),
					kbComment.getClassPK(), kbComment.getStatus(),
					QueryUtil.ALL_POS, QueryUtil.ALL_POS));
			Assert.assertEquals(
				expectedKBComments.size(),
				_kbCommentService.getKBCommentsCount(
					_group1.getGroupId(), KBArticleConstants.getClassName(),
					kbComment.getClassPK()));
		}
	}

	@DeleteAfterTestRun
	private Group _group1;

	@DeleteAfterTestRun
	private Group _group2;

	@Inject
	private KBCommentLocalService _kbCommentLocalService;

	@Inject
	private KBCommentService _kbCommentService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@DeleteAfterTestRun
	private User _user;

}