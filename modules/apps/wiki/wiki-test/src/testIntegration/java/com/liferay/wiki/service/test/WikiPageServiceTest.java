/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.wiki.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.rss.util.RSSUtil;
import com.liferay.wiki.constants.WikiPageConstants;
import com.liferay.wiki.model.WikiNode;
import com.liferay.wiki.model.WikiPage;
import com.liferay.wiki.service.WikiNodeLocalService;
import com.liferay.wiki.service.WikiPageLocalService;
import com.liferay.wiki.service.WikiPageService;
import com.liferay.wiki.test.util.WikiTestUtil;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class WikiPageServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_node = WikiTestUtil.addNode(_group.getGroupId());
	}

	@Test
	public void testAddPage() throws Exception {
		_user = UserTestUtil.addUser();

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class, () -> _addPage());

		_userLocalService.addGroupUser(_group.getGroupId(), _user);

		WikiPage page = _addPage();

		Assert.assertEquals(_user.getUserId(), page.getUserId());
	}

	@Test
	@TestInfo("LPD-115513")
	public void testCopyPageAttachments() throws Exception {
		_templateGroup = GroupTestUtil.addGroup();

		WikiNode templateNode = WikiTestUtil.addNode(
			_templateGroup.getGroupId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_templateGroup.getGroupId());

		serviceContext.setAddGuestPermissions(false);

		WikiPage templatePage = WikiTestUtil.addPage(
			TestPropsValues.getUserId(), templateNode.getNodeId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), true,
			serviceContext);

		WikiTestUtil.addPageAttachment(
			TestPropsValues.getUserId(), templateNode.getNodeId(),
			templatePage.getTitle(), getClass());

		WikiPage page = WikiTestUtil.addPage(
			_group.getGroupId(), _node.getNodeId(), true);

		_user = UserTestUtil.addUser();

		_userLocalService.addGroupUser(_group.getGroupId(), _user);

		PrincipalException.MustHavePermission mustHavePermission =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _copyPageAttachments(page, templatePage));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.VIEW}, mustHavePermission.actionId);
		Assert.assertEquals(
			templatePage.getResourcePrimKey(), mustHavePermission.resourceId);
		Assert.assertEquals(
			WikiPage.class.getName(), mustHavePermission.resourceName);

		Assert.assertEquals(0, page.getAttachmentsFileEntriesCount());

		_userLocalService.addGroupUser(_templateGroup.getGroupId(), _user);

		_copyPageAttachments(page, templatePage);

		Assert.assertEquals(1, page.getAttachmentsFileEntriesCount());
	}

	@Test
	@TestInfo("LPD-119780")
	public void testDeletePage() throws Exception {
		_user = UserTestUtil.addUser();

		_userLocalService.addGroupUser(_group.getGroupId(), _user);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		WikiPage parentPage = WikiTestUtil.addPage(
			_user.getUserId(), _node.getNodeId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), true, serviceContext);

		WikiPage childPage = WikiTestUtil.addPage(
			TestPropsValues.getUserId(), _node.getNodeId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			parentPage.getTitle(), true, serviceContext);

		PrincipalException.MustHavePermission mustHavePermission =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _deletePage(parentPage));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.DELETE}, mustHavePermission.actionId);
		Assert.assertEquals(
			childPage.getResourcePrimKey(), mustHavePermission.resourceId);
		Assert.assertEquals(
			WikiPage.class.getName(), mustHavePermission.resourceName);

		Assert.assertNotNull(
			_wikiPageLocalService.fetchPage(
				_node.getNodeId(), childPage.getTitle()));
		Assert.assertNotNull(
			_wikiPageLocalService.fetchPage(
				_node.getNodeId(), parentPage.getTitle()));

		_testDeletePageAttachments();
	}

	@Test
	@TestInfo("LPD-120753")
	public void testGetOrphans() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAddGuestPermissions(false);

		WikiNode node = _wikiNodeLocalService.addNode(
			null, TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), serviceContext);

		WikiPage page = WikiTestUtil.addPage(
			_group.getGroupId(), node.getNodeId(), true);

		_user = UserTestUtil.addUser();

		node.setUserId(_user.getUserId());

		PrincipalException.MustHavePermission mustHavePermission =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _getOrphans(node));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.VIEW}, mustHavePermission.actionId);
		Assert.assertEquals(node.getNodeId(), mustHavePermission.resourceId);
		Assert.assertEquals(
			WikiNode.class.getName(), mustHavePermission.resourceName);

		_userLocalService.addGroupUser(_group.getGroupId(), _user);

		Assert.assertEquals(Collections.singletonList(page), _getOrphans(node));
	}

	@Test
	@TestInfo("LPD-116194")
	public void testGetPagesRSS() throws Exception {
		String approvedContent = RandomTestUtil.randomString();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		WikiPage approvedPage = WikiTestUtil.addPage(
			TestPropsValues.getUserId(), _node.getNodeId(),
			RandomTestUtil.randomString(), approvedContent, true,
			serviceContext);

		String draftContent = RandomTestUtil.randomString();

		WikiTestUtil.updatePage(
			approvedPage, TestPropsValues.getUserId(), approvedPage.getTitle(),
			draftContent, false, serviceContext);

		String draftPageContent = RandomTestUtil.randomString();

		WikiPage draftPage = WikiTestUtil.addPage(
			TestPropsValues.getUserId(), _node.getNodeId(),
			RandomTestUtil.randomString(), draftPageContent, false,
			serviceContext);

		String rss = _getPagesRSS(approvedPage.getTitle());

		Assert.assertTrue(rss.contains(draftContent));

		rss = _getPagesRSS(draftPage.getTitle());

		Assert.assertTrue(rss.contains(draftPageContent));

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			rss = _getPagesRSS(approvedPage.getTitle());

			Assert.assertTrue(rss.contains(approvedContent));
			Assert.assertFalse(rss.contains(draftContent));

			rss = _getPagesRSS(draftPage.getTitle());

			Assert.assertFalse(rss.contains(draftPageContent));
		}
	}

	@Test
	public void testMovePageToTrash() throws Exception {
		_user = UserTestUtil.addUser();

		_userLocalService.addGroupUser(_group.getGroupId(), _user);

		WikiPage ownPage = WikiTestUtil.addPage(
			_user.getUserId(), _node.getNodeId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), true,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		WikiPage trashedPage = _movePageToTrash(ownPage);

		Assert.assertTrue(trashedPage.isInTrash());

		WikiPage page = WikiTestUtil.addPage(
			_group.getGroupId(), _node.getNodeId(), true);

		WikiPage draftPage = _updateDraftPage(page);

		PrincipalException.MustHavePermission mustHavePermission =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _movePageToTrash(draftPage));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.DELETE}, mustHavePermission.actionId);
		Assert.assertEquals(
			page.getResourcePrimKey(), mustHavePermission.resourceId);
		Assert.assertEquals(
			WikiPage.class.getName(), mustHavePermission.resourceName);

		WikiPage currentPage = _wikiPageLocalService.getPage(
			_node.getNodeId(), page.getTitle());

		Assert.assertFalse(currentPage.isInTrash());

		WikiPage unapprovedPage = WikiTestUtil.addPage(
			_group.getGroupId(), _node.getNodeId(), false);

		WikiPage unapprovedDraftPage = _updateDraftPage(unapprovedPage);

		Assert.assertNull(_movePageToTrash(unapprovedDraftPage));

		currentPage = _wikiPageLocalService.getPage(
			_node.getNodeId(), unapprovedPage.getTitle(),
			unapprovedDraftPage.getVersion());

		Assert.assertFalse(currentPage.isInTrash());
	}

	@Test
	@TestInfo("LPD-116205")
	public void testUpdatePage() throws Exception {
		WikiPage page = WikiTestUtil.addPage(
			_group.getGroupId(), _node.getNodeId(), false);

		_user = UserTestUtil.addUser();

		PrincipalException.MustHavePermission mustHavePermission =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _updatePage(page.getTitle()));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.UPDATE}, mustHavePermission.actionId);
		Assert.assertEquals(
			page.getResourcePrimKey(), mustHavePermission.resourceId);
		Assert.assertEquals(
			WikiPage.class.getName(), mustHavePermission.resourceName);

		String title = RandomTestUtil.randomString();

		mustHavePermission = Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> _updatePage(title));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.ADD_PAGE}, mustHavePermission.actionId);
		Assert.assertEquals(_node.getNodeId(), mustHavePermission.resourceId);
		Assert.assertEquals(
			WikiNode.class.getName(), mustHavePermission.resourceName);

		Assert.assertNull(
			_wikiPageLocalService.fetchPage(_node.getNodeId(), title));

		_userLocalService.addGroupUser(_group.getGroupId(), _user);

		WikiPage newPage = _updatePage(title);

		Assert.assertEquals(_user.getUserId(), newPage.getUserId());
	}

	private WikiPage _addPage() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			return _wikiPageService.addPage(
				RandomTestUtil.randomString(), _node.getNodeId(),
				RandomTestUtil.randomString(),
				WikiPageConstants.VERSION_DEFAULT,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				false, "creole", true, null, null,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
		}
	}

	private void _copyPageAttachments(WikiPage page, WikiPage templatePage)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			_wikiPageService.copyPageAttachments(
				templatePage.getNodeId(), templatePage.getTitle(),
				page.getNodeId(), page.getTitle());
		}
	}

	private void _deletePage(WikiPage page) throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			_wikiPageService.deletePage(page.getNodeId(), page.getTitle());
		}
	}

	private void _deletePageAttachments(WikiPage page) throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			_wikiPageService.deletePageAttachments(
				page.getNodeId(), page.getTitle());
		}
	}

	private void _deleteTrashPageAttachments(WikiPage page) throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			_wikiPageService.deleteTrashPageAttachments(
				page.getNodeId(), page.getTitle());
		}
	}

	private List<WikiPage> _getOrphans(WikiNode node) throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			return _wikiPageService.getOrphans(node);
		}
	}

	private String _getPagesRSS(String title) throws Exception {
		return _wikiPageService.getPagesRSS(
			_node.getNodeId(), title, 20, RSSUtil.RSS, RSSUtil.VERSION_DEFAULT,
			RSSUtil.DISPLAY_STYLE_FULL_CONTENT, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), StringPool.BLANK,
			LocaleUtil.getDefault());
	}

	private WikiPage _movePageToTrash(WikiPage page) throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			return _wikiPageService.movePageToTrash(
				page.getNodeId(), page.getTitle(), page.getVersion());
		}
	}

	private void _testDeletePageAttachments() throws Exception {
		String fileName = RandomTestUtil.randomString() + ".docx";
		WikiPage page = WikiTestUtil.addPage(
			_group.getGroupId(), _node.getNodeId(), true);

		WikiTestUtil.addPageAttachment(
			TestPropsValues.getUserId(), _node.getNodeId(), page.getTitle(),
			fileName, getClass());

		_updateDraftPage(page);

		PrincipalException.MustHavePermission mustHavePermission =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _deletePageAttachments(page));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.DELETE}, mustHavePermission.actionId);
		Assert.assertEquals(
			page.getResourcePrimKey(), mustHavePermission.resourceId);
		Assert.assertEquals(
			WikiPage.class.getName(), mustHavePermission.resourceName);

		Assert.assertEquals(1, page.getAttachmentsFileEntriesCount());

		_wikiPageLocalService.movePageAttachmentToTrash(
			TestPropsValues.getUserId(), _node.getNodeId(), page.getTitle(),
			fileName);

		mustHavePermission = Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> _deleteTrashPageAttachments(page));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.DELETE}, mustHavePermission.actionId);
		Assert.assertEquals(
			page.getResourcePrimKey(), mustHavePermission.resourceId);
		Assert.assertEquals(
			WikiPage.class.getName(), mustHavePermission.resourceName);

		Assert.assertEquals(1, page.getDeletedAttachmentsFileEntriesCount());

		WikiPage unapprovedPage = WikiTestUtil.addPage(
			_group.getGroupId(), _node.getNodeId(), false);

		_updateDraftPage(unapprovedPage);

		_deletePageAttachments(unapprovedPage);
		_deleteTrashPageAttachments(unapprovedPage);
	}

	private WikiPage _updateDraftPage(WikiPage page) throws Exception {
		return WikiTestUtil.updatePage(
			page, _user.getUserId(), page.getTitle(),
			RandomTestUtil.randomString(), false,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private WikiPage _updatePage(String title) throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			return _wikiPageService.updatePage(
				_node.getNodeId(), title, 0, RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), false, "creole", null, null,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
		}
	}

	@DeleteAfterTestRun
	private Group _group;

	private WikiNode _node;

	@DeleteAfterTestRun
	private Group _templateGroup;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

	@Inject
	private WikiNodeLocalService _wikiNodeLocalService;

	@Inject
	private WikiPageLocalService _wikiPageLocalService;

	@Inject
	private WikiPageService _wikiPageService;

}