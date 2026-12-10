/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.searcher;

import com.liferay.portal.kernel.search.Hits;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.search.aggregation.AggregationResult;
import com.liferay.portal.search.groupby.GroupByResponse;
import com.liferay.portal.search.hits.SearchHits;
import com.liferay.portal.search.stats.StatsResponse;

import java.io.Serializable;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Builds a search response with the results of a search. This class's usage is
 * intended for the Liferay Search Framework only.
 *
 * @author André de Oliveira
 */
public class SearchResponseBuilder {

	public SearchResponseBuilder(SearchContext searchContext) {
		_searchContext = searchContext;
	}

	public SearchResponseBuilder addFederatedSearchResponse(
		SearchResponse searchResponse) {

		_withSearchResponse(
			curSearchResponse -> curSearchResponse.addFederatedSearchResponse(
				searchResponse));

		return this;
	}

	public SearchResponseBuilder aggregationResultsMap(
		Map<String, AggregationResult> aggregationResultsMap) {

		_withSearchResponse(
			searchResponse -> searchResponse.setAggregationResultsMap(
				aggregationResultsMap));

		return this;
	}

	/**
	 * Builds the search response.
	 *
	 * @return the search response
	 */
	public SearchResponse build() {
		return _withSearchResponseGet(Function.identity());
	}

	public SearchResponseBuilder count(long count) {
		_withSearchResponse(searchResponse -> searchResponse.setCount(count));

		return this;
	}

	public SearchResponseBuilder federatedSearchKey(String federatedSearchKey) {
		_withSearchResponse(
			searchResponse -> searchResponse.setFederatedSearchKey(
				federatedSearchKey));

		return this;
	}

	/**
	 * Sets the list of top hits aggregations.
	 *
	 * @param  groupByResponses the list of top hits aggregations.
	 * @return the same builder
	 * @review
	 */
	public SearchResponseBuilder groupByResponses(
		List<GroupByResponse> groupByResponses) {

		_withSearchResponse(
			searchResponse -> searchResponse.setGroupByResponses(
				groupByResponses));

		return this;
	}

	public SearchResponseBuilder hits(Hits hits) {
		_withSearchResponse(searchResponse -> searchResponse.setHits(hits));

		return this;
	}

	public SearchResponseBuilder request(SearchRequest searchRequest) {
		_withSearchResponse(
			searchResponse -> searchResponse.setRequest(searchRequest));

		return this;
	}

	/**
	 * Sets the request string submitted to the search engine.
	 *
	 * @param  requestString the request string, as returned by the search
	 *         engine
	 * @return the search response builder
	 */
	public SearchResponseBuilder requestString(String requestString) {
		_searchContext.setAttribute("queryString", requestString);

		_withSearchResponse(
			searchResponse -> searchResponse.setRequestString(requestString));

		return this;
	}

	/**
	 * Returns the response string from the search engine.
	 *
	 * @param  responseString the response string formatted by the search engine
	 * @return the search response builder
	 */
	public SearchResponseBuilder responseString(String responseString) {
		_withSearchResponse(
			searchResponse -> searchResponse.setResponseString(responseString));

		return this;
	}

	public SearchResponseBuilder searchHits(SearchHits searchHits) {
		_withSearchResponse(
			searchResponse -> searchResponse.setSearchHits(searchHits));

		return this;
	}

	public SearchResponseBuilder searchTimeValue(
		SearchTimeValue searchTimeValue) {

		_withSearchResponse(
			searchResponse -> searchResponse.setSearchTimeValue(
				searchTimeValue));

		return this;
	}

	/**
	 * Sets the map containing the metrics aggregations computed by the search
	 * engine.
	 *
	 * @param  statsResponseMap the map containing the metrics aggregations per
	 *         field
	 * @return the search response builder
	 */
	public SearchResponseBuilder statsResponseMap(
		Map<String, StatsResponse> statsResponseMap) {

		_withSearchResponse(
			searchResponse -> searchResponse.setStatsResponseMap(
				statsResponseMap));

		return this;
	}

	private SearchResponse _getSearchResponse(SearchContext searchContext) {
		SearchResponse searchResponse =
			(SearchResponse)searchContext.getAttribute(
				_SEARCH_CONTEXT_KEY_SEARCH_RESPONSE);

		if (searchResponse != null) {
			return searchResponse;
		}

		return _setAttribute(
			searchContext, _SEARCH_CONTEXT_KEY_SEARCH_RESPONSE,
			new SearchResponse(searchContext));
	}

	private <T extends Serializable> T _setAttribute(
		SearchContext searchContext, String key, T value) {

		searchContext.setAttribute(key, value);

		return value;
	}

	private void _withSearchResponse(Consumer<SearchResponse> consumer) {
		synchronized (_searchContext) {
			consumer.accept(_getSearchResponse(_searchContext));
		}
	}

	private <T> T _withSearchResponseGet(Function<SearchResponse, T> function) {
		synchronized (_searchContext) {
			return function.apply(_getSearchResponse(_searchContext));
		}
	}

	private static final String _SEARCH_CONTEXT_KEY_SEARCH_RESPONSE =
		"search.response";

	private final SearchContext _searchContext;

}