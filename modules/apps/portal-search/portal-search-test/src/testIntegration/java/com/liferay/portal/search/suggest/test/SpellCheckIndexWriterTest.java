/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.suggest.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.lang.ThreadContextClassLoaderUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.IndexWriter;
import com.liferay.portal.kernel.search.IndexWriterHelper;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.search.SearchEngine;
import com.liferay.portal.kernel.search.SearchEngineHelper;
import com.liferay.portal.kernel.search.suggest.SuggestionConstants;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.search.engine.adapter.SearchEngineAdapter;
import com.liferay.portal.search.engine.adapter.index.RefreshIndexRequest;
import com.liferay.portal.search.engine.adapter.search.CountSearchRequest;
import com.liferay.portal.search.engine.adapter.search.CountSearchResponse;
import com.liferay.portal.search.index.IndexNameBuilder;
import com.liferay.portal.search.query.BooleanQuery;
import com.liferay.portal.search.query.QueriesUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Shuyang Zhou
 */
@RunWith(Arquillian.class)
public class SpellCheckIndexWriterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testIndexQuerySuggestionDictionaries() throws Exception {
		long companyId = TestPropsValues.getCompanyId();

		try (SafeCloseable safeCloseable1 = _setDictionaryWithSafeCloseable(
				"en_US");
			SafeCloseable safeCloseable2 = _setDictionaryWithSafeCloseable(
				"es_ES");
			SafeCloseable safeCloseable3 = ThreadContextClassLoaderUtil.swap(
				SpellCheckIndexWriterTest.class.getClassLoader())) {

			_indexWriterHelper.indexQuerySuggestionDictionaries(companyId);

			String indexName = _indexNameBuilder.getIndexName(companyId);

			_searchEngineAdapter.execute(new RefreshIndexRequest(indexName));

			Assert.assertEquals(1, _getCount(indexName, "en_US"));
			Assert.assertEquals(1, _getCount(indexName, "es_ES"));
		}
		finally {
			SearchContext searchContext = new SearchContext();

			searchContext.setCompanyId(companyId);

			SearchEngine searchEngine = _searchEngineHelper.getSearchEngine();

			IndexWriter indexWriter = searchEngine.getIndexWriter();

			indexWriter.clearQuerySuggestionDictionaryIndexes(searchContext);
		}
	}

	private long _getCount(String indexName, String languageId) {
		CountSearchRequest countSearchRequest = new CountSearchRequest();

		countSearchRequest.setIndexNames(indexName);

		BooleanQuery booleanQuery = QueriesUtil.booleanQuery();

		booleanQuery.addMustQueryClauses(
			QueriesUtil.match(
				Field.KEYWORD_SEARCH + "_" + languageId, "dictionaryword"),
			QueriesUtil.term(Field.LANGUAGE_ID, languageId),
			QueriesUtil.term(
				Field.TYPE, SuggestionConstants.TYPE_QUERY_SUGGESTION));

		countSearchRequest.setQuery(booleanQuery);

		CountSearchResponse countSearchResponse = _searchEngineAdapter.execute(
			countSearchRequest);

		return countSearchResponse.getCount();
	}

	private SafeCloseable _setDictionaryWithSafeCloseable(String languageId) {
		String key = StringBundler.concat(
			PropsKeys.INDEX_SEARCH_QUERY_SUGGESTION_DICTIONARY, "[", languageId,
			"]");

		String originalValue = PropsUtil.get(key);

		PropsUtil.set(
			key,
			"com/liferay/portal/search/suggest/test/dependencies" +
				"/dictionary.txt");

		return () -> PropsUtil.set(key, originalValue);
	}

	@Inject
	private IndexNameBuilder _indexNameBuilder;

	@Inject
	private IndexWriterHelper _indexWriterHelper;

	@Inject
	private SearchEngineAdapter _searchEngineAdapter;

	@Inject
	private SearchEngineHelper _searchEngineHelper;

}