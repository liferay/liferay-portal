/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.knowledge.base.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.exception.NoSuchFileEntryException;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.knowledge.base.constants.KBActionKeys;
import com.liferay.knowledge.base.constants.KBConstants;
import com.liferay.knowledge.base.constants.KBFolderConstants;
import com.liferay.knowledge.base.constants.KBPortletKeys;
import com.liferay.knowledge.base.exception.NoSuchArticleException;
import com.liferay.knowledge.base.model.KBArticle;
import com.liferay.knowledge.base.service.KBArticleLocalService;
import com.liferay.knowledge.base.service.KBArticleService;
import com.liferay.knowledge.base.util.comparator.KBArticlePriorityComparator;
import com.liferay.knowledge.base.util.comparator.KBArticleVersionComparator;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.ClassNameLocalServiceUtil;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.SubscriptionLocalService;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.constants.TestDataConstants;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.ByteArrayInputStream;

import java.util.Arrays;
import java.util.Date;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alicia García
 */
@RunWith(Arquillian.class)
public class KBArticleServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group1 = GroupTestUtil.addGroup();
		_group2 = GroupTestUtil.addGroup();
		_kbFolderClassNameId = ClassNameLocalServiceUtil.getClassNameId(
			KBFolderConstants.getClassName());
		_role = RoleTestUtil.addRole(RoleConstants.TYPE_SITE);
		_serviceContext = ServiceContextTestUtil.getServiceContext(
			_group1, TestPropsValues.getUserId());
		_siteMemberUser = UserTestUtil.addUser(_group1.getGroupId());
		_user = UserTestUtil.addUser();

		RoleTestUtil.addResourcePermission(
			_role, KBConstants.RESOURCE_NAME_ADMIN,
			ResourceConstants.SCOPE_GROUP, String.valueOf(_group1.getGroupId()),
			KBActionKeys.DELETE_KB_ARTICLES);
		RoleTestUtil.addResourcePermission(
			_role, KBConstants.RESOURCE_NAME_ADMIN,
			ResourceConstants.SCOPE_GROUP, String.valueOf(_group1.getGroupId()),
			KBActionKeys.UPDATE_KB_ARTICLES_PRIORITIES);

		_userGroupRoleLocalService.addUserGroupRoles(
			_siteMemberUser.getUserId(), _group1.getGroupId(),
			new long[] {_role.getRoleId()});
	}

	@Test
	@TestInfo("LPD-111631")
	public void testAddKBArticle() throws Exception {
		_testAddKBArticleWithoutAddKBArticlePermission(
			KBPortletKeys.KNOWLEDGE_BASE_ADMIN,
			KBConstants.RESOURCE_NAME_ADMIN);
		_testAddKBArticleWithoutAddKBArticlePermission(
			KBPortletKeys.KNOWLEDGE_BASE_DISPLAY,
			KBConstants.RESOURCE_NAME_DISPLAY);

		_addPortletResourcePermissions(KBActionKeys.ADD_KB_ARTICLE);

		_testAddKBArticle(KBPortletKeys.KNOWLEDGE_BASE_ADMIN);
		_testAddKBArticle(KBPortletKeys.KNOWLEDGE_BASE_DISPLAY);
		_testAddKBArticleWithInvalidPortletId();
		_testAddKBArticlesMarkdownWithoutUpdatePermission();
	}

	@Test
	public void testDeleteKBArticleAttachment() throws Exception {
		_testDeleteKBArticleAttachment();
		_testDeleteKBArticleAttachmentWithFileEntryInRootFolder();
		_testDeleteKBArticleAttachmentWithoutUpdatePermission();
	}

	@Test
	public void testDeleteKBArticles() throws Exception {
		_testDeleteKBArticles();
		_testDeleteKBArticlesWithKBArticleFromDifferentGroup();
		_testDeleteKBArticlesWithKBArticleFromDifferentGroupAndDeletePermission();
		_testDeleteKBArticlesWithKBArticlesFromDifferentGroups();
	}

	@Test
	@TestInfo("LPD-115385")
	public void testFetchFirstChildKBArticle() throws Exception {
		KBArticle draftKBArticle = _addDraftKBArticle();

		KBArticle kbArticle = _addKBArticle(new Date());

		_updateKBArticle(kbArticle, WorkflowConstants.ACTION_SAVE_DRAFT);

		Assert.assertEquals(
			draftKBArticle,
			_kbArticleService.fetchFirstChildKBArticle(
				_group1.getGroupId(),
				KBFolderConstants.DEFAULT_PARENT_FOLDER_ID));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertEquals(
				kbArticle,
				_kbArticleService.fetchFirstChildKBArticle(
					_group1.getGroupId(),
					KBFolderConstants.DEFAULT_PARENT_FOLDER_ID));
		}
	}

	@Test
	@TestInfo("LPD-115385")
	public void testFetchLatestKBArticle() throws Exception {
		KBArticle draftKBArticle = _addDraftKBArticle();

		KBArticle kbArticle = _addKBArticle(new Date());

		KBArticle draftVersionKBArticle = _updateKBArticle(
			kbArticle, WorkflowConstants.ACTION_SAVE_DRAFT);

		Assert.assertEquals(
			draftKBArticle,
			_kbArticleService.fetchLatestKBArticle(
				draftKBArticle.getResourcePrimKey(),
				WorkflowConstants.STATUS_ANY));
		Assert.assertEquals(
			draftVersionKBArticle,
			_kbArticleService.fetchLatestKBArticle(
				kbArticle.getResourcePrimKey(), WorkflowConstants.STATUS_ANY));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertNull(
				_kbArticleService.fetchLatestKBArticle(
					draftKBArticle.getResourcePrimKey(),
					WorkflowConstants.STATUS_ANY));
			Assert.assertEquals(
				kbArticle,
				_kbArticleService.fetchLatestKBArticle(
					kbArticle.getResourcePrimKey(),
					WorkflowConstants.STATUS_ANY));
		}
	}

	@Test
	@TestInfo("LPD-115385")
	public void testFetchLatestKBArticleByExternalReferenceCode()
		throws Exception {

		KBArticle draftKBArticle = _addDraftKBArticle();

		KBArticle kbArticle = _addKBArticle(new Date());

		KBArticle draftVersionKBArticle = _updateKBArticle(
			kbArticle, WorkflowConstants.ACTION_SAVE_DRAFT);

		Assert.assertEquals(
			draftKBArticle,
			_kbArticleService.fetchLatestKBArticleByExternalReferenceCode(
				_group1.getGroupId(),
				draftKBArticle.getExternalReferenceCode()));
		Assert.assertEquals(
			draftVersionKBArticle,
			_kbArticleService.fetchLatestKBArticleByExternalReferenceCode(
				_group1.getGroupId(), kbArticle.getExternalReferenceCode()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertNull(
				_kbArticleService.fetchLatestKBArticleByExternalReferenceCode(
					_group1.getGroupId(),
					draftKBArticle.getExternalReferenceCode()));
			Assert.assertEquals(
				kbArticle,
				_kbArticleService.fetchLatestKBArticleByExternalReferenceCode(
					_group1.getGroupId(),
					kbArticle.getExternalReferenceCode()));
		}
	}

	@Test
	@TestInfo("LPD-115385")
	public void testFetchLatestKBArticleByUrlTitle() throws Exception {
		KBArticle draftKBArticle = _addDraftKBArticle();

		KBArticle kbArticle = _addKBArticle(new Date());

		KBArticle draftVersionKBArticle = _updateKBArticle(
			kbArticle, WorkflowConstants.ACTION_SAVE_DRAFT);

		Assert.assertEquals(
			draftKBArticle,
			_kbArticleService.fetchLatestKBArticleByUrlTitle(
				_group1.getGroupId(),
				KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
				draftKBArticle.getUrlTitle(), WorkflowConstants.STATUS_ANY));
		Assert.assertEquals(
			draftVersionKBArticle,
			_kbArticleService.fetchLatestKBArticleByUrlTitle(
				_group1.getGroupId(),
				KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
				kbArticle.getUrlTitle(), WorkflowConstants.STATUS_ANY));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertNull(
				_kbArticleService.fetchLatestKBArticleByUrlTitle(
					_group1.getGroupId(),
					KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
					draftKBArticle.getUrlTitle(),
					WorkflowConstants.STATUS_ANY));
			Assert.assertEquals(
				kbArticle,
				_kbArticleService.fetchLatestKBArticleByUrlTitle(
					_group1.getGroupId(),
					KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
					kbArticle.getUrlTitle(), WorkflowConstants.STATUS_ANY));
		}
	}

	@FeatureFlag("LPD-11003")
	@Test
	public void testForceLockKBArticle() throws Exception {
		KBArticle kbArticle = _addKBArticle(new Date());
		User otherUser = UserTestUtil.addUser(_group1.getGroupId());

		try {
			_kbArticleLocalService.lockKBArticle(
				otherUser.getUserId(), kbArticle.getResourcePrimKey());

			Assert.assertTrue(
				_kbArticleLocalService.hasKBArticleLock(
					otherUser.getUserId(), kbArticle.getResourcePrimKey()));
			Assert.assertFalse(
				_kbArticleLocalService.hasKBArticleLock(
					TestPropsValues.getUserId(),
					kbArticle.getResourcePrimKey()));

			_kbArticleService.forceLockKBArticle(
				_group1.getGroupId(), kbArticle.getResourcePrimKey());

			Assert.assertFalse(
				_kbArticleLocalService.hasKBArticleLock(
					otherUser.getUserId(), kbArticle.getResourcePrimKey()));
			Assert.assertTrue(
				_kbArticleLocalService.hasKBArticleLock(
					TestPropsValues.getUserId(),
					kbArticle.getResourcePrimKey()));
		}
		finally {
			_kbArticleService.deleteKBArticle(kbArticle.getResourcePrimKey());
		}
	}

	@Test
	public void testGetAllDescendantKBArticles() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group1, TestPropsValues.getUserId());

		serviceContext.setAddGuestPermissions(false);

		KBArticle kbArticle1 = _addKBArticle(new Date(), serviceContext);

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		KBArticle kbArticle2 = _addKBArticle(new Date(), serviceContext);

		_testGetAllDescendantKBArticles(
			WorkflowConstants.STATUS_ANY, kbArticle1, kbArticle2);
		_testGetAllDescendantKBArticles(
			WorkflowConstants.STATUS_DRAFT, kbArticle2);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> _kbArticleService.getAllDescendantKBArticles(
					_group1.getGroupId(), kbArticle2.getResourcePrimKey(),
					WorkflowConstants.STATUS_ANY,
					KBArticlePriorityComparator.getInstance(true)));

			_testGetAllDescendantKBArticles(
				WorkflowConstants.STATUS_ANY, kbArticle1);
			_testGetAllDescendantKBArticles(
				WorkflowConstants.STATUS_APPROVED, kbArticle1);
			_testGetAllDescendantKBArticles(WorkflowConstants.STATUS_DRAFT);
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_testGetAllDescendantKBArticles(WorkflowConstants.STATUS_APPROVED);
			_testGetAllDescendantKBArticles(WorkflowConstants.STATUS_DRAFT);
		}
	}

	@Test
	@TestInfo("LPD-115385")
	public void testGetGroupKBArticles() throws Exception {
		KBArticle draftKBArticle = _addDraftKBArticle();

		KBArticle kbArticle = _addKBArticle(new Date());

		KBArticle draftVersionKBArticle = _updateKBArticle(
			kbArticle, WorkflowConstants.ACTION_SAVE_DRAFT);

		_testGetGroupKBArticles(
			WorkflowConstants.STATUS_ANY, draftKBArticle,
			draftVersionKBArticle);
		_testGetGroupKBArticles(
			WorkflowConstants.STATUS_DRAFT, draftKBArticle,
			draftVersionKBArticle);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			_testGetGroupKBArticles(WorkflowConstants.STATUS_ANY, kbArticle);
			_testGetGroupKBArticles(WorkflowConstants.STATUS_DRAFT);
		}
	}

	@Test
	@TestInfo("LPD-114777")
	public void testGetKBArticle() throws Exception {
		_testGetKBArticleWithDraftVersion();
		_testGetKBArticleWithScheduledVersionInLiveGroup();
	}

	@Test
	public void testGetKBArticleAttachment() throws Exception {
		_testGetKBArticleAttachment();
		_testGetKBArticleAttachmentWithDraftKBArticle();
		_testGetKBArticleAttachmentWithFileEntryInDifferentRepository();
		_testGetKBArticleAttachmentWithFileEntryInRootFolder();
		_testGetKBArticleAttachmentWithNonexistentKBArticle();
		_testGetKBArticleAttachmentWithoutViewPermission();
	}

	@Test
	@TestInfo("LPD-115385")
	public void testGetKBArticleVersions() throws Exception {
		KBArticle kbArticle = _addKBArticle(new Date());

		KBArticle draftVersionKBArticle = _updateKBArticle(
			kbArticle, WorkflowConstants.ACTION_SAVE_DRAFT);

		_testGetKBArticleVersions(
			kbArticle, WorkflowConstants.STATUS_ANY, draftVersionKBArticle,
			kbArticle);
		_testGetKBArticleVersions(
			kbArticle, WorkflowConstants.STATUS_DRAFT, draftVersionKBArticle);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			_testGetKBArticleVersions(
				kbArticle, WorkflowConstants.STATUS_ANY, kbArticle);
			_testGetKBArticleVersions(
				kbArticle, WorkflowConstants.STATUS_DRAFT);
		}
	}

	@Test
	@TestInfo("LPD-115385")
	public void testGetKBArticles() throws Exception {
		KBArticle draftKBArticle = _addDraftKBArticle();

		KBArticle kbArticle = _addKBArticle(new Date());

		KBArticle draftVersionKBArticle = _updateKBArticle(
			kbArticle, WorkflowConstants.ACTION_SAVE_DRAFT);

		long[] resourcePrimKeys = {
			draftKBArticle.getResourcePrimKey(), kbArticle.getResourcePrimKey()
		};

		_testGetKBArticles(
			resourcePrimKeys, WorkflowConstants.STATUS_ANY, draftKBArticle,
			draftVersionKBArticle);
		_testGetKBArticles(
			resourcePrimKeys, WorkflowConstants.STATUS_DRAFT, draftKBArticle,
			draftVersionKBArticle);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			_testGetKBArticles(
				resourcePrimKeys, WorkflowConstants.STATUS_ANY, kbArticle);
			_testGetKBArticles(
				resourcePrimKeys, WorkflowConstants.STATUS_DRAFT);
		}
	}

	@Test
	public void testGetKBArticlesByStatus() throws PortalException {
		_serviceContext.setWorkflowAction(WorkflowConstants.ACTION_PUBLISH);

		_addKBArticle(new Date());
		_addKBArticle(new Date(System.currentTimeMillis() + (2 * Time.DAY)));

		KBArticle kbArticle = _addKBArticle(new Date());

		List<KBArticle> kbArticles = _kbArticleService.getKBArticles(
			_group1.getGroupId(), KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			WorkflowConstants.STATUS_APPROVED, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, KBArticlePriorityComparator.getInstance(true));

		Assert.assertEquals(kbArticles.toString(), 2, kbArticles.size());

		kbArticles = _kbArticleService.getKBArticles(
			_group1.getGroupId(), KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			WorkflowConstants.STATUS_ANY, QueryUtil.ALL_POS, QueryUtil.ALL_POS,
			KBArticlePriorityComparator.getInstance(true));

		Assert.assertEquals(kbArticles.toString(), 3, kbArticles.size());

		_kbArticleService.expireKBArticle(
			kbArticle.getResourcePrimKey(), _serviceContext);

		kbArticles = _kbArticleService.getKBArticles(
			_group1.getGroupId(), KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			WorkflowConstants.STATUS_APPROVED, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, KBArticlePriorityComparator.getInstance(true));

		Assert.assertEquals(kbArticles.toString(), 1, kbArticles.size());
	}

	@Test
	@TestInfo("LPD-114777")
	public void testGetLatestKBArticle() throws Exception {
		_testGetLatestKBArticleWithDraftKBArticle();
		_testGetLatestKBArticleWithDraftVersion();
		_testGetLatestKBArticleWithPendingKBArticle();
	}

	@Test
	@TestInfo("LPD-115385")
	public void testGetLatestKBArticleByExternalReferenceCode()
		throws Exception {

		KBArticle draftKBArticle = _addDraftKBArticle();

		KBArticle kbArticle = _addKBArticle(new Date());

		KBArticle draftVersionKBArticle = _updateKBArticle(
			kbArticle, WorkflowConstants.ACTION_SAVE_DRAFT);

		Assert.assertEquals(
			draftKBArticle,
			_kbArticleService.getLatestKBArticleByExternalReferenceCode(
				_group1.getGroupId(),
				draftKBArticle.getExternalReferenceCode()));
		Assert.assertEquals(
			draftVersionKBArticle,
			_kbArticleService.getLatestKBArticleByExternalReferenceCode(
				_group1.getGroupId(), kbArticle.getExternalReferenceCode()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertThrows(
				NoSuchArticleException.class,
				() ->
					_kbArticleService.getLatestKBArticleByExternalReferenceCode(
						_group1.getGroupId(),
						draftKBArticle.getExternalReferenceCode()));
			Assert.assertEquals(
				kbArticle,
				_kbArticleService.getLatestKBArticleByExternalReferenceCode(
					_group1.getGroupId(),
					kbArticle.getExternalReferenceCode()));
		}
	}

	@Test
	@TestInfo("LPD-111631")
	public void testSubscribeGroupKBArticles() throws Exception {
		_testSubscribeGroupKBArticles(KBPortletKeys.KNOWLEDGE_BASE_ADMIN);
		_testSubscribeGroupKBArticles(KBPortletKeys.KNOWLEDGE_BASE_DISPLAY);
		_testSubscribeGroupKBArticlesWithInvalidPortletId();
		_testSubscribeGroupKBArticlesWithoutSubscribePermission(
			KBPortletKeys.KNOWLEDGE_BASE_ADMIN,
			KBConstants.RESOURCE_NAME_ADMIN);
		_testSubscribeGroupKBArticlesWithoutSubscribePermission(
			KBPortletKeys.KNOWLEDGE_BASE_DISPLAY,
			KBConstants.RESOURCE_NAME_DISPLAY);
	}

	@Test
	@TestInfo("LPD-111631")
	public void testUnsubscribeGroupKBArticles() throws Exception {
		_testUnsubscribeGroupKBArticles(KBPortletKeys.KNOWLEDGE_BASE_ADMIN);
		_testUnsubscribeGroupKBArticles(KBPortletKeys.KNOWLEDGE_BASE_DISPLAY);
		_testUnsubscribeGroupKBArticlesWithInvalidPortletId();
		_testUnsubscribeGroupKBArticlesWithoutSubscribePermission(
			KBPortletKeys.KNOWLEDGE_BASE_ADMIN,
			KBConstants.RESOURCE_NAME_ADMIN);
		_testUnsubscribeGroupKBArticlesWithoutSubscribePermission(
			KBPortletKeys.KNOWLEDGE_BASE_DISPLAY,
			KBConstants.RESOURCE_NAME_DISPLAY);
	}

	@Test
	public void testUpdateKBArticle() throws Exception {
		_testUpdateKBArticle();
		_testUpdateKBArticleWithFileEntryInDifferentKBArticle();
		_testUpdateKBArticleWithFileEntryInDifferentRepository();
		_testUpdateKBArticleWithFileEntryInRootFolder();
		_testUpdateKBArticleWithNonexistentFileEntry();
	}

	@Test
	public void testUpdateKBArticlesPriorities() throws Exception {
		_testUpdateKBArticlesPrioritiesWithKBArticlesFromDifferentGroups();
		_testUpdateKBArticlesPrioritiesWithKBArticlesFromDifferentGroupsAndUpdatePermission();
	}

	private FileEntry _addAttachment(
			boolean addGroupPermissions, boolean addGuestPermissions)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group1, TestPropsValues.getUserId());

		serviceContext.setAddGroupPermissions(addGroupPermissions);
		serviceContext.setAddGuestPermissions(addGuestPermissions);

		return _addAttachment(serviceContext);
	}

	private FileEntry _addAttachment(KBArticle kbArticle) throws Exception {
		return _kbArticleLocalService.addAttachment(
			TestPropsValues.getUserId(), kbArticle.getResourcePrimKey(),
			RandomTestUtil.randomString() + ".txt",
			new ByteArrayInputStream(TestDataConstants.TEST_BYTE_ARRAY),
			ContentTypes.TEXT_PLAIN);
	}

	private FileEntry _addAttachment(ServiceContext serviceContext)
		throws Exception {

		return _addAttachment(_addKBArticle(new Date(), serviceContext));
	}

	private KBArticle _addDraftKBArticle() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group1, TestPropsValues.getUserId());

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		return _addKBArticle(new Date(), serviceContext);
	}

	private FileEntry _addFileEntry(long folderId) throws Exception {
		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group1.getGroupId(), folderId,
			RandomTestUtil.randomString() + ".txt", ContentTypes.TEXT_PLAIN,
			RandomTestUtil.randomString(), null, null, null,
			TestDataConstants.TEST_BYTE_ARRAY, null, null, null,
			_serviceContext);
	}

	private Folder _addFolder(String name) throws Exception {
		return _dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), _group1.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, name,
			RandomTestUtil.randomString(), _serviceContext);
	}

	private KBArticle _addKBArticle(Date displayDate) throws PortalException {
		return _addKBArticle(displayDate, _serviceContext);
	}

	private KBArticle _addKBArticle(
			Date displayDate, ServiceContext serviceContext)
		throws PortalException {

		return _addKBArticle(
			displayDate, KBPortletKeys.KNOWLEDGE_BASE_ADMIN, serviceContext);
	}

	private KBArticle _addKBArticle(
			Date displayDate, String portletId, ServiceContext serviceContext)
		throws PortalException {

		return _kbArticleService.addKBArticle(
			null, portletId, _kbFolderClassNameId,
			KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			StringUtil.randomString(), StringUtil.randomString(),
			StringUtil.randomString(), StringUtil.randomString(), null, null,
			displayDate, null, null, null, serviceContext);
	}

	private KBArticle _addKBArticle(Group group) throws Exception {
		return _addKBArticle(
			new Date(),
			ServiceContextTestUtil.getServiceContext(
				group, TestPropsValues.getUserId()));
	}

	private void _addPortletResourcePermissions(String actionId)
		throws Exception {

		RoleTestUtil.addResourcePermission(
			_role, KBConstants.RESOURCE_NAME_ADMIN,
			ResourceConstants.SCOPE_GROUP, String.valueOf(_group1.getGroupId()),
			actionId);
		RoleTestUtil.addResourcePermission(
			_role, KBConstants.RESOURCE_NAME_DISPLAY,
			ResourceConstants.SCOPE_GROUP, String.valueOf(_group1.getGroupId()),
			actionId);
	}

	private void _assertNoSuchFileEntry(FileEntry fileEntry) {
		Assert.assertThrows(
			NoSuchFileEntryException.class,
			() -> _kbArticleService.getKBArticleAttachment(
				fileEntry.getFileEntryId()));
	}

	private boolean _isGroupSubscribed(long userId) throws Exception {
		return _subscriptionLocalService.isSubscribed(
			TestPropsValues.getCompanyId(), userId, KBArticle.class.getName(),
			_group1.getGroupId());
	}

	private void _testAddKBArticle(String portletId) throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertNotNull(
				_addKBArticle(new Date(), portletId, _serviceContext));
		}
	}

	private void _testAddKBArticleWithInvalidPortletId() throws Exception {
		int groupKBArticlesCount =
			_kbArticleLocalService.getGroupKBArticlesCount(
				_group1.getGroupId(), WorkflowConstants.STATUS_ANY);

		String portletId = RandomTestUtil.randomString();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			PrincipalException principalException = Assert.assertThrows(
				PrincipalException.class,
				() -> _addKBArticle(new Date(), portletId, _serviceContext));

			Assert.assertEquals(
				"Invalid portlet ID " + portletId,
				principalException.getMessage());
		}

		Assert.assertEquals(
			groupKBArticlesCount,
			_kbArticleLocalService.getGroupKBArticlesCount(
				_group1.getGroupId(), WorkflowConstants.STATUS_ANY));
	}

	private void _testAddKBArticleWithoutAddKBArticlePermission(
			String portletId, String resourceName)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _addKBArticle(
						new Date(), portletId, _serviceContext));

			Assert.assertArrayEquals(
				new String[] {KBActionKeys.ADD_KB_ARTICLE},
				mustHavePermission.actionId);
			Assert.assertEquals(
				_group1.getGroupId(), mustHavePermission.resourceId);
			Assert.assertEquals(resourceName, mustHavePermission.resourceName);
		}
	}

	private void _testAddKBArticlesMarkdownWithoutUpdatePermission()
		throws Exception {

		Class<?> clazz = getClass();

		ClassLoader classLoader = clazz.getClassLoader();

		_kbArticleLocalService.addKBArticlesMarkdown(
			TestPropsValues.getUserId(), _group1.getGroupId(),
			KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), false,
			classLoader.getResourceAsStream("markdown-articles.zip"),
			_serviceContext);

		RoleTestUtil.addResourcePermission(
			_role, KBConstants.RESOURCE_NAME_ADMIN,
			ResourceConstants.SCOPE_GROUP, String.valueOf(_group1.getGroupId()),
			KBActionKeys.IMPORT_KB_ARTICLES);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _kbArticleService.addKBArticlesMarkdown(
						_group1.getGroupId(),
						KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
						RandomTestUtil.randomString(), false,
						classLoader.getResourceAsStream(
							"markdown-articles.zip"),
						_serviceContext));

			Assert.assertArrayEquals(
				new String[] {KBActionKeys.UPDATE},
				mustHavePermission.actionId);
		}
	}

	private void _testDeleteKBArticleAttachment() throws Exception {
		FileEntry fileEntry = _addAttachment(true, false);

		_kbArticleService.deleteKBArticleAttachment(fileEntry.getFileEntryId());

		Assert.assertNull(
			_dlAppLocalService.fetchFileEntry(fileEntry.getFileEntryId()));
	}

	private void _testDeleteKBArticleAttachmentWithFileEntryInRootFolder()
		throws Exception {

		FileEntry fileEntry = _addFileEntry(
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Assert.assertThrows(
			NoSuchFileEntryException.class,
			() -> _kbArticleService.deleteKBArticleAttachment(
				fileEntry.getFileEntryId()));

		Assert.assertNotNull(
			_dlAppLocalService.fetchFileEntry(fileEntry.getFileEntryId()));
	}

	private void _testDeleteKBArticleAttachmentWithoutUpdatePermission()
		throws Exception {

		FileEntry fileEntry = _addAttachment(true, false);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _kbArticleService.deleteKBArticleAttachment(
					fileEntry.getFileEntryId()));
		}

		Assert.assertNotNull(
			_dlAppLocalService.fetchFileEntry(fileEntry.getFileEntryId()));
	}

	private void _testDeleteKBArticles() throws Exception {
		KBArticle kbArticle = _addKBArticle(_group1);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			_kbArticleService.deleteKBArticles(
				_group1.getGroupId(),
				new long[] {kbArticle.getResourcePrimKey()});
		}

		Assert.assertNull(
			_kbArticleLocalService.fetchLatestKBArticle(
				kbArticle.getResourcePrimKey(), WorkflowConstants.STATUS_ANY));
	}

	private void _testDeleteKBArticlesWithKBArticleFromDifferentGroup()
		throws Exception {

		KBArticle kbArticle = _addKBArticle(_group2);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _kbArticleService.deleteKBArticles(
					_group1.getGroupId(),
					new long[] {kbArticle.getResourcePrimKey()}));
		}

		Assert.assertNotNull(
			_kbArticleLocalService.fetchLatestKBArticle(
				kbArticle.getResourcePrimKey(), WorkflowConstants.STATUS_ANY));
	}

	private void _testDeleteKBArticlesWithKBArticleFromDifferentGroupAndDeletePermission()
		throws Exception {

		KBArticle kbArticle = _addKBArticle(_group2);

		_regularRole = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			_regularRole.getCompanyId(), KBArticle.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(kbArticle.getResourcePrimKey()),
			_regularRole.getRoleId(), new String[] {KBActionKeys.DELETE});

		_userLocalService.addRoleUser(
			_regularRole.getRoleId(), _siteMemberUser);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			_kbArticleService.deleteKBArticles(
				_group1.getGroupId(),
				new long[] {kbArticle.getResourcePrimKey()});
		}

		Assert.assertNull(
			_kbArticleLocalService.fetchLatestKBArticle(
				kbArticle.getResourcePrimKey(), WorkflowConstants.STATUS_ANY));
	}

	private void _testDeleteKBArticlesWithKBArticlesFromDifferentGroups()
		throws Exception {

		KBArticle kbArticle1 = _addKBArticle(_group1);
		KBArticle kbArticle2 = _addKBArticle(_group2);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _kbArticleService.deleteKBArticles(
					_group1.getGroupId(),
					new long[] {
						kbArticle1.getResourcePrimKey(),
						kbArticle2.getResourcePrimKey()
					}));
		}

		Assert.assertNotNull(
			_kbArticleLocalService.fetchLatestKBArticle(
				kbArticle1.getResourcePrimKey(), WorkflowConstants.STATUS_ANY));
		Assert.assertNotNull(
			_kbArticleLocalService.fetchLatestKBArticle(
				kbArticle2.getResourcePrimKey(), WorkflowConstants.STATUS_ANY));
	}

	private void _testGetAllDescendantKBArticles(
			int status, KBArticle... expectedKBArticles)
		throws Exception {

		Assert.assertEquals(
			Arrays.asList(expectedKBArticles),
			_kbArticleService.getAllDescendantKBArticles(
				_group1.getGroupId(),
				KBFolderConstants.DEFAULT_PARENT_FOLDER_ID, status,
				KBArticlePriorityComparator.getInstance(true)));
	}

	private void _testGetGroupKBArticles(
		int status, KBArticle... expectedKBArticles) {

		Assert.assertEquals(
			Arrays.asList(expectedKBArticles),
			_kbArticleService.getGroupKBArticles(
				_group1.getGroupId(), status, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS,
				KBArticlePriorityComparator.getInstance(true)));
		Assert.assertEquals(
			expectedKBArticles.length,
			_kbArticleService.getGroupKBArticlesCount(
				_group1.getGroupId(), status));
	}

	private void _testGetKBArticleAttachment() throws Exception {
		FileEntry fileEntry = _addAttachment(true, false);

		FileEntry kbArticleAttachment =
			_kbArticleService.getKBArticleAttachment(
				fileEntry.getFileEntryId());

		Assert.assertEquals(
			fileEntry.getFileEntryId(), kbArticleAttachment.getFileEntryId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			kbArticleAttachment = _kbArticleService.getKBArticleAttachment(
				fileEntry.getFileEntryId());

			Assert.assertEquals(
				fileEntry.getFileEntryId(),
				kbArticleAttachment.getFileEntryId());
		}
	}

	private void _testGetKBArticleAttachmentWithDraftKBArticle()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group1, TestPropsValues.getUserId());

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		FileEntry fileEntry = _addAttachment(serviceContext);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			FileEntry kbArticleAttachment =
				_kbArticleService.getKBArticleAttachment(
					fileEntry.getFileEntryId());

			Assert.assertEquals(
				fileEntry.getFileEntryId(),
				kbArticleAttachment.getFileEntryId());
		}
	}

	private void _testGetKBArticleAttachmentWithFileEntryInDifferentRepository()
		throws Exception {

		KBArticle kbArticle = _addKBArticle(new Date());

		Folder folder = _addFolder(
			String.valueOf(kbArticle.getResourcePrimKey()));

		_assertNoSuchFileEntry(_addFileEntry(folder.getFolderId()));
	}

	private void _testGetKBArticleAttachmentWithFileEntryInRootFolder()
		throws Exception {

		_assertNoSuchFileEntry(
			_addFileEntry(DLFolderConstants.DEFAULT_PARENT_FOLDER_ID));
	}

	private void _testGetKBArticleAttachmentWithNonexistentKBArticle()
		throws Exception {

		Folder folder = _addFolder(RandomTestUtil.randomString());

		_assertNoSuchFileEntry(_addFileEntry(folder.getFolderId()));
	}

	private void _testGetKBArticleAttachmentWithoutViewPermission()
		throws Exception {

		FileEntry fileEntry = _addAttachment(false, false);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _kbArticleService.getKBArticleAttachment(
					fileEntry.getFileEntryId()));
		}
	}

	private void _testGetKBArticleVersions(
		KBArticle kbArticle, int status, KBArticle... expectedKBArticles) {

		Assert.assertEquals(
			Arrays.asList(expectedKBArticles),
			_kbArticleService.getKBArticleVersions(
				_group1.getGroupId(), kbArticle.getResourcePrimKey(), status,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS,
				KBArticleVersionComparator.getInstance(false)));
		Assert.assertEquals(
			expectedKBArticles.length,
			_kbArticleService.getKBArticleVersionsCount(
				_group1.getGroupId(), kbArticle.getResourcePrimKey(), status));
	}

	private void _testGetKBArticleWithDraftVersion() throws Exception {
		KBArticle kbArticle = _addKBArticle(new Date());

		KBArticle draftKBArticle = _updateKBArticle(
			kbArticle, WorkflowConstants.ACTION_SAVE_DRAFT);

		Assert.assertEquals(
			draftKBArticle,
			_kbArticleService.getKBArticle(
				kbArticle.getResourcePrimKey(), draftKBArticle.getVersion()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertEquals(
				kbArticle,
				_kbArticleService.getKBArticle(
					kbArticle.getResourcePrimKey(), kbArticle.getVersion()));
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _kbArticleService.getKBArticle(
					kbArticle.getResourcePrimKey(),
					draftKBArticle.getVersion()));
		}

		KBArticle deniedKBArticle = _kbArticleLocalService.updateStatus(
			TestPropsValues.getUserId(), kbArticle.getResourcePrimKey(),
			WorkflowConstants.STATUS_DENIED, _serviceContext);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertEquals(
				deniedKBArticle,
				_kbArticleService.getKBArticle(
					kbArticle.getResourcePrimKey(),
					deniedKBArticle.getVersion()));
		}
	}

	private void _testGetKBArticleWithScheduledVersionInLiveGroup()
		throws Exception {

		GroupTestUtil.enableLocalStaging(_group2);

		KBArticle stagingKBArticle = _addKBArticle(_group2.getStagingGroup());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group2, TestPropsValues.getUserId());

		serviceContext.setUuid(stagingKBArticle.getUuid());

		KBArticle kbArticle = _kbArticleLocalService.addKBArticle(
			null, TestPropsValues.getUserId(), _kbFolderClassNameId,
			KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			stagingKBArticle.getTitle(), stagingKBArticle.getUrlTitle(),
			stagingKBArticle.getContent(), stagingKBArticle.getDescription(),
			null, null, new Date(System.currentTimeMillis() + Time.DAY), null,
			null, null, serviceContext);

		Assert.assertTrue(kbArticle.isScheduled());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _kbArticleService.getKBArticle(
					kbArticle.getResourcePrimKey(), kbArticle.getVersion()));
		}

		_regularRole = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			_regularRole.getCompanyId(), KBArticle.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(stagingKBArticle.getResourcePrimKey()),
			_regularRole.getRoleId(), new String[] {KBActionKeys.UPDATE});

		_userLocalService.addRoleUser(
			_regularRole.getRoleId(), _siteMemberUser);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertEquals(
				kbArticle,
				_kbArticleService.getKBArticle(
					kbArticle.getResourcePrimKey(), kbArticle.getVersion()));
		}
	}

	private void _testGetKBArticles(
		long[] resourcePrimKeys, int status, KBArticle... expectedKBArticles) {

		List<KBArticle> kbArticles = Arrays.asList(expectedKBArticles);

		Assert.assertEquals(
			kbArticles,
			_kbArticleService.getKBArticles(
				_group1.getGroupId(),
				KBFolderConstants.DEFAULT_PARENT_FOLDER_ID, status,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS,
				KBArticlePriorityComparator.getInstance(true)));
		Assert.assertEquals(
			kbArticles,
			_kbArticleService.getKBArticles(
				_group1.getGroupId(), resourcePrimKeys, status,
				KBArticlePriorityComparator.getInstance(true)));
		Assert.assertEquals(
			kbArticles,
			_kbArticleService.getKBArticles(
				_group1.getGroupId(), resourcePrimKeys, status,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS,
				KBArticlePriorityComparator.getInstance(true)));
		Assert.assertEquals(
			kbArticles.size(),
			_kbArticleService.getKBArticlesCount(
				_group1.getGroupId(),
				KBFolderConstants.DEFAULT_PARENT_FOLDER_ID, status));
		Assert.assertEquals(
			kbArticles.size(),
			_kbArticleService.getKBArticlesCount(
				_group1.getGroupId(), resourcePrimKeys, status));
	}

	private void _testGetLatestKBArticleWithDraftKBArticle() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group1, TestPropsValues.getUserId());

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		KBArticle kbArticle = _addKBArticle(new Date(), serviceContext);

		Assert.assertEquals(
			kbArticle,
			_kbArticleService.getLatestKBArticle(
				kbArticle.getResourcePrimKey(), WorkflowConstants.STATUS_ANY));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertThrows(
				NoSuchArticleException.class,
				() -> _kbArticleService.getLatestKBArticle(
					kbArticle.getResourcePrimKey(),
					WorkflowConstants.STATUS_ANY));
		}
	}

	private void _testGetLatestKBArticleWithDraftVersion() throws Exception {
		KBArticle kbArticle = _addKBArticle(new Date());

		KBArticle draftKBArticle = _updateKBArticle(
			kbArticle, WorkflowConstants.ACTION_SAVE_DRAFT);

		Assert.assertEquals(
			draftKBArticle,
			_kbArticleService.getLatestKBArticle(
				kbArticle.getResourcePrimKey(),
				WorkflowConstants.STATUS_DRAFT));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertEquals(
				kbArticle,
				_kbArticleService.getLatestKBArticle(
					kbArticle.getResourcePrimKey()));
			Assert.assertEquals(
				kbArticle,
				_kbArticleService.getLatestKBArticle(
					kbArticle.getResourcePrimKey(),
					WorkflowConstants.STATUS_ANY));
			Assert.assertEquals(
				kbArticle,
				_kbArticleService.getLatestKBArticle(
					kbArticle.getResourcePrimKey(),
					WorkflowConstants.STATUS_DRAFT));
		}
	}

	private void _testGetLatestKBArticleWithPendingKBArticle()
		throws Exception {

		_workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
			TestPropsValues.getUserId(), TestPropsValues.getCompanyId(),
			_group1.getGroupId(), KBArticle.class.getName(), 0, 0,
			"Single Approver@1");

		KBArticle kbArticle = _addKBArticle(new Date());

		Assert.assertTrue(kbArticle.isPending());

		User reviewerUser = UserTestUtil.addGroupUser(
			_group1, RoleConstants.SITE_CONTENT_REVIEWER);

		try {
			Assert.assertFalse(
				_kbArticleModelResourcePermission.contains(
					PermissionCheckerFactoryUtil.create(reviewerUser),
					kbArticle, KBActionKeys.UPDATE));

			try (ContextUserReplace contextUserReplace = new ContextUserReplace(
					reviewerUser)) {

				Assert.assertEquals(
					kbArticle,
					_kbArticleService.getLatestKBArticle(
						kbArticle.getResourcePrimKey(),
						WorkflowConstants.STATUS_PENDING));
			}

			try (ContextUserReplace contextUserReplace = new ContextUserReplace(
					_siteMemberUser)) {

				Assert.assertThrows(
					NoSuchArticleException.class,
					() -> _kbArticleService.getLatestKBArticle(
						kbArticle.getResourcePrimKey(),
						WorkflowConstants.STATUS_PENDING));
			}
		}
		finally {
			_userLocalService.deleteUser(reviewerUser);
		}
	}

	private void _testSubscribeGroupKBArticles(String portletId)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			_kbArticleService.subscribeGroupKBArticles(
				_group1.getGroupId(), portletId);
		}

		Assert.assertTrue(_isGroupSubscribed(_siteMemberUser.getUserId()));

		_kbArticleLocalService.unsubscribeGroupKBArticles(
			_siteMemberUser.getUserId(), _group1.getGroupId());
	}

	private void _testSubscribeGroupKBArticlesWithInvalidPortletId()
		throws Exception {

		String portletId = RandomTestUtil.randomString();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			PrincipalException principalException = Assert.assertThrows(
				PrincipalException.class,
				() -> _kbArticleService.subscribeGroupKBArticles(
					_group1.getGroupId(), portletId));

			Assert.assertEquals(
				"Invalid portlet ID " + portletId,
				principalException.getMessage());
		}

		Assert.assertFalse(_isGroupSubscribed(_siteMemberUser.getUserId()));
	}

	private void _testSubscribeGroupKBArticlesWithoutSubscribePermission(
			String portletId, String resourceName)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _kbArticleService.subscribeGroupKBArticles(
						_group1.getGroupId(), portletId));

			Assert.assertArrayEquals(
				new String[] {KBActionKeys.SUBSCRIBE},
				mustHavePermission.actionId);
			Assert.assertEquals(
				_group1.getGroupId(), mustHavePermission.resourceId);
			Assert.assertEquals(resourceName, mustHavePermission.resourceName);
		}

		Assert.assertFalse(_isGroupSubscribed(_user.getUserId()));
	}

	private void _testUnsubscribeGroupKBArticles(String portletId)
		throws Exception {

		_kbArticleLocalService.subscribeGroupKBArticles(
			_siteMemberUser.getUserId(), _group1.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			_kbArticleService.unsubscribeGroupKBArticles(
				_group1.getGroupId(), portletId);
		}

		Assert.assertFalse(_isGroupSubscribed(_siteMemberUser.getUserId()));
	}

	private void _testUnsubscribeGroupKBArticlesWithInvalidPortletId()
		throws Exception {

		_kbArticleLocalService.subscribeGroupKBArticles(
			_siteMemberUser.getUserId(), _group1.getGroupId());

		String portletId = RandomTestUtil.randomString();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			PrincipalException principalException = Assert.assertThrows(
				PrincipalException.class,
				() -> _kbArticleService.unsubscribeGroupKBArticles(
					_group1.getGroupId(), portletId));

			Assert.assertEquals(
				"Invalid portlet ID " + portletId,
				principalException.getMessage());
		}

		Assert.assertTrue(_isGroupSubscribed(_siteMemberUser.getUserId()));

		_kbArticleLocalService.unsubscribeGroupKBArticles(
			_siteMemberUser.getUserId(), _group1.getGroupId());
	}

	private void _testUnsubscribeGroupKBArticlesWithoutSubscribePermission(
			String portletId, String resourceName)
		throws Exception {

		_kbArticleLocalService.subscribeGroupKBArticles(
			_user.getUserId(), _group1.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _kbArticleService.unsubscribeGroupKBArticles(
						_group1.getGroupId(), portletId));

			Assert.assertArrayEquals(
				new String[] {KBActionKeys.SUBSCRIBE},
				mustHavePermission.actionId);
			Assert.assertEquals(
				_group1.getGroupId(), mustHavePermission.resourceId);
			Assert.assertEquals(resourceName, mustHavePermission.resourceName);
		}

		Assert.assertTrue(_isGroupSubscribed(_user.getUserId()));

		_kbArticleLocalService.unsubscribeGroupKBArticles(
			_user.getUserId(), _group1.getGroupId());
	}

	private void _testUpdateKBArticle() throws Exception {
		KBArticle kbArticle = _addKBArticle(new Date());

		FileEntry fileEntry = _addAttachment(kbArticle);

		_updateKBArticle(kbArticle, new long[] {fileEntry.getFileEntryId()});

		Assert.assertNull(
			_dlAppLocalService.fetchFileEntry(fileEntry.getFileEntryId()));
	}

	private void _testUpdateKBArticleWithFileEntryInDifferentKBArticle()
		throws Exception {

		KBArticle kbArticle = _addKBArticle(new Date());

		FileEntry fileEntry = _addAttachment(_addKBArticle(new Date()));

		Assert.assertThrows(
			NoSuchFileEntryException.class,
			() -> _updateKBArticle(
				kbArticle, new long[] {fileEntry.getFileEntryId()}));

		Assert.assertNotNull(
			_dlAppLocalService.fetchFileEntry(fileEntry.getFileEntryId()));
	}

	private void _testUpdateKBArticleWithFileEntryInDifferentRepository()
		throws Exception {

		KBArticle kbArticle = _addKBArticle(new Date());

		Folder folder = _addFolder(
			String.valueOf(kbArticle.getResourcePrimKey()));

		FileEntry fileEntry = _addFileEntry(folder.getFolderId());

		Assert.assertThrows(
			NoSuchFileEntryException.class,
			() -> _updateKBArticle(
				kbArticle, new long[] {fileEntry.getFileEntryId()}));

		Assert.assertNotNull(
			_dlAppLocalService.fetchFileEntry(fileEntry.getFileEntryId()));
	}

	private void _testUpdateKBArticleWithFileEntryInRootFolder()
		throws Exception {

		KBArticle kbArticle = _addKBArticle(new Date());

		FileEntry fileEntry = _addFileEntry(
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Assert.assertThrows(
			NoSuchFileEntryException.class,
			() -> _updateKBArticle(
				kbArticle, new long[] {fileEntry.getFileEntryId()}));

		Assert.assertNotNull(
			_dlAppLocalService.fetchFileEntry(fileEntry.getFileEntryId()));
	}

	private void _testUpdateKBArticleWithNonexistentFileEntry()
		throws Exception {

		KBArticle kbArticle = _addKBArticle(new Date());

		FileEntry fileEntry1 = _addAttachment(kbArticle);
		FileEntry fileEntry2 = _addAttachment(kbArticle);

		_updateKBArticle(kbArticle, new long[] {fileEntry1.getFileEntryId()});

		_updateKBArticle(
			kbArticle,
			new long[] {
				fileEntry1.getFileEntryId(), fileEntry2.getFileEntryId()
			});

		Assert.assertNull(
			_dlAppLocalService.fetchFileEntry(fileEntry2.getFileEntryId()));
	}

	private void _testUpdateKBArticlesPrioritiesWithKBArticlesFromDifferentGroups()
		throws Exception {

		KBArticle kbArticle1 = _addKBArticle(_group1);
		KBArticle kbArticle2 = _addKBArticle(_group2);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _kbArticleService.updateKBArticlesPriorities(
					_group1.getGroupId(),
					HashMapBuilder.put(
						kbArticle1.getResourcePrimKey(),
						RandomTestUtil.randomDouble()
					).put(
						kbArticle2.getResourcePrimKey(),
						RandomTestUtil.randomDouble()
					).build()));
		}

		KBArticle latestKBArticle1 = _kbArticleLocalService.getLatestKBArticle(
			kbArticle1.getResourcePrimKey(), WorkflowConstants.STATUS_ANY);

		Assert.assertEquals(
			kbArticle1.getPriority(), latestKBArticle1.getPriority(), 0);

		KBArticle latestKBArticle2 = _kbArticleLocalService.getLatestKBArticle(
			kbArticle2.getResourcePrimKey(), WorkflowConstants.STATUS_ANY);

		Assert.assertEquals(
			kbArticle2.getPriority(), latestKBArticle2.getPriority(), 0);
	}

	private void _testUpdateKBArticlesPrioritiesWithKBArticlesFromDifferentGroupsAndUpdatePermission()
		throws Exception {

		KBArticle kbArticle1 = _addKBArticle(_group1);
		KBArticle kbArticle2 = _addKBArticle(_group2);

		_regularRole = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			_regularRole.getCompanyId(), KBArticle.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(kbArticle2.getResourcePrimKey()),
			_regularRole.getRoleId(), new String[] {KBActionKeys.UPDATE});

		_userLocalService.addRoleUser(
			_regularRole.getRoleId(), _siteMemberUser);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteMemberUser)) {

			_kbArticleService.updateKBArticlesPriorities(
				_group1.getGroupId(),
				HashMapBuilder.put(
					kbArticle1.getResourcePrimKey(), 98.0
				).put(
					kbArticle2.getResourcePrimKey(), 99.0
				).build());
		}

		kbArticle1 = _kbArticleLocalService.getLatestKBArticle(
			kbArticle1.getResourcePrimKey(), WorkflowConstants.STATUS_ANY);

		Assert.assertEquals(98.0, kbArticle1.getPriority(), 0);

		kbArticle2 = _kbArticleLocalService.getLatestKBArticle(
			kbArticle2.getResourcePrimKey(), WorkflowConstants.STATUS_ANY);

		Assert.assertEquals(99.0, kbArticle2.getPriority(), 0);
	}

	private KBArticle _updateKBArticle(KBArticle kbArticle, int workflowAction)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group1, TestPropsValues.getUserId());

		serviceContext.setWorkflowAction(workflowAction);

		return _kbArticleService.updateKBArticle(
			kbArticle.getResourcePrimKey(), kbArticle.getTitle(),
			RandomTestUtil.randomString(), kbArticle.getDescription(), null,
			null, kbArticle.getDisplayDate(), null, null, null, null,
			serviceContext);
	}

	private void _updateKBArticle(
			KBArticle kbArticle, long[] removeFileEntryIds)
		throws Exception {

		_kbArticleService.updateKBArticle(
			kbArticle.getResourcePrimKey(), kbArticle.getTitle(),
			kbArticle.getContent(), kbArticle.getDescription(), null, null,
			kbArticle.getDisplayDate(), null, null, null, removeFileEntryIds,
			_serviceContext);
	}

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@DeleteAfterTestRun
	private Group _group1;

	@DeleteAfterTestRun
	private Group _group2;

	@Inject
	private KBArticleLocalService _kbArticleLocalService;

	@Inject(
		filter = "model.class.name=com.liferay.knowledge.base.model.KBArticle"
	)
	private ModelResourcePermission<KBArticle>
		_kbArticleModelResourcePermission;

	@Inject
	private KBArticleService _kbArticleService;

	private long _kbFolderClassNameId;

	@DeleteAfterTestRun
	private Role _regularRole;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@DeleteAfterTestRun
	private Role _role;

	private ServiceContext _serviceContext;

	@DeleteAfterTestRun
	private User _siteMemberUser;

	@Inject
	private SubscriptionLocalService _subscriptionLocalService;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

}