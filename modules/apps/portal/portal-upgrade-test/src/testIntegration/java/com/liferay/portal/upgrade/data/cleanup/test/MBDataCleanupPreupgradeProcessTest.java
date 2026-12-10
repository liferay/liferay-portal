/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.data.cleanup.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.changeset.model.ChangesetCollection;
import com.liferay.changeset.model.ChangesetEntry;
import com.liferay.changeset.service.ChangesetCollectionLocalService;
import com.liferay.changeset.service.ChangesetEntryLocalService;
import com.liferay.dynamic.data.mapping.service.DDMFieldLocalService;
import com.liferay.dynamic.data.mapping.service.DDMStructureLocalService;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalService;
import com.liferay.exportimport.kernel.staging.constants.StagingConstants;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.message.boards.model.MBDiscussion;
import com.liferay.message.boards.model.MBMessage;
import com.liferay.message.boards.model.MBThread;
import com.liferay.message.boards.model.MBThreadFlag;
import com.liferay.message.boards.service.MBDiscussionLocalService;
import com.liferay.message.boards.service.MBMessageLocalService;
import com.liferay.message.boards.service.MBThreadFlagLocalService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.cache.CacheRegistryUtil;
import com.liferay.portal.kernel.comment.CommentManagerUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.DataCleanupTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.data.cleanup.JournalDataCleanupPreupgradeProcess;
import com.liferay.portal.upgrade.data.cleanup.MBDataCleanupPreupgradeProcess;

import java.util.Collections;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jorge Avalos
 */
@DataGuard(autoDelete = false, scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class MBDataCleanupPreupgradeProcessTest
	extends MBDataCleanupPreupgradeProcess {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_changesetCollection =
			_changesetCollectionLocalService.fetchOrAddChangesetCollection(
				_group.getGroupId(),
				StagingConstants.RANGE_FROM_LAST_PUBLISH_DATE_CHANGESET_NAME);

		_classNamesSavepointSafeCloseable =
			DataCleanupTestUtil.getClassNamesSavepointSafeCloseable();
	}

	@After
	public void tearDown() throws Exception {
		_classNamesSavepointSafeCloseable.close();

		if (_group != null) {
			GroupTestUtil.deleteGroupAndSystemEvent(_group);
		}
	}

	@Test
	public void testUpgrade() throws Exception {
		JournalArticle deletedJournalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			Collections.emptyMap());

		MBMessage deletedMBMessage = _addComment(deletedJournalArticle);

		MBDiscussion deletedMBDiscussion =
			_mbDiscussionLocalService.getThreadDiscussion(
				deletedMBMessage.getThreadId());

		_addChangesetEntry(
			deletedMBDiscussion.getDiscussionId(), MBDiscussion.class);

		_addChangesetEntry(deletedMBMessage.getMessageId(), MBMessage.class);
		_addChangesetEntry(deletedMBMessage.getThreadId(), MBThread.class);

		MBThreadFlag deletedMBThreadFlag =
			_mbThreadFlagLocalService.addThreadFlag(
				TestPropsValues.getUserId(), deletedMBMessage.getThread(),
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_addChangesetEntry(
			deletedMBThreadFlag.getThreadFlagId(), MBThreadFlag.class);

		_mbMessageLocalService.addMessageAttachment(
			TestPropsValues.getUserId(), deletedMBMessage.getMessageId(),
			RandomTestUtil.randomString(),
			FileUtil.createTempFile(RandomTestUtil.randomBytes()),
			ContentTypes.TEXT_PLAIN);

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			Collections.emptyMap());

		MBMessage mbMessage = _addComment(journalArticle);

		MBDiscussion mbDiscussion =
			_mbDiscussionLocalService.getThreadDiscussion(
				mbMessage.getThreadId());

		_addChangesetEntry(mbDiscussion.getDiscussionId(), MBDiscussion.class);

		_addChangesetEntry(mbMessage.getMessageId(), MBMessage.class);
		_addChangesetEntry(mbMessage.getThreadId(), MBThread.class);

		MBThreadFlag mbThreadFlag = _mbThreadFlagLocalService.addThreadFlag(
			TestPropsValues.getUserId(), mbMessage.getThread(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_addChangesetEntry(mbThreadFlag.getThreadFlagId(), MBThreadFlag.class);

		runSQL(
			"delete from JournalArticle where articleId = '" +
				deletedJournalArticle.getArticleId() + "'");

		UpgradeProcess upgradeProcess =
			new JournalDataCleanupPreupgradeProcess();

		upgradeProcess.upgrade();

		upgrade();

		CacheRegistryUtil.clear();

		Assert.assertNull(
			_fetchChangesetEntry(
				deletedMBDiscussion.getDiscussionId(), MBDiscussion.class));
		Assert.assertNull(
			_fetchChangesetEntry(
				deletedMBMessage.getMessageId(), MBMessage.class));
		Assert.assertNull(
			_fetchChangesetEntry(
				deletedMBMessage.getThreadId(), MBThread.class));
		Assert.assertNull(
			_fetchChangesetEntry(
				deletedMBThreadFlag.getThreadFlagId(), MBThreadFlag.class));
		Assert.assertNotNull(
			_fetchChangesetEntry(
				mbDiscussion.getDiscussionId(), MBDiscussion.class));
		Assert.assertNotNull(
			_fetchChangesetEntry(mbMessage.getMessageId(), MBMessage.class));
		Assert.assertNotNull(
			_fetchChangesetEntry(mbMessage.getThreadId(), MBThread.class));
		Assert.assertNotNull(
			_fetchChangesetEntry(
				mbThreadFlag.getThreadFlagId(), MBThreadFlag.class));

		_ddmFieldLocalService.deleteDDMFormValues(
			deletedJournalArticle.getId());
		_ddmTemplateLocalService.deleteTemplate(
			deletedJournalArticle.getDDMTemplate());

		_ddmStructureLocalService.deleteStructure(
			deletedJournalArticle.getDDMStructure());
	}

	private void _addChangesetEntry(long classPK, Class<?> clazz)
		throws Exception {

		_changesetEntryLocalService.fetchOrAddChangesetEntry(
			_changesetCollection.getChangesetCollectionId(),
			_classNameLocalService.getClassNameId(clazz), classPK);
	}

	private MBMessage _addComment(JournalArticle journalArticle)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		return _mbMessageLocalService.getMessage(
			CommentManagerUtil.addComment(
				TestPropsValues.getUserId(), _group.getGroupId(),
				JournalArticle.class.getName(),
				journalArticle.getResourcePrimKey(),
				RandomTestUtil.randomString(), className -> serviceContext));
	}

	private ChangesetEntry _fetchChangesetEntry(long classPK, Class<?> clazz) {
		return _changesetEntryLocalService.fetchChangesetEntry(
			_changesetCollection.getChangesetCollectionId(),
			_classNameLocalService.getClassNameId(clazz), classPK);
	}

	private ChangesetCollection _changesetCollection;

	@Inject
	private ChangesetCollectionLocalService _changesetCollectionLocalService;

	@Inject
	private ChangesetEntryLocalService _changesetEntryLocalService;

	@Inject
	private ClassNameLocalService _classNameLocalService;

	private SafeCloseable _classNamesSavepointSafeCloseable;

	@Inject
	private DDMFieldLocalService _ddmFieldLocalService;

	@Inject
	private DDMStructureLocalService _ddmStructureLocalService;

	@Inject
	private DDMTemplateLocalService _ddmTemplateLocalService;

	private Group _group;

	@Inject
	private MBDiscussionLocalService _mbDiscussionLocalService;

	@Inject
	private MBMessageLocalService _mbMessageLocalService;

	@Inject
	private MBThreadFlagLocalService _mbThreadFlagLocalService;

}