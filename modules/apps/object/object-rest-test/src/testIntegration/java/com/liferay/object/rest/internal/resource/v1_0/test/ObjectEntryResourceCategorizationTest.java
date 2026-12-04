/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.rest.internal.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetTag;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.model.AssetVocabularyConstants;
import com.liferay.asset.kernel.service.AssetCategoryLocalServiceUtil;
import com.liferay.asset.kernel.service.AssetEntryLocalServiceUtil;
import com.liferay.asset.kernel.service.AssetTagLocalServiceUtil;
import com.liferay.asset.kernel.service.AssetVocabularyGroupRelLocalServiceUtil;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.model.DepotEntryGroupRel;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.headless.admin.taxonomy.client.dto.v1_0.ParentTaxonomyCategory;
import com.liferay.headless.admin.taxonomy.client.dto.v1_0.ParentTaxonomyVocabulary;
import com.liferay.headless.admin.taxonomy.client.dto.v1_0.TaxonomyCategory;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.cache.CacheRegistryUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.randomizerbumpers.UniqueStringRandomizerBumper;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.HTTPTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.GroupThreadLocal;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.scope.Scope;
import com.liferay.portlet.asset.util.AssetVocabularySettingsHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

/**
 * @author Luis Miguel Barcos
 * @author Magdalena Jedraszak
 * @author Daniel Raposo
 */
@FeatureFlags(featureFlags = @FeatureFlag(value = "LPS-164801"))
@RunWith(Arquillian.class)
public class ObjectEntryResourceCategorizationTest
	extends BaseObjectEntryResourceTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testGetObjectEntriesWithKeywords() throws Exception {
		ObjectDefinition objectDefinition = getObjectDefinition1();

		for (int i = 0; i < 4; i++) {
			String randomString1 = RandomTestUtil.randomString(
				UniqueStringRandomizerBumper.INSTANCE);
			String randomString2 = RandomTestUtil.randomString(
				UniqueStringRandomizerBumper.INSTANCE);

			HTTPTestUtil.invokeToJSONObject(
				JSONUtil.put(
					OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
				).put(
					"keywords",
					JSONUtil.putAll(
						"tag1" + StringUtil.toLowerCase(randomString1),
						"tag2" + StringUtil.toLowerCase(randomString2))
				).toString(),
				objectDefinition.getRESTContextPath(), Http.Method.POST);
		}

		List<String> assetTagSQLs1 = _getAssetTagSQLs(objectDefinition, 2);
		List<String> assetTagSQLs2 = _getAssetTagSQLs(objectDefinition, 4);

		Assert.assertEquals(
			assetTagSQLs2.toString(), assetTagSQLs1.size(),
			assetTagSQLs2.size());

		JSONObject pageJSONObject = HTTPTestUtil.invokeToJSONObject(
			null, objectDefinition.getRESTContextPath(), Http.Method.GET);

		JSONArray itemsJSONArray = pageJSONObject.getJSONArray("items");

		for (int i = 0; i < itemsJSONArray.length(); i++) {
			JSONObject itemJSONObject = itemsJSONArray.getJSONObject(i);

			JSONArray keywordsJSONArray = itemJSONObject.getJSONArray(
				"keywords");

			Assert.assertEquals(
				keywordsJSONArray.toString(), 2, keywordsJSONArray.length());

			JSONObject jsonObject = getObjectEntryJSONObject(
				objectDefinition, itemJSONObject.getString("id"));

			Assert.assertEquals(
				String.valueOf(jsonObject.getJSONArray("keywords")),
				String.valueOf(keywordsJSONArray));
		}

		Assert.assertEquals(
			itemsJSONArray.toString(), 4, itemsJSONArray.length());
	}

	@Test
	public void testGetObjectEntriesWithKeywordsAndTaxonomyCategories()
		throws Exception {

		Company company = companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		AssetVocabulary assetVocabulary1 =
			assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), company.getGroupId(),
				RandomTestUtil.randomString(
					UniqueStringRandomizerBumper.INSTANCE),
				new ServiceContext());
		AssetVocabulary assetVocabulary2 =
			assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), company.getGroupId(),
				RandomTestUtil.randomString(
					UniqueStringRandomizerBumper.INSTANCE),
				new ServiceContext());

		TaxonomyCategory taxonomyCategory1 =
			postTaxonomyVocabularyTaxonomyCategory(
				company.getGroupId(), assetVocabulary1.getVocabularyId());

		TaxonomyCategory taxonomyCategory2 =
			_postTaxonomyCategoryTaxonomyCategory(taxonomyCategory1);

		TaxonomyCategory taxonomyCategory3 =
			postTaxonomyVocabularyTaxonomyCategory(
				company.getGroupId(), assetVocabulary2.getVocabularyId());
		TaxonomyCategory taxonomyCategory4 =
			postTaxonomyVocabularyTaxonomyCategory(
				company.getGroupId(), assetVocabulary2.getVocabularyId());

		String randomString1 = RandomTestUtil.randomString(
			UniqueStringRandomizerBumper.INSTANCE);
		String randomString2 = RandomTestUtil.randomString(
			UniqueStringRandomizerBumper.INSTANCE);
		String randomString3 = RandomTestUtil.randomString(
			UniqueStringRandomizerBumper.INSTANCE);

		String tagName1 = "tag1" + StringUtil.toLowerCase(randomString1);
		String tagName2 = "tag2" + StringUtil.toLowerCase(randomString2);
		String tagName3 = "tag3" + StringUtil.toLowerCase(randomString3);

		ObjectDefinition objectDefinition = getObjectDefinition1();

		JSONObject jsonObject1 = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
			).put(
				"keywords", JSONUtil.putAll(tagName2)
			).put(
				"taxonomyCategoryIds",
				JSONUtil.putAll(
					taxonomyCategory4.getId(), taxonomyCategory1.getId())
			).toString(),
			objectDefinition.getRESTContextPath(), Http.Method.POST);
		JSONObject jsonObject2 = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
			).put(
				"keywords", JSONUtil.putAll(tagName3, tagName1, tagName2)
			).put(
				"taxonomyCategoryIds",
				JSONUtil.putAll(
					taxonomyCategory3.getId(), taxonomyCategory1.getId(),
					taxonomyCategory2.getId())
			).toString(),
			objectDefinition.getRESTContextPath(), Http.Method.POST);

		HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
			).toString(),
			objectDefinition.getRESTContextPath(), Http.Method.POST);

		AssetCategoryLocalServiceUtil.deleteCategory(
			GetterUtil.getLong(taxonomyCategory4.getId()));

		JSONObject pageJSONObject = HTTPTestUtil.invokeToJSONObject(
			null, objectDefinition.getRESTContextPath(), Http.Method.GET);

		JSONArray itemsJSONArray = pageJSONObject.getJSONArray("items");

		Assert.assertEquals(
			itemsJSONArray.toString(), 3, itemsJSONArray.length());

		Map<String, JSONObject> itemJSONObjects = new HashMap<>();

		for (int i = 0; i < itemsJSONArray.length(); i++) {
			JSONObject itemJSONObject = itemsJSONArray.getJSONObject(i);

			JSONObject jsonObject = getObjectEntryJSONObject(
				objectDefinition, itemJSONObject.getString("id"));

			Assert.assertEquals(
				String.valueOf(jsonObject.opt("keywords")),
				String.valueOf(itemJSONObject.opt("keywords")));
			Assert.assertEquals(
				String.valueOf(jsonObject.opt("taxonomyCategoryBriefs")),
				String.valueOf(itemJSONObject.opt("taxonomyCategoryBriefs")));

			itemJSONObjects.put(itemJSONObject.getString("id"), itemJSONObject);
		}

		JSONObject itemJSONObject = itemJSONObjects.get(
			jsonObject1.getString("id"));

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				tagName2
			).toString(),
			String.valueOf(itemJSONObject.getJSONArray("keywords")),
			JSONCompareMode.STRICT);
		_assertTaxonomyCategoryBriefs(itemJSONObject, false, taxonomyCategory1);

		itemJSONObject = itemJSONObjects.get(jsonObject2.getString("id"));

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				tagName1, tagName2, tagName3
			).toString(),
			String.valueOf(itemJSONObject.getJSONArray("keywords")),
			JSONCompareMode.NON_EXTENSIBLE);
		_assertTaxonomyCategoryBriefs(
			itemJSONObject, false, taxonomyCategory1, taxonomyCategory2,
			taxonomyCategory3);

		assetVocabularyLocalService.deleteVocabulary(assetVocabulary1);
		assetVocabularyLocalService.deleteVocabulary(assetVocabulary2);
	}

	@Test
	public void testGetObjectEntryWithKeywords() throws Exception {
		String randomString1 = RandomTestUtil.randomString(
			UniqueStringRandomizerBumper.INSTANCE);
		String randomString2 = RandomTestUtil.randomString(
			UniqueStringRandomizerBumper.INSTANCE);
		String randomString3 = RandomTestUtil.randomString(
			UniqueStringRandomizerBumper.INSTANCE);

		String tagName1 = "tag1" + StringUtil.toLowerCase(randomString1);
		String tagName2 = "tag2" + StringUtil.toLowerCase(randomString2);
		String tagName3 = "tag3" + StringUtil.toLowerCase(randomString3);

		ObjectDefinition objectDefinition = getObjectDefinition2();

		JSONObject jsonObject = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				"keywords", JSONUtil.putAll(tagName1, tagName2)
			).toString(),
			objectDefinition.getRESTContextPath(), Http.Method.POST);

		jsonObject = getObjectEntryJSONObject(
			objectDefinition, jsonObject.getString("id"));

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				tagName1, tagName2
			).toString(),
			String.valueOf(jsonObject.getJSONArray("keywords")),
			JSONCompareMode.STRICT);

		jsonObject = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				"keywords", JSONUtil.putAll(tagName1, tagName2, tagName3)
			).toString(),
			objectDefinition.getRESTContextPath(), Http.Method.POST);

		jsonObject = getObjectEntryJSONObject(
			objectDefinition, jsonObject.getString("id"));

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				tagName1, tagName2, tagName3
			).toString(),
			String.valueOf(jsonObject.getJSONArray("keywords")),
			JSONCompareMode.STRICT);

		AssetEntry assetEntry = AssetEntryLocalServiceUtil.getEntry(
			objectDefinition.getClassName(), jsonObject.getLong("id"));

		Map<String, Integer> expectedAssetCounts = HashMapBuilder.put(
			tagName1, 2
		).put(
			tagName2, 2
		).put(
			tagName3, 1
		).build();

		Map<String, Integer> assetCounts = _getAssetCounts(
			assetEntry.getEntryId());

		for (int i = 0; !expectedAssetCounts.equals(assetCounts) && (i < 60);
			 i++) {

			Thread.sleep(500);

			assetCounts = _getAssetCounts(assetEntry.getEntryId());
		}

		Assert.assertEquals(expectedAssetCounts, assetCounts);
	}

	@Test
	public void testGetObjectEntryWithTaxonomyCategories() throws Exception {

		// Company scope

		Company company = companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		AssetVocabulary companyAssetVocabulary =
			assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), company.getGroupId(),
				RandomTestUtil.randomString(
					UniqueStringRandomizerBumper.INSTANCE),
				new ServiceContext());

		TaxonomyCategory companyTaxonomyCategory1 =
			postTaxonomyVocabularyTaxonomyCategory(
				company.getGroupId(), companyAssetVocabulary.getVocabularyId());

		TaxonomyCategory companyTaxonomyCategory2 =
			_postTaxonomyCategoryTaxonomyCategory(companyTaxonomyCategory1);

		_testGetObjectEntryWithTaxonomyCategories(
			0, getObjectDefinition1(), false, companyTaxonomyCategory1,
			companyTaxonomyCategory2);

		TaxonomyCategory companyTaxonomyCategory3 =
			postTaxonomyVocabularyTaxonomyCategory(
				company.getGroupId(), companyAssetVocabulary.getVocabularyId());
		TaxonomyCategory companyTaxonomyCategory4 =
			postTaxonomyVocabularyTaxonomyCategory(
				company.getGroupId(), companyAssetVocabulary.getVocabularyId());

		_testGetObjectEntryWithTaxonomyCategories(
			0, getObjectDefinition1(), true, companyTaxonomyCategory3,
			companyTaxonomyCategory4);

		// Depot scope

		DepotEntry depotEntry = depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(),
			DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());

		AssetVocabulary depotAssetVocabulary =
			assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), depotEntry.getGroupId(),
				RandomTestUtil.randomString(), new ServiceContext());

		TaxonomyCategory depotTaxonomyCategory1 =
			postTaxonomyVocabularyTaxonomyCategory(
				depotEntry.getGroupId(),
				depotAssetVocabulary.getVocabularyId());

		TaxonomyCategory depotTaxonomyCategory2 =
			_postTaxonomyCategoryTaxonomyCategory(depotTaxonomyCategory1);

		_testGetObjectEntryWithTaxonomyCategories(
			depotEntry.getGroupId(), publishDepotScopedObjectDefinition(),
			false, depotTaxonomyCategory1, depotTaxonomyCategory2);

		// Site scope

		TaxonomyCategory siteTaxonomyCategory1 =
			postTaxonomyVocabularyTaxonomyCategory();

		TaxonomyCategory siteTaxonomyCategory2 =
			_postTaxonomyCategoryTaxonomyCategory(siteTaxonomyCategory1);

		_testGetObjectEntryWithTaxonomyCategories(
			testGroupId, getSiteScopedObjectDefinition1(), false,
			siteTaxonomyCategory1, siteTaxonomyCategory2);
	}

	@Test
	public void testPatchObjectEntryWithKeywords() throws Exception {
		String randomString1 = RandomTestUtil.randomString(
			UniqueStringRandomizerBumper.INSTANCE);
		String randomString2 = RandomTestUtil.randomString(
			UniqueStringRandomizerBumper.INSTANCE);
		String randomString3 = RandomTestUtil.randomString(
			UniqueStringRandomizerBumper.INSTANCE);

		String tagName1 = "tag1" + StringUtil.toLowerCase(randomString1);
		String tagName2 = "tag2" + StringUtil.toLowerCase(randomString2);
		String tagName3 = "tag3" + StringUtil.toLowerCase(randomString3);

		ObjectDefinition objectDefinition = getObjectDefinition1();

		JSONObject jsonObject = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
			).put(
				"keywords", JSONUtil.putAll(tagName1, tagName2)
			).toString(),
			objectDefinition.getRESTContextPath(), Http.Method.POST);

		HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				"keywords", JSONUtil.putAll(tagName1, tagName2, tagName3)
			).toString(),
			objectDefinition.getRESTContextPath() + StringPool.SLASH +
				jsonObject.getString("id"),
			Http.Method.PATCH);

		jsonObject = getObjectEntryJSONObject(
			objectDefinition, jsonObject.getString("id"));

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				tagName1, tagName2, tagName3
			).toString(),
			String.valueOf(jsonObject.getJSONArray("keywords")),
			JSONCompareMode.STRICT);
	}

	@Test
	public void testPatchObjectEntryWithTaxonomyCategories() throws Exception {
		Company company = companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		AssetVocabulary companyAssetVocabulary =
			assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), company.getGroupId(),
				RandomTestUtil.randomString(
					UniqueStringRandomizerBumper.INSTANCE),
				new ServiceContext());

		TaxonomyCategory taxonomyCategory1 =
			postTaxonomyVocabularyTaxonomyCategory(
				companyAssetVocabulary.getGroupId(),
				companyAssetVocabulary.getVocabularyId());
		TaxonomyCategory taxonomyCategory2 =
			postTaxonomyVocabularyTaxonomyCategory(
				companyAssetVocabulary.getGroupId(),
				companyAssetVocabulary.getVocabularyId());

		ObjectDefinition objectDefinition = getObjectDefinition1();

		JSONObject jsonObject = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
			).put(
				"taxonomyCategoryIds",
				JSONUtil.putAll(
					taxonomyCategory1.getId(), taxonomyCategory2.getId())
			).toString(),
			objectDefinition.getRESTContextPath(), Http.Method.POST);

		TaxonomyCategory taxonomyCategory3 =
			postTaxonomyVocabularyTaxonomyCategory(
				companyAssetVocabulary.getGroupId(),
				companyAssetVocabulary.getVocabularyId());

		jsonObject = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				"taxonomyCategoryIds",
				JSONUtil.putAll(
					taxonomyCategory1.getId(), taxonomyCategory2.getId(),
					taxonomyCategory3.getId())
			).toString(),
			objectDefinition.getRESTContextPath() + StringPool.SLASH +
				jsonObject.getString("id"),
			Http.Method.PATCH);

		_assertTaxonomyCategoryBriefs(
			jsonObject, false, taxonomyCategory1, taxonomyCategory2,
			taxonomyCategory3);
	}

	@Test
	public void testPostObjectEntryWithKeywordsAndTaxonomyCategoryIdsWhenCategorizationIsDisabled()
		throws Exception {

		// TODO LPS-173383 Add test coverage for invalid state transitions

		ObjectDefinition objectDefinition = getObjectDefinition1();

		objectDefinition.setEnableCategorization(false);

		objectDefinition = objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		TaxonomyCategory taxonomyCategory =
			postTaxonomyVocabularyTaxonomyCategory();

		JSONObject jsonObject = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
			).put(
				"keywords", JSONUtil.putAll(RandomTestUtil.randomString())
			).put(
				"taxonomyCategoryIds", JSONUtil.putAll(taxonomyCategory.getId())
			).toString(),
			objectDefinition.getRESTContextPath(), Http.Method.POST);

		Assert.assertFalse(jsonObject.has("keywords"));
		Assert.assertFalse(jsonObject.has("taxonomyCategoryBriefs"));

		AssetEntry assetEntry = AssetEntryLocalServiceUtil.getEntry(
			objectDefinition.getClassName(), jsonObject.getLong("id"));

		List<AssetTag> assetEntryAssetTags =
			AssetTagLocalServiceUtil.getAssetEntryAssetTags(
				assetEntry.getEntryId());

		Assert.assertEquals(
			assetEntryAssetTags.toString(), 0, assetEntryAssetTags.size());

		List<AssetCategory> assetCategories =
			AssetCategoryLocalServiceUtil.getCategories(
				objectDefinition.getClassName(), jsonObject.getLong("id"));

		Assert.assertEquals(
			assetCategories.toString(), 0, assetCategories.size());
	}

	@Test
	public void testPostObjectEntryWithTaxonomyCategories() throws Exception {
		Company company = companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		String randomString = RandomTestUtil.randomString(
			UniqueStringRandomizerBumper.INSTANCE);

		AssetVocabulary companyAssetVocabulary =
			assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), company.getGroupId(),
				StringBundler.concat(
					"<b>\"", randomString, "\" & '", randomString, "'</b>"),
				new ServiceContext());

		ObjectDefinition objectDefinition = getObjectDefinition1();

		long classNameId = classNameLocalService.getClassNameId(
			objectDefinition.getClassName());

		companyAssetVocabulary.setSettings(
			StringBundler.concat(
				"multiValued=false\nrequiredClassNameIds=", classNameId,
				":0\nselectedClassNameIds=", classNameId, ":0"));

		companyAssetVocabulary =
			assetVocabularyLocalService.updateAssetVocabulary(
				companyAssetVocabulary);

		String escapedTitle = StringBundler.concat(
			"&lt;b&gt;&#34;", randomString, "&#34; &amp; &#39;", randomString,
			"&#39;&lt;/b&gt;");

		JSONAssert.assertEquals(
			JSONUtil.put(
				"status", "BAD_REQUEST"
			).put(
				"title",
				String.format(
					"Please select at least one category for <em>%s</em>.",
					escapedTitle)
			).put(
				"type", "AssetCategoryException"
			).toString(),
			HTTPTestUtil.invokeToJSONObject(
				JSONUtil.put(
					OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
				).toString(),
				objectDefinition.getRESTContextPath(), Http.Method.POST
			).toString(),
			JSONCompareMode.STRICT);

		TaxonomyCategory taxonomyCategory1 =
			postTaxonomyVocabularyTaxonomyCategory(
				companyAssetVocabulary.getGroupId(),
				companyAssetVocabulary.getVocabularyId());
		TaxonomyCategory taxonomyCategory2 =
			postTaxonomyVocabularyTaxonomyCategory(
				companyAssetVocabulary.getGroupId(),
				companyAssetVocabulary.getVocabularyId());

		JSONAssert.assertEquals(
			JSONUtil.put(
				"status", "BAD_REQUEST"
			).put(
				"title",
				String.format(
					"You cannot select more than one category for <em>%s</em>.",
					escapedTitle)
			).put(
				"type", "AssetCategoryException"
			).toString(),
			HTTPTestUtil.invokeToJSONObject(
				JSONUtil.put(
					OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
				).put(
					"taxonomyCategoryIds",
					JSONUtil.putAll(
						taxonomyCategory1.getId(), taxonomyCategory2.getId())
				).toString(),
				objectDefinition.getRESTContextPath(), Http.Method.POST
			).toString(),
			JSONCompareMode.STRICT);

		JSONObject jsonObject = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
			).put(
				"taxonomyCategoryIds",
				JSONUtil.putAll(taxonomyCategory1.getId())
			).toString(),
			objectDefinition.getRESTContextPath(), Http.Method.POST);

		Assert.assertNotNull(
			objectEntryLocalService.fetchObjectEntry(jsonObject.getLong("id")));

		assetVocabularyLocalService.deleteVocabulary(companyAssetVocabulary);

		_testPostObjectEntryWithCrossSiteTaxonomyCategories();
	}

	private void _assertTaxonomyCategoryBriefs(
			JSONObject jsonObject, boolean withEmbeddedTaxonomyCategory,
			TaxonomyCategory... taxonomyCategories)
		throws Exception {

		JSONAssert.assertEquals(
			JSONUtil.toJSONArray(
				taxonomyCategories,
				taxonomyCategory -> _toTaxonomyCategoryBriefJSONObject(
					jsonObject.getLong("scopeId"), taxonomyCategory,
					withEmbeddedTaxonomyCategory)
			).toString(),
			String.valueOf(jsonObject.getJSONArray("taxonomyCategoryBriefs")),
			JSONCompareMode.NON_EXTENSIBLE);
	}

	private Map<String, Integer> _getAssetCounts(long assetEntryId) {
		Map<String, Integer> assetCounts = new HashMap<>();

		for (AssetTag assetTag :
				AssetTagLocalServiceUtil.getAssetEntryAssetTags(assetEntryId)) {

			assetCounts.put(assetTag.getName(), assetTag.getAssetCount());
		}

		return assetCounts;
	}

	private List<String> _getAssetTagSQLs(
			ObjectDefinition objectDefinition, int pageSize)
		throws Exception {

		List<String> assetTagSQLs = new ArrayList<>();

		CacheRegistryUtil.clear();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"org.hibernate.SQL", LoggerTestUtil.DEBUG)) {

			HTTPTestUtil.invokeToJSONObject(
				null,
				objectDefinition.getRESTContextPath() + "?pageSize=" + pageSize,
				Http.Method.GET);

			for (LogEntry logEntry : logCapture.getLogEntries()) {
				String message = logEntry.getMessage();

				if (!message.contains("from AssetTag ")) {
					continue;
				}

				assetTagSQLs.add(message);
			}
		}

		return assetTagSQLs;
	}

	private TaxonomyCategory _postTaxonomyCategoryTaxonomyCategory(
			TaxonomyCategory parentTaxonomyCategory)
		throws Exception {

		return taxonomyCategoryResource.postTaxonomyCategoryTaxonomyCategory(
			parentTaxonomyCategory.getId(),
			randomTaxonomyCategory(
				parentTaxonomyCategory.getSiteId(),
				parentTaxonomyCategory.getTaxonomyVocabularyId()));
	}

	private void _testGetObjectEntryWithTaxonomyCategories(
			long groupId, ObjectDefinition objectDefinition,
			boolean withEmbeddedTaxonomyCategory,
			TaxonomyCategory... taxonomyCategories)
		throws Exception {

		JSONObject jsonObject = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
			).put(
				"taxonomyCategoryIds",
				JSONUtil.toJSONArray(
					taxonomyCategories, TaxonomyCategory::getId)
			).toString(),
			getEndpoint(objectDefinition, groupId), Http.Method.POST);

		String endpoint =
			objectDefinition.getRESTContextPath() + StringPool.SLASH +
				jsonObject.getString("id");

		if (withEmbeddedTaxonomyCategory) {
			endpoint += "?nestedFields=embeddedTaxonomyCategory";
		}

		jsonObject = HTTPTestUtil.invokeToJSONObject(
			null, endpoint, Http.Method.GET);

		_assertTaxonomyCategoryBriefs(
			jsonObject, withEmbeddedTaxonomyCategory, taxonomyCategories);
	}

	private void _testPostObjectEntryWithCrossSiteTaxonomyCategories()
		throws Exception {

		// Can add a taxonomy category from a connected depot entry

		DepotEntry depotEntry = depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(),
			DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());

		DepotEntryGroupRel depotEntryGroupRel =
			_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
				depotEntry.getDepotEntryId(), testGroupId);

		AssetVocabulary depotAssetVocabulary =
			assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), depotEntry.getGroupId(),
				RandomTestUtil.randomString(), new ServiceContext());

		TaxonomyCategory depotTaxonomyCategory =
			postTaxonomyVocabularyTaxonomyCategory(
				depotEntry.getGroupId(),
				depotAssetVocabulary.getVocabularyId());

		Assert.assertNotNull(
			HTTPTestUtil.invokeToJSONObject(
				JSONUtil.put(
					OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
				).put(
					"taxonomyCategoryIds",
					JSONUtil.putAll(depotTaxonomyCategory.getId())
				).toString(),
				getEndpoint(getSiteScopedObjectDefinition1(), testGroupId),
				Http.Method.POST
			).get(
				"id"
			));

		_depotEntryGroupRelLocalService.deleteDepotEntryGroupRel(
			depotEntryGroupRel.getDepotEntryGroupRelId());

		// Can add a taxonomy category from a parent site

		AssetVocabulary siteAssetVocabulary =
			assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), group.getGroupId(),
				RandomTestUtil.randomString(
					UniqueStringRandomizerBumper.INSTANCE),
				new ServiceContext());

		TaxonomyCategory siteTaxonomyCategory =
			postTaxonomyVocabularyTaxonomyCategory(
				group.getGroupId(), siteAssetVocabulary.getVocabularyId());

		Group childGroup = GroupTestUtil.addGroup(group.getGroupId());

		Assert.assertNotNull(
			HTTPTestUtil.invokeToJSONObject(
				JSONUtil.put(
					OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
				).put(
					"taxonomyCategoryIds",
					JSONUtil.putAll(siteTaxonomyCategory.getId())
				).toString(),
				getEndpoint(
					getSiteScopedObjectDefinition1(), childGroup.getGroupId()),
				Http.Method.POST
			).get(
				"id"
			));

		groupLocalService.deleteGroup(childGroup);

		// Can add a taxonomy category from a space associated asset vocabulary

		AssetVocabulary sharedAssetVocabulary =
			assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), group.getGroupId(),
				RandomTestUtil.randomString(
					UniqueStringRandomizerBumper.INSTANCE),
				new ServiceContext());

		AssetVocabularyGroupRelLocalServiceUtil.addAssetVocabularyGroupRel(
			testGroupId, sharedAssetVocabulary.getVocabularyId(),
			DepotConstants.TYPE_SPACE);

		TaxonomyCategory sharedTaxonomyCategory =
			postTaxonomyVocabularyTaxonomyCategory(
				sharedAssetVocabulary.getGroupId(),
				sharedAssetVocabulary.getVocabularyId());

		Assert.assertNotNull(
			HTTPTestUtil.invokeToJSONObject(
				JSONUtil.put(
					OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
				).put(
					"taxonomyCategoryBriefs",
					JSONUtil.putAll(
						JSONUtil.put(
							"parentTaxonomyVocabulary",
							JSONUtil.put(
								"externalReferenceCode",
								sharedAssetVocabulary.
									getExternalReferenceCode())
						).put(
							"scope",
							JSONUtil.put(
								"externalReferenceCode",
								group.getExternalReferenceCode()
							).put(
								"type", "Site"
							)
						).put(
							"taxonomyCategoryExternalReferenceCode",
							sharedTaxonomyCategory.getExternalReferenceCode()
						))
				).toString(),
				getEndpoint(getSiteScopedObjectDefinition1(), testGroupId),
				Http.Method.POST
			).get(
				"id"
			));

		assetVocabularyLocalService.deleteVocabulary(sharedAssetVocabulary);

		// Can add a taxonomy category from a system asset vocabulary

		AssetVocabularySettingsHelper assetVocabularySettingsHelper =
			new AssetVocabularySettingsHelper();

		assetVocabularySettingsHelper.setSystem(true);

		AssetVocabulary systemAssetVocabulary =
			assetVocabularyLocalService.addVocabulary(
				null, TestPropsValues.getUserId(), group.getGroupId(),
				RandomTestUtil.randomString(
					UniqueStringRandomizerBumper.INSTANCE),
				null,
				HashMapBuilder.put(
					LocaleUtil.getSiteDefault(), RandomTestUtil.randomString()
				).build(),
				null, assetVocabularySettingsHelper.toString(),
				AssetVocabularyConstants.VISIBILITY_TYPE_PUBLIC,
				new ServiceContext());

		AssetVocabularyGroupRelLocalServiceUtil.addAssetVocabularyGroupRel(
			GroupConstants.ANY_PARENT_GROUP_ID,
			systemAssetVocabulary.getVocabularyId(), DepotConstants.TYPE_SPACE);

		TaxonomyCategory systemTaxonomyCategory =
			postTaxonomyVocabularyTaxonomyCategory(
				systemAssetVocabulary.getGroupId(),
				systemAssetVocabulary.getVocabularyId());

		Assert.assertNotNull(
			HTTPTestUtil.invokeToJSONObject(
				JSONUtil.put(
					OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
				).put(
					"taxonomyCategoryBriefs",
					JSONUtil.putAll(
						JSONUtil.put(
							"scope",
							JSONUtil.put(
								"externalReferenceCode",
								group.getExternalReferenceCode()
							).put(
								"type", "Site"
							)
						).put(
							"taxonomyCategoryExternalReferenceCode",
							systemTaxonomyCategory.getExternalReferenceCode()
						))
				).toString(),
				getEndpoint(getSiteScopedObjectDefinition1(), testGroupId),
				Http.Method.POST
			).get(
				"id"
			));

		boolean deleteInProcess = GroupThreadLocal.isDeleteInProcess();

		try {
			GroupThreadLocal.setDeleteInProcess(true);

			assetVocabularyLocalService.deleteVocabulary(systemAssetVocabulary);
		}
		finally {
			GroupThreadLocal.setDeleteInProcess(deleteInProcess);
		}

		// Can add a taxonomy category from an all spaces asset vocabulary

		AssetVocabulary allSpacesAssetVocabulary =
			assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), group.getGroupId(),
				RandomTestUtil.randomString(
					UniqueStringRandomizerBumper.INSTANCE),
				new ServiceContext());

		AssetVocabularyGroupRelLocalServiceUtil.addAssetVocabularyGroupRel(
			GroupConstants.ANY_PARENT_GROUP_ID,
			allSpacesAssetVocabulary.getVocabularyId(),
			DepotConstants.TYPE_SPACE);

		TaxonomyCategory allSpacesTaxonomyCategory =
			postTaxonomyVocabularyTaxonomyCategory(
				allSpacesAssetVocabulary.getGroupId(),
				allSpacesAssetVocabulary.getVocabularyId());

		Assert.assertNotNull(
			HTTPTestUtil.invokeToJSONObject(
				JSONUtil.put(
					OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
				).put(
					"taxonomyCategoryIds",
					JSONUtil.putAll(allSpacesTaxonomyCategory.getId())
				).toString(),
				getEndpoint(getSiteScopedObjectDefinition1(), testGroupId),
				Http.Method.POST
			).get(
				"id"
			));

		assetVocabularyLocalService.deleteVocabulary(allSpacesAssetVocabulary);

		// Cannot add a taxonomy category from an irrelevant asset vocabulary

		AssetVocabulary irrelevantAssetVocabulary =
			assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), group.getGroupId(),
				RandomTestUtil.randomString(
					UniqueStringRandomizerBumper.INSTANCE),
				new ServiceContext());

		TaxonomyCategory irrelevantTaxonomyCategory =
			postTaxonomyVocabularyTaxonomyCategory(
				irrelevantAssetVocabulary.getGroupId(),
				irrelevantAssetVocabulary.getVocabularyId());

		Assert.assertEquals(
			400,
			HTTPTestUtil.invokeToHttpCode(
				JSONUtil.put(
					OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
				).put(
					"taxonomyCategoryBriefs",
					JSONUtil.putAll(
						JSONUtil.put(
							"scope",
							JSONUtil.put(
								"externalReferenceCode",
								group.getExternalReferenceCode()
							).put(
								"type", "Site"
							)
						).put(
							"taxonomyCategoryExternalReferenceCode",
							irrelevantTaxonomyCategory.
								getExternalReferenceCode()
						))
				).toString(),
				getEndpoint(getSiteScopedObjectDefinition1(), testGroupId),
				Http.Method.POST));

		assetVocabularyLocalService.deleteVocabulary(irrelevantAssetVocabulary);

		// Cannot add a taxonomy category from an irrelevant site

		Assert.assertEquals(
			400,
			HTTPTestUtil.invokeToHttpCode(
				JSONUtil.put(
					OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
				).put(
					"taxonomyCategoryIds",
					JSONUtil.putAll(siteTaxonomyCategory.getId())
				).toString(),
				getEndpoint(getSiteScopedObjectDefinition1(), testGroupId),
				Http.Method.POST));

		// Cannot add a taxonomy category to a company scoped entry

		ObjectDefinition objectDefinition = getObjectDefinition1();

		Assert.assertEquals(
			400,
			HTTPTestUtil.invokeToHttpCode(
				JSONUtil.put(
					OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
				).put(
					"taxonomyCategoryIds",
					JSONUtil.putAll(siteTaxonomyCategory.getId())
				).toString(),
				objectDefinition.getRESTContextPath(), Http.Method.POST));

		// Cannot add a taxonomy category via UPSERT

		Assert.assertEquals(
			400,
			HTTPTestUtil.invokeToHttpCode(
				JSONUtil.put(
					OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
				).put(
					"taxonomyCategoryIds",
					JSONUtil.putAll(siteTaxonomyCategory.getId())
				).toString(),
				StringBundler.concat(
					getEndpoint(getSiteScopedObjectDefinition1(), testGroupId),
					"/by-external-reference-code/",
					RandomTestUtil.randomString()),
				Http.Method.PUT));

		// No empty taxonomy category is created

		String externalReferenceCode = RandomTestUtil.randomString(
			UniqueStringRandomizerBumper.INSTANCE);

		Assert.assertNull(
			AssetCategoryLocalServiceUtil.
				fetchAssetCategoryByExternalReferenceCode(
					externalReferenceCode, group.getGroupId()));

		Assert.assertEquals(
			400,
			HTTPTestUtil.invokeToHttpCode(
				JSONUtil.put(
					OBJECT_FIELD_NAME_1, RandomTestUtil.randomString()
				).put(
					"taxonomyCategoryBriefs",
					JSONUtil.putAll(
						JSONUtil.put(
							"scope",
							JSONUtil.put(
								"externalReferenceCode",
								group.getExternalReferenceCode()
							).put(
								"type", "Site"
							)
						).put(
							"taxonomyCategoryExternalReferenceCode",
							externalReferenceCode
						))
				).toString(),
				getEndpoint(getSiteScopedObjectDefinition1(), testGroupId),
				Http.Method.POST));

		Assert.assertNull(
			AssetCategoryLocalServiceUtil.
				fetchAssetCategoryByExternalReferenceCode(
					externalReferenceCode, group.getGroupId()));

		assetVocabularyLocalService.deleteVocabulary(depotAssetVocabulary);
		assetVocabularyLocalService.deleteVocabulary(siteAssetVocabulary);
	}

	private JSONObject _toEmbeddedTaxonomyCategoryJSONObject(
			TaxonomyCategory taxonomyCategory)
		throws Exception {

		TaxonomyCategory embeddedTaxonomyCategory = taxonomyCategory.clone();

		String href = StringBundler.concat(
			"http://localhost:", PortalUtil.getPortalServerPort(false),
			"/o/headless-admin-taxonomy/v1.0/taxonomy-categories/",
			taxonomyCategory.getId());

		embeddedTaxonomyCategory.setActions(
			HashMapBuilder.<String, Map<String, String>>put(
				"add-category",
				HashMapBuilder.put(
					"href", href + "/taxonomy-categories"
				).put(
					"method", "POST"
				).build()
			).put(
				"delete",
				HashMapBuilder.put(
					"href", href
				).put(
					"method", "DELETE"
				).build()
			).put(
				"get",
				HashMapBuilder.put(
					"href", href
				).put(
					"method", "GET"
				).build()
			).put(
				"replace",
				HashMapBuilder.put(
					"href", href
				).put(
					"method", "PUT"
				).build()
			).put(
				"update",
				HashMapBuilder.put(
					"href", href
				).put(
					"method", "PATCH"
				).build()
			).build());

		return JSONFactoryUtil.createJSONObject(
			embeddedTaxonomyCategory.toString());
	}

	private JSONObject _toTaxonomyCategoryBriefJSONObject(
			long groupId, TaxonomyCategory taxonomyCategory,
			boolean withEmbeddedTaxonomyCategory)
		throws Exception {

		JSONObject jsonObject = JSONUtil.put(
			"parentTaxonomyCategory",
			() -> {
				ParentTaxonomyCategory parentTaxonomyCategory =
					taxonomyCategory.getParentTaxonomyCategory();

				if (parentTaxonomyCategory == null) {
					return null;
				}

				return JSONUtil.put(
					"externalReferenceCode",
					parentTaxonomyCategory.getExternalReferenceCode());
			}
		).put(
			"parentTaxonomyVocabulary",
			() -> {
				ParentTaxonomyVocabulary parentTaxonomyVocabulary =
					taxonomyCategory.getParentTaxonomyVocabulary();

				return JSONUtil.put(
					"externalReferenceCode",
					parentTaxonomyVocabulary.getExternalReferenceCode());
			}
		).put(
			"scope",
			() -> {
				if (groupId == taxonomyCategory.getSiteId()) {
					return null;
				}

				Scope scope = Scope.of(
					taxonomyCategory.getSiteId(), LocaleUtil.getDefault());

				return JSONUtil.put(
					"externalReferenceCode", scope.getExternalReferenceCode()
				).put(
					"type", scope.getTypeAsString()
				);
			}
		).put(
			"taxonomyCategoryExternalReferenceCode",
			taxonomyCategory.getExternalReferenceCode()
		).put(
			"taxonomyCategoryId", Long.valueOf(taxonomyCategory.getId())
		).put(
			"taxonomyCategoryName", taxonomyCategory.getName()
		);

		if (!withEmbeddedTaxonomyCategory) {
			return jsonObject;
		}

		return jsonObject.put(
			"embeddedTaxonomyCategory",
			_toEmbeddedTaxonomyCategoryJSONObject(taxonomyCategory));
	}

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

}