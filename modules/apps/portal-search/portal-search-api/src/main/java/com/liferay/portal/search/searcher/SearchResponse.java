/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.searcher;

import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.search.Hits;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.search.aggregation.AggregationResult;
import com.liferay.portal.search.document.Document;
import com.liferay.portal.search.groupby.GroupByResponse;
import com.liferay.portal.search.hits.SearchHit;
import com.liferay.portal.search.hits.SearchHits;
import com.liferay.portal.search.hits.SearchHitsBuilder;
import com.liferay.portal.search.hits.TotalHitsRelation;
import com.liferay.portal.search.stats.StatsResponse;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Contains the full response of an executed search, as returned from the search
 * engine. The exact response format and the contents of the response depends on
 * the search engine and the search request that was executed.
 *
 * @author André de Oliveira
 */
public class SearchResponse implements Serializable {

	public SearchResponse(SearchContext searchContext) {
		_searchContext = searchContext;

		_facetContext = new FacetContext(searchContext);
	}

	public void addFederatedSearchResponse(SearchResponse searchResponse) {
		_federatedSearchResponsesMap.put(
			searchResponse.getFederatedSearchKey(), searchResponse);
	}

	public AggregationResult getAggregationResult(String name) {
		return _aggregationResultsMap.get(name);
	}

	public Map<String, AggregationResult> getAggregationResultsMap() {
		return Collections.unmodifiableMap(_aggregationResultsMap);
	}

	public long getCount() {
		return _count;
	}

	public List<Document> getDocuments() {
		if (_searchHits == null) {
			return Collections.emptyList();
		}

		return TransformUtil.transform(
			_searchHits.getSearchHits(), SearchHit::getDocument);
	}

	public List<com.liferay.portal.kernel.search.Document> getDocuments71() {
		if (_hits == null) {
			return Collections.emptyList();
		}

		return Arrays.asList(_hits.getDocs());
	}

	public String getFederatedSearchKey() {
		return _federatedSearchKey;
	}

	public SearchResponse getFederatedSearchResponse(String key) {
		if (Validator.isBlank(key)) {
			return this;
		}

		return _federatedSearchResponsesMap.get(key);
	}

	public Collection<SearchResponse> getFederatedSearchResponses() {
		return _federatedSearchResponsesMap.values();
	}

	/**
	 * Returns the map containing the top hits aggregations for each field.
	 *
	 * @return the map containing the top hits aggregations
	 * @review
	 */
	public List<GroupByResponse> getGroupByResponses() {
		return Collections.unmodifiableList(_groupByResponses);
	}

	public SearchRequest getRequest() {
		return _searchRequest;
	}

	/**
	 * Returns the request string that was submitted to the search engine. The
	 * format of the string is dependent on the search engine.
	 *
	 * @return the full request string, as returned by the search engine
	 */
	public String getRequestString() {
		return _requestString;
	}

	/**
	 * Returns the response string as returned by the search engine. This can be
	 * large depending on the number of results; it must be enabled with {@link
	 * SearchRequest#isIncludeResponseString()}.
	 *
	 * @return the response string as returned by the search engine, or blank if
	 *         disabled
	 */
	public String getResponseString() {
		return _responseString;
	}

	public SearchHits getSearchHits() {
		if (_searchHits == null) {
			SearchHitsBuilder searchHitsBuilder = new SearchHitsBuilder();

			return searchHitsBuilder.build();
		}

		return _searchHits;
	}

	public SearchTimeValue getSearchTimeValue() {
		return _searchTimeValue;
	}

	/**
	 * Returns the map containing the metrics aggregations computed by the
	 * search engine.
	 *
	 * @return the map containing the metrics aggregations per field
	 */
	public Map<String, StatsResponse> getStatsResponseMap() {
		return Collections.unmodifiableMap(_statsResponseMap);
	}

	public int getTotalHits() {
		if (_hits == null) {
			return 0;
		}

		return _hits.getLength();
	}

	/**
	 * Returns how {@link #getTotalHits()} relates to the actual number of
	 * matching documents. {@link TotalHitsRelation#GTE} means the search
	 * engine stopped counting at a limit, so the total is a lower bound.
	 *
	 * @return the total hits relation
	 */
	public TotalHitsRelation getTotalHitsRelation() {
		if (_searchHits == null) {
			return TotalHitsRelation.EQ;
		}

		return _searchHits.getTotalHitsRelation();
	}

	public void setAggregationResultsMap(
		Map<String, AggregationResult> aggregationResultsMap) {

		_aggregationResultsMap.clear();

		_aggregationResultsMap.putAll(aggregationResultsMap);
	}

	public void setCount(long count) {
		_count = count;
	}

	public void setFederatedSearchKey(String federatedSearchKey) {
		_federatedSearchKey = federatedSearchKey;
	}

	public void setGroupByResponses(List<GroupByResponse> groupByResponses) {
		_groupByResponses.clear();

		_groupByResponses.addAll(groupByResponses);
	}

	public void setHits(Hits hits) {
		_hits = hits;
	}

	public void setRequest(SearchRequest searchRequest) {
		_searchRequest = searchRequest;
	}

	public void setRequestString(String requestString) {
		_requestString = GetterUtil.getString(requestString);
	}

	public void setResponseString(String responseString) {
		_responseString = GetterUtil.getString(responseString);
	}

	public void setSearchHits(SearchHits searchHits) {
		_searchHits = searchHits;
	}

	public void setSearchTimeValue(SearchTimeValue searchTimeValue) {
		_searchTimeValue = searchTimeValue;
	}

	public void setStatsResponseMap(
		Map<String, StatsResponse> statsResponseMap) {

		_statsResponseMap.clear();

		_statsResponseMap.putAll(statsResponseMap);
	}

	public void withFacetContext(Consumer<FacetContext> facetContextConsumer) {
		facetContextConsumer.accept(_facetContext);
	}

	public <T> T withFacetContextGet(
		Function<FacetContext, T> facetContextFunction) {

		return facetContextFunction.apply(_facetContext);
	}

	public void withHits(Consumer<Hits> hitsConsumer) {
		hitsConsumer.accept(_hits);
	}

	public <T> T withHitsGet(Function<Hits, T> hitsFunction) {
		return hitsFunction.apply(_hits);
	}

	public void withSearchContext(
		Consumer<SearchContext> searchContextConsumer) {

		searchContextConsumer.accept(_searchContext);
	}

	public <T> T withSearchContextGet(
		Function<SearchContext, T> searchContextFunction) {

		return searchContextFunction.apply(_searchContext);
	}

	private final Map<String, AggregationResult> _aggregationResultsMap =
		new LinkedHashMap<>();
	private long _count;
	private final FacetContext _facetContext;
	private String _federatedSearchKey = StringPool.BLANK;
	private final Map<String, SearchResponse> _federatedSearchResponsesMap =
		new LinkedHashMap<>();
	private final List<GroupByResponse> _groupByResponses = new ArrayList<>();
	private Hits _hits;
	private String _requestString = StringPool.BLANK;
	private String _responseString = StringPool.BLANK;
	private final SearchContext _searchContext;
	private SearchHits _searchHits;
	private SearchRequest _searchRequest;
	private SearchTimeValue _searchTimeValue;
	private final Map<String, StatsResponse> _statsResponseMap =
		new LinkedHashMap<>();

}