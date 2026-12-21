/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.rest.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetTag;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetTagLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.model.JournalFolder;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.service.JournalFolderLocalService;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.rest.dto.v1_0.ObjectEntry;
import com.liferay.object.rest.manager.v1_0.ObjectEntryManager;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.test.util.ObjectRelationshipTestUtil;
import com.liferay.petra.function.UnsafeTriConsumer;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.Indexer;
import com.liferay.portal.kernel.search.IndexerRegistryUtil;
import com.liferay.portal.kernel.search.SearchEngine;
import com.liferay.portal.kernel.search.SearchEngineHelper;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.HTTPTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionary;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.search.rest.client.pagination.Page;
import com.liferay.portal.search.rest.dto.v1_0.FacetConfiguration;
import com.liferay.portal.search.rest.dto.v1_0.SearchRequestBody;
import com.liferay.portal.search.rest.dto.v1_0.SearchResult;
import com.liferay.portal.search.rest.pagination.SearchPage;
import com.liferay.portal.search.spi.model.index.contributor.ModelDocumentContributor;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;
import com.liferay.portal.vulcan.dto.converter.DTOConverterRegistry;
import com.liferay.portal.vulcan.dto.converter.DefaultDTOConverterContext;
import com.liferay.portal.vulcan.pagination.Pagination;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.io.Serializable;

import java.net.URLEncoder;

import java.nio.charset.StandardCharsets;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.apache.commons.lang3.time.DateFormatUtils;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

/**
 * @author Petteri Karttunen
 * @author Almir Ferreira
 * @author Javier Moral
 */
@RunWith(Arquillian.class)
public class SearchResultResourceTest extends BaseSearchResultResourceTestCase {

	@ClassRule
	@Rule
	public static final PermissionCheckerMethodTestRule
		permissionCheckerMethodTestRule =
			PermissionCheckerMethodTestRule.INSTANCE;

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_locale = LocaleUtil.getSiteDefault();

		_ddmStructure = _addJournalArticleDDMStructure(_locale);

		_searchEngine = _searchEngineHelper.getSearchEngine();

		_user = TestPropsValues.getUser();

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			testGroup, _user.getUserId());

		_assetCategory = _addAssetCategory(_serviceContext, _user);
		_assetTag = _addAssetTag(_serviceContext, _user);

		_journalArticle = _addJournalArticle(
			_assetCategory, _assetTag, _serviceContext, _user);
	}

	@Override
	@Test
	@TestInfo({"LPD-105550", "LPD-117944"})
	public void testGetSearchPage() throws Exception {
		String scope = String.valueOf(testGroup.getGroupId());

		Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult> page =
			searchResultResource.getSearchPage(
				null, true, null, scope, null, null,
				com.liferay.portal.search.rest.client.pagination.Pagination.of(
					1, 10),
				null);

		long totalCount = page.getTotalCount();

		com.liferay.portal.search.rest.client.dto.v1_0.SearchResult
			searchResult1 = testGetSearchPage_addSearchResult(
				randomSearchResult());

		com.liferay.portal.search.rest.client.dto.v1_0.SearchResult
			searchResult2 = testGetSearchPage_addSearchResult(
				randomSearchResult());

		page = searchResultResource.getSearchPage(
			null, true, null, scope, null, null,
			com.liferay.portal.search.rest.client.pagination.Pagination.of(
				1, 10),
			null);

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(
			searchResult1,
			(List<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>)
				page.getItems());
		assertContains(
			searchResult2,
			(List<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>)
				page.getItems());
		assertValid(page, testGetSearchPage_getExpectedActions());

		LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
			testGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
			WorkflowConstants.STATUS_APPROVED);
		LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
			testGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
			WorkflowConstants.STATUS_APPROVED);

		_testGetSearchPageDueDate();
		_testGetSearchPageSLABreached();
		_testGetSearchPageType();
		_testGetSearchPageTypeFilter();
		_testGetSearchPageTypeNotIndexed();
	}

	@Override
	@Test
	public void testGetSearchPageWithFilterDateTimeEquals() throws Exception {
		List<EntityField> entityFields = getEntityFields(
			EntityField.Type.DATE_TIME);

		if (entityFields.isEmpty()) {
			return;
		}

		com.liferay.portal.search.rest.client.dto.v1_0.SearchResult
			searchResult1 = randomSearchResult();

		searchResult1 = testGetSearchPage_addSearchResult(searchResult1);

		for (EntityField entityField : entityFields) {
			Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				page = searchResultResource.getSearchPage(
					null, null, null, String.valueOf(testGroup.getGroupId()),
					searchResult1.getTitle(),
					getFilterString(entityField, "between", searchResult1),
					com.liferay.portal.search.rest.client.pagination.Pagination.
						of(1, 2),
					null);

			assertEquals(
				Collections.singletonList(searchResult1),
				(List
					<com.liferay.portal.search.rest.client.dto.v1_0.
						SearchResult>)page.getItems());
		}
	}

	@Override
	@Test
	public void testGetSearchPageWithPagination() throws Exception {
		Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
			searchResultPage = searchResultResource.getSearchPage(
				null, true, null, null, null, null, null, null);

		int totalCount = GetterUtil.getInteger(
			searchResultPage.getTotalCount());

		com.liferay.portal.search.rest.client.dto.v1_0.SearchResult
			searchResult1 = testGetSearchPage_addSearchResult(
				randomSearchResult());

		com.liferay.portal.search.rest.client.dto.v1_0.SearchResult
			searchResult2 = testGetSearchPage_addSearchResult(
				randomSearchResult());

		com.liferay.portal.search.rest.client.dto.v1_0.SearchResult
			searchResult3 = testGetSearchPage_addSearchResult(
				randomSearchResult());

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				page1 = searchResultResource.getSearchPage(
					null, true, null, null, null, null,
					com.liferay.portal.search.rest.client.pagination.Pagination.
						of(
							(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
							pageSizeLimit),
					null);

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				searchResult1,
				(List
					<com.liferay.portal.search.rest.client.dto.v1_0.
						SearchResult>)page1.getItems());

			Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				page2 = searchResultResource.getSearchPage(
					null, true, null, null, null, null,
					com.liferay.portal.search.rest.client.pagination.Pagination.
						of(
							(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
							pageSizeLimit),
					null);

			assertContains(
				searchResult2,
				(List
					<com.liferay.portal.search.rest.client.dto.v1_0.
						SearchResult>)page2.getItems());

			Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				page3 = searchResultResource.getSearchPage(
					null, true, null, null, null, null,
					com.liferay.portal.search.rest.client.pagination.Pagination.
						of(
							(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
							pageSizeLimit),
					null);

			assertContains(
				searchResult3,
				(List
					<com.liferay.portal.search.rest.client.dto.v1_0.
						SearchResult>)page3.getItems());
		}
		else {
			Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				page1 = searchResultResource.getSearchPage(
					null, true, null, null, null, null,
					com.liferay.portal.search.rest.client.pagination.Pagination.
						of(1, totalCount + 2),
					null);

			List<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				searchResults1 =
					(List
						<com.liferay.portal.search.rest.client.dto.v1_0.
							SearchResult>)page1.getItems();

			Assert.assertEquals(
				searchResults1.toString(), totalCount + 2,
				searchResults1.size());

			Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				page2 = searchResultResource.getSearchPage(
					null, true, null, null, null, null,
					com.liferay.portal.search.rest.client.pagination.Pagination.
						of(2, totalCount + 2),
					null);

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				searchResults2 =
					(List
						<com.liferay.portal.search.rest.client.dto.v1_0.
							SearchResult>)page2.getItems();

			Assert.assertEquals(
				searchResults2.toString(), 1, searchResults2.size());

			Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				page3 = searchResultResource.getSearchPage(
					null, true, null, null, null, null,
					com.liferay.portal.search.rest.client.pagination.Pagination.
						of(1, (int)totalCount + 3),
					null);

			assertContains(
				searchResult1,
				(List
					<com.liferay.portal.search.rest.client.dto.v1_0.
						SearchResult>)page3.getItems());
			assertContains(
				searchResult2,
				(List
					<com.liferay.portal.search.rest.client.dto.v1_0.
						SearchResult>)page3.getItems());
			assertContains(
				searchResult3,
				(List
					<com.liferay.portal.search.rest.client.dto.v1_0.
						SearchResult>)page3.getItems());
		}
	}

	@Override
	@Test
	public void testGetSearchPageWithSortInteger() throws Exception {
	}

	@Override
	@Test
	@TestInfo("LPD-57341")
	public void testPostSearchPage() throws Exception {
		_testPostSearchPageAggregationNameAsFacetName();
		_testPostSearchPageWithCategoryTreeFacetConfiguration();
		_testPostSearchPageWithCustomFacetConfiguration();
		_testPostSearchPageWithDateRangeFacetConfiguration();
		_testPostSearchPageWithEmbeddedNestedFields();
		_testPostSearchPageWithEmptyScope();
		_testPostSearchPageWithFaultyScope();
		_testPostSearchPageWithFilter();
		_testPostSearchPageWithFolderFacetConfiguration();
		_testPostSearchPageWithGroupERCAndGroupIdScope();
		_testPostSearchPageWithGroupERCScope();
		_testPostSearchPageWithGroupIdScope();
		_testPostSearchPageWithLocalizedTextObjectField();
		_testPostSearchPageWithKeywords();
		_testPostSearchPageWithMultipleGroupIdsScope();
		_testPostSearchPageWithNestedFacetConfiguration();
		_testPostSearchPageWithSiteFacetConfiguration();
		_testPostSearchPageWithStatusFilter();
		_testPostSearchPageWithTagFacetConfiguration();
		_testPostSearchPageWithTypeFacetConfiguration();
		_testPostSearchPageWithUserFacetConfiguration();
		_testPostSearchPageZeroResults();
	}

	@Test
	public void testSearchEndpointRedirect() throws Exception {
		_baseURI = "portal-search-rest";

		testPostSearchPage();
	}

	@Override
	protected String[] getIgnoredEntityFieldNames() {
		return _IGNORED_ENTITY_FIELD_NAMES;
	}

	@Override
	protected com.liferay.portal.search.rest.client.dto.v1_0.SearchResult
			testGetSearchPage_addSearchResult(
				com.liferay.portal.search.rest.client.dto.v1_0.SearchResult
					searchResult)
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			testGroup.getGroupId(), searchResult.getTitle(),
			searchResult.getDescription());

		searchResult.setDateCreated(journalArticle.getCreateDate());
		searchResult.setDateModified(journalArticle.getModifiedDate());

		return searchResult;
	}

	@Override
	protected void testGetSearchPageWithFilter(
			String operator, EntityField.Type type)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		com.liferay.portal.search.rest.client.dto.v1_0.SearchResult
			searchResult1 = testGetSearchPage_addSearchResult(
				randomSearchResult());

		for (EntityField entityField : entityFields) {
			Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				page = searchResultResource.getSearchPage(
					null, true, null, null, null,
					getFilterString(entityField, operator, searchResult1),
					com.liferay.portal.search.rest.client.pagination.Pagination.
						of(1, 2),
					null);

			assertEquals(
				Collections.singletonList(searchResult1),
				(List
					<com.liferay.portal.search.rest.client.dto.v1_0.
						SearchResult>)page.getItems());
		}
	}

	@Override
	protected void testGetSearchPageWithSort(
			EntityField.Type type,
			UnsafeTriConsumer
				<EntityField,
				 com.liferay.portal.search.rest.client.dto.v1_0.SearchResult,
				 com.liferay.portal.search.rest.client.dto.v1_0.SearchResult,
				 Exception> unsafeTriConsumer)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		com.liferay.portal.search.rest.client.dto.v1_0.SearchResult
			searchResult1 = randomSearchResult();
		com.liferay.portal.search.rest.client.dto.v1_0.SearchResult
			searchResult2 = randomSearchResult();

		for (EntityField entityField : entityFields) {
			unsafeTriConsumer.accept(entityField, searchResult1, searchResult2);
		}

		searchResult1 = testGetSearchPage_addSearchResult(searchResult1);

		searchResult2 = testGetSearchPage_addSearchResult(searchResult2);

		Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult> page =
			searchResultResource.getSearchPage(
				null, true, null, null, null, null, null, null);

		for (EntityField entityField : entityFields) {
			Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				ascPage = searchResultResource.getSearchPage(
					null, true, null, null, null, null,
					com.liferay.portal.search.rest.client.pagination.Pagination.
						of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":asc");

			assertContains(
				searchResult1,
				(List
					<com.liferay.portal.search.rest.client.dto.v1_0.
						SearchResult>)ascPage.getItems());
			assertContains(
				searchResult2,
				(List
					<com.liferay.portal.search.rest.client.dto.v1_0.
						SearchResult>)ascPage.getItems());

			Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				descPage = searchResultResource.getSearchPage(
					null, true, null, null, null, null,
					com.liferay.portal.search.rest.client.pagination.Pagination.
						of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":desc");

			assertContains(
				searchResult2,
				(List
					<com.liferay.portal.search.rest.client.dto.v1_0.
						SearchResult>)descPage.getItems());
			assertContains(
				searchResult1,
				(List
					<com.liferay.portal.search.rest.client.dto.v1_0.
						SearchResult>)descPage.getItems());
		}
	}

	private AssetCategory _addAssetCategory(
			ServiceContext serviceContext, User user)
		throws Exception {

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.addDefaultVocabulary(
				testGroup.getGroupId());

		return _assetCategoryLocalService.addCategory(
			user.getUserId(), testGroup.getGroupId(), StringUtil.randomString(),
			assetVocabulary.getVocabularyId(), serviceContext);
	}

	private AssetTag _addAssetTag(ServiceContext serviceContext, User user)
		throws Exception {

		return _assetTagLocalService.addTag(
			null, user.getUserId(), testGroup.getGroupId(),
			StringUtil.randomString(), serviceContext);
	}

	private JournalArticle _addJournalArticle(
			AssetCategory assetCategory, AssetTag assetTag,
			ServiceContext serviceContext, User user)
		throws Exception {

		JournalFolder journalFolder = _journalFolderLocalService.addFolder(
			null, user.getUserId(), testGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			StringUtil.randomString(), StringPool.BLANK, serviceContext);

		return JournalTestUtil.addArticle(
			testGroup.getGroupId(), journalFolder.getFolderId(),
			ServiceContextTestUtil.getServiceContext(
				testGroup.getGroupId(), user.getUserId(),
				new long[] {assetCategory.getCategoryId()},
				new String[] {assetTag.getName()}));
	}

	private DDMStructure _addJournalArticleDDMStructure(Locale locale)
		throws Exception {

		Class<JournalArticle> clazz = JournalArticle.class;

		return DDMStructureTestUtil.addStructure(
			testGroup.getGroupId(), clazz.getName(),
			DDMStructureTestUtil.getSampleDDMForm(
				"name", "string", "keyword", true, "text",
				new Locale[] {locale}, locale),
			locale);
	}

	private void _addJournalArticleWithDDMStructure() throws Exception {
		_journalArticleLocalService.addArticle(
			null, _user.getUserId(), testGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			HashMapBuilder.put(
				_locale, StringUtil.randomString()
			).build(),
			HashMapBuilder.put(
				_locale, StringUtil.randomString()
			).build(),
			DDMStructureTestUtil.getSampleStructuredContent("test"),
			_ddmStructure.getStructureId(), null, _serviceContext);
	}

	private void _assertEmbeddedJSONObject(
		JSONObject expectedJSONObject, JSONObject jsonObject,
		LayoutPageTemplateEntry layoutPageTemplateEntry) {

		JSONAssert.assertEquals(
			expectedJSONObject.put(
				"key", layoutPageTemplateEntry.getLayoutPageTemplateEntryKey()
			).put(
				"name", layoutPageTemplateEntry.getName()
			).toString(),
			jsonObject.toString(), JSONCompareMode.LENIENT);
	}

	private SearchPage<SearchResult> _assertFacetConfiguration(
			boolean anyMatch, String entryClassNames,
			Map<String, Object> facetAttributes, String facetName,
			Object facetValues, String... expectedValues)
		throws Exception {

		SearchPage<SearchResult> searchPage =
			_postSearchPageWithFacetConfiguration(
				entryClassNames,
				new FacetConfiguration() {
					{
						attributes = facetAttributes;
						frequencyThreshold = 1;
						name = facetName;
						values = new Object[] {facetValues};
					}
				});

		Map<String, Object> searchFacets =
			(Map<String, Object>)searchPage.getSearchFacets();

		Assert.assertNotNull(searchFacets);

		Assert.assertTrue(searchFacets.containsKey(facetName));

		List<String> termValuesList = new ArrayList<>();

		JSONArray termJSONArray = (JSONArray)searchFacets.get(facetName);

		for (int i = 0; i < termJSONArray.length(); i++) {
			JSONObject termJSONObject = _jsonFactory.createJSONObject(
				termJSONArray.getString(i));

			Assert.assertTrue(termJSONObject.has("displayName"));
			Assert.assertTrue(termJSONObject.has("frequency"));
			Assert.assertTrue(termJSONObject.has("term"));

			termValuesList.add(termJSONObject.getString("term"));
		}

		String[] termValues = termValuesList.toArray(new String[0]);

		Arrays.sort(expectedValues);
		Arrays.sort(termValues);

		if (anyMatch) {
			Assert.assertFalse(
				Collections.disjoint(
					Arrays.asList(expectedValues), Arrays.asList(termValues)));
		}
		else {
			Assert.assertArrayEquals(expectedValues, termValues);
		}

		return searchPage;
	}

	private void _assertSearchResultTitles(
		SearchPage<SearchResult> searchPage, String... expectedValues) {

		List<SearchResult> searchResults = ListUtil.fromCollection(
			searchPage.getItems());

		List<String> titles = new ArrayList<>();

		for (SearchResult searchResult : searchResults) {
			titles.add(searchResult.getTitle());
		}

		Arrays.sort(expectedValues);

		Collections.sort(titles);

		Assert.assertEquals(
			Arrays.toString(expectedValues), String.valueOf(titles));
	}

	private String _getEndpoint(Map<String, String> parameters)
		throws Exception {

		StringBundler sb = new StringBundler((parameters.size() * 4) + 2);

		sb.append(_baseURI);
		sb.append("/v1.0/search?");

		for (Map.Entry<String, String> entry : parameters.entrySet()) {
			sb.append("&");
			sb.append(entry.getKey());
			sb.append("=");
			sb.append(
				URLEncoder.encode(
					GetterUtil.getString(entry.getValue()),
					StandardCharsets.UTF_8));
		}

		return sb.toString();
	}

	private Map<String, JSONArray> _getSearchFacets(JSONObject jsonObject) {
		JSONObject searchFacetsJSONObject = jsonObject.getJSONObject(
			"searchFacets");

		if (searchFacetsJSONObject == null) {
			return null;
		}

		Map<String, JSONArray> map = new HashMap<>();

		Iterator<String> iterator = searchFacetsJSONObject.keys();

		while (iterator.hasNext()) {
			String key = iterator.next();

			map.put(key, searchFacetsJSONObject.getJSONArray(key));
		}

		return map;
	}

	private SearchPage<SearchResult> _postSearchPage(
			Map<String, String> parameters, SearchRequestBody searchRequestBody)
		throws Exception {

		return _toSearchPage(
			HTTPTestUtil.invokeToJSONObject(
				searchRequestBody.toString(), _getEndpoint(parameters),
				Http.Method.POST));
	}

	private SearchPage<SearchResult> _postSearchPageWithFacetConfiguration(
			String entryClassNames, FacetConfiguration facetConfiguration)
		throws Exception {

		SearchRequestBody searchRequestBody = new SearchRequestBody() {
			{
				attributes = HashMapBuilder.<String, Object>put(
					"search.empty.search", true
				).build();

				facetConfigurations = new FacetConfiguration[] {
					facetConfiguration
				};
			}
		};

		return _postSearchPage(
			HashMapBuilder.put(
				"entryClassNames", entryClassNames
			).put(
				"scope", String.valueOf(testGroup.getGroupId())
			).build(),
			searchRequestBody);
	}

	private void _testGetSearchPageDueDate() throws Exception {
		JournalArticle journalArticle1 = JournalTestUtil.addArticle(
			testGroup.getGroupId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString());
		JournalArticle journalArticle2 = JournalTestUtil.addArticle(
			testGroup.getGroupId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString());
		JournalArticle journalArticle3 = JournalTestUtil.addArticle(
			testGroup.getGroupId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString());

		long time = System.currentTimeMillis();

		Map<Long, Date> dueDates = HashMapBuilder.<Long, Date>put(
			journalArticle1.getResourcePrimKey(), new Date(time - Time.DAY)
		).put(
			journalArticle2.getResourcePrimKey(), new Date(time - Time.WEEK)
		).put(
			journalArticle3.getResourcePrimKey(), new Date(time - Time.HOUR)
		).build();

		Bundle bundle = FrameworkUtil.getBundle(SearchResultResourceTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		ServiceRegistration<ModelDocumentContributor<?>> serviceRegistration =
			bundleContext.registerService(
				(Class<ModelDocumentContributor<?>>)
					(Class<?>)ModelDocumentContributor.class,
				(ModelDocumentContributor<JournalArticle>)
					(document, journalArticle) -> document.addDateSortable(
						"dueDate",
						dueDates.get(journalArticle.getResourcePrimKey())),
				new HashMapDictionary<>(
					Collections.singletonMap(
						"indexer.class.name", JournalArticle.class.getName())));

		try {
			Indexer<JournalArticle> indexer =
				IndexerRegistryUtil.nullSafeGetIndexer(JournalArticle.class);

			indexer.reindex(journalArticle1);
			indexer.reindex(journalArticle2);
			indexer.reindex(journalArticle3);

			Date date = new Date(time);

			Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				page = searchResultResource.getSearchPage(
					null, true, JournalArticle.class.getName(),
					String.valueOf(testGroup.getGroupId()), null,
					"dueDate le " + date.toInstant(), null, "dueDate:asc");

			Assert.assertEquals(
				Arrays.asList(
					journalArticle2.getTitle(), journalArticle1.getTitle(),
					journalArticle3.getTitle()),
				TransformUtil.transform(
					page.getItems(), searchResult -> searchResult.getTitle()));

			page = searchResultResource.getSearchPage(
				null, true, JournalArticle.class.getName(),
				String.valueOf(testGroup.getGroupId()), null,
				"dueDate le " + date.toInstant(), null, "dueDate:desc");

			Assert.assertEquals(
				Arrays.asList(
					journalArticle3.getTitle(), journalArticle1.getTitle(),
					journalArticle2.getTitle()),
				TransformUtil.transform(
					page.getItems(), searchResult -> searchResult.getTitle()));
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	private void _testGetSearchPageSLABreached() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(SearchResultResourceTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		JournalArticle journalArticle1 = JournalTestUtil.addArticle(
			testGroup.getGroupId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString());
		JournalArticle journalArticle2 = JournalTestUtil.addArticle(
			testGroup.getGroupId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString());
		JournalArticle journalArticle3 = JournalTestUtil.addArticle(
			testGroup.getGroupId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString());

		long time = System.currentTimeMillis();

		Map<Long, Date> slaOverdueDates = HashMapBuilder.<Long, Date>put(
			journalArticle1.getResourcePrimKey(), new Date(time - Time.HOUR)
		).put(
			journalArticle2.getResourcePrimKey(), new Date(time - Time.DAY)
		).build();

		ServiceRegistration<ModelDocumentContributor<?>> serviceRegistration =
			bundleContext.registerService(
				(Class<ModelDocumentContributor<?>>)
					(Class<?>)ModelDocumentContributor.class,
				(ModelDocumentContributor<JournalArticle>)
					(document, journalArticle) -> {
						Date slaOverdueDate = slaOverdueDates.get(
							journalArticle.getResourcePrimKey());

						document.addKeyword(
							"slaBreached", slaOverdueDate != null);

						if (slaOverdueDate != null) {
							document.addDate("slaOverdueDate", slaOverdueDate);
						}
					},
				new HashMapDictionary<>(
					Collections.singletonMap(
						"indexer.class.name", JournalArticle.class.getName())));

		try {
			Indexer<JournalArticle> indexer =
				IndexerRegistryUtil.nullSafeGetIndexer(JournalArticle.class);

			indexer.reindex(journalArticle1);
			indexer.reindex(journalArticle2);
			indexer.reindex(journalArticle3);

			Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
				page = searchResultResource.getSearchPage(
					null, true, JournalArticle.class.getName(),
					String.valueOf(testGroup.getGroupId()), null,
					"slaBreached eq true", null, "slaOverdueDate:asc");

			Assert.assertEquals(
				Arrays.asList(
					journalArticle2.getTitle(), journalArticle1.getTitle()),
				TransformUtil.transform(
					page.getItems(), searchResult -> searchResult.getTitle()));

			page = searchResultResource.getSearchPage(
				null, true, JournalArticle.class.getName(),
				String.valueOf(testGroup.getGroupId()), null,
				"slaBreached eq false", null, null);

			List<String> titles = TransformUtil.transform(
				page.getItems(), searchResult -> searchResult.getTitle());

			Assert.assertFalse(titles.contains(journalArticle1.getTitle()));
			Assert.assertFalse(titles.contains(journalArticle2.getTitle()));
			Assert.assertTrue(titles.contains(journalArticle3.getTitle()));
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	private void _testGetSearchPageType() throws Exception {
		Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult> page =
			searchResultResource.getSearchPage(
				null, true, LayoutPageTemplateEntry.class.getName(),
				String.valueOf(testGroup.getGroupId()), null, null, null, null);

		List<String> types = TransformUtil.transform(
			page.getItems(), searchResult -> searchResult.getType());

		Assert.assertTrue(
			types.toString(),
			types.contains(
				String.valueOf(
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE)));
		Assert.assertTrue(
			types.toString(),
			types.contains(
				String.valueOf(
					LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT)));
		Assert.assertEquals(types.toString(), 2, types.size());
	}

	private void _testGetSearchPageTypeFilter() throws Exception {
		Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult> page =
			searchResultResource.getSearchPage(
				null, true, LayoutPageTemplateEntry.class.getName(),
				String.valueOf(testGroup.getGroupId()), null,
				"type eq '" +
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE + "'",
				null, null);

		List<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult>
			searchResults = ListUtil.fromCollection(page.getItems());

		com.liferay.portal.search.rest.client.dto.v1_0.SearchResult
			searchResult = searchResults.get(0);

		Assert.assertEquals(
			String.valueOf(LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE),
			searchResult.getType());

		Assert.assertEquals(searchResults.toString(), 1, searchResults.size());
	}

	private void _testGetSearchPageTypeNotIndexed() throws Exception {
		Page<com.liferay.portal.search.rest.client.dto.v1_0.SearchResult> page =
			searchResultResource.getSearchPage(
				null, true, JournalArticle.class.getName(),
				String.valueOf(testGroup.getGroupId()), null, null, null, null);

		Assert.assertNotEquals(0, page.getTotalCount());

		for (com.liferay.portal.search.rest.client.dto.v1_0.SearchResult
				searchResult : page.getItems()) {

			Assert.assertNull(searchResult.getType());
		}
	}

	private void _testPostSearchPageAggregationNameAsFacetName()
		throws Exception {

		String facetAggregationName = StringUtil.randomString();

		SearchPage<SearchResult> searchPage1 =
			_postSearchPageWithFacetConfiguration(
				null,
				new FacetConfiguration() {
					{
						aggregationName = facetAggregationName;
						name = "tag";
					}
				});

		Map<String, Object> map1 =
			(Map<String, Object>)searchPage1.getSearchFacets();

		Assert.assertTrue(map1.containsKey(facetAggregationName));

		SearchPage<SearchResult> searchPage2 =
			_postSearchPageWithFacetConfiguration(
				null,
				new FacetConfiguration() {
					{
						name = "tag";
					}
				});

		Map<String, Object> map2 =
			(Map<String, Object>)searchPage2.getSearchFacets();

		Assert.assertTrue(map2.containsKey("tag"));
	}

	private void _testPostSearchPageWithCategoryTreeFacetConfiguration()
		throws Exception {

		_assertFacetConfiguration(
			false, null,
			HashMapBuilder.<String, Object>put(
				"mode", "tree"
			).put(
				"vocabularyIds",
				new String[] {String.valueOf(_assetCategory.getVocabularyId())}
			).build(),
			"category", _assetCategory.getCategoryId(),
			String.valueOf(_assetCategory.getCategoryId()));
	}

	private void _testPostSearchPageWithCustomFacetConfiguration()
		throws Exception {

		_assertFacetConfiguration(
			false, null,
			HashMapBuilder.<String, Object>put(
				"field", Field.COMPANY_ID
			).build(),
			"custom", testCompany.getCompanyId(),
			String.valueOf(testCompany.getCompanyId()));
	}

	private void _testPostSearchPageWithDateRangeFacetConfiguration()
		throws Exception {

		LocalDateTime startOfDayLocalDateTime = LocalDateTime.of(
			LocalDate.now(), LocalTime.MIN);

		JSONArray rangesJSONArray = _jsonFactory.createJSONArray();

		String range = StringBundler.concat(
			StringPool.OPEN_BRACKET,
			DateFormatUtils.format(
				Date.from(
					startOfDayLocalDateTime.toInstant(ZoneOffset.ofHours(0))),
				"yyyyMMddHHmmss"),
			" TO ", DateFormatUtils.format(new Date(), "yyyyMMddHHmmss"),
			StringPool.CLOSE_BRACKET);

		rangesJSONArray.put(
			JSONUtil.put(
				"label", range
			).put(
				"range", range
			));

		SearchPage<SearchResult> searchPage = _assertFacetConfiguration(
			false, null,
			HashMapBuilder.<String, Object>put(
				"field", "modified"
			).put(
				"format", "yyyyMMddHHmmss"
			).put(
				"ranges", rangesJSONArray
			).build(),
			"date-range", range, range);

		Map<String, Object> searchFacets =
			(Map<String, Object>)searchPage.getSearchFacets();

		JSONArray termJSONArray = (JSONArray)searchFacets.get("date-range");

		Assert.assertEquals(
			range,
			_jsonFactory.createJSONObject(
				termJSONArray.getString(0)
			).getString(
				"displayName"
			));
	}

	private void _testPostSearchPageWithEmbeddedNestedFields()
		throws Exception {

		if (Objects.equals(_searchEngine.getVendor(), "Solr")) {
			return;
		}

		_testPostSearchPageWithEmbeddedNestedFieldsInLayout();
		_testPostSearchPageWithEmbeddedNestedFieldsInLayoutPageTemplateEntry();
		_testPostSearchPageWithEmbeddedNestedFieldsInObjectEntry();
	}

	private void _testPostSearchPageWithEmbeddedNestedFieldsInLayout()
		throws Exception {

		SearchPage<SearchResult> searchPage = _postSearchPage(
			HashMapBuilder.put(
				"entryClassNames", Layout.class.getName()
			).put(
				"nestedFields", "embedded"
			).put(
				"search", "home"
			).build(),
			new SearchRequestBody());

		Collection<SearchResult> searchResults = searchPage.getItems();

		Assert.assertFalse(searchResults.isEmpty());

		for (SearchResult searchResult : searchResults) {
			JSONObject searchResultJSONObject = _jsonFactory.createJSONObject(
				String.valueOf(searchResult));

			Assert.assertNotNull(
				JSONUtil.getValue(
					searchResultJSONObject, "JSONObject/embedded"));
		}
	}

	private void _testPostSearchPageWithEmbeddedNestedFieldsInLayoutPageTemplateEntry()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry1 =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				testGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.BASIC,
				WorkflowConstants.STATUS_APPROVED);
		LayoutPageTemplateEntry layoutPageTemplateEntry2 =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				testGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
				WorkflowConstants.STATUS_APPROVED);
		LayoutPageTemplateEntry layoutPageTemplateEntry3 =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				testGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);
		LayoutPageTemplateEntry layoutPageTemplateEntry4 =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				testGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE,
				WorkflowConstants.STATUS_APPROVED);

		SearchPage<SearchResult> searchPage = null;

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					true, "LPD-35443")) {

			searchPage = _postSearchPage(
				HashMapBuilder.put(
					"entryClassNames", LayoutPageTemplateEntry.class.getName()
				).put(
					"nestedFields", "embedded"
				).put(
					"scope", String.valueOf(testGroup.getGroupId())
				).build(),
				new SearchRequestBody() {
					{
						attributes = HashMapBuilder.<String, Object>put(
							"search.empty.search", true
						).build();
					}
				});
		}

		Map<String, JSONObject> embeddedJSONObjects = JSONUtil.toJSONObjectMap(
			JSONUtil.toJSONArray(
				searchPage.getItems(),
				searchResult -> JSONUtil.getValueAsJSONObject(
					_jsonFactory.createJSONObject(String.valueOf(searchResult)),
					"JSONObject/embedded")),
			"key");

		_assertEmbeddedJSONObject(
			JSONUtil.put("type", "ContentPageTemplate"),
			embeddedJSONObjects.get(
				layoutPageTemplateEntry1.getLayoutPageTemplateEntryKey()),
			layoutPageTemplateEntry1);
		_assertEmbeddedJSONObject(
			JSONUtil.put(
				"displayPageTemplateSettings", _jsonFactory.createJSONObject()),
			embeddedJSONObjects.get(
				layoutPageTemplateEntry2.getLayoutPageTemplateEntryKey()),
			layoutPageTemplateEntry2);
		_assertEmbeddedJSONObject(
			JSONUtil.put(
				"keywords", _jsonFactory.createJSONArray()
			).put(
				"markedAsDefault", false
			),
			embeddedJSONObjects.get(
				layoutPageTemplateEntry3.getLayoutPageTemplateEntryKey()),
			layoutPageTemplateEntry3);
		_assertEmbeddedJSONObject(
			JSONUtil.put("type", "WidgetPageTemplate"),
			embeddedJSONObjects.get(
				layoutPageTemplateEntry4.getLayoutPageTemplateEntryKey()),
			layoutPageTemplateEntry4);

		Assert.assertEquals(
			embeddedJSONObjects.toString(), 4, embeddedJSONObjects.size());
	}

	private void _testPostSearchPageWithEmbeddedNestedFieldsInObjectEntry()
		throws Exception {

		DTOConverterContext dtoConverterContext =
			new DefaultDTOConverterContext(
				false, Collections.emptyMap(), _dtoConverterRegistry, null,
				LocaleUtil.getDefault(), null, TestPropsValues.getUser());

		ObjectDefinition objectDefinition1 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).indexed(
						true
					).indexedAsKeyword(
						true
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"testField1"
					).build()));

		ObjectDefinition objectDefinition2 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).indexed(
						true
					).indexedAsKeyword(
						true
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"testField2"
					).build()));

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, objectDefinition1,
				objectDefinition2);

		String searchValue = RandomTestUtil.randomString();

		ObjectEntry objectEntry1 = _objectEntryManager.addObjectEntry(
			dtoConverterContext, objectDefinition1,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"testField1", searchValue
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		String relatedValue = RandomTestUtil.randomString();

		ObjectEntry objectEntry2 = _objectEntryManager.addObjectEntry(
			dtoConverterContext, objectDefinition2,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"testField2", relatedValue
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationshipTestUtil.relateObjectEntries(
			objectEntry1.getId(), objectEntry2.getId(), objectRelationship,
			TestPropsValues.getUserId());

		SearchPage<SearchResult> searchPage = _postSearchPage(
			HashMapBuilder.put(
				"entryClassNames", objectDefinition1.getClassName()
			).put(
				"nestedFields", "embedded"
			).put(
				"search", searchValue
			).build(),
			new SearchRequestBody());

		List<SearchResult> searchResults = ListUtil.fromCollection(
			searchPage.getItems());

		SearchResult searchResult = searchResults.get(0);

		JSONObject searchResultJSONObject = _jsonFactory.createJSONObject(
			String.valueOf(searchResult));

		Assert.assertEquals(
			searchValue,
			JSONUtil.getValueAsString(
				searchResultJSONObject, "JSONObject/embedded",
				"Object/testField1"));

		Assert.assertNull(
			JSONUtil.getValue(
				searchResultJSONObject, "JSONObject/embedded",
				"JSONArray/" + objectRelationship.getName()));

		Assert.assertEquals(searchResults.toString(), 1, searchResults.size());

		searchPage = _postSearchPage(
			HashMapBuilder.put(
				"entryClassNames", objectDefinition1.getClassName()
			).put(
				"nestedFields", "embedded." + objectRelationship.getName()
			).put(
				"search", searchValue
			).build(),
			new SearchRequestBody());

		searchResults = ListUtil.fromCollection(searchPage.getItems());

		searchResult = searchResults.get(0);

		searchResultJSONObject = _jsonFactory.createJSONObject(
			String.valueOf(searchResult));

		Assert.assertNull(
			JSONUtil.getValue(searchResultJSONObject, "JSONObject/embedded"));

		Assert.assertEquals(searchResults.toString(), 1, searchResults.size());

		searchPage = _postSearchPage(
			HashMapBuilder.put(
				"entryClassNames", objectDefinition1.getClassName()
			).put(
				"nestedFields",
				"embedded,embedded." + objectRelationship.getName()
			).put(
				"search", searchValue
			).build(),
			new SearchRequestBody());

		searchResults = ListUtil.fromCollection(searchPage.getItems());

		searchResult = searchResults.get(0);

		searchResultJSONObject = _jsonFactory.createJSONObject(
			String.valueOf(searchResult));

		Assert.assertEquals(
			searchValue,
			JSONUtil.getValueAsString(
				searchResultJSONObject, "JSONObject/embedded",
				"Object/testField1"));

		Assert.assertNull(
			JSONUtil.getValue(
				searchResultJSONObject, "JSONObject/embedded",
				"JSONArray/" + objectRelationship.getName()));

		Assert.assertEquals(searchResults.toString(), 1, searchResults.size());

		searchPage = _postSearchPage(
			HashMapBuilder.put(
				"entryClassNames", objectDefinition1.getClassName()
			).put(
				"nestedFields",
				"embedded,embedded." + objectRelationship.getName()
			).put(
				"nestedFieldsDepth", "2"
			).put(
				"search", searchValue
			).build(),
			new SearchRequestBody());

		searchResults = ListUtil.fromCollection(searchPage.getItems());

		searchResult = searchResults.get(0);

		searchResultJSONObject = _jsonFactory.createJSONObject(
			String.valueOf(searchResult));

		Assert.assertEquals(
			searchValue,
			JSONUtil.getValueAsString(
				searchResultJSONObject, "JSONObject/embedded",
				"Object/testField1"));

		Assert.assertEquals(
			relatedValue,
			JSONUtil.getValueAsString(
				searchResultJSONObject, "JSONObject/embedded",
				"JSONArray/" + objectRelationship.getName(), "JSONObject/0",
				"Object/testField2"));

		Assert.assertEquals(searchResults.toString(), 1, searchResults.size());

		_objectEntryManager.deleteObjectEntry(
			testCompany.getCompanyId(), dtoConverterContext,
			objectEntry2.getExternalReferenceCode(), objectDefinition2, null);

		_objectEntryManager.deleteObjectEntry(
			testCompany.getCompanyId(), dtoConverterContext,
			objectEntry1.getExternalReferenceCode(), objectDefinition1, null);
	}

	private void _testPostSearchPageWithEmptyScope() throws Exception {
		Group group = GroupTestUtil.addGroup();

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			group.getGroupId(), StringUtil.randomString(),
			StringUtil.randomString());

		SearchPage<SearchResult> searchPage = _postSearchPage(
			HashMapBuilder.put(
				"search",
				StringBundler.concat(
					_journalArticle.getTitle(_locale), StringPool.SPACE,
					journalArticle.getTitle(_locale))
			).build(),
			new SearchRequestBody());

		_assertSearchResultTitles(
			searchPage, _journalArticle.getTitle(_locale),
			journalArticle.getTitle(_locale));

		GroupTestUtil.deleteGroup(group);
	}

	private void _testPostSearchPageWithFaultyScope() throws Exception {
		SearchPage<SearchResult> searchPage = _postSearchPage(
			HashMapBuilder.put(
				"scope", "notexistingscope"
			).put(
				"search", _journalArticle.getArticleId()
			).build(),
			new SearchRequestBody());

		_assertSearchResultTitles(searchPage, new String[0]);
	}

	private void _testPostSearchPageWithFilter() throws Exception {
		SearchPage<SearchResult> searchPage = _postSearchPage(
			HashMapBuilder.put(
				"filter", "groupIds/any(g:g eq " + testGroup.getGroupId() + ")"
			).put(
				"search", _journalArticle.getArticleId()
			).build(),
			new SearchRequestBody());

		_assertSearchResultTitles(
			searchPage, _journalArticle.getTitle(_locale));
	}

	private void _testPostSearchPageWithFolderFacetConfiguration()
		throws Exception {

		_assertFacetConfiguration(
			false, null, null, "folder", _journalArticle.getFolderId(),
			String.valueOf(_journalArticle.getFolderId()));
	}

	private void _testPostSearchPageWithGroupERCAndGroupIdScope()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			group.getGroupId(), StringUtil.randomString(),
			StringUtil.randomString());

		SearchPage<SearchResult> searchPage = _postSearchPage(
			HashMapBuilder.put(
				"scope",
				StringBundler.concat(
					testGroup.getGroupId(), StringPool.COMMA,
					group.getExternalReferenceCode())
			).put(
				"search",
				StringBundler.concat(
					_journalArticle.getTitle(_locale), StringPool.SPACE,
					journalArticle.getTitle(_locale))
			).build(),
			new SearchRequestBody());

		_assertSearchResultTitles(
			searchPage, _journalArticle.getTitle(_locale),
			journalArticle.getTitle(_locale));

		GroupTestUtil.deleteGroup(group);
	}

	private void _testPostSearchPageWithGroupERCScope() throws Exception {
		SearchPage<SearchResult> searchPage = _postSearchPage(
			HashMapBuilder.put(
				"scope", String.valueOf(testGroup.getExternalReferenceCode())
			).put(
				"search", _journalArticle.getArticleId()
			).build(),
			new SearchRequestBody());

		_assertSearchResultTitles(
			searchPage, _journalArticle.getTitle(_locale));
	}

	private void _testPostSearchPageWithGroupIdScope() throws Exception {
		SearchPage<SearchResult> searchPage = _postSearchPage(
			HashMapBuilder.put(
				"scope", String.valueOf(testGroup.getGroupId())
			).put(
				"search", _journalArticle.getArticleId()
			).build(),
			new SearchRequestBody());

		_assertSearchResultTitles(
			searchPage, _journalArticle.getTitle(_locale));
	}

	private void _testPostSearchPageWithKeywords() throws Exception {
		SearchPage<SearchResult> searchPage = _postSearchPage(
			HashMapBuilder.put(
				"scope", String.valueOf(testGroup.getGroupId())
			).put(
				"search", _journalArticle.getArticleId()
			).build(),
			new SearchRequestBody());

		Assert.assertEquals(1L, searchPage.getPage());
		Assert.assertEquals(1L, searchPage.getTotalCount());
	}

	private void _testPostSearchPageWithLocalizedTextObjectField()
		throws Exception {

		DTOConverterContext dtoConverterContext =
			new DefaultDTOConverterContext(
				false, Collections.emptyMap(), _dtoConverterRegistry, null,
				LocaleUtil.getDefault(), null, TestPropsValues.getUser());

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).indexed(
						true
					).name(
						"localizedTextObjectFieldName"
					).localized(
						true
					).build()));

		ObjectEntry objectEntry1 = _objectEntryManager.addObjectEntry(
			dtoConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"localizedTextObjectFieldName_i18n",
						HashMapBuilder.put(
							"en_US", "Paul"
						).put(
							"pt_BR", "Paulo"
						).build()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);
		ObjectEntry objectEntry2 = _objectEntryManager.addObjectEntry(
			dtoConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"localizedTextObjectFieldName_i18n",
						HashMapBuilder.put(
							"en_US", "Peter"
						).put(
							"pt_BR", "Pedro"
						).build()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		SearchPage<SearchResult> searchPage = _postSearchPage(
			HashMapBuilder.put(
				"entryClassNames", objectDefinition.getClassName()
			).put(
				"nestedFields", "embedded"
			).put(
				"scope", "0"
			).put(
				"search", "Paul"
			).build(),
			new SearchRequestBody());

		List<SearchResult> searchResults = ListUtil.fromCollection(
			searchPage.getItems());

		String searchResultsString = searchResults.toString();

		Assert.assertEquals(searchResultsString, 1, searchResults.size());
		Assert.assertTrue(searchResultsString.contains("Paul"));
		Assert.assertFalse(searchResultsString.contains("Peter"));

		_objectEntryManager.deleteObjectEntry(
			testCompany.getCompanyId(), dtoConverterContext,
			objectEntry1.getExternalReferenceCode(), objectDefinition, "0");
		_objectEntryManager.deleteObjectEntry(
			testCompany.getCompanyId(), dtoConverterContext,
			objectEntry2.getExternalReferenceCode(), objectDefinition, "0");

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	private void _testPostSearchPageWithMultipleGroupIdsScope()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			group.getGroupId(), StringUtil.randomString(),
			StringUtil.randomString());

		SearchPage<SearchResult> searchPage = _postSearchPage(
			HashMapBuilder.put(
				"scope",
				StringBundler.concat(
					testGroup.getGroupId(), StringPool.COMMA,
					group.getGroupId())
			).put(
				"search",
				StringBundler.concat(
					_journalArticle.getTitle(_locale), StringPool.SPACE,
					journalArticle.getTitle(_locale))
			).build(),
			new SearchRequestBody());

		_assertSearchResultTitles(
			searchPage, _journalArticle.getTitle(_locale),
			journalArticle.getTitle(_locale));

		GroupTestUtil.deleteGroup(group);
	}

	private void _testPostSearchPageWithNestedFacetConfiguration()
		throws Exception {

		_addJournalArticleWithDDMStructure();

		if (Objects.equals(_searchEngine.getVendor(), "Solr")) {
			return;
		}

		_assertFacetConfiguration(
			false, null,
			HashMapBuilder.<String, Object>put(
				"field",
				"ddmFieldArray.ddmFieldValueKeyword_" +
					LocaleUtil.toLanguageId(_locale)
			).put(
				"filterField", "ddmFieldArray.ddmFieldName"
			).put(
				"filterValue",
				StringBundler.concat(
					"ddm__keyword__", _ddmStructure.getStructureId(), "__name_",
					LocaleUtil.toLanguageId(_locale))
			).put(
				"path", "ddmFieldArray"
			).build(),
			"nested", "test", "test");
	}

	private void _testPostSearchPageWithSiteFacetConfiguration()
		throws Exception {

		_assertFacetConfiguration(
			true, null, null, "site", testGroup.getGroupId(),
			String.valueOf(testGroup.getGroupId()));
	}

	private void _testPostSearchPageWithStatusFilter() throws Exception {
		_objectDefinition = ObjectDefinitionTestUtil.publishObjectDefinition(
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"name"
				).build()),
			ObjectDefinitionConstants.SCOPE_SITE);

		_objectDefinition.setEnableObjectEntryDraft(true);

		_objectDefinition =
			_objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId());

		_objectEntryLocalService.addObjectEntry(
			testGroup.getGroupId(), _user.getUserId(),
			_objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"name", StringUtil.randomString()
			).build(),
			serviceContext);

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		_objectEntryLocalService.addObjectEntry(
			testGroup.getGroupId(), _user.getUserId(),
			_objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"name", StringUtil.randomString()
			).build(),
			serviceContext);

		SearchRequestBody searchRequestBody = new SearchRequestBody();

		searchRequestBody.setAttributes(
			() -> HashMapBuilder.<String, Object>put(
				"search.empty.search", "true"
			).build());

		SearchPage<SearchResult> approvedStatusSearchPage = _postSearchPage(
			HashMapBuilder.put(
				"entryClassNames", _objectDefinition.getClassName()
			).put(
				"filter",
				String.format("status eq %d", WorkflowConstants.STATUS_APPROVED)
			).build(),
			searchRequestBody);

		Assert.assertEquals(1, approvedStatusSearchPage.getTotalCount());

		SearchPage<SearchResult> draftSearchPage = _postSearchPage(
			HashMapBuilder.put(
				"entryClassNames", _objectDefinition.getClassName()
			).put(
				"filter",
				String.format("status eq %d", WorkflowConstants.STATUS_DRAFT)
			).build(),
			searchRequestBody);

		Assert.assertEquals(1, draftSearchPage.getTotalCount());

		SearchPage<SearchResult> approvedAndDraftSearchPage = _postSearchPage(
			HashMapBuilder.put(
				"entryClassNames", _objectDefinition.getClassName()
			).put(
				"filter",
				String.format(
					"status in (%d, %d)", WorkflowConstants.STATUS_APPROVED,
					WorkflowConstants.STATUS_DRAFT)
			).build(),
			searchRequestBody);

		Assert.assertEquals(2, approvedAndDraftSearchPage.getTotalCount());
	}

	private void _testPostSearchPageWithTagFacetConfiguration()
		throws Exception {

		_assertFacetConfiguration(
			true, null, null, "tag", _assetTag.getName(), _assetTag.getName());
	}

	private void _testPostSearchPageWithTypeFacetConfiguration()
		throws Exception {

		_assertFacetConfiguration(
			false,
			StringBundler.concat(
				JournalArticle.class.getName(), StringPool.COMMA,
				JournalFolder.class.getName(), StringPool.COMMA,
				User.class.getName()),
			null, "type", StringPool.BLANK, JournalArticle.class.getName(),
			JournalFolder.class.getName(), User.class.getName());
	}

	private void _testPostSearchPageWithUserFacetConfiguration()
		throws Exception {

		_assertFacetConfiguration(
			true, null, null, "user", _user.getUserId(),
			String.valueOf(_user.getUserId()));
	}

	private void _testPostSearchPageZeroResults() throws Exception {
		SearchPage<SearchResult> searchPage = _postSearchPage(
			HashMapBuilder.put(
				"scope", String.valueOf(testGroup.getGroupId())
			).put(
				"search", "shouldnotmatchanything"
			).build(),
			new SearchRequestBody());

		Assert.assertEquals(0L, searchPage.getTotalCount());
	}

	private SearchPage<SearchResult> _toSearchPage(JSONObject jsonObject)
		throws Exception {

		return SearchPage.of(
			null, null, _getSearchFacets(jsonObject),
			JSONUtil.toList(
				jsonObject.getJSONArray("items"),
				itemJSONObject -> SearchResult.toDTO(
					itemJSONObject.toString())),
			Pagination.of(
				jsonObject.getInt("page"), jsonObject.getInt("pageSize")),
			jsonObject.getLong("totalCount"));
	}

	private static final String[] _IGNORED_ENTITY_FIELD_NAMES = {
		"cmpAssignTo", "cmpDueDate", "cmpState", "cmsRoot", "cmsSection",
		"extension", "dateDisplay", "dateExpiration", "datePublish",
		"dateReview", "dueDate", "folderId",
		"objectDefinitionExternalReferenceCode",
		"objectFolderExternalReferenceCode", "rootDescendantNode",
		"slaBreached", "slaOverdueDate", "treePath", "type"
	};

	private AssetCategory _assetCategory;

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	private AssetTag _assetTag;

	@Inject
	private AssetTagLocalService _assetTagLocalService;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	private String _baseURI = "search";
	private DDMStructure _ddmStructure;

	@Inject
	private DTOConverterRegistry _dtoConverterRegistry;

	private JournalArticle _journalArticle;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	@Inject
	private JournalFolderLocalService _journalFolderLocalService;

	@Inject
	private JSONFactory _jsonFactory;

	private Locale _locale;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject(
		filter = "object.entry.manager.storage.type=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT
	)
	private ObjectEntryManager _objectEntryManager;

	@Inject
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	private SearchEngine _searchEngine;

	@Inject
	private SearchEngineHelper _searchEngineHelper;

	private ServiceContext _serviceContext;
	private User _user;

}