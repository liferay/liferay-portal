/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.internal.exportimport.data.handler.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.list.constants.AssetListConstants;
import com.liferay.asset.list.constants.AssetListEntryTypeConstants;
import com.liferay.asset.list.constants.AssetListPortletKeys;
import com.liferay.asset.list.exception.NoSuchEntryException;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.model.AssetListEntryAssetEntryRel;
import com.liferay.asset.list.model.AssetListEntryAudienceEntryRel;
import com.liferay.asset.list.model.AssetListEntrySegmentsEntryRel;
import com.liferay.asset.list.service.AssetListEntryAssetEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalService;
import com.liferay.asset.list.test.util.AssetListEntryAssetEntryRelTestUtil;
import com.liferay.asset.list.test.util.AssetListTestUtil;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.audiences.model.AudiencesEntry;
import com.liferay.audiences.service.AudiencesEntryLocalService;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.exportimport.kernel.lar.PortletDataException;
import com.liferay.exportimport.kernel.lar.StagedModelDataHandlerUtil;
import com.liferay.exportimport.test.util.lar.BaseStagedModelDataHandlerTestCase;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.StagedModel;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.criteria.Criteria;
import com.liferay.segments.criteria.CriteriaSerializer;
import com.liferay.segments.criteria.contributor.SegmentsCriteriaContributor;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.service.SegmentsEntryLocalService;
import com.liferay.segments.test.util.SegmentsTestUtil;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Petteri Karttunen
 */
@RunWith(Arquillian.class)
public class AssetListEntryStagedModelDataHandlerTest
	extends BaseStagedModelDataHandlerTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo(
		{
			"LPD-86116", "LPD-86506", "LPD-102486", "LPD-103053", "LPD-106171",
			"LPD-106967", "LPD-109902"
		}
	)
	public void testExportImportAssetListEntry() throws Exception {
		_testExportImportAssetListEntryWithAnyClassType();
		_testExportImportAssetListEntryWithAssetCategoryFilters();
		_testExportImportAssetListEntryWithAssetListEntryAudienceEntryRelAssetEntries();
		_testExportImportAssetListEntryWithAssetListEntryAudienceEntryRels();
		_testExportImportAssetListEntryWithLegacyQueryRules();
		_testExportImportAssetListEntryWithNonexistentClassName();
		_testExportImportAssetListEntryWithNonexistentClassNames();
		_testExportImportAssetListEntryWithOnlyNonexistentClassNameIds();
		_testExportImportAssetListEntryWithSegmentsEntry();
		_testExportImportAssetListEntryWithStaleAnyAssetTypeClassName();
	}

	@Test
	@TestInfo("LPD-117788")
	public void testImportStagedModelWithOtherGroup() throws Exception {
		_group = GroupTestUtil.addGroup();

		_testImportStagedModelWithOtherGroupAssetEntryRel();
		_testImportStagedModelWithOtherGroupAudienceEntryRel();
		_testImportStagedModelWithOtherGroupSegmentsEntryRel();
	}

	@Override
	protected StagedModel addStagedModel(
			Group group,
			Map<String, List<StagedModel>> dependentStagedModelsMap)
		throws Exception {

		return _assetListEntryLocalService.addAssetListEntry(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			stagingGroup.getGroupId(), RandomTestUtil.randomString(),
			AssetListEntryTypeConstants.TYPE_DYNAMIC,
			ServiceContextTestUtil.getServiceContext(
				stagingGroup.getGroupId()));
	}

	@Override
	protected void exportStagedModel(StagedModel stagedModel) throws Exception {
		initExport();

		portletDataContext.setPortletId(AssetListPortletKeys.ASSET_LIST);

		try {
			ExportImportThreadLocal.setPortletExportInProcess(true);
			StagedModelDataHandlerUtil.exportStagedModel(
				portletDataContext, stagedModel);
		}
		finally {
			ExportImportThreadLocal.setPortletExportInProcess(false);
		}
	}

	@Override
	protected StagedModel getStagedModel(String uuid, Group group)
		throws PortalException {

		return _assetListEntryLocalService.fetchAssetListEntryByUuidAndGroupId(
			uuid, group.getGroupId());
	}

	@Override
	protected Class<? extends StagedModel> getStagedModelClass() {
		return AssetListEntry.class;
	}

	@Override
	protected SafeCloseable initImportWithSafeCloseable(
			Group exportGroup, Group importGroup)
		throws Exception {

		SafeCloseable safeCloseable = super.initImportWithSafeCloseable(
			exportGroup, importGroup);

		ExportImportThreadLocal.setPortletImportInProcess(true);

		return () -> {
			try {
				ExportImportThreadLocal.setPortletImportInProcess(false);
			}
			finally {
				safeCloseable.close();
			}
		};
	}

	private AssetListEntry _addAssetListEntry(String typeSettings)
		throws Exception {

		AssetListEntry assetListEntry = (AssetListEntry)addStagedModel(
			stagingGroup, Collections.emptyMap());

		_assetListEntrySegmentsEntryRelLocalService.
			updateAssetListEntrySegmentsEntryRelTypeSettings(
				assetListEntry.getAssetListEntryId(),
				SegmentsEntryConstants.ID_DEFAULT, typeSettings);

		return assetListEntry;
	}

	private AudiencesEntry _addAudiencesEntry() throws Exception {
		return _audiencesEntryLocalService.addAudiencesEntry(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			"{\"conjunction\": \"AND\", \"rules\": []}",
			RandomTestUtil.randomString(), null);
	}

	private SegmentsEntry _addSegmentsEntryByFirstName(
			String firstName, long groupId)
		throws Exception {

		Criteria criteria = new Criteria();

		_segmentsCriteriaContributor.contribute(
			criteria, String.format("(firstName eq '%s')", firstName),
			Criteria.Conjunction.AND);

		return SegmentsTestUtil.addSegmentsEntry(
			groupId, CriteriaSerializer.serialize(criteria));
	}

	private void _assertAssetListEntryAudienceEntryRel(
		boolean active, String anyAssetType, AssetListEntry assetListEntry,
		String audienceEntryERC, int priority) {

		AssetListEntryAudienceEntryRel assetListEntryAudienceEntryRel =
			_assetListEntryAudienceEntryRelLocalService.
				fetchAssetListEntryAudienceEntryRel(
					assetListEntry.getAssetListEntryId(), audienceEntryERC);

		Assert.assertEquals(active, assetListEntryAudienceEntryRel.isActive());
		Assert.assertEquals(
			liveGroup.getGroupId(),
			assetListEntryAudienceEntryRel.getGroupId());
		Assert.assertEquals(
			priority, assetListEntryAudienceEntryRel.getPriority());

		UnicodeProperties unicodeProperties = UnicodePropertiesBuilder.load(
			assetListEntryAudienceEntryRel.getTypeSettings()
		).build();

		Assert.assertEquals(
			anyAssetType, unicodeProperties.getProperty("anyAssetType"));
	}

	private void _assertEquals(
			AssetListEntry assetListEntry,
			AssetListEntry importedAssetListEntry)
		throws Exception {

		Assert.assertEquals(
			assetListEntry.getExternalReferenceCode(),
			importedAssetListEntry.getExternalReferenceCode());
		Assert.assertEquals(
			assetListEntry.getCreateDate(),
			importedAssetListEntry.getCreateDate());
		Assert.assertEquals(
			assetListEntry.getModifiedDate(),
			importedAssetListEntry.getModifiedDate());
		Assert.assertEquals(
			assetListEntry.getAssetListEntryKey(),
			importedAssetListEntry.getAssetListEntryKey());
		Assert.assertEquals(
			assetListEntry.getAssetEntrySubtype(),
			importedAssetListEntry.getAssetEntrySubtype());
		Assert.assertEquals(
			assetListEntry.getAssetEntryType(),
			importedAssetListEntry.getAssetEntryType());
	}

	private void _assertImportStagedModel(StagedModel stagedModel) {
		PortletDataException portletDataException = Assert.assertThrows(
			PortletDataException.class,
			() -> StagedModelDataHandlerUtil.importStagedModel(
				portletDataContext, stagedModel));

		Assert.assertTrue(
			portletDataException.getCause() instanceof NoSuchEntryException);
	}

	private UnicodeProperties _exportImportAssetListEntry(String typeSettings)
		throws Exception {

		AssetListEntry assetListEntry = _addAssetListEntry(typeSettings);

		exportImportStagedModel(assetListEntry);

		return _getImportedTypeSettingsUnicodeProperties(assetListEntry);
	}

	private UnicodeProperties _getImportedTypeSettingsUnicodeProperties(
			AssetListEntry assetListEntry)
		throws Exception {

		AssetListEntry importedAssetListEntry = (AssetListEntry)getStagedModel(
			assetListEntry.getUuid(), liveGroup);

		AssetListEntrySegmentsEntryRel assetListEntrySegmentsEntryRel =
			_assetListEntrySegmentsEntryRelLocalService.
				fetchAssetListEntrySegmentsEntryRel(
					importedAssetListEntry.getAssetListEntryId(),
					SegmentsEntryConstants.ID_DEFAULT);

		return UnicodePropertiesBuilder.load(
			assetListEntrySegmentsEntryRel.getTypeSettings()
		).build();
	}

	private void _testExportImportAssetListEntryWithAnyClassType()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			stagingGroup.getGroupId(), JournalArticle.class.getName());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(liveGroup.getGroupId());

		serviceContext.setUuid(ddmStructure.getUuid());

		DDMStructure importedDDMStructure = DDMStructureTestUtil.addStructure(
			liveGroup.getGroupId(), JournalArticle.class.getName(), 0,
			ddmStructure.getDDMForm(), LocaleUtil.getSiteDefault(),
			serviceContext);

		Assert.assertNotEquals(
			ddmStructure.getStructureId(),
			importedDDMStructure.getStructureId());

		AssetListEntry assetListEntry = _addAssetListEntry(
			UnicodePropertiesBuilder.put(
				"anyAssetType",
				String.valueOf(
					_classNameLocalService.getClassNameId(
						JournalArticle.class.getName()))
			).put(
				"anyClassTypeJournalArticleAssetRendererFactory",
				String.valueOf(ddmStructure.getStructureId())
			).buildString());

		exportStagedModel(assetListEntry);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable(
				stagingGroup, liveGroup)) {

			Map<Long, Long> ddmStructureIds =
				(Map<Long, Long>)portletDataContext.getNewPrimaryKeysMap(
					DDMStructure.class);

			ddmStructureIds.put(
				ddmStructure.getStructureId(),
				importedDDMStructure.getStructureId());

			StagedModelDataHandlerUtil.importStagedModel(
				portletDataContext, readExportedStagedModel(assetListEntry));
		}

		UnicodeProperties unicodeProperties =
			_getImportedTypeSettingsUnicodeProperties(assetListEntry);

		Assert.assertEquals(
			String.valueOf(importedDDMStructure.getStructureId()),
			unicodeProperties.getProperty(
				"anyClassTypeJournalArticleAssetRendererFactory"));
	}

	private void _testExportImportAssetListEntryWithAssetCategoryFilters()
		throws Exception {

		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			stagingGroup.getGroupId());

		AssetCategory assetCategory = AssetTestUtil.addCategory(
			stagingGroup.getGroupId(), assetVocabulary.getVocabularyId());

		UnicodeProperties unicodeProperties = _exportImportAssetListEntry(
			UnicodePropertiesBuilder.put(
				"filters",
				JSONUtil.putAll(
					JSONUtil.put(
						"operatorName", "contains"
					).put(
						"propertyName", "assetCategories"
					).put(
						"quantifier", "any"
					).put(
						"value",
						JSONUtil.putAll(
							JSONUtil.put(
								"value",
								String.valueOf(assetCategory.getCategoryId())))
					)
				).toString()
			).buildString());

		JSONArray filtersJSONArray = _jsonFactory.createJSONArray(
			unicodeProperties.getProperty("filters"));

		Assert.assertEquals(
			filtersJSONArray.toString(), 1, filtersJSONArray.length());

		AssetCategory importedAssetCategory =
			_assetCategoryLocalService.fetchAssetCategoryByUuidAndGroupId(
				assetCategory.getUuid(), liveGroup.getGroupId());

		Assert.assertEquals(
			String.valueOf(importedAssetCategory.getCategoryId()),
			JSONUtil.getValueAsString(
				filtersJSONArray, "JSONObject/0", "JSONArray/value",
				"JSONObject/0", "Object/value"));
	}

	private void _testExportImportAssetListEntryWithAssetListEntryAudienceEntryRelAssetEntries()
		throws Exception {

		AssetListEntry assetListEntry = AssetListTestUtil.addAssetListEntry(
			stagingGroup.getGroupId());

		AudiencesEntry audiencesEntry = _addAudiencesEntry();

		String audienceEntryERC = audiencesEntry.getExternalReferenceCode();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(stagingGroup.getGroupId());

		_assetListEntryAudienceEntryRelLocalService.
			addAssetListEntryAudienceEntryRel(
				TestPropsValues.getUserId(), stagingGroup.getGroupId(),
				assetListEntry.getAssetListEntryId(), audienceEntryERC, null,
				serviceContext);

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		AssetEntry assetEntry = _assetEntryLocalService.getEntry(
			JournalArticle.class.getName(),
			journalArticle.getResourcePrimKey());

		_assetListEntryLocalService.addAssetEntrySelections(
			assetListEntry.getAssetListEntryId(),
			new long[] {assetEntry.getEntryId()}, audienceEntryERC,
			serviceContext);

		exportImportStagedModel(assetListEntry);

		AssetListEntry importedAssetListEntry = (AssetListEntry)getStagedModel(
			assetListEntry.getUuid(), liveGroup);

		Assert.assertEquals(
			1,
			AssetListEntryAssetEntryRelTestUtil.
				getAssetListEntryAssetEntryRelsCount(
					importedAssetListEntry.getAssetListEntryId()));

		List<AssetListEntryAssetEntryRel> assetListEntryAssetEntryRels =
			_assetListEntryAssetEntryRelLocalService.
				getAssetListEntryAssetEntryRels(
					importedAssetListEntry.getAssetListEntryId(),
					audienceEntryERC, SegmentsEntryConstants.ID_DEFAULT,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		AssetListEntryAssetEntryRel assetListEntryAssetEntryRel =
			assetListEntryAssetEntryRels.get(0);

		AssetEntry importedAssetEntry = _assetEntryLocalService.getEntry(
			assetListEntryAssetEntryRel.getAssetEntryId());

		Assert.assertEquals(
			assetEntry.getClassUuid(), importedAssetEntry.getClassUuid());
		Assert.assertEquals(
			liveGroup.getGroupId(), importedAssetEntry.getGroupId());

		Assert.assertEquals(
			assetListEntryAssetEntryRels.toString(), 1,
			assetListEntryAssetEntryRels.size());
	}

	private void _testExportImportAssetListEntryWithAssetListEntryAudienceEntryRels()
		throws Exception {

		AssetListEntry assetListEntry = (AssetListEntry)addStagedModel(
			stagingGroup, Collections.emptyMap());

		AudiencesEntry audiencesEntry1 = _addAudiencesEntry();

		String audienceEntryERC1 = audiencesEntry1.getExternalReferenceCode();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(stagingGroup.getGroupId());

		AssetListEntryAudienceEntryRel assetListEntryAudienceEntryRel1 =
			_assetListEntryAudienceEntryRelLocalService.
				addAssetListEntryAudienceEntryRel(
					TestPropsValues.getUserId(), stagingGroup.getGroupId(),
					true, assetListEntry.getAssetListEntryId(),
					audienceEntryERC1, 0,
					UnicodePropertiesBuilder.put(
						"anyAssetType", Boolean.FALSE.toString()
					).buildString(),
					serviceContext);

		AudiencesEntry audiencesEntry2 = _addAudiencesEntry();

		String audienceEntryERC2 = audiencesEntry2.getExternalReferenceCode();

		long journalArticleClassNameId = _classNameLocalService.getClassNameId(
			JournalArticle.class.getName());

		AssetListEntryAudienceEntryRel assetListEntryAudienceEntryRel2 =
			_assetListEntryAudienceEntryRelLocalService.
				addAssetListEntryAudienceEntryRel(
					TestPropsValues.getUserId(), stagingGroup.getGroupId(),
					true, assetListEntry.getAssetListEntryId(),
					audienceEntryERC2, 1,
					UnicodePropertiesBuilder.put(
						"anyAssetType",
						String.valueOf(journalArticleClassNameId)
					).buildString(),
					serviceContext);

		_assetListEntryAudienceEntryRelLocalService.
			updateAssetListEntryAudienceEntryRel(
				assetListEntry.getAssetListEntryId(), audienceEntryERC1, false);

		exportImportStagedModel(assetListEntry);

		AssetListEntry importedAssetListEntry = (AssetListEntry)getStagedModel(
			assetListEntry.getUuid(), liveGroup);

		_assertAssetListEntryAudienceEntryRel(
			false, Boolean.FALSE.toString(), importedAssetListEntry,
			audienceEntryERC1, 0);
		_assertAssetListEntryAudienceEntryRel(
			true, String.valueOf(journalArticleClassNameId),
			importedAssetListEntry, audienceEntryERC2, 1);

		_assetListEntryAudienceEntryRelLocalService.updatePriorities(
			new long[] {
				assetListEntryAudienceEntryRel2.
					getAssetListEntryAudienceEntryRelId(),
				assetListEntryAudienceEntryRel1.
					getAssetListEntryAudienceEntryRelId()
			});
		_assetListEntryAudienceEntryRelLocalService.
			updateAssetListEntryAudienceEntryRel(
				assetListEntry.getAssetListEntryId(), audienceEntryERC1, true);
		_assetListEntryAudienceEntryRelLocalService.
			updateAssetListEntryAudienceEntryRel(
				assetListEntry.getAssetListEntryId(), audienceEntryERC2, false);

		exportImportStagedModel(assetListEntry);

		Assert.assertEquals(
			2,
			_assetListEntryAudienceEntryRelLocalService.
				getAssetListEntryAudienceEntryRelsCount(
					importedAssetListEntry.getAssetListEntryId()));

		_assertAssetListEntryAudienceEntryRel(
			false, String.valueOf(journalArticleClassNameId),
			importedAssetListEntry, audienceEntryERC2, 0);
		_assertAssetListEntryAudienceEntryRel(
			true, Boolean.FALSE.toString(), importedAssetListEntry,
			audienceEntryERC1, 1);
	}

	private void _testExportImportAssetListEntryWithLegacyQueryRules()
		throws Exception {

		String assetTagName = RandomTestUtil.randomString();
		String keyword = RandomTestUtil.randomString();

		UnicodeProperties unicodeProperties = _exportImportAssetListEntry(
			UnicodePropertiesBuilder.put(
				"queryAndOperator0", "false"
			).put(
				"queryAndOperator1", "true"
			).put(
				"queryContains0", "true"
			).put(
				"queryContains1", "true"
			).put(
				"queryName0", "assetTags"
			).put(
				"queryName1", "keywords"
			).put(
				"queryValues0", assetTagName
			).put(
				"queryValues1", keyword
			).buildString());

		for (String key : unicodeProperties.keySet()) {
			Assert.assertFalse(key, key.startsWith("query"));
		}

		JSONArray filtersJSONArray = _jsonFactory.createJSONArray(
			unicodeProperties.getProperty("filters"));

		Assert.assertEquals(
			filtersJSONArray.toString(), 2, filtersJSONArray.length());
		Assert.assertEquals(
			"assetTags",
			JSONUtil.getValueAsString(
				filtersJSONArray, "JSONObject/0", "Object/propertyName"));
		Assert.assertEquals(
			assetTagName,
			JSONUtil.getValueAsString(
				filtersJSONArray, "JSONObject/0", "JSONArray/value",
				"JSONObject/0", "Object/value"));
		Assert.assertEquals(
			"keywords",
			JSONUtil.getValueAsString(
				filtersJSONArray, "JSONObject/1", "Object/propertyName"));
		Assert.assertEquals(
			keyword,
			JSONUtil.getValueAsString(
				filtersJSONArray, "JSONObject/1", "Object/value"));
	}

	private void _testExportImportAssetListEntryWithNonexistentClassName()
		throws Exception {

		long assetEntryClassNameId = _classNameLocalService.getClassNameId(
			AssetEntry.class.getName());

		long nonexistentClassNameId = RandomTestUtil.randomLong();

		UnicodeProperties unicodeProperties = _exportImportAssetListEntry(
			UnicodePropertiesBuilder.put(
				"anyAssetType", String.valueOf(nonexistentClassNameId)
			).put(
				"classNameIds",
				StringUtil.merge(
					new long[] {assetEntryClassNameId, nonexistentClassNameId})
			).buildString());

		Assert.assertEquals(
			String.valueOf(AssetListConstants.CLASS_NAME_ID_NONEXISTENT),
			unicodeProperties.getProperty("anyAssetType"));
		Assert.assertEquals(
			String.valueOf(assetEntryClassNameId),
			unicodeProperties.getProperty("classNameIds"));
	}

	private void _testExportImportAssetListEntryWithNonexistentClassNames()
		throws Exception {

		UnicodeProperties unicodeProperties = _exportImportAssetListEntry(
			UnicodePropertiesBuilder.put(
				"anyAssetType", String.valueOf(RandomTestUtil.randomLong())
			).put(
				"classNameIds",
				StringUtil.merge(
					new long[] {
						RandomTestUtil.randomLong(), RandomTestUtil.randomLong()
					})
			).buildString());

		Assert.assertEquals(
			String.valueOf(AssetListConstants.CLASS_NAME_ID_NONEXISTENT),
			unicodeProperties.getProperty("anyAssetType"));
		Assert.assertNull(unicodeProperties.getProperty("classNameIds"));
	}

	private void _testExportImportAssetListEntryWithOnlyNonexistentClassNameIds()
		throws Exception {

		UnicodeProperties unicodeProperties = _exportImportAssetListEntry(
			UnicodePropertiesBuilder.put(
				"anyAssetType", Boolean.FALSE.toString()
			).put(
				"classNameIds",
				StringUtil.merge(
					new long[] {
						RandomTestUtil.randomLong(), RandomTestUtil.randomLong()
					})
			).buildString());

		Assert.assertEquals(
			Boolean.FALSE.toString(),
			unicodeProperties.getProperty("anyAssetType"));
		Assert.assertEquals(
			String.valueOf(AssetListConstants.CLASS_NAME_ID_NONEXISTENT),
			unicodeProperties.getProperty("classNameIds"));
	}

	private void _testExportImportAssetListEntryWithSegmentsEntry()
		throws Exception {

		AssetListEntry assetListEntry = (AssetListEntry)addStagedModel(
			stagingGroup, Collections.emptyMap());

		User user = TestPropsValues.getUser();

		SegmentsEntry segmentsEntry = _addSegmentsEntryByFirstName(
			user.getFirstName(), stagingGroup.getGroupId());

		AssetListTestUtil.addAssetListEntrySegmentsEntryRel(
			stagingGroup.getGroupId(), assetListEntry,
			segmentsEntry.getSegmentsEntryId());

		exportImportStagedModel(assetListEntry);

		_assertEquals(
			assetListEntry,
			(AssetListEntry)getStagedModel(
				assetListEntry.getUuid(), liveGroup));

		Assert.assertNotNull(
			_segmentsEntryLocalService.getSegmentsEntryByExternalReferenceCode(
				segmentsEntry.getExternalReferenceCode(),
				liveGroup.getGroupId()));

		exportImportStagedModel(assetListEntry);

		_assertEquals(
			assetListEntry,
			(AssetListEntry)getStagedModel(
				assetListEntry.getUuid(), liveGroup));

		Assert.assertNotNull(
			_segmentsEntryLocalService.getSegmentsEntryByExternalReferenceCode(
				segmentsEntry.getExternalReferenceCode(),
				liveGroup.getGroupId()));
	}

	private void _testExportImportAssetListEntryWithStaleAnyAssetTypeClassName()
		throws Exception {

		UnicodeProperties unicodeProperties = _exportImportAssetListEntry(
			UnicodePropertiesBuilder.put(
				"anyAssetType", String.valueOf(RandomTestUtil.randomLong())
			).put(
				"anyAssetTypeClassName", AssetEntry.class.getName()
			).buildString());

		Assert.assertEquals(
			String.valueOf(AssetListConstants.CLASS_NAME_ID_NONEXISTENT),
			unicodeProperties.getProperty("anyAssetType"));
		Assert.assertNull(
			unicodeProperties.getProperty("anyAssetTypeClassName"));
	}

	private void _testImportStagedModelWithOtherGroupAssetEntryRel()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		AssetEntry assetEntry = _assetEntryLocalService.getEntry(
			JournalArticle.class.getName(),
			journalArticle.getResourcePrimKey());

		AssetListEntry assetListEntry = AssetListTestUtil.addAssetListEntry(
			stagingGroup.getGroupId());

		_assetListEntryLocalService.addAssetEntrySelections(
			assetListEntry.getAssetListEntryId(),
			new long[] {assetEntry.getEntryId()},
			SegmentsEntryConstants.ID_DEFAULT,
			ServiceContextTestUtil.getServiceContext(
				stagingGroup.getGroupId()));

		List<AssetListEntryAssetEntryRel> assetListEntryAssetEntryRels =
			_assetListEntryAssetEntryRelLocalService.
				getAssetListEntryAssetEntryRels(
					assetListEntry.getAssetListEntryId(),
					SegmentsEntryConstants.ID_DEFAULT, QueryUtil.ALL_POS,
					QueryUtil.ALL_POS);

		AssetListEntryAssetEntryRel assetListEntryAssetEntryRel =
			assetListEntryAssetEntryRels.get(0);

		exportStagedModel(assetListEntry);

		AssetListEntry groupAssetListEntry =
			AssetListTestUtil.addAssetListEntry(_group.getGroupId());

		int count =
			AssetListEntryAssetEntryRelTestUtil.
				getAssetListEntryAssetEntryRelsCount(
					groupAssetListEntry.getAssetListEntryId());

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable(
				stagingGroup, liveGroup)) {

			AssetListEntryAssetEntryRel exportedAssetListEntryAssetEntryRel =
				(AssetListEntryAssetEntryRel)readExportedStagedModel(
					assetListEntryAssetEntryRel);

			exportedAssetListEntryAssetEntryRel.setAssetListEntryId(
				groupAssetListEntry.getAssetListEntryId());

			_assertImportStagedModel(exportedAssetListEntryAssetEntryRel);
		}

		Assert.assertEquals(
			count,
			AssetListEntryAssetEntryRelTestUtil.
				getAssetListEntryAssetEntryRelsCount(
					groupAssetListEntry.getAssetListEntryId()));

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable(
				stagingGroup, liveGroup)) {

			AssetListEntryAssetEntryRel exportedAssetListEntryAssetEntryRel =
				(AssetListEntryAssetEntryRel)readExportedStagedModel(
					assetListEntryAssetEntryRel);

			exportedAssetListEntryAssetEntryRel.setAssetListEntryId(
				RandomTestUtil.randomLong());

			_assertImportStagedModel(exportedAssetListEntryAssetEntryRel);
		}

		importStagedModel(assetListEntry);

		AssetListEntryAssetEntryRel importedAssetListEntryAssetEntryRel =
			_assetListEntryAssetEntryRelLocalService.
				getAssetListEntryAssetEntryRelByUuidAndGroupId(
					assetListEntryAssetEntryRel.getUuid(),
					liveGroup.getGroupId());

		long assetListEntryId =
			importedAssetListEntryAssetEntryRel.getAssetListEntryId();

		importedAssetListEntryAssetEntryRel.setAssetListEntryId(
			groupAssetListEntry.getAssetListEntryId());

		_assetListEntryAssetEntryRelLocalService.
			updateAssetListEntryAssetEntryRel(
				importedAssetListEntryAssetEntryRel);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable(
				stagingGroup, liveGroup)) {

			AssetListEntryAssetEntryRel exportedAssetListEntryAssetEntryRel =
				(AssetListEntryAssetEntryRel)readExportedStagedModel(
					assetListEntryAssetEntryRel);

			exportedAssetListEntryAssetEntryRel.setAssetListEntryId(
				assetListEntryId);

			_assertImportStagedModel(exportedAssetListEntryAssetEntryRel);
		}
	}

	private void _testImportStagedModelWithOtherGroupAudienceEntryRel()
		throws Exception {

		AssetListEntry assetListEntry = (AssetListEntry)addStagedModel(
			stagingGroup, Collections.emptyMap());

		AudiencesEntry audiencesEntry = _addAudiencesEntry();

		AssetListEntryAudienceEntryRel assetListEntryAudienceEntryRel =
			_assetListEntryAudienceEntryRelLocalService.
				addAssetListEntryAudienceEntryRel(
					TestPropsValues.getUserId(), stagingGroup.getGroupId(),
					assetListEntry.getAssetListEntryId(),
					audiencesEntry.getExternalReferenceCode(), null,
					ServiceContextTestUtil.getServiceContext(
						stagingGroup.getGroupId()));

		exportStagedModel(assetListEntry);

		AssetListEntry groupAssetListEntry =
			AssetListTestUtil.addAssetListEntry(_group.getGroupId());

		int count =
			_assetListEntryAudienceEntryRelLocalService.
				getAssetListEntryAudienceEntryRelsCount(
					groupAssetListEntry.getAssetListEntryId());

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable(
				stagingGroup, liveGroup)) {

			AssetListEntryAudienceEntryRel
				exportedAssetListEntryAudienceEntryRel =
					(AssetListEntryAudienceEntryRel)readExportedStagedModel(
						assetListEntryAudienceEntryRel);

			exportedAssetListEntryAudienceEntryRel.setAssetListEntryId(
				groupAssetListEntry.getAssetListEntryId());

			_assertImportStagedModel(exportedAssetListEntryAudienceEntryRel);
		}

		Assert.assertEquals(
			count,
			_assetListEntryAudienceEntryRelLocalService.
				getAssetListEntryAudienceEntryRelsCount(
					groupAssetListEntry.getAssetListEntryId()));

		importStagedModel(assetListEntry);

		AssetListEntryAudienceEntryRel importedAssetListEntryAudienceEntryRel =
			_assetListEntryAudienceEntryRelLocalService.
				getAssetListEntryAudienceEntryRelByUuidAndGroupId(
					assetListEntryAudienceEntryRel.getUuid(),
					liveGroup.getGroupId());

		long assetListEntryId =
			importedAssetListEntryAudienceEntryRel.getAssetListEntryId();

		importedAssetListEntryAudienceEntryRel.setAssetListEntryId(
			groupAssetListEntry.getAssetListEntryId());

		_assetListEntryAudienceEntryRelLocalService.
			updateAssetListEntryAudienceEntryRel(
				importedAssetListEntryAudienceEntryRel);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable(
				stagingGroup, liveGroup)) {

			AssetListEntryAudienceEntryRel
				exportedAssetListEntryAudienceEntryRel =
					(AssetListEntryAudienceEntryRel)readExportedStagedModel(
						assetListEntryAudienceEntryRel);

			exportedAssetListEntryAudienceEntryRel.setAssetListEntryId(
				assetListEntryId);

			_assertImportStagedModel(exportedAssetListEntryAudienceEntryRel);
		}
	}

	private void _testImportStagedModelWithOtherGroupSegmentsEntryRel()
		throws Exception {

		AssetListEntry assetListEntry = (AssetListEntry)addStagedModel(
			stagingGroup, Collections.emptyMap());

		User user = TestPropsValues.getUser();

		SegmentsEntry segmentsEntry = _addSegmentsEntryByFirstName(
			user.getFirstName(), stagingGroup.getGroupId());

		AssetListEntrySegmentsEntryRel assetListEntrySegmentsEntryRel =
			AssetListTestUtil.addAssetListEntrySegmentsEntryRel(
				stagingGroup.getGroupId(), assetListEntry,
				segmentsEntry.getSegmentsEntryId());

		exportStagedModel(assetListEntry);

		AssetListEntry groupAssetListEntry =
			AssetListTestUtil.addAssetListEntry(_group.getGroupId());

		int count =
			_assetListEntrySegmentsEntryRelLocalService.
				getAssetListEntrySegmentsEntryRelsCount(
					groupAssetListEntry.getAssetListEntryId());

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable(
				stagingGroup, liveGroup)) {

			AssetListEntrySegmentsEntryRel
				exportedAssetListEntrySegmentsEntryRel =
					(AssetListEntrySegmentsEntryRel)readExportedStagedModel(
						assetListEntrySegmentsEntryRel);

			exportedAssetListEntrySegmentsEntryRel.setAssetListEntryId(
				groupAssetListEntry.getAssetListEntryId());

			_assertImportStagedModel(exportedAssetListEntrySegmentsEntryRel);
		}

		Assert.assertEquals(
			count,
			_assetListEntrySegmentsEntryRelLocalService.
				getAssetListEntrySegmentsEntryRelsCount(
					groupAssetListEntry.getAssetListEntryId()));

		importStagedModel(assetListEntry);

		AssetListEntrySegmentsEntryRel importedAssetListEntrySegmentsEntryRel =
			_assetListEntrySegmentsEntryRelLocalService.
				getAssetListEntrySegmentsEntryRelByUuidAndGroupId(
					assetListEntrySegmentsEntryRel.getUuid(),
					liveGroup.getGroupId());

		long assetListEntryId =
			importedAssetListEntrySegmentsEntryRel.getAssetListEntryId();

		importedAssetListEntrySegmentsEntryRel.setAssetListEntryId(
			groupAssetListEntry.getAssetListEntryId());

		_assetListEntrySegmentsEntryRelLocalService.
			updateAssetListEntrySegmentsEntryRel(
				importedAssetListEntrySegmentsEntryRel);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable(
				stagingGroup, liveGroup)) {

			AssetListEntrySegmentsEntryRel
				exportedAssetListEntrySegmentsEntryRel =
					(AssetListEntrySegmentsEntryRel)readExportedStagedModel(
						assetListEntrySegmentsEntryRel);

			exportedAssetListEntrySegmentsEntryRel.setAssetListEntryId(
				assetListEntryId);

			_assertImportStagedModel(exportedAssetListEntrySegmentsEntryRel);
		}
	}

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private AssetListEntryAssetEntryRelLocalService
		_assetListEntryAssetEntryRelLocalService;

	@Inject
	private AssetListEntryAudienceEntryRelLocalService
		_assetListEntryAudienceEntryRelLocalService;

	@Inject
	private AssetListEntryLocalService _assetListEntryLocalService;

	@Inject
	private AssetListEntrySegmentsEntryRelLocalService
		_assetListEntrySegmentsEntryRelLocalService;

	@Inject
	private AudiencesEntryLocalService _audiencesEntryLocalService;

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject(
		filter = "segments.criteria.contributor.key=user",
		type = SegmentsCriteriaContributor.class
	)
	private SegmentsCriteriaContributor _segmentsCriteriaContributor;

	@Inject
	private SegmentsEntryLocalService _segmentsEntryLocalService;

}