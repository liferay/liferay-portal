/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.dynamic.data.mapping.exception.RequiredTemplateException;
import com.liferay.dynamic.data.mapping.exception.StorageFieldRequiredException;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializer;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializerDeserializeRequest;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializerDeserializeResponse;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.model.DDMTemplateLink;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLinkLocalService;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalService;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMTemplateTestUtil;
import com.liferay.journal.constants.JournalArticleConstants;
import com.liferay.journal.constants.JournalConstants;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.exception.InvalidFolderException;
import com.liferay.journal.exception.NoSuchArticleException;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.model.JournalFolder;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.service.JournalArticleService;
import com.liferay.journal.service.JournalFolderLocalService;
import com.liferay.journal.test.util.JournalArticleTestUtil;
import com.liferay.journal.test.util.JournalFolderFixture;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.journal.util.comparator.ArticleIDComparator;
import com.liferay.journal.util.comparator.ArticleTitleComparator;
import com.liferay.journal.util.comparator.ArticleVersionComparator;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Image;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.PortalPreferences;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactory;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactory;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.security.permission.ResourceActionsUtil;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.ImageLocalService;
import com.liferay.portal.kernel.service.PortalPreferencesLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.test.TestInfo;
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
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.subscription.service.SubscriptionLocalService;

import java.io.InputStream;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.runner.RunWith;

/**
 * @author Juan Fernández
 * @author Roberto Díaz
 */
@RunWith(Arquillian.class)
public class JournalArticleServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_article = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, "Version 1",
			"This is a test article.");

		PortalPreferences portalPreferences =
			_portletPreferencesFactory.getPortalPreferences(
				TestPropsValues.getUserId(), true);

		_originalPortalPreferencesXML = _portletPreferencesFactory.toXML(
			portalPreferences);

		portalPreferences.setValue(
			"", "expireAllArticleVersionsEnabled", "true");

		_portalPreferencesLocalService.updatePreferences(
			TestPropsValues.getCompanyId(),
			PortletKeys.PREFS_OWNER_TYPE_COMPANY,
			_portletPreferencesFactory.toXML(portalPreferences));
	}

	@After
	public void tearDown() throws Exception {
		if (_article != null) {
			_journalArticleLocalService.deleteArticle(
				_group.getGroupId(), _article.getArticleId(),
				new ServiceContext());
		}

		_portalPreferencesLocalService.updatePreferences(
			TestPropsValues.getCompanyId(),
			PortletKeys.PREFS_OWNER_TYPE_COMPANY,
			_originalPortalPreferencesXML);
	}

	@Test
	@TestInfo("LPD-121353")
	public void testAddArticle() throws Exception {
		Assert.assertEquals(
			"Version 1", _article.getTitle(LocaleUtil.getDefault()));
		Assert.assertTrue(_article.isApproved());
		Assert.assertEquals(1.0, _article.getVersion(), 0);

		_testAddArticleDDMStructureWithoutUpdatePermission();
		_testAddArticleWithSmallImageFileEntryWithoutViewPermission();
	}

	@Test
	@TestInfo({"LPD-119931", "LPD-121353"})
	public void testAddArticleDefaultValues() throws Exception {
		_testAddArticleDefaultValuesWithInvalidClassNameId();
		_testAddArticleDefaultValuesWithSmallImageFileEntryWithoutViewPermission();
		_testAddArticleDefaultValuesWithoutSmallImage();
		_testAddArticleDefaultValuesWithoutUpdatePermission();
	}

	@Test(expected = StorageFieldRequiredException.class)
	public void testAddArticleWithEmptyRequiredHTMLField() throws Exception {
		testAddArticleRequiredFields(
			"test-ddm-structure-html-required-field.xml",
			"test-journal-content-html-empty-required-field.xml",
			HashMapBuilder.put(
				"HTML2030", ""
			).build());
	}

	@Test
	public void testAddArticleWithExternalReferenceCode() throws Exception {
		String externalReferenceCode = RandomTestUtil.randomString();

		_article = JournalTestUtil.addArticle(
			externalReferenceCode, _group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, StringPool.BLANK,
			true);

		Assert.assertNotNull(_article);
		Assert.assertEquals(
			externalReferenceCode, _article.getExternalReferenceCode());

		_latestArticle =
			_journalArticleService.fetchLatestArticleByExternalReferenceCode(
				_group.getGroupId(), externalReferenceCode);

		Assert.assertNotNull(_latestArticle);
		Assert.assertEquals(
			externalReferenceCode, _latestArticle.getExternalReferenceCode());
	}

	@Test
	public void testAddArticleWithNotEmptyRequiredHTMLField() throws Exception {
		testAddArticleRequiredFields(
			"test-ddm-structure-html-required-field.xml",
			"test-journal-content-html-required-field.xml",
			HashMapBuilder.put(
				"HTML2030", "<p>Hello.</p>"
			).build());
	}

	@Test
	public void testAddArticleWithoutExternalReferenceCode() throws Exception {
		String articleId = StringUtil.toUpperCase(
			RandomTestUtil.randomString());

		_article = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, articleId, false);

		String externalReferenceCode = _article.getExternalReferenceCode();

		Assert.assertNotNull(_article);
		Assert.assertEquals(articleId, _article.getArticleId());
		Assert.assertEquals(externalReferenceCode, _article.getUuid());

		_latestArticle =
			_journalArticleService.fetchLatestArticleByExternalReferenceCode(
				_group.getGroupId(), externalReferenceCode);

		Assert.assertNotNull(_latestArticle);
		Assert.assertEquals(_article, _latestArticle);
	}

	@Test
	@TestInfo("LPD-120555")
	public void testCopyArticle() throws Exception {
		JournalArticle journalArticle = _journalArticleService.copyArticle(
			_article.getGroupId(), _article.getArticleId(),
			RandomTestUtil.randomString(), true, _article.getVersion());

		Assert.assertEquals(
			_article.getCompanyId(), journalArticle.getCompanyId());
		Assert.assertEquals(
			_article.getDDMStructureId(), journalArticle.getDDMStructureId());
		Assert.assertEquals(
			_article.getDDMTemplateKey(), journalArticle.getDDMTemplateKey());
		Assert.assertEquals(
			_article.getDefaultLanguageId(),
			journalArticle.getDefaultLanguageId());
		Assert.assertEquals(
			_article.getDisplayDate(), journalArticle.getDisplayDate());
		Assert.assertEquals(
			_article.getExpirationDate(), journalArticle.getExpirationDate());
		Assert.assertEquals(
			_article.getFolderId(), journalArticle.getFolderId());
		Assert.assertEquals(
			_article.getLayoutUuid(), journalArticle.getLayoutUuid());
		Assert.assertEquals(
			_article.getReviewDate(), journalArticle.getReviewDate());
		Assert.assertEquals(
			_article.getSmallImageSource(),
			journalArticle.getSmallImageSource());
		Assert.assertEquals(
			_article.getSmallImageURL(), journalArticle.getSmallImageURL());
		Assert.assertEquals(
			StringBundler.concat(
				_article.getTitle(), " (",
				_language.get(LocaleUtil.getSiteDefault(), "copy"), ")"),
			journalArticle.getTitle());
		Assert.assertEquals(
			_article.getTreePath(), journalArticle.getTreePath());
		Assert.assertEquals(_article.getGroupId(), journalArticle.getGroupId());
		Assert.assertEquals(
			_article.isIndexable(), journalArticle.isIndexable());
		Assert.assertEquals(
			_article.isSmallImage(), journalArticle.isSmallImage());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_SITE);

		RoleTestUtil.addResourcePermission(
			role, JournalConstants.RESOURCE_NAME, ResourceConstants.SCOPE_GROUP,
			String.valueOf(_group.getGroupId()), ActionKeys.ADD_ARTICLE);

		User user = UserTestUtil.addGroupUser(_group, role.getName());

		JournalArticle draftJournalArticle = updateArticleStatus(
			_article, WorkflowConstants.STATUS_DRAFT);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			journalArticle = _journalArticleService.copyArticle(
				_article.getGroupId(), _article.getArticleId(),
				RandomTestUtil.randomString(), true, _article.getVersion());

			Assert.assertEquals(user.getUserId(), journalArticle.getUserId());

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _journalArticleService.copyArticle(
						draftJournalArticle.getGroupId(),
						draftJournalArticle.getArticleId(),
						RandomTestUtil.randomString(), true,
						draftJournalArticle.getVersion()));

			Assert.assertEquals(
				draftJournalArticle.getResourcePrimKey(),
				mustHavePermission.resourceId);
			Assert.assertEquals(
				JournalArticle.class.getName(),
				mustHavePermission.resourceName);
		}
		finally {
			_roleLocalService.deleteRole(role);
			_userLocalService.deleteUser(user);
		}
	}

	@Test
	public void testDeleteArticleDefaultValues() throws Exception {
		_testDeleteArticleDefaultValues();
		_testDeleteArticleDefaultValuesWithInvalidArticle();
		_testDeleteArticleDefaultValuesWithInvalidDDMStructureId();
		_testDeleteArticleDefaultValuesWithoutUpdatePermission();
	}

	@Test
	public void testDeleteDDMTemplateSpecifiedByDeletedArticle()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), ddmStructure.getStructureId(),
			PortalUtil.getClassNameId(JournalArticle.class));

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(), "<title>Test Article</title>",
				ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey());

		DDMTemplateLink ddmTemplateLink =
			_ddmTemplateLinkLocalService.addTemplateLink(
				_classNameLocalService.getClassNameId(
					ResourceActionsUtil.getCompositeModelName(
						JournalArticle.class.getName(),
						DDMTemplate.class.getName())),
				journalArticle.getId(), ddmTemplate.getTemplateId());

		_journalArticleLocalService.deleteArticle(
			_group.getGroupId(), journalArticle.getArticleId(),
			new ServiceContext());

		_ddmTemplateLocalService.deleteTemplate(ddmTemplate.getTemplateId());

		Assert.assertNull(
			_ddmTemplateLocalService.fetchDDMTemplate(
				ddmTemplate.getTemplateId()));
		Assert.assertNull(
			_ddmTemplateLinkLocalService.fetchDDMTemplateLink(
				ddmTemplateLink.getTemplateLinkId()));
	}

	@Test
	public void testDeleteTemplateReferencedByJournalArticles()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), ddmStructure.getStructureId(),
			PortalUtil.getClassNameId(JournalArticle.class));

		JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(), "<title>Test Article</title>",
			ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey());

		try {
			_ddmTemplateLocalService.deleteTemplate(
				ddmTemplate.getTemplateId());

			Assert.fail();
		}
		catch (RequiredTemplateException requiredTemplateException) {
		}
	}

	@Test
	public void testExpireArticle() throws Exception {
		updateAndExpireLatestArticle("Version 2");

		Assert.assertEquals(
			"Version 2", _article.getTitle(LocaleUtil.getDefault()));
		Assert.assertTrue(_article.isExpired());
		Assert.assertEquals(1.1, _article.getVersion(), 0);
	}

	@Test
	public void testFetchLatestArticleByApprovedStatusWhenArticleApproved()
		throws Exception {

		_article = JournalTestUtil.updateArticle(_article, "Version 2");

		_latestArticle = fetchLatestArticle(WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			"Version 2", _latestArticle.getTitle(LocaleUtil.getDefault()));
		Assert.assertTrue(_latestArticle.isApproved());
		Assert.assertTrue(_latestArticle.getVersion() == 1.1);
	}

	@Test
	public void testFetchLatestArticleByApprovedStatusWhenArticleExpired()
		throws Exception {

		updateAndExpireArticle();

		_latestArticle = fetchLatestArticle(WorkflowConstants.STATUS_APPROVED);

		Assert.assertNull(_latestArticle);
	}

	@Test
	public void testFetchLatestArticleByApprovedStatusWhenFirstArticleExpired()
		throws Exception {

		JournalTestUtil.updateArticle(_article, "Version 2");

		_article = JournalTestUtil.expireArticle(
			_group.getGroupId(), _article, 1.0);

		_latestArticle = fetchLatestArticle(WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			"Version 2", _latestArticle.getTitle(LocaleUtil.getDefault()));
		Assert.assertTrue(_latestArticle.isApproved());
		Assert.assertTrue(_latestArticle.getVersion() == 1.1);
	}

	@Test
	public void testFetchLatestArticleByDraftStatusWhenNoDraftArticle()
		throws Exception {

		_article = JournalTestUtil.updateArticle(_article, "Version 2");

		_latestArticle = fetchLatestArticle(WorkflowConstants.STATUS_DRAFT);

		Assert.assertNull(_latestArticle);
	}

	@Test
	public void testFetchLatestArticleByExternalReferenceCode()
		throws Exception {

		long groupId = _article.getGroupId();
		String externalReferenceCode = _article.getExternalReferenceCode();

		_article = JournalTestUtil.updateArticle(_article, "Version 2");

		_latestArticle =
			_journalArticleService.fetchLatestArticleByExternalReferenceCode(
				groupId, externalReferenceCode);

		Assert.assertEquals(
			"Version 2", _latestArticle.getTitle(LocaleUtil.getDefault()));
		Assert.assertEquals(1.1, _latestArticle.getVersion(), 0);
		Assert.assertEquals(
			externalReferenceCode, _latestArticle.getExternalReferenceCode());
	}

	@Test
	public void testFetchLatestArticleByNonexistentExternalReferenceCode()
		throws Exception {

		_latestArticle =
			_journalArticleService.fetchLatestArticleByExternalReferenceCode(
				_article.getGroupId(), RandomTestUtil.randomString());

		Assert.assertNull(_latestArticle);
	}

	@Test
	public void testFetchLatestArticleExpiredWithStatusAny() throws Exception {
		updateAndExpireLatestArticle("Version 2");

		_latestArticle = fetchLatestArticle(
			WorkflowConstants.STATUS_ANY, false);

		Assert.assertTrue(_latestArticle.isExpired());
		Assert.assertEquals(
			"Version 2", _latestArticle.getTitle(LocaleUtil.getDefault()));
		Assert.assertEquals(1.1, _latestArticle.getVersion(), 0);
	}

	@Test
	public void testFetchLatestArticleExpiredWithStatusApproved()
		throws Exception {

		updateAndExpireLatestArticle("Version 2");

		_latestArticle = fetchLatestArticle(
			WorkflowConstants.STATUS_APPROVED, false);

		Assert.assertTrue(_latestArticle.isApproved());
		Assert.assertEquals(
			"Version 1", _latestArticle.getTitle(LocaleUtil.getDefault()));
		Assert.assertEquals(1.0, _latestArticle.getVersion(), 0);
	}

	@Test
	public void testFetchLatestArticleExpiredWithStatusExpired()
		throws Exception {

		updateAndExpireLatestArticle("Version 2");

		_latestArticle = fetchLatestArticle(
			WorkflowConstants.STATUS_EXPIRED, false);

		Assert.assertTrue(_latestArticle.isExpired());
		Assert.assertEquals(
			"Version 2", _latestArticle.getTitle(LocaleUtil.getDefault()));
		Assert.assertEquals(1.1, _latestArticle.getVersion(), 0);
	}

	@Test
	public void testFetchLatestArticleNotExpiredWithStatusAny()
		throws Exception {

		_article = JournalTestUtil.updateArticle(_article, "Version 2");

		_latestArticle = fetchLatestArticle(
			WorkflowConstants.STATUS_ANY, false);

		Assert.assertTrue(_latestArticle.isApproved());
		Assert.assertEquals(
			"Version 2", _latestArticle.getTitle(LocaleUtil.getDefault()));
		Assert.assertEquals(1.1, _latestArticle.getVersion(), 0);
	}

	@Test
	public void testFetchLatestArticleNotExpiredWithStatusApproved()
		throws Exception {

		_article = JournalTestUtil.updateArticle(_article, "Version 2");

		_latestArticle = fetchLatestArticle(
			WorkflowConstants.STATUS_APPROVED, false);

		Assert.assertTrue(_latestArticle.isApproved());
		Assert.assertEquals(
			"Version 2", _latestArticle.getTitle(LocaleUtil.getDefault()));
		Assert.assertEquals(1.1, _latestArticle.getVersion(), 0);
	}

	@Test
	public void testFetchLatestArticleNotExpiredWithStatusExpired()
		throws Exception {

		_article = JournalTestUtil.updateArticle(_article, "Version 2");

		_latestArticle = fetchLatestArticle(
			WorkflowConstants.STATUS_EXPIRED, false);

		Assert.assertNull(_latestArticle);
	}

	@Test
	public void testGetArticles() throws Exception {
		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		JournalArticle approvedJournalArticle = _addApprovedJournalArticle(
			journalFolder, "ZZ Title");
		JournalArticle expiredJournalArticle = _addExpiredJournalArticle(
			journalFolder, "AA Title");

		_addDeletedJournalArticle(journalFolder, RandomTestUtil.randomString());

		List<JournalArticle> journalArticles =
			_journalArticleService.getArticles(
				_group.getGroupId(), journalFolder.getFolderId(),
				LocaleUtil.getDefault());

		Assert.assertTrue(journalArticles.contains(approvedJournalArticle));
		Assert.assertTrue(journalArticles.contains(expiredJournalArticle));
		Assert.assertEquals(
			journalArticles.toString(), 2, journalArticles.size());

		journalArticles = _journalArticleService.getArticles(
			_group.getGroupId(), journalFolder.getFolderId(),
			LocaleUtil.getDefault(), QueryUtil.ALL_POS, QueryUtil.ALL_POS,
			ArticleTitleComparator.getInstance(true));

		Assert.assertEquals(
			Arrays.asList(expiredJournalArticle, approvedJournalArticle),
			journalArticles);

		journalArticles = _journalArticleService.getArticles(
			_group.getGroupId(), journalFolder.getFolderId(),
			LocaleUtil.getDefault(), QueryUtil.ALL_POS, QueryUtil.ALL_POS,
			ArticleTitleComparator.getInstance(false));

		Assert.assertEquals(
			Arrays.asList(approvedJournalArticle, expiredJournalArticle),
			journalArticles);
	}

	@Test
	@TestInfo("LPD-112322")
	public void testGetArticlesByArticleIdWithArticleUpdatePermission()
		throws Exception {

		JournalArticle approvedJournalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		JournalArticle draftJournalArticle = updateArticleStatus(
			approvedJournalArticle, WorkflowConstants.STATUS_DRAFT);

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), JournalArticle.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(approvedJournalArticle.getResourcePrimKey()),
			role.getRoleId(),
			new String[] {ActionKeys.UPDATE, ActionKeys.VIEW});

		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			Assert.assertEquals(
				draftJournalArticle,
				_journalArticleService.getArticle(
					_group.getGroupId(), draftJournalArticle.getArticleId(),
					draftJournalArticle.getVersion()));

			Assert.assertEquals(
				Arrays.asList(approvedJournalArticle, draftJournalArticle),
				_journalArticleService.getArticlesByArticleId(
					_group.getGroupId(), approvedJournalArticle.getArticleId(),
					QueryUtil.ALL_POS, QueryUtil.ALL_POS,
					ArticleVersionComparator.getInstance(true)));
			Assert.assertEquals(
				Arrays.asList(draftJournalArticle),
				_journalArticleService.getArticlesByArticleId(
					_group.getGroupId(), approvedJournalArticle.getArticleId(),
					WorkflowConstants.STATUS_DRAFT, QueryUtil.ALL_POS,
					QueryUtil.ALL_POS, null));
			Assert.assertEquals(
				2,
				_journalArticleService.getArticlesCountByArticleId(
					_group.getGroupId(),
					approvedJournalArticle.getArticleId()));
			Assert.assertEquals(
				1,
				_journalArticleService.getArticlesCountByArticleId(
					_group.getGroupId(), approvedJournalArticle.getArticleId(),
					WorkflowConstants.STATUS_DRAFT));
		}

		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user);
	}

	@Test
	@TestInfo("LPD-112322")
	public void testGetArticlesByArticleIdWithDraftVersion() throws Exception {
		JournalArticle approvedJournalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		updateArticleStatus(
			approvedJournalArticle, WorkflowConstants.STATUS_DRAFT);

		JournalArticle pendingVersionJournalArticle =
			JournalTestUtil.addArticle(
				_group.getGroupId(),
				JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
				RandomTestUtil.randomString(), RandomTestUtil.randomString());

		_journalArticleLocalService.updateStatus(
			TestPropsValues.getUserId(),
			updateArticleStatus(
				pendingVersionJournalArticle, WorkflowConstants.STATUS_DRAFT),
			WorkflowConstants.STATUS_PENDING, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()),
			new HashMap<>());

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			Assert.assertEquals(
				Arrays.asList(approvedJournalArticle),
				_journalArticleService.getArticlesByArticleId(
					_group.getGroupId(), approvedJournalArticle.getArticleId(),
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));
			Assert.assertEquals(
				Collections.emptyList(),
				_journalArticleService.getArticlesByArticleId(
					_group.getGroupId(), approvedJournalArticle.getArticleId(),
					WorkflowConstants.STATUS_DRAFT, QueryUtil.ALL_POS,
					QueryUtil.ALL_POS, null));
			Assert.assertEquals(
				Arrays.asList(pendingVersionJournalArticle),
				_journalArticleService.getArticlesByArticleId(
					_group.getGroupId(),
					pendingVersionJournalArticle.getArticleId(),
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));
			Assert.assertEquals(
				Collections.emptyList(),
				_journalArticleService.getArticlesByArticleId(
					_group.getGroupId(),
					pendingVersionJournalArticle.getArticleId(),
					WorkflowConstants.STATUS_PENDING, QueryUtil.ALL_POS,
					QueryUtil.ALL_POS, null));
			Assert.assertEquals(
				1,
				_journalArticleService.getArticlesCountByArticleId(
					_group.getGroupId(),
					approvedJournalArticle.getArticleId()));
			Assert.assertEquals(
				0,
				_journalArticleService.getArticlesCountByArticleId(
					_group.getGroupId(), approvedJournalArticle.getArticleId(),
					WorkflowConstants.STATUS_DRAFT));
			Assert.assertEquals(
				1,
				_journalArticleService.getArticlesCountByArticleId(
					_group.getGroupId(),
					pendingVersionJournalArticle.getArticleId()));
			Assert.assertEquals(
				0,
				_journalArticleService.getArticlesCountByArticleId(
					_group.getGroupId(),
					pendingVersionJournalArticle.getArticleId(),
					WorkflowConstants.STATUS_PENDING));
		}

		_userLocalService.deleteUser(user);
	}

	@Test
	public void testGetArticlesById() throws Exception {
		List<JournalArticle> expectedArticles = new ArrayList<>();

		JournalArticle article = JournalTestUtil.addArticleWithWorkflow(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), true);

		expectedArticles.add(article);

		article = updateArticleStatus(
			article, WorkflowConstants.STATUS_APPROVED);

		expectedArticles.add(article);

		article = updateArticleStatus(article, WorkflowConstants.STATUS_DRAFT);

		expectedArticles.add(article);

		int actualCount = _journalArticleService.getArticlesCountByArticleId(
			_group.getGroupId(), article.getArticleId());

		Assert.assertEquals(expectedArticles.size(), actualCount);

		List<JournalArticle> articles =
			_journalArticleService.getArticlesByArticleId(
				_group.getGroupId(), article.getArticleId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, ArticleVersionComparator.getInstance(true));

		Assert.assertEquals(
			articles.toString(), expectedArticles.size(), articles.size());

		Assert.assertEquals(expectedArticles, articles);
	}

	@Test
	public void testGetArticlesByIdAndStatus() throws Exception {
		List<JournalArticle> expectedArticles = new ArrayList<>();

		JournalArticle article = JournalTestUtil.addArticleWithWorkflow(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), true);

		expectedArticles.add(article);

		article = updateArticleStatus(
			article, WorkflowConstants.STATUS_APPROVED);

		expectedArticles.add(article);

		updateArticleStatus(article, WorkflowConstants.STATUS_DRAFT);

		int actualCount = _journalArticleService.getArticlesCountByArticleId(
			_group.getGroupId(), article.getArticleId(),
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(expectedArticles.size(), actualCount);

		List<JournalArticle> articles =
			_journalArticleService.getArticlesByArticleId(
				_group.getGroupId(), article.getArticleId(),
				WorkflowConstants.STATUS_APPROVED, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, ArticleVersionComparator.getInstance(true));

		Assert.assertEquals(
			articles.toString(), expectedArticles.size(), articles.size());

		Assert.assertEquals(expectedArticles, articles);
	}

	@Test
	@TestInfo("LPD-112322")
	public void testGetArticlesByLayoutUuidWithDraftAndScheduledArticles()
		throws Exception {

		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		String layoutUuid = RandomTestUtil.randomString();

		JournalArticle approvedJournalArticle = _updateLayoutUuid(
			_addApprovedJournalArticle(
				journalFolder, RandomTestUtil.randomString()),
			layoutUuid);

		_updateLayoutUuid(
			_addDraftJournalArticle(journalFolder, TestPropsValues.getUserId()),
			layoutUuid);
		_updateLayoutUuid(
			_addScheduledJournalArticle(journalFolder), layoutUuid);

		User user = UserTestUtil.addUser();

		JournalArticle userDraftJournalArticle = _updateLayoutUuid(
			_addDraftJournalArticle(journalFolder, user.getUserId()),
			layoutUuid);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			Assert.assertEquals(
				SetUtil.fromArray(
					approvedJournalArticle, userDraftJournalArticle),
				new HashSet<>(
					_journalArticleService.getArticlesByLayoutUuid(
						_group.getGroupId(), layoutUuid)));
			Assert.assertEquals(
				SetUtil.fromArray(
					approvedJournalArticle, userDraftJournalArticle),
				new HashSet<>(
					_journalArticleService.getArticlesByLayoutUuid(
						_group.getGroupId(), layoutUuid, QueryUtil.ALL_POS,
						QueryUtil.ALL_POS)));
			Assert.assertEquals(
				2,
				_journalArticleService.getArticlesByLayoutUuidCount(
					_group.getGroupId(), layoutUuid));
		}

		_userLocalService.deleteUser(user);
	}

	@Test
	public void testGetArticlesByStructureId() throws Exception {
		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), ddmStructure.getStructureId(),
			PortalUtil.getClassNameId(JournalArticle.class));

		String content = DDMStructureTestUtil.getSampleStructuredContent();

		JournalArticle approvedJournalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT, content,
				ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
				LocaleUtil.getSiteDefault());

		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		JournalArticle expiredJournalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(), journalFolder.getFolderId(),
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT, content,
				ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
				LocaleUtil.getSiteDefault());

		expiredJournalArticle = _journalArticleLocalService.expireArticle(
			TestPropsValues.getUserId(), _group.getGroupId(),
			expiredJournalArticle.getArticleId(),
			expiredJournalArticle.getVersion(), null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		List<JournalArticle> journalArticles =
			_journalArticleService.getArticlesByStructureId(
				_group.getGroupId(),
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
				ddmStructure.getStructureId(), WorkflowConstants.STATUS_ANY,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertTrue(journalArticles.contains(approvedJournalArticle));
		Assert.assertTrue(journalArticles.contains(expiredJournalArticle));
		Assert.assertEquals(
			journalArticles.toString(), 2, journalArticles.size());

		journalArticles = _journalArticleService.getArticlesByStructureId(
			_group.getGroupId(), JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			ddmStructure.getStructureId(), WorkflowConstants.STATUS_EXPIRED,
			QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertEquals(
			Arrays.asList(expiredJournalArticle), journalArticles);

		journalArticles = _journalArticleService.getArticlesByStructureId(
			_group.getGroupId(), journalFolder.getFolderId(),
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			ddmStructure.getStructureId(), WorkflowConstants.STATUS_EXPIRED,
			QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertEquals(
			Arrays.asList(expiredJournalArticle), journalArticles);

		journalArticles = _journalArticleService.getArticlesByStructureId(
			_group.getGroupId(), JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			ddmStructure.getStructureId(), WorkflowConstants.STATUS_ANY,
			QueryUtil.ALL_POS, QueryUtil.ALL_POS,
			ArticleIDComparator.getInstance(true));

		Assert.assertEquals(
			Arrays.asList(approvedJournalArticle, expiredJournalArticle),
			journalArticles);

		journalArticles = _journalArticleService.getArticlesByStructureId(
			_group.getGroupId(), JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			ddmStructure.getStructureId(), WorkflowConstants.STATUS_ANY,
			QueryUtil.ALL_POS, QueryUtil.ALL_POS,
			ArticleIDComparator.getInstance(false));

		Assert.assertEquals(
			Arrays.asList(expiredJournalArticle, approvedJournalArticle),
			journalArticles);
	}

	@Test
	@TestInfo("LPD-112322")
	public void testGetArticlesByStructureIdWithDraftAndScheduledArticles()
		throws Exception {

		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), ddmStructure.getStructureId(),
			PortalUtil.getClassNameId(JournalArticle.class));

		JournalArticle approvedJournalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				journalFolder.getFolderId(),
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
				DDMStructureTestUtil.getSampleStructuredContent(),
				ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
				LocaleUtil.getSiteDefault(),
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		JournalTestUtil.addArticleWithXMLContent(
			journalFolder.getFolderId(),
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			DDMStructureTestUtil.getSampleStructuredContent(),
			ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
			LocaleUtil.getSiteDefault(), serviceContext);

		_addScheduledJournalArticle(ddmStructure, ddmTemplate, journalFolder);

		JournalArticle pendingJournalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				journalFolder.getFolderId(),
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
				DDMStructureTestUtil.getSampleStructuredContent(),
				ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
				LocaleUtil.getSiteDefault(), serviceContext);

		_journalArticleLocalService.updateStatus(
			TestPropsValues.getUserId(), pendingJournalArticle,
			WorkflowConstants.STATUS_PENDING, null, serviceContext,
			new HashMap<>());

		User user = UserTestUtil.addUser();

		ServiceContext userServiceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), user.getUserId());

		userServiceContext.setWorkflowAction(
			WorkflowConstants.ACTION_SAVE_DRAFT);

		JournalArticle userDraftJournalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				journalFolder.getFolderId(),
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
				DDMStructureTestUtil.getSampleStructuredContent(),
				ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
				LocaleUtil.getSiteDefault(), userServiceContext);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			Assert.assertEquals(
				SetUtil.fromArray(
					approvedJournalArticle, userDraftJournalArticle),
				new HashSet<>(
					_journalArticleService.getArticlesByStructureId(
						_group.getGroupId(), journalFolder.getFolderId(),
						JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
						ddmStructure.getStructureId(),
						WorkflowConstants.STATUS_ANY, QueryUtil.ALL_POS,
						QueryUtil.ALL_POS, null)));
			Assert.assertEquals(
				Arrays.asList(userDraftJournalArticle),
				_journalArticleService.getArticlesByStructureId(
					_group.getGroupId(), journalFolder.getFolderId(),
					JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
					ddmStructure.getStructureId(),
					WorkflowConstants.STATUS_DRAFT, QueryUtil.ALL_POS,
					QueryUtil.ALL_POS, null));
			Assert.assertEquals(
				2,
				_journalArticleService.getArticlesCountByStructureId(
					_group.getGroupId(), journalFolder.getFolderId(),
					JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
					ddmStructure.getStructureId(),
					WorkflowConstants.STATUS_ANY));
			Assert.assertEquals(
				1,
				_journalArticleService.getArticlesCountByStructureId(
					_group.getGroupId(), journalFolder.getFolderId(),
					JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
					ddmStructure.getStructureId(),
					WorkflowConstants.STATUS_DRAFT));
			Assert.assertEquals(
				0,
				_journalArticleService.getArticlesCountByStructureId(
					_group.getGroupId(), journalFolder.getFolderId(),
					JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
					ddmStructure.getStructureId(),
					WorkflowConstants.STATUS_PENDING));
		}

		_userLocalService.deleteUser(user);
	}

	@Test
	public void testGetArticlesByStructureIdWithNoPermissions()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), ddmStructure.getStructureId(),
			PortalUtil.getClassNameId(JournalArticle.class));

		String content = DDMStructureTestUtil.getSampleStructuredContent();

		JournalArticle approvedJournalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT, content,
				ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
				LocaleUtil.getSiteDefault());

		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		JournalArticle expiredJournalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(), journalFolder.getFolderId(),
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT, content,
				ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
				LocaleUtil.getSiteDefault());

		expiredJournalArticle = _journalArticleLocalService.expireArticle(
			TestPropsValues.getUserId(), _group.getGroupId(),
			expiredJournalArticle.getArticleId(),
			expiredJournalArticle.getVersion(), null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_removeJournalArticleRoleResourcePermission(
			RoleConstants.GUEST,
			Arrays.asList(approvedJournalArticle, expiredJournalArticle),
			ActionKeys.VIEW);

		User user = UserTestUtil.addUser();

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PermissionThreadLocal.setPermissionChecker(
				_permissionCheckerFactory.create(user));

			List<JournalArticle> journalArticles =
				_journalArticleService.getArticlesByStructureId(
					_group.getGroupId(),
					JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
					ddmStructure.getStructureId(), WorkflowConstants.STATUS_ANY,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

			Assert.assertEquals(
				journalArticles.toString(), 0, journalArticles.size());
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
		}
	}

	@Test
	public void testGetArticlesCount() throws Exception {
		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		_addApprovedJournalArticle(
			journalFolder, RandomTestUtil.randomString());
		_addDeletedJournalArticle(journalFolder, RandomTestUtil.randomString());
		_addExpiredJournalArticle(journalFolder, RandomTestUtil.randomString());

		_assertGetArticlesCount(
			journalFolder, 1, WorkflowConstants.STATUS_APPROVED);
		_assertGetArticlesCount(
			journalFolder, 1, WorkflowConstants.STATUS_EXPIRED);
		_assertGetArticlesCount(
			journalFolder, 1, WorkflowConstants.STATUS_IN_TRASH);
	}

	@Test
	public void testGetArticlesCountByStructureId() throws Exception {
		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), ddmStructure.getStructureId(),
			PortalUtil.getClassNameId(JournalArticle.class));

		String content = DDMStructureTestUtil.getSampleStructuredContent();

		JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT, content,
			ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
			LocaleUtil.getSiteDefault());

		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(), journalFolder.getFolderId(),
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT, content,
			ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
			LocaleUtil.getSiteDefault());

		JournalArticle expiredJournalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(), journalFolder.getFolderId(),
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT, content,
				ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
				LocaleUtil.getSiteDefault());

		JournalTestUtil.expireArticle(
			_group.getGroupId(), expiredJournalArticle);

		Assert.assertEquals(
			2,
			_journalArticleService.getArticlesCountByStructureId(
				_group.getGroupId(),
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
				ddmStructure.getStructureId(),
				WorkflowConstants.STATUS_APPROVED));

		Assert.assertEquals(
			1,
			_journalArticleService.getArticlesCountByStructureId(
				_group.getGroupId(), journalFolder.getFolderId(),
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
				ddmStructure.getStructureId(),
				WorkflowConstants.STATUS_APPROVED));
	}

	@Test
	@TestInfo("LPD-110134")
	public void testGetArticlesCountWithDraftArticles() throws Exception {
		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		_addApprovedJournalArticle(
			journalFolder, RandomTestUtil.randomString());
		_addDraftJournalArticle(journalFolder, TestPropsValues.getUserId());

		User user = UserTestUtil.addUser();

		_addDraftJournalArticle(journalFolder, user.getUserId());

		Assert.assertEquals(
			3,
			_journalArticleService.getArticlesCount(
				_group.getGroupId(), journalFolder.getFolderId()));
		_assertGetArticlesCount(
			journalFolder, 2, WorkflowConstants.STATUS_DRAFT);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			Assert.assertEquals(
				2,
				_journalArticleService.getArticlesCount(
					_group.getGroupId(), journalFolder.getFolderId()));
			_assertGetArticlesCount(
				journalFolder, 1, WorkflowConstants.STATUS_DRAFT);
		}
	}

	@Test
	public void testGetArticlesCountWithNoPermissions() throws Exception {
		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		JournalArticle approvedJournalArticle = _addApprovedJournalArticle(
			journalFolder, RandomTestUtil.randomString());
		JournalArticle expiredJournalArticle = _addExpiredJournalArticle(
			journalFolder, RandomTestUtil.randomString());
		JournalArticle deletedJournalArticle = _addDeletedJournalArticle(
			journalFolder, RandomTestUtil.randomString());

		_removeJournalArticleRoleResourcePermission(
			RoleConstants.GUEST,
			Arrays.asList(
				approvedJournalArticle, expiredJournalArticle,
				deletedJournalArticle),
			ActionKeys.VIEW);

		User user = UserTestUtil.addUser();

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PermissionThreadLocal.setPermissionChecker(
				_permissionCheckerFactory.create(user));

			_assertGetArticlesCount(
				journalFolder, 0, WorkflowConstants.STATUS_APPROVED);
			_assertGetArticlesCount(
				journalFolder, 0, WorkflowConstants.STATUS_EXPIRED);
			_assertGetArticlesCount(
				journalFolder, 0, WorkflowConstants.STATUS_IN_TRASH);
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
		}
	}

	@Test
	@TestInfo("LPD-110134")
	public void testGetArticlesWithApprovedAndDraftVersions() throws Exception {
		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		JournalArticle journalArticle = _addApprovedJournalArticle(
			journalFolder, RandomTestUtil.randomString());

		JournalArticle draftJournalArticle = JournalTestUtil.updateArticle(
			journalArticle, RandomTestUtil.randomString(),
			journalArticle.getContent(), true, false,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		User user = UserTestUtil.addUser();

		JournalArticle userJournalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(), journalFolder.getFolderId(),
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), LocaleUtil.getSiteDefault(), false,
			true,
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), user.getUserId()));

		JournalArticle userDraftJournalArticle = JournalTestUtil.updateArticle(
			user.getUserId(), userJournalArticle,
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(), RandomTestUtil.randomString()
			).build(),
			userJournalArticle.getContent(), true, false,
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), user.getUserId()));

		Assert.assertEquals(
			SetUtil.fromArray(draftJournalArticle, userDraftJournalArticle),
			new HashSet<>(
				_journalArticleService.getArticles(
					_group.getGroupId(), journalFolder.getFolderId(),
					LocaleUtil.getDefault())));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			Assert.assertEquals(
				SetUtil.fromArray(journalArticle, userDraftJournalArticle),
				new HashSet<>(
					_journalArticleService.getArticles(
						_group.getGroupId(), journalFolder.getFolderId(),
						LocaleUtil.getDefault())));
			Assert.assertEquals(
				SetUtil.fromArray(journalArticle, userDraftJournalArticle),
				new HashSet<>(
					_journalArticleService.getArticles(
						_group.getGroupId(), journalFolder.getFolderId(),
						LocaleUtil.getDefault(), QueryUtil.ALL_POS,
						QueryUtil.ALL_POS, null)));
		}
	}

	@Test
	@TestInfo("LPD-110134")
	public void testGetArticlesWithDraftAndScheduledArticles()
		throws Exception {

		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		JournalArticle approvedJournalArticle = _addApprovedJournalArticle(
			journalFolder, RandomTestUtil.randomString());
		JournalArticle draftJournalArticle = _addDraftJournalArticle(
			journalFolder, TestPropsValues.getUserId());
		JournalArticle scheduledJournalArticle = _addScheduledJournalArticle(
			journalFolder);

		User user = UserTestUtil.addUser();

		JournalArticle userDraftJournalArticle = _addDraftJournalArticle(
			journalFolder, user.getUserId());

		Assert.assertEquals(
			SetUtil.fromArray(
				approvedJournalArticle, draftJournalArticle,
				scheduledJournalArticle, userDraftJournalArticle),
			new HashSet<>(
				_journalArticleService.getArticles(
					_group.getGroupId(), journalFolder.getFolderId(),
					LocaleUtil.getDefault())));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			Assert.assertEquals(
				SetUtil.fromArray(
					approvedJournalArticle, userDraftJournalArticle),
				new HashSet<>(
					_journalArticleService.getArticles(
						_group.getGroupId(), journalFolder.getFolderId(),
						LocaleUtil.getDefault())));
			Assert.assertEquals(
				SetUtil.fromArray(
					approvedJournalArticle, userDraftJournalArticle),
				new HashSet<>(
					_journalArticleService.getArticles(
						_group.getGroupId(), journalFolder.getFolderId(),
						LocaleUtil.getDefault(), QueryUtil.ALL_POS,
						QueryUtil.ALL_POS, null)));
		}
	}

	@Test
	@TestInfo("LPD-110134")
	public void testGetArticlesWithExpiredArticles() throws Exception {
		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		JournalArticle journalArticle = _addApprovedJournalArticle(
			journalFolder, RandomTestUtil.randomString());

		JournalArticle expiredJournalArticle =
			_journalArticleLocalService.expireArticle(
				TestPropsValues.getUserId(), _group.getGroupId(),
				journalArticle.getArticleId(), journalArticle.getVersion(),
				null,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			Assert.assertEquals(
				Arrays.asList(expiredJournalArticle),
				_journalArticleService.getArticles(
					_group.getGroupId(), journalFolder.getFolderId(),
					LocaleUtil.getDefault()));
		}
	}

	@Test
	public void testGetArticlesWithNoPermissions() throws Exception {
		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		JournalArticle approvedJournalArticle = _addApprovedJournalArticle(
			journalFolder, RandomTestUtil.randomString());
		JournalArticle expiredJournalArticle = _addExpiredJournalArticle(
			journalFolder, RandomTestUtil.randomString());

		_removeJournalArticleRoleResourcePermission(
			RoleConstants.GUEST,
			Arrays.asList(approvedJournalArticle, expiredJournalArticle),
			ActionKeys.VIEW);

		User user = UserTestUtil.addUser();

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PermissionThreadLocal.setPermissionChecker(
				_permissionCheckerFactory.create(user));

			List<JournalArticle> journalArticles =
				_journalArticleService.getArticles(
					_group.getGroupId(), journalFolder.getFolderId(),
					LocaleUtil.getDefault());

			Assert.assertEquals(
				journalArticles.toString(), 0, journalArticles.size());
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
		}
	}

	@Test
	@TestInfo("LPD-110134")
	public void testGetArticlesWithSiteContentReviewer() throws Exception {
		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		JournalArticle approvedJournalArticle = _addApprovedJournalArticle(
			journalFolder, RandomTestUtil.randomString());
		JournalArticle draftJournalArticle = _addDraftJournalArticle(
			journalFolder, TestPropsValues.getUserId());

		User user = UserTestUtil.addGroupUser(
			_group, RoleConstants.SITE_CONTENT_REVIEWER);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _journalArticleService.getArticle(
						_group.getGroupId(),
						draftJournalArticle.getArticleId()));

			Assert.assertEquals(
				JournalArticle.class.getName(),
				mustHavePermission.resourceName);
			Assert.assertEquals(
				draftJournalArticle.getResourcePrimKey(),
				mustHavePermission.resourceId);
			Assert.assertArrayEquals(
				new String[] {ActionKeys.VIEW}, mustHavePermission.actionId);

			Assert.assertEquals(
				Arrays.asList(approvedJournalArticle),
				_journalArticleService.getArticles(
					_group.getGroupId(), journalFolder.getFolderId(),
					LocaleUtil.getDefault()));
			Assert.assertEquals(
				Collections.emptyList(),
				_journalArticleService.getLatestArticles(
					_group.getGroupId(), WorkflowConstants.STATUS_DRAFT,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));
		}
	}

	@Test
	@TestInfo("LPD-110134")
	public void testGetArticlesWithSiteRoleUpdatePermission() throws Exception {
		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		JournalArticle approvedJournalArticle = _addApprovedJournalArticle(
			journalFolder, RandomTestUtil.randomString());
		JournalArticle draftJournalArticle = _addDraftJournalArticle(
			journalFolder, TestPropsValues.getUserId());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_SITE);

		RoleTestUtil.addResourcePermission(
			role, JournalArticle.class.getName(), ResourceConstants.SCOPE_GROUP,
			String.valueOf(_group.getGroupId()), ActionKeys.UPDATE);

		User user = UserTestUtil.addGroupUser(_group, role.getName());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			Assert.assertEquals(
				draftJournalArticle,
				_journalArticleService.getArticle(
					_group.getGroupId(), draftJournalArticle.getArticleId()));

			Assert.assertEquals(
				SetUtil.fromArray(approvedJournalArticle, draftJournalArticle),
				new HashSet<>(
					_journalArticleService.getArticles(
						_group.getGroupId(), journalFolder.getFolderId(),
						LocaleUtil.getDefault())));
			Assert.assertEquals(
				2,
				_journalArticleService.getArticlesCount(
					_group.getGroupId(), journalFolder.getFolderId()));
			Assert.assertEquals(
				Arrays.asList(draftJournalArticle),
				_journalArticleService.getLatestArticles(
					_group.getGroupId(), WorkflowConstants.STATUS_DRAFT,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));
		}

		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user);
	}

	@Test
	@TestInfo("LPD-112322")
	public void testGetFoldersAndArticlesCountWithDraftAndScheduledArticles()
		throws Exception {

		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		_addApprovedJournalArticle(
			journalFolder, RandomTestUtil.randomString());
		_addDraftJournalArticle(journalFolder, TestPropsValues.getUserId());
		_addScheduledJournalArticle(journalFolder);

		User user = UserTestUtil.addUser();

		_addDraftJournalArticle(journalFolder, user.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			Assert.assertEquals(
				2,
				_journalArticleService.getFoldersAndArticlesCount(
					_group.getGroupId(),
					Arrays.asList(journalFolder.getFolderId())));
		}

		_userLocalService.deleteUser(user);
	}

	@Test
	public void testGetFoldersAndArticlesCountWithEmptyFolderIds() {
		Assert.assertEquals(
			0,
			_journalArticleService.getFoldersAndArticlesCount(
				_group.getGroupId(), Collections.emptyList()));
	}

	@Test
	public void testGetGroupArticlesWhenUserNotNullAndStatusAny()
		throws Exception {

		List<JournalArticle> expectedArticles = addArticles(
			2, RandomTestUtil.randomString());

		_article = updateArticleStatus(
			_article, WorkflowConstants.STATUS_DRAFT);

		expectedArticles.add(_article);

		int count = _journalArticleService.getGroupArticlesCount(
			_group.getGroupId(), _article.getUserId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Assert.assertEquals(3, count);

		List<JournalArticle> articles = _journalArticleService.getGroupArticles(
			_group.getGroupId(), _article.getUserId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, null);

		Assert.assertEquals(expectedArticles, articles);
	}

	@Test
	public void testGetGroupArticlesWhenUserNotNullAndStatusApproved()
		throws Exception {

		List<JournalArticle> expectedArticles = addArticles(
			2, RandomTestUtil.randomString());

		expectedArticles.add(0, _article);

		_article = updateArticleStatus(
			_article, WorkflowConstants.STATUS_DRAFT);

		int count = _journalArticleService.getGroupArticlesCount(
			_group.getGroupId(), _article.getUserId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(3, count);

		List<JournalArticle> articles = _journalArticleService.getGroupArticles(
			_group.getGroupId(), _article.getUserId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			WorkflowConstants.STATUS_APPROVED, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, null);

		Assert.assertEquals(expectedArticles, articles);
	}

	@Test
	public void testGetGroupArticlesWhenUserNullAndStatusAny()
		throws Exception {

		List<JournalArticle> expectedArticles = addArticles(
			2, RandomTestUtil.randomString());

		_article = updateArticleStatus(
			_article, WorkflowConstants.STATUS_DRAFT);

		expectedArticles.add(_article);

		int count = _journalArticleService.getGroupArticlesCount(
			_group.getGroupId(), 0,
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Assert.assertEquals(3, count);

		List<JournalArticle> articles = _journalArticleService.getGroupArticles(
			_group.getGroupId(), 0,
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, null);

		Assert.assertEquals(expectedArticles, articles);
	}

	@Test
	public void testGetGroupArticlesWhenUserNullAndStatusApproved()
		throws Exception {

		List<JournalArticle> expectedArticles = addArticles(
			2, RandomTestUtil.randomString());

		expectedArticles.add(0, _article);

		_article = updateArticleStatus(
			_article, WorkflowConstants.STATUS_DRAFT);

		int count = _journalArticleService.getGroupArticlesCount(
			_group.getGroupId(), 0,
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(3, count);

		List<JournalArticle> articles = _journalArticleService.getGroupArticles(
			_group.getGroupId(), 0,
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			WorkflowConstants.STATUS_APPROVED, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, null);

		Assert.assertEquals(expectedArticles, articles);
	}

	@Test
	@TestInfo("LPD-112322")
	public void testGetGroupArticlesWithDraftAndScheduledArticles()
		throws Exception {

		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		JournalArticle approvedJournalArticle = _addApprovedJournalArticle(
			journalFolder, RandomTestUtil.randomString());

		_addDraftJournalArticle(journalFolder, TestPropsValues.getUserId());
		_addScheduledJournalArticle(journalFolder);

		User user = UserTestUtil.addUser();

		JournalArticle userDraftJournalArticle = _addDraftJournalArticle(
			journalFolder, user.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			Assert.assertEquals(
				SetUtil.fromArray(
					approvedJournalArticle, userDraftJournalArticle),
				new HashSet<>(
					_journalArticleService.getGroupArticles(
						_group.getGroupId(), 0, journalFolder.getFolderId(),
						WorkflowConstants.STATUS_ANY, QueryUtil.ALL_POS,
						QueryUtil.ALL_POS, null)));
			Assert.assertEquals(
				Collections.emptyList(),
				_journalArticleService.getGroupArticles(
					_group.getGroupId(), TestPropsValues.getUserId(),
					journalFolder.getFolderId(), WorkflowConstants.STATUS_DRAFT,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));
			Assert.assertEquals(
				2,
				_journalArticleService.getGroupArticlesCount(
					_group.getGroupId(), 0, journalFolder.getFolderId(),
					WorkflowConstants.STATUS_ANY));
			Assert.assertEquals(
				0,
				_journalArticleService.getGroupArticlesCount(
					_group.getGroupId(), TestPropsValues.getUserId(),
					journalFolder.getFolderId(),
					WorkflowConstants.STATUS_DRAFT));
		}

		_userLocalService.deleteUser(user);
	}

	@Test
	public void testGetLatestArticleByExternalReferenceCode() throws Exception {
		long groupId = _article.getGroupId();
		String externalReferenceCode = _article.getExternalReferenceCode();

		_article = JournalTestUtil.updateArticle(_article, "Version 2");

		_latestArticle =
			_journalArticleService.getLatestArticleByExternalReferenceCode(
				groupId, externalReferenceCode);

		Assert.assertEquals(
			"Version 2", _latestArticle.getTitle(LocaleUtil.getDefault()));
		Assert.assertEquals(1.1, _latestArticle.getVersion(), 0);
		Assert.assertEquals(
			externalReferenceCode, _latestArticle.getExternalReferenceCode());
	}

	@Test(expected = NoSuchArticleException.class)
	public void testGetLatestArticleByNonexistentExternalReferenceCode()
		throws Exception {

		_journalArticleService.getLatestArticleByExternalReferenceCode(
			_article.getGroupId(), RandomTestUtil.randomString());
	}

	@Test
	public void testGetLatestArticlesByStatus() throws Exception {
		List<JournalArticle> articles = addArticles(
			1, RandomTestUtil.randomString());

		articles.add(0, _article);

		int count = _journalArticleService.getLatestArticlesCount(
			_group.getGroupId(), WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(2, count);

		Assert.assertEquals(
			_journalArticleService.getLatestArticles(
				_group.getGroupId(), WorkflowConstants.STATUS_APPROVED,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS, null),
			articles);

		_article = updateArticleStatus(
			_article, WorkflowConstants.STATUS_DRAFT);

		int draftCount = _journalArticleService.getLatestArticlesCount(
			_group.getGroupId(), WorkflowConstants.STATUS_DRAFT);

		Assert.assertEquals(1, draftCount);

		List<JournalArticle> draftArticles =
			_journalArticleService.getLatestArticles(
				_group.getGroupId(), WorkflowConstants.STATUS_DRAFT,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertEquals(_article, draftArticles.get(0));
	}

	@Test
	@TestInfo("LPD-110134")
	public void testGetLatestArticlesWithDraftAndScheduledArticles()
		throws Exception {

		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		_addApprovedJournalArticle(
			journalFolder, RandomTestUtil.randomString());

		JournalArticle draftJournalArticle = _addDraftJournalArticle(
			journalFolder, TestPropsValues.getUserId());
		JournalArticle scheduledJournalArticle = _addScheduledJournalArticle(
			journalFolder);

		User user = UserTestUtil.addUser();

		JournalArticle userDraftJournalArticle = _addDraftJournalArticle(
			journalFolder, user.getUserId());

		Assert.assertEquals(
			SetUtil.fromArray(draftJournalArticle, userDraftJournalArticle),
			new HashSet<>(
				_journalArticleService.getLatestArticles(
					_group.getGroupId(), WorkflowConstants.STATUS_DRAFT,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null)));

		Assert.assertEquals(
			2,
			_journalArticleService.getLatestArticlesCount(
				_group.getGroupId(), WorkflowConstants.STATUS_DRAFT));
		Assert.assertEquals(
			Arrays.asList(scheduledJournalArticle),
			_journalArticleService.getLatestArticles(
				_group.getGroupId(), WorkflowConstants.STATUS_SCHEDULED,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			Assert.assertEquals(
				Arrays.asList(userDraftJournalArticle),
				_journalArticleService.getLatestArticles(
					_group.getGroupId(), WorkflowConstants.STATUS_DRAFT,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));
			Assert.assertEquals(
				Collections.emptyList(),
				_journalArticleService.getLatestArticles(
					_group.getGroupId(), WorkflowConstants.STATUS_SCHEDULED,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));
			Assert.assertEquals(
				1,
				_journalArticleService.getLatestArticlesCount(
					_group.getGroupId(), WorkflowConstants.STATUS_DRAFT));
			Assert.assertEquals(
				0,
				_journalArticleService.getLatestArticlesCount(
					_group.getGroupId(), WorkflowConstants.STATUS_SCHEDULED));
		}
	}

	@Test
	@TestInfo("LPD-112322")
	public void testGetLayoutArticlesWithDraftAndScheduledArticles()
		throws Exception {

		JournalFolderFixture journalFolderFixture = new JournalFolderFixture(
			_journalFolderLocalService);

		JournalFolder journalFolder = journalFolderFixture.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		JournalArticle approvedJournalArticle = _updateLayoutUuid(
			_addApprovedJournalArticle(
				journalFolder, RandomTestUtil.randomString()),
			RandomTestUtil.randomString());

		_updateLayoutUuid(
			_addDraftJournalArticle(journalFolder, TestPropsValues.getUserId()),
			RandomTestUtil.randomString());
		_updateLayoutUuid(
			_journalArticleLocalService.updateStatus(
				TestPropsValues.getUserId(),
				_addDraftJournalArticle(
					journalFolder, TestPropsValues.getUserId()),
				WorkflowConstants.STATUS_PENDING, null,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()),
				new HashMap<>()),
			RandomTestUtil.randomString());
		_updateLayoutUuid(
			_addScheduledJournalArticle(journalFolder),
			RandomTestUtil.randomString());

		User user = UserTestUtil.addUser();

		JournalArticle userDraftJournalArticle = _updateLayoutUuid(
			_addDraftJournalArticle(journalFolder, user.getUserId()),
			RandomTestUtil.randomString());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			Assert.assertEquals(
				SetUtil.fromArray(
					_article, approvedJournalArticle, userDraftJournalArticle),
				new HashSet<>(
					_journalArticleService.getLayoutArticles(
						_group.getGroupId(),
						JournalArticleConstants.CLASS_NAME_ID_DEFAULT)));
			Assert.assertEquals(
				SetUtil.fromArray(
					_article, approvedJournalArticle, userDraftJournalArticle),
				new HashSet<>(
					_journalArticleService.getLayoutArticles(
						_group.getGroupId(),
						JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
						QueryUtil.ALL_POS, QueryUtil.ALL_POS)));
			Assert.assertEquals(
				3,
				_journalArticleService.getLayoutArticlesCount(
					_group.getGroupId(),
					JournalArticleConstants.CLASS_NAME_ID_DEFAULT));
		}

		_userLocalService.deleteUser(user);
	}

	@Test
	@TestInfo("LPD-110132")
	public void testSubscribeStructure() throws Exception {
		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());
		User user = UserTestUtil.addUser();

		try {
			_journalArticleService.subscribeStructure(
				_group.getGroupId(), user.getUserId(),
				ddmStructure.getStructureId());

			Assert.fail();
		}
		catch (PrincipalException principalException) {
		}

		Assert.assertFalse(
			_subscriptionLocalService.isSubscribed(
				_group.getCompanyId(), user.getUserId(),
				DDMStructure.class.getName(), ddmStructure.getStructureId()));

		_journalArticleService.subscribeStructure(
			_group.getGroupId(), TestPropsValues.getUserId(),
			ddmStructure.getStructureId());

		Assert.assertTrue(
			_subscriptionLocalService.isSubscribed(
				_group.getCompanyId(), TestPropsValues.getUserId(),
				DDMStructure.class.getName(), ddmStructure.getStructureId()));
	}

	@Test
	@TestInfo("LPD-110132")
	public void testUnsubscribeStructure() throws Exception {
		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());
		User user = UserTestUtil.addUser();

		_journalArticleLocalService.subscribeStructure(
			_group.getGroupId(), TestPropsValues.getUserId(),
			ddmStructure.getStructureId());
		_journalArticleLocalService.subscribeStructure(
			_group.getGroupId(), user.getUserId(),
			ddmStructure.getStructureId());

		try {
			_journalArticleService.unsubscribeStructure(
				_group.getGroupId(), user.getUserId(),
				ddmStructure.getStructureId());

			Assert.fail();
		}
		catch (PrincipalException principalException) {
		}

		Assert.assertTrue(
			_subscriptionLocalService.isSubscribed(
				_group.getCompanyId(), user.getUserId(),
				DDMStructure.class.getName(), ddmStructure.getStructureId()));

		_journalArticleService.unsubscribeStructure(
			_group.getGroupId(), TestPropsValues.getUserId(),
			ddmStructure.getStructureId());

		Assert.assertFalse(
			_subscriptionLocalService.isSubscribed(
				_group.getCompanyId(), TestPropsValues.getUserId(),
				DDMStructure.class.getName(), ddmStructure.getStructureId()));
	}

	@Test
	@TestInfo("LPD-121353")
	public void testUpdateArticle() throws Exception {
		_article.setDisplayDate(new Date());

		_article = JournalTestUtil.updateArticle(_article, "Version 2");

		Assert.assertEquals(
			"Version 2", _article.getTitle(LocaleUtil.getDefault()));
		Assert.assertTrue(_article.isApproved());
		Assert.assertEquals(1.1, _article.getVersion(), 0);

		AssetEntry assetEntry = _assetEntryLocalService.getEntry(
			_article.getModelClassName(), _article.getResourcePrimKey());

		Assert.assertEquals(
			_article.getDisplayDate(), assetEntry.getPublishDate());

		User user = UserTestUtil.addUser();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		try {
			_journalArticleService.updateArticle(
				user.getUserId(), _group.getGroupId(), _article.getFolderId(),
				_article.getArticleId(), _article.getVersion(),
				_article.getTitleMap(), _article.getDescriptionMap(),
				_article.getContent(), _article.getLayoutUuid(),
				serviceContext);

			Assert.fail();
		}
		catch (PrincipalException principalException) {
		}

		_article = _journalArticleService.updateArticle(
			TestPropsValues.getUserId(), _group.getGroupId(),
			_article.getFolderId(), _article.getArticleId(),
			_article.getVersion(), _article.getTitleMap(),
			_article.getDescriptionMap(), _article.getContent(),
			_article.getLayoutUuid(), serviceContext);

		Assert.assertEquals(1.2, _article.getVersion(), 0);

		_testUpdateArticleWithSmallImageFileEntryWithoutViewPermission();
	}

	@Test
	@TestInfo("LPD-121353")
	public void testUpdateArticleDefaultValues() throws Exception {
		_testUpdateArticleDefaultValues();
		_testUpdateArticleDefaultValuesWithInvalidArticle();
		_testUpdateArticleDefaultValuesWithSmallImageFileEntryWithoutViewPermission();
		_testUpdateArticleDefaultValuesWithoutUpdatePermission();
	}

	@Test
	public void testUpdateArticleFolder() throws Exception {
		User user = UserTestUtil.addUser();

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			user.getUserId(), _group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		JournalFolder journalFolder = JournalTestUtil.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), JournalFolder.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(journalFolder.getFolderId()), role.getRoleId(),
			new String[] {ActionKeys.ADD_ARTICLE});

		_userLocalService.addRoleUser(role.getRoleId(), user.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			journalArticle = _journalArticleService.updateArticle(
				_group.getGroupId(), journalFolder.getFolderId(),
				journalArticle.getArticleId(), journalArticle.getVersion(),
				journalArticle.getContent(),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), user.getUserId()));
		}

		Assert.assertEquals(
			journalFolder.getFolderId(), journalArticle.getFolderId());
	}

	@Test(expected = InvalidFolderException.class)
	public void testUpdateArticleFolderOfAnotherGroup() throws Exception {
		_otherGroup = GroupTestUtil.addGroup();

		JournalFolder journalFolder = JournalTestUtil.addFolder(
			_otherGroup.getGroupId(), RandomTestUtil.randomString());

		_journalArticleService.updateArticle(
			_group.getGroupId(), journalFolder.getFolderId(),
			_article.getArticleId(), _article.getVersion(),
			_article.getContent(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	@Test
	public void testUpdateArticleFolderWithoutAddArticlePermission()
		throws Exception {

		User user = UserTestUtil.addUser();

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			user.getUserId(), _group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		JournalFolder journalFolder = JournalTestUtil.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), user.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			_assertMustHaveAddArticlePermission(
				() -> _journalArticleService.updateArticle(
					_group.getGroupId(), journalFolder.getFolderId(),
					journalArticle.getArticleId(), journalArticle.getVersion(),
					journalArticle.getContent(), serviceContext));
			_assertMustHaveAddArticlePermission(
				() -> _journalArticleService.updateArticle(
					user.getUserId(), _group.getGroupId(),
					journalFolder.getFolderId(), journalArticle.getArticleId(),
					journalArticle.getVersion(), journalArticle.getTitleMap(),
					journalArticle.getDescriptionMap(),
					journalArticle.getContent(), journalArticle.getLayoutUuid(),
					serviceContext));
			_assertMustHaveAddArticlePermission(
				() -> _journalArticleService.updateArticle(
					_group.getGroupId(), journalFolder.getFolderId(),
					journalArticle.getArticleId(), journalArticle.getVersion(),
					journalArticle.getTitleMap(),
					journalArticle.getDescriptionMap(),
					journalArticle.getFriendlyURLMap(),
					journalArticle.getContent(),
					journalArticle.getDDMTemplateKey(),
					journalArticle.getLayoutUuid(), 0, 0, 0, 0, 0, 0, 0, 0, 0,
					0, true, 0, 0, 0, 0, 0, true, true, false, 0, 0, null, null,
					null, null, serviceContext));
		}

		JournalArticle latestJournalArticle =
			_journalArticleLocalService.getLatestArticle(
				journalArticle.getResourcePrimKey());

		Assert.assertEquals(
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			latestJournalArticle.getFolderId());
	}

	@Test
	public void testUpdateExpiredArticle() throws Exception {
		_article = JournalTestUtil.expireArticle(
			_group.getGroupId(), _article, _article.getVersion());

		Assert.assertTrue(_article.isExpired());

		_article.setDisplayDate(new Date());

		_article = JournalTestUtil.updateArticle(_article, "Version 2");

		Assert.assertEquals(
			"Version 2", _article.getTitle(LocaleUtil.getDefault()));
		Assert.assertTrue(_article.isApproved());
		Assert.assertEquals(1.1, _article.getVersion(), 0);

		AssetEntry assetEntry = _assetEntryLocalService.getEntry(
			_article.getModelClassName(), _article.getResourcePrimKey());

		Assert.assertEquals(
			_article.getDisplayDate(), assetEntry.getPublishDate());
	}

	@Test
	@TestInfo("LPD-110158")
	public void testUpdateStatus() throws Exception {
		_workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
			TestPropsValues.getUserId(), _group.getCompanyId(),
			_group.getGroupId(), JournalFolder.class.getName(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			JournalArticleConstants.DDM_STRUCTURE_ID_ALL, "Single Approver", 1);

		JournalArticle journalArticle = JournalTestUtil.addArticleWithWorkflow(
			_group.getGroupId(), false);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		Assert.assertThrows(
			PrincipalException.class,
			() -> _journalArticleService.updateStatus(
				_group.getGroupId(), journalArticle.getArticleId(),
				journalArticle.getVersion(), WorkflowConstants.STATUS_APPROVED,
				null, serviceContext));

		JournalArticle draftJournalArticle =
			_journalArticleLocalService.getArticle(journalArticle.getId());

		Assert.assertTrue(draftJournalArticle.isDraft());

		_workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
			TestPropsValues.getUserId(), _group.getCompanyId(),
			_group.getGroupId(), JournalFolder.class.getName(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			JournalArticleConstants.DDM_STRUCTURE_ID_ALL, null);

		JournalArticle approvedJournalArticle =
			_journalArticleService.updateStatus(
				_group.getGroupId(), journalArticle.getArticleId(),
				journalArticle.getVersion(), WorkflowConstants.STATUS_APPROVED,
				null, serviceContext);

		Assert.assertTrue(approvedJournalArticle.isApproved());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), JournalArticle.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(journalArticle.getResourcePrimKey()),
			role.getRoleId(), new String[] {ActionKeys.UPDATE});

		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _journalArticleService.updateStatus(
						_group.getGroupId(), journalArticle.getArticleId(),
						journalArticle.getVersion(),
						WorkflowConstants.STATUS_EXPIRED, null,
						serviceContext));

			Assert.assertEquals(
				JournalArticle.class.getName(),
				mustHavePermission.resourceName);
			Assert.assertEquals(
				journalArticle.getResourcePrimKey(),
				mustHavePermission.resourceId);
			Assert.assertArrayEquals(
				new String[] {ActionKeys.EXPIRE}, mustHavePermission.actionId);
		}

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), JournalArticle.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(journalArticle.getResourcePrimKey()),
			role.getRoleId(), new String[] {ActionKeys.EXPIRE});

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			JournalArticle expiredJournalArticle =
				_journalArticleService.updateStatus(
					_group.getGroupId(), journalArticle.getArticleId(),
					journalArticle.getVersion(),
					WorkflowConstants.STATUS_EXPIRED, null, serviceContext);

			Assert.assertTrue(expiredJournalArticle.isExpired());
		}

		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user);
	}

	protected List<JournalArticle> addArticles(int count, String content)
		throws Exception {

		List<JournalArticle> articles = new ArrayList<>(count);

		for (int i = 0; i < count; i++) {
			JournalArticle article = JournalTestUtil.addArticle(
				_group.getGroupId(),
				JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
				RandomTestUtil.randomString(), content);

			articles.add(article);
		}

		return articles;
	}

	protected JournalArticle fetchLatestArticle(int status) {
		return _journalArticleLocalService.fetchLatestArticle(
			_group.getGroupId(), _article.getArticleId(), status);
	}

	protected JournalArticle fetchLatestArticle(
		int status, boolean preferApproved) {

		return _journalArticleLocalService.fetchLatestArticle(
			_article.getResourcePrimKey(), status, preferApproved);
	}

	protected String readText(String fileName) throws Exception {
		Class<?> clazz = getClass();

		ClassLoader classLoader = clazz.getClassLoader();

		InputStream inputStream = classLoader.getResourceAsStream(
			"com/liferay/journal/dependencies/" + fileName);

		return StringUtil.read(inputStream);
	}

	protected void testAddArticleRequiredFields(
			String ddmStructureDefinition, String journalArticleContent,
			Map<String, String> requiredFields)
		throws Exception {

		String definition = readText(ddmStructureDefinition);

		DDMFormDeserializerDeserializeRequest.Builder builder =
			DDMFormDeserializerDeserializeRequest.Builder.newBuilder(
				definition);

		DDMFormDeserializerDeserializeResponse
			ddmFormDeserializerDeserializeResponse =
				_ddmFormDeserializer.deserialize(builder.build());

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(),
			ddmFormDeserializerDeserializeResponse.getDDMForm());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), ddmStructure.getStructureId(),
			PortalUtil.getClassNameId(JournalArticle.class));

		String xmlContent = readText(journalArticleContent);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		for (Map.Entry<String, String> entry : requiredFields.entrySet()) {
			Assert.assertTrue(ddmStructure.getFieldRequired(entry.getKey()));

			serviceContext.setAttribute(entry.getKey(), entry.getValue());
		}

		JournalTestUtil.addArticleWithXMLContent(
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT, xmlContent,
			ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
			LocaleUtil.fromLanguageId(ddmStructure.getDefaultLanguageId()),
			serviceContext);
	}

	protected void updateAndExpireArticle() throws Exception {
		JournalTestUtil.updateArticle(_article, "Version 2");

		JournalTestUtil.expireArticle(_group.getGroupId(), _article);
	}

	protected void updateAndExpireLatestArticle(String title) throws Exception {
		JournalTestUtil.updateArticle(_article, title);

		_article = JournalTestUtil.expireArticle(
			_group.getGroupId(), _article, 1.1);
	}

	protected JournalArticle updateArticleStatus(
			JournalArticle article, int status)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		if (status == WorkflowConstants.STATUS_DRAFT) {
			serviceContext.setWorkflowAction(
				WorkflowConstants.ACTION_SAVE_DRAFT);
		}
		else {
			serviceContext.setWorkflowAction(WorkflowConstants.ACTION_PUBLISH);
		}

		return JournalTestUtil.updateArticle(
			article, "Version 2", article.getContent(), false, true,
			serviceContext);
	}

	private JournalArticle _addApprovedJournalArticle(
			JournalFolder journalFolder, String title)
		throws Exception {

		return JournalTestUtil.addArticle(
			_group.getGroupId(), journalFolder.getFolderId(), title,
			RandomTestUtil.randomString());
	}

	private JournalArticle _addArticle(long folderId, long smallImageId)
		throws Exception {

		Map<Locale, String> titleMap = HashMapBuilder.put(
			LocaleUtil.US, RandomTestUtil.randomString()
		).build();

		return _journalArticleService.addArticle(
			null, _group.getGroupId(), folderId,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT, 0, null, true,
			titleMap, null, titleMap, _article.getContent(),
			_article.getDDMStructureId(), _article.getDDMTemplateKey(), null, 0,
			1, 2026, 0, 0, 0, 0, 0, 0, 0, true, 0, 0, 0, 0, 0, true, true, true,
			smallImageId,
			JournalArticleConstants.SMALL_IMAGE_SOURCE_DOCUMENTS_AND_MEDIA,
			null, null, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private JournalArticle _addArticleDefaultValues(
			long classNameId, long classPK, DDMStructure ddmStructure,
			boolean smallImage, long smallImageId)
		throws Exception {

		return _journalArticleService.addArticleDefaultValues(
			_group.getGroupId(), classNameId, classPK,
			HashMapBuilder.put(
				LocaleUtil.US, RandomTestUtil.randomString()
			).build(),
			null, DDMStructureTestUtil.getSampleStructuredContent(),
			ddmStructure.getStructureId(), null, null, 0, 0, 0, 0, 0, 0, 0, 0,
			0, 0, true, 0, 0, 0, 0, 0, true, true, smallImage, smallImageId,
			JournalArticleConstants.SMALL_IMAGE_SOURCE_DOCUMENTS_AND_MEDIA,
			null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private JournalArticle _addDeletedJournalArticle(
			JournalFolder journalFolder, String title)
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(), journalFolder.getFolderId(), title,
			RandomTestUtil.randomString());

		return _journalArticleLocalService.moveArticleToTrash(
			TestPropsValues.getUserId(), journalArticle);
	}

	private JournalArticle _addDraftJournalArticle(
			JournalFolder journalFolder, long userId)
		throws Exception {

		return JournalTestUtil.addArticle(
			_group.getGroupId(), journalFolder.getFolderId(),
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), LocaleUtil.getSiteDefault(), true,
			false,
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), userId));
	}

	private JournalArticle _addExpiredJournalArticle(
			JournalFolder journalFolder, String title)
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(), journalFolder.getFolderId(), title,
			RandomTestUtil.randomString());

		return _journalArticleLocalService.expireArticle(
			TestPropsValues.getUserId(), _group.getGroupId(),
			journalArticle.getArticleId(), journalArticle.getVersion(), null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private FileEntry _addFileEntry() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".png", ContentTypes.IMAGE_PNG,
			RandomTestUtil.randomString(), StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK, RandomTestUtil.randomBytes(), null, null, null,
			serviceContext);
	}

	private void _addRoleUser(
			long primKey, String resourceName, User user, String... actionIds)
		throws Exception {

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), resourceName,
			ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(primKey),
			role.getRoleId(), actionIds);

		_userLocalService.addRoleUser(role.getRoleId(), user.getUserId());
	}

	private JournalArticle _addScheduledJournalArticle(
			DDMStructure ddmStructure, DDMTemplate ddmTemplate,
			JournalFolder journalFolder)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				journalFolder.getFolderId(),
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
				DDMStructureTestUtil.getSampleStructuredContent(),
				ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
				LocaleUtil.getSiteDefault(), serviceContext);

		journalArticle.setDisplayDate(
			new Date(System.currentTimeMillis() + Time.DAY));

		journalArticle = _journalArticleLocalService.updateJournalArticle(
			journalArticle);

		return _journalArticleLocalService.updateStatus(
			TestPropsValues.getUserId(), journalArticle,
			WorkflowConstants.STATUS_APPROVED, null, serviceContext,
			new HashMap<>());
	}

	private JournalArticle _addScheduledJournalArticle(
			JournalFolder journalFolder)
		throws Exception {

		return JournalTestUtil.addArticle(
			_group.getGroupId(), journalFolder.getFolderId(),
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT, StringPool.BLANK,
			true,
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(), RandomTestUtil.randomString()
			).build(),
			null, LocaleUtil.getSiteDefault(),
			new Date(System.currentTimeMillis() + Time.DAY), null, true, true,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private void _assertGetArticlesCount(
		JournalFolder journalFolder, int expectedCount, int status) {

		Assert.assertEquals(
			expectedCount,
			_journalArticleService.getArticlesCount(
				_group.getGroupId(), journalFolder.getFolderId(), status));
	}

	private void _assertMustHaveAddArticlePermission(
			UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		try {
			unsafeRunnable.run();

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			String message = principalException.getMessage();

			Assert.assertTrue(
				message, message.contains(ActionKeys.ADD_ARTICLE));
		}
	}

	private void _assertThrowsPrincipalExceptionWithoutUpdatePermission(
			DDMStructure ddmStructure, ThrowingRunnable throwingRunnable)
		throws Exception {

		User user = UserTestUtil.addUser();

		PermissionChecker permissionChecker = _permissionCheckerFactory.create(
			user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, permissionChecker)) {

			Assert.assertTrue(
				_ddmStructureModelResourcePermission.contains(
					permissionChecker, ddmStructure, ActionKeys.VIEW));
			Assert.assertFalse(
				_ddmStructureModelResourcePermission.contains(
					permissionChecker, ddmStructure, ActionKeys.UPDATE));

			Assert.assertThrows(PrincipalException.class, throwingRunnable);
		}
	}

	private void _assertThrowsPrincipalExceptionWithoutViewPermission(
			ThrowingRunnable throwingRunnable, User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			PrincipalException.MustHavePermission principalException =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					throwingRunnable);

			Assert.assertArrayEquals(
				new String[] {ActionKeys.VIEW}, principalException.actionId);
		}
	}

	private void _deleteArticleDefaultValues(
			String articleId, long ddmStructureId)
		throws Exception {

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		try {
			_journalArticleService.deleteArticleDefaultValues(
				_group.getGroupId(), articleId, ddmStructureId);
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private void _removeJournalArticleRoleResourcePermission(
			String roleName, List<JournalArticle> journalArticles,
			String actionId)
		throws Exception {

		for (JournalArticle journalArticle : journalArticles) {
			RoleTestUtil.removeResourcePermission(
				roleName, JournalArticle.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(journalArticle.getResourcePrimKey()), actionId);
		}
	}

	private void _testAddArticleDDMStructureWithoutUpdatePermission()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		JournalFolder journalFolder = JournalTestUtil.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), JournalFolder.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(journalFolder.getFolderId()), role.getRoleId(),
			new String[] {ActionKeys.ADD_ARTICLE});

		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user.getUserId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), user.getUserId());

		Map<Locale, String> titleMap = HashMapBuilder.put(
			LocaleUtil.US, RandomTestUtil.randomString()
		).build();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			PrincipalException.MustHavePermission principalException =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _journalArticleService.addArticle(
						null, _group.getGroupId(), journalFolder.getFolderId(),
						PortalUtil.getClassNameId(DDMStructure.class),
						ddmStructure.getStructureId(), null, true, titleMap,
						null, titleMap,
						DDMStructureTestUtil.getSampleStructuredContent(),
						ddmStructure.getStructureId(), null, null, 0, 0, 0, 0,
						0, 0, 0, 0, 0, 0, true, 0, 0, 0, 0, 0, true, true,
						false, 0, 0, null, null, null, null, serviceContext));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.UPDATE}, principalException.actionId);
		}

		Assert.assertEquals(
			0,
			_journalArticleLocalService.getArticlesCount(
				_group.getGroupId(), journalFolder.getFolderId()));
	}

	private void _testAddArticleDefaultValuesWithInvalidClassNameId()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		Assert.assertThrows(
			PrincipalException.class,
			() -> _addArticleDefaultValues(
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
				ddmStructure.getStructureId(), ddmStructure, false, 0));

		Assert.assertEquals(
			1, JournalArticleTestUtil.getArticlesCount(_group.getGroupId()));
	}

	private void _testAddArticleDefaultValuesWithSmallImageFileEntryWithoutViewPermission()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());
		User user = UserTestUtil.addUser();

		_addRoleUser(
			ddmStructure.getStructureId(),
			ResourceActionsUtil.getCompositeModelName(
				JournalArticle.class.getName(), DDMStructure.class.getName()),
			user, ActionKeys.UPDATE, ActionKeys.VIEW);

		FileEntry fileEntry = _addFileEntry();

		_assertThrowsPrincipalExceptionWithoutViewPermission(
			() -> _addArticleDefaultValues(
				PortalUtil.getClassNameId(DDMStructure.class),
				ddmStructure.getStructureId(), ddmStructure, true,
				fileEntry.getFileEntryId()),
			user);

		Assert.assertEquals(
			1, JournalArticleTestUtil.getArticlesCount(_group.getGroupId()));

		_addRoleUser(
			fileEntry.getFileEntryId(), DLFileEntry.class.getName(), user,
			ActionKeys.VIEW);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			JournalArticle journalArticle = _addArticleDefaultValues(
				PortalUtil.getClassNameId(DDMStructure.class),
				ddmStructure.getStructureId(), ddmStructure, true,
				fileEntry.getFileEntryId());

			Assert.assertEquals(
				fileEntry.getFileEntryId(), journalArticle.getSmallImageId());

			_journalArticleLocalService.deleteArticle(journalArticle);
		}
	}

	private void _testAddArticleDefaultValuesWithoutSmallImage()
		throws Exception {

		byte[] bytes = RandomTestUtil.randomBytes();

		_image = _imageLocalService.updateImage(
			_group.getCompanyId(), RandomTestUtil.nextLong(), bytes,
			RandomTestUtil.randomString(), RandomTestUtil.randomInt(),
			RandomTestUtil.randomInt(), bytes.length);

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		JournalArticle journalArticle = _addArticleDefaultValues(
			PortalUtil.getClassNameId(DDMStructure.class),
			ddmStructure.getStructureId(), ddmStructure, false,
			_image.getImageId());

		Assert.assertNotNull(
			_imageLocalService.fetchImage(_image.getImageId()));

		_deleteArticleDefaultValues(
			journalArticle.getArticleId(), ddmStructure.getStructureId());
	}

	private void _testAddArticleDefaultValuesWithoutUpdatePermission()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		_assertThrowsPrincipalExceptionWithoutUpdatePermission(
			ddmStructure,
			() -> _addArticleDefaultValues(
				PortalUtil.getClassNameId(DDMStructure.class),
				ddmStructure.getStructureId(), ddmStructure, false, 0));

		Assert.assertEquals(
			1, JournalArticleTestUtil.getArticlesCount(_group.getGroupId()));
	}

	private void _testAddArticleWithSmallImageFileEntryWithoutViewPermission()
		throws Exception {

		JournalFolder journalFolder = JournalTestUtil.addFolder(
			_group.getGroupId(), RandomTestUtil.randomString());
		User user = UserTestUtil.addUser();

		_addRoleUser(
			journalFolder.getFolderId(), JournalFolder.class.getName(), user,
			ActionKeys.ADD_ARTICLE);

		FileEntry fileEntry = _addFileEntry();

		_assertThrowsPrincipalExceptionWithoutViewPermission(
			() -> _addArticle(
				journalFolder.getFolderId(), fileEntry.getFileEntryId()),
			user);

		Assert.assertEquals(
			0,
			_journalArticleLocalService.getArticlesCount(
				_group.getGroupId(), journalFolder.getFolderId()));

		_addRoleUser(
			fileEntry.getFileEntryId(), DLFileEntry.class.getName(), user,
			ActionKeys.VIEW);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			JournalArticle journalArticle = _addArticle(
				journalFolder.getFolderId(), fileEntry.getFileEntryId());

			Assert.assertEquals(
				fileEntry.getFileEntryId(), journalArticle.getSmallImageId());
		}
	}

	private void _testDeleteArticleDefaultValues() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticleDefaultValues(
			TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString());

		_deleteArticleDefaultValues(
			journalArticle.getArticleId(), journalArticle.getDDMStructureId());

		Assert.assertNull(
			_journalArticleLocalService.fetchArticle(
				_group.getGroupId(), journalArticle.getArticleId()));
	}

	private void _testDeleteArticleDefaultValuesWithInvalidArticle()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		Assert.assertThrows(
			PrincipalException.class,
			() -> _deleteArticleDefaultValues(
				_article.getArticleId(), ddmStructure.getStructureId()));

		Assert.assertNotNull(
			_journalArticleLocalService.fetchArticle(
				_group.getGroupId(), _article.getArticleId()));
	}

	private void _testDeleteArticleDefaultValuesWithInvalidDDMStructureId()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticleDefaultValues(
			TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString());

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		Assert.assertThrows(
			PrincipalException.class,
			() -> _deleteArticleDefaultValues(
				journalArticle.getArticleId(), ddmStructure.getStructureId()));

		Assert.assertNotNull(
			_journalArticleLocalService.fetchArticle(
				_group.getGroupId(), journalArticle.getArticleId()));
	}

	private void _testDeleteArticleDefaultValuesWithoutUpdatePermission()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticleDefaultValues(
			TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString());

		_assertThrowsPrincipalExceptionWithoutUpdatePermission(
			journalArticle.getDDMStructure(),
			() -> _deleteArticleDefaultValues(
				journalArticle.getArticleId(),
				journalArticle.getDDMStructureId()));

		Assert.assertNotNull(
			_journalArticleLocalService.fetchArticle(
				_group.getGroupId(), journalArticle.getArticleId()));
	}

	private void _testUpdateArticleDefaultValues() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticleDefaultValues(
			TestPropsValues.getUserId(), _group.getGroupId(), "Title");

		JournalArticle updatedJournalArticle = _updateArticleDefaultValues(
			journalArticle, 0);

		Assert.assertNotEquals(
			"Title", updatedJournalArticle.getTitle(LocaleUtil.getDefault()));
	}

	private void _testUpdateArticleDefaultValuesWithInvalidArticle()
		throws Exception {

		Assert.assertThrows(
			PrincipalException.class,
			() -> _updateArticleDefaultValues(_article, 0));

		_article = _journalArticleLocalService.getArticle(
			_group.getGroupId(), _article.getArticleId());

		Assert.assertEquals(
			"Version 1", _article.getTitle(LocaleUtil.getDefault()));
	}

	private void _testUpdateArticleDefaultValuesWithSmallImageFileEntryWithoutViewPermission()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticleDefaultValues(
			TestPropsValues.getUserId(), _group.getGroupId(), "Title");
		User user = UserTestUtil.addUser();

		_addRoleUser(
			journalArticle.getDDMStructureId(),
			ResourceActionsUtil.getCompositeModelName(
				JournalArticle.class.getName(), DDMStructure.class.getName()),
			user, ActionKeys.UPDATE, ActionKeys.VIEW);

		FileEntry fileEntry = _addFileEntry();

		_assertThrowsPrincipalExceptionWithoutViewPermission(
			() -> _updateArticleDefaultValues(
				journalArticle, fileEntry.getFileEntryId()),
			user);

		JournalArticle latestJournalArticle =
			_journalArticleLocalService.getArticle(
				_group.getGroupId(), journalArticle.getArticleId());

		Assert.assertEquals(
			"Title", latestJournalArticle.getTitle(LocaleUtil.getDefault()));

		_addRoleUser(
			fileEntry.getFileEntryId(), DLFileEntry.class.getName(), user,
			ActionKeys.VIEW);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			JournalArticle updatedJournalArticle = _updateArticleDefaultValues(
				journalArticle, fileEntry.getFileEntryId());

			Assert.assertEquals(
				fileEntry.getFileEntryId(),
				updatedJournalArticle.getSmallImageId());
		}
	}

	private void _testUpdateArticleDefaultValuesWithoutUpdatePermission()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticleDefaultValues(
			TestPropsValues.getUserId(), _group.getGroupId(), "Title");

		_assertThrowsPrincipalExceptionWithoutUpdatePermission(
			journalArticle.getDDMStructure(),
			() -> _updateArticleDefaultValues(journalArticle, 0));

		JournalArticle latestJournalArticle =
			_journalArticleLocalService.getArticle(
				_group.getGroupId(), journalArticle.getArticleId());

		Assert.assertEquals(
			"Title", latestJournalArticle.getTitle(LocaleUtil.getDefault()));
	}

	private void _testUpdateArticleWithSmallImageFileEntryWithoutViewPermission()
		throws Exception {

		FileEntry fileEntry = _addFileEntry();

		JournalArticle journalArticle = _addArticle(
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			fileEntry.getFileEntryId());

		User user = UserTestUtil.addUser();

		_addRoleUser(
			journalArticle.getResourcePrimKey(), JournalArticle.class.getName(),
			user, ActionKeys.UPDATE, ActionKeys.VIEW);

		JournalArticle updatedJournalArticle;

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, _permissionCheckerFactory.create(user))) {

			updatedJournalArticle = _updateArticle(
				journalArticle, fileEntry.getFileEntryId());
		}

		Assert.assertEquals(
			fileEntry.getFileEntryId(),
			updatedJournalArticle.getSmallImageId());

		FileEntry otherFileEntry = _addFileEntry();

		_assertThrowsPrincipalExceptionWithoutViewPermission(
			() -> _updateArticle(
				updatedJournalArticle, otherFileEntry.getFileEntryId()),
			user);

		JournalArticle latestJournalArticle =
			_journalArticleLocalService.getLatestArticle(
				journalArticle.getResourcePrimKey());

		Assert.assertEquals(
			fileEntry.getFileEntryId(), latestJournalArticle.getSmallImageId());
	}

	private JournalArticle _updateArticle(
			JournalArticle journalArticle, long smallImageId)
		throws Exception {

		return _journalArticleService.updateArticle(
			journalArticle.getGroupId(), journalArticle.getFolderId(),
			journalArticle.getArticleId(), journalArticle.getVersion(),
			journalArticle.getTitleMap(), journalArticle.getDescriptionMap(),
			journalArticle.getFriendlyURLMap(), journalArticle.getContent(),
			journalArticle.getDDMTemplateKey(), null, 0, 1, 2026, 0, 0, 0, 0, 0,
			0, 0, true, 0, 0, 0, 0, 0, true, true, true, smallImageId,
			JournalArticleConstants.SMALL_IMAGE_SOURCE_DOCUMENTS_AND_MEDIA,
			null, null, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private JournalArticle _updateArticleDefaultValues(
			JournalArticle journalArticle, long smallImageId)
		throws Exception {

		return _journalArticleService.updateArticleDefaultValues(
			journalArticle.getGroupId(), journalArticle.getArticleId(),
			HashMapBuilder.put(
				LocaleUtil.US, RandomTestUtil.randomString()
			).build(),
			null, journalArticle.getContent(), null, null, 0, 0, 0, 0, 0, 0, 0,
			0, 0, 0, true, 0, 0, 0, 0, 0, true, true, smallImageId > 0,
			smallImageId,
			JournalArticleConstants.SMALL_IMAGE_SOURCE_DOCUMENTS_AND_MEDIA,
			null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private JournalArticle _updateLayoutUuid(
		JournalArticle journalArticle, String layoutUuid) {

		journalArticle.setLayoutUuid(layoutUuid);

		return _journalArticleLocalService.updateJournalArticle(journalArticle);
	}

	private JournalArticle _article;

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@Inject(filter = "ddm.form.deserializer.type=xsd")
	private DDMFormDeserializer _ddmFormDeserializer;

	@Inject(
		filter = "model.class.name=com.liferay.dynamic.data.mapping.model.DDMStructure"
	)
	private ModelResourcePermission<DDMStructure>
		_ddmStructureModelResourcePermission;

	@Inject
	private DDMTemplateLinkLocalService _ddmTemplateLinkLocalService;

	@Inject
	private DDMTemplateLocalService _ddmTemplateLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@DeleteAfterTestRun
	private Image _image;

	@Inject
	private ImageLocalService _imageLocalService;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	@Inject
	private JournalArticleService _journalArticleService;

	@Inject
	private JournalFolderLocalService _journalFolderLocalService;

	@Inject
	private Language _language;

	private JournalArticle _latestArticle;
	private String _originalPortalPreferencesXML;

	@DeleteAfterTestRun
	private Group _otherGroup;

	@Inject
	private PermissionCheckerFactory _permissionCheckerFactory;

	@Inject
	private PortalPreferencesLocalService _portalPreferencesLocalService;

	@Inject
	private PortletPreferencesFactory _portletPreferencesFactory;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SubscriptionLocalService _subscriptionLocalService;

	@Inject
	private UserLocalService _userLocalService;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

}