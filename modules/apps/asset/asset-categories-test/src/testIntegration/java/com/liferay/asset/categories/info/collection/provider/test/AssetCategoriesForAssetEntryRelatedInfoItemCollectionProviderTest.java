/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.categories.info.collection.provider.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.info.collection.provider.CollectionQuery;
import com.liferay.info.collection.provider.RelatedInfoItemCollectionProvider;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.pagination.InfoPage;
import com.liferay.info.pagination.Pagination;
import com.liferay.info.sort.Sort;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.service.ObjectDefinitionSettingLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Arrays;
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
public class AssetCategoriesForAssetEntryRelatedInfoItemCollectionProviderTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	@TestInfo("LPD-120966")
	public void testGetRelatedItemsInfoPage() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(), serviceContext);

		AssetCategory assetCategory1 = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(), assetVocabulary.getVocabularyId(),
			serviceContext);
		AssetCategory assetCategory2 = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(), assetVocabulary.getVocabularyId(),
			serviceContext);

		serviceContext.setAssetCategoryIds(
			new long[] {
				assetCategory1.getCategoryId(), assetCategory2.getCategoryId()
			});

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, serviceContext);

		RelatedInfoItemCollectionProvider<AssetEntry, AssetCategory>
			relatedInfoItemCollectionProvider =
				_infoItemServiceRegistry.getInfoItemService(
					RelatedInfoItemCollectionProvider.class,
					StringBundler.concat(
						"com.liferay.asset.categories.admin.web.internal.info.",
						"collection.provider.",
						"AssetCategoriesForAssetEntryRelatedInfoItemCollection",
						"Provider"));

		Assert.assertNotNull(relatedInfoItemCollectionProvider);

		CollectionQuery collectionQuery = new CollectionQuery();

		collectionQuery.setRelatedItemObject(
			_assetEntryLocalService.fetchEntry(
				_portal.getClassNameId(JournalArticle.class.getName()),
				journalArticle.getResourcePrimKey()));

		InfoPage<AssetCategory> relatedItemsInfoPage =
			relatedInfoItemCollectionProvider.getCollectionInfoPage(
				collectionQuery);

		Assert.assertNotNull(relatedItemsInfoPage);

		List<? extends AssetCategory> pageItems =
			relatedItemsInfoPage.getPageItems();

		Assert.assertTrue(pageItems.contains(assetCategory1));
		Assert.assertTrue(pageItems.contains(assetCategory2));
		Assert.assertEquals(pageItems.toString(), 2, pageItems.size());

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(), DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			depotEntry.getDepotEntryId(), _group.getGroupId());

		serviceContext = ServiceContextTestUtil.getServiceContext(
			depotEntry.getGroupId(), TestPropsValues.getUserId());

		assetVocabulary = _assetVocabularyLocalService.addVocabulary(
			TestPropsValues.getUserId(), depotEntry.getGroupId(),
			RandomTestUtil.randomString(), serviceContext);

		assetCategory1 = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), depotEntry.getGroupId(),
			RandomTestUtil.randomString(), assetVocabulary.getVocabularyId(),
			serviceContext);
		assetCategory2 = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), depotEntry.getGroupId(),
			RandomTestUtil.randomString(), assetVocabulary.getVocabularyId(),
			serviceContext);

		serviceContext.setAssetCategoryIds(
			new long[] {
				assetCategory1.getCategoryId(), assetCategory2.getCategoryId()
			});

		ObjectFolder objectFolder =
			_objectFolderLocalService.getOrAddEmptyObjectFolder(
				ObjectFolderConstants.
					EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES,
				TestPropsValues.getCompanyId(), TestPropsValues.getUserId());

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				ObjectDefinitionTestUtil.getRandomName(),
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"textObjectFieldName"
					).objectFieldSettings(
						Collections.emptyList()
					).build()),
				objectFolder.getObjectFolderId(),
				ObjectDefinitionConstants.SCOPE_DEPOT,
				TestPropsValues.getUserId());

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS,
			StringPool.TRUE);

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			depotEntry.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			Collections.singletonMap(
				"textObjectFieldName", RandomTestUtil.randomString()),
			serviceContext);

		collectionQuery = new CollectionQuery();

		collectionQuery.setRelatedItemObject(
			_assetEntryLocalService.fetchEntry(
				objectDefinition.getClassName(),
				objectEntry.getObjectEntryId()));

		relatedItemsInfoPage =
			relatedInfoItemCollectionProvider.getCollectionInfoPage(
				collectionQuery);

		pageItems = relatedItemsInfoPage.getPageItems();

		Assert.assertTrue(pageItems.contains(assetCategory1));
		Assert.assertTrue(pageItems.contains(assetCategory2));
		Assert.assertEquals(pageItems.toString(), 2, pageItems.size());

		_testGetRelatedItemsInfoPageWithGuestUser(
			relatedInfoItemCollectionProvider);
	}

	private AssetCategory _addAssetCategory(
			AssetVocabulary assetVocabulary, ServiceContext serviceContext)
		throws Exception {

		return _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(), assetVocabulary.getVocabularyId(),
			serviceContext);
	}

	private void _assertGetCollectionInfoPage(
		AssetEntry assetEntry, List<AssetCategory> expectedAssetCategories,
		int expectedTotalCount, Pagination pagination,
		RelatedInfoItemCollectionProvider<AssetEntry, AssetCategory>
			relatedInfoItemCollectionProvider,
		boolean reverse) {

		CollectionQuery collectionQuery = new CollectionQuery();

		collectionQuery.setPagination(pagination);
		collectionQuery.setRelatedItemObject(assetEntry);
		collectionQuery.setSort(new Sort("assetCategoryId", reverse));

		InfoPage<AssetCategory> infoPage =
			relatedInfoItemCollectionProvider.getCollectionInfoPage(
				collectionQuery);

		Assert.assertEquals(expectedAssetCategories, infoPage.getPageItems());
		Assert.assertEquals(expectedTotalCount, infoPage.getTotalCount());
	}

	private void _removeGuestViewPermission(AssetCategory assetCategory)
		throws Exception {

		RoleTestUtil.removeResourcePermission(
			RoleConstants.GUEST, AssetCategory.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(assetCategory.getCategoryId()), ActionKeys.VIEW);
	}

	private void _testGetRelatedItemsInfoPageWithGuestUser(
			RelatedInfoItemCollectionProvider<AssetEntry, AssetCategory>
				relatedInfoItemCollectionProvider)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(), serviceContext);

		AssetCategory assetCategory1 = _addAssetCategory(
			assetVocabulary, serviceContext);
		AssetCategory assetCategory2 = _addAssetCategory(
			assetVocabulary, serviceContext);
		AssetCategory assetCategory3 = _addAssetCategory(
			assetVocabulary, serviceContext);
		AssetCategory assetCategory4 = _addAssetCategory(
			assetVocabulary, serviceContext);
		AssetCategory assetCategory5 = _addAssetCategory(
			assetVocabulary, serviceContext);

		serviceContext.setAssetCategoryIds(
			new long[] {
				assetCategory1.getCategoryId(), assetCategory2.getCategoryId(),
				assetCategory3.getCategoryId(), assetCategory4.getCategoryId(),
				assetCategory5.getCategoryId()
			});

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, serviceContext);

		AssetEntry assetEntry = _assetEntryLocalService.fetchEntry(
			_portal.getClassNameId(JournalArticle.class.getName()),
			journalArticle.getResourcePrimKey());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_userLocalService.getGuestUser(_group.getCompanyId()))) {

			_assertGetCollectionInfoPage(
				assetEntry,
				Arrays.asList(
					assetCategory1, assetCategory2, assetCategory3,
					assetCategory4, assetCategory5),
				5, Pagination.of(20, 0), relatedInfoItemCollectionProvider,
				false);

			_removeGuestViewPermission(assetCategory2);
			_removeGuestViewPermission(assetCategory4);

			_assertGetCollectionInfoPage(
				assetEntry, Arrays.asList(assetCategory1, assetCategory3), 3,
				Pagination.of(2, 0), relatedInfoItemCollectionProvider, false);
			_assertGetCollectionInfoPage(
				assetEntry, Arrays.asList(assetCategory5, assetCategory3), 3,
				Pagination.of(2, 0), relatedInfoItemCollectionProvider, true);
			_assertGetCollectionInfoPage(
				assetEntry, Collections.singletonList(assetCategory1), 3,
				Pagination.of(4, 2), relatedInfoItemCollectionProvider, true);
			_assertGetCollectionInfoPage(
				assetEntry, Collections.singletonList(assetCategory5), 3,
				Pagination.of(4, 2), relatedInfoItemCollectionProvider, false);
		}
	}

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Inject
	private ObjectDefinitionSettingLocalService
		_objectDefinitionSettingLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectFolderLocalService _objectFolderLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private UserLocalService _userLocalService;

}