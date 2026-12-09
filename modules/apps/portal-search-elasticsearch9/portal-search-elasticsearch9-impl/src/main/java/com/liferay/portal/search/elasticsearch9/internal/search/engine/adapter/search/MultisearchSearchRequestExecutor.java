/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.search.engine.adapter.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.MsearchRequest;
import co.elastic.clients.elasticsearch.core.MsearchResponse;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.msearch.MultiSearchItem;
import co.elastic.clients.elasticsearch.core.msearch.MultiSearchResponseItem;
import co.elastic.clients.elasticsearch.core.msearch.MultisearchHeader;
import co.elastic.clients.elasticsearch.core.msearch.RequestItem;
import co.elastic.clients.elasticsearch.core.search.SearchRequestBody;
import co.elastic.clients.json.JsonData;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.search.elasticsearch9.internal.connection.ElasticsearchClientResolver;
import com.liferay.portal.search.elasticsearch9.internal.util.JsonpUtil;
import com.liferay.portal.search.engine.adapter.search.MultisearchSearchRequest;
import com.liferay.portal.search.engine.adapter.search.MultisearchSearchResponse;
import com.liferay.portal.search.engine.adapter.search.SearchSearchRequest;
import com.liferay.portal.search.engine.adapter.search.SearchSearchResponse;

import java.io.IOException;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Michael C. Han
 */
public class MultisearchSearchRequestExecutor {

	public MultisearchSearchRequestExecutor(
		ElasticsearchClientResolver elasticsearchClientResolver) {

		_elasticsearchClientResolver = elasticsearchClientResolver;
	}

	public MultisearchSearchResponse execute(
		MultisearchSearchRequest multisearchSearchRequest) {

		MsearchRequest.Builder msearchRequestBuilder =
			new MsearchRequest.Builder();

		List<SearchSearchRequest> searchSearchRequests =
			multisearchSearchRequest.getSearchSearchRequests();

		List<SearchRequestHolder> searchRequestHolders = new ArrayList<>(
			searchSearchRequests.size());

		searchSearchRequests.forEach(
			searchSearchRequest -> {
				SearchRequest.Builder searchRequestBuilder =
					new SearchRequest.Builder();

				searchRequestBuilder.index(
					ListUtil.fromArray(searchSearchRequest.getIndexNames()));

				SearchSearchRequestAssembler.INSTANCE.assemble(
					searchRequestBuilder, searchSearchRequest);

				SearchRequest searchRequest = searchRequestBuilder.build();

				searchRequestHolders.add(
					new SearchRequestHolder(
						searchRequest, searchSearchRequest));

				msearchRequestBuilder.searches(_toRequestItem(searchRequest));
			});

		ElasticsearchClient elasticsearchClient =
			_elasticsearchClientResolver.getElasticsearchClient(
				multisearchSearchRequest.getConnectionId(),
				multisearchSearchRequest.isPreferLocalCluster());

		return _createMultisearchSearchResponse(
			elasticsearchClient,
			_getMsearchResponse(
				elasticsearchClient, msearchRequestBuilder.build()),
			searchRequestHolders);
	}

	private MultisearchSearchResponse _createMultisearchSearchResponse(
		ElasticsearchClient elasticsearchClient,
		MsearchResponse<JsonData> msearchResponse,
		List<SearchRequestHolder> searchRequestHolders) {

		MultisearchSearchResponse multisearchSearchResponse =
			new MultisearchSearchResponse();

		List<MultiSearchResponseItem<JsonData>> multiSearchResponseItems =
			msearchResponse.responses();

		for (int i = 0; i < multiSearchResponseItems.size(); i++) {
			MultiSearchResponseItem<JsonData> multiSearchResponseItem =
				multiSearchResponseItems.get(i);

			MultiSearchItem<JsonData> multiSearchItem =
				multiSearchResponseItem.result();

			SearchSearchResponse searchSearchResponse =
				new SearchSearchResponse();

			SearchRequestHolder searchRequestHolder = searchRequestHolders.get(
				i);

			SearchSearchRequest searchSearchRequest =
				searchRequestHolder.getSearchSearchRequest();

			SearchSearchResponseAssembler.INSTANCE.assemble(
				multiSearchItem,
				DebugStringsUtil.getSearchRequestString(
					elasticsearchClient,
					searchRequestHolder.getSearchRequest()),
				searchSearchRequest, searchSearchResponse);

			if (_log.isDebugEnabled()) {
				_log.debug(
					StringBundler.concat(
						"The search engine processed ",
						searchSearchResponse.getSearchRequestString(), " in ",
						searchSearchResponse.getExecutionTime(), " ms"));
			}

			if (searchSearchRequest.isIncludeResponseString()) {
				searchSearchResponse.setSearchResponseString(
					JsonpUtil.toString(multiSearchItem));
			}

			multisearchSearchResponse.addSearchResponse(searchSearchResponse);
		}

		return multisearchSearchResponse;
	}

	private MsearchResponse<JsonData> _getMsearchResponse(
		ElasticsearchClient elasticsearchClient,
		MsearchRequest msearchRequest) {

		try {
			return elasticsearchClient.msearch(msearchRequest, JsonData.class);
		}
		catch (IOException ioException) {
			throw new RuntimeException(ioException);
		}
	}

	private RequestItem _toRequestItem(SearchRequest searchRequest) {
		SearchRequestBody.Builder builder = new SearchRequestBody.Builder();

		builder.aggregations(searchRequest.aggregations());
		builder.from(searchRequest.from());
		builder.highlight(searchRequest.highlight());
		builder.minScore(searchRequest.minScore());
		builder.postFilter(searchRequest.postFilter());
		builder.query(searchRequest.query());
		builder.searchAfter(searchRequest.searchAfter());
		builder.size(searchRequest.size());
		builder.sort(searchRequest.sort());
		builder.source(searchRequest.source());
		builder.suggest(searchRequest.suggest());
		builder.trackScores(searchRequest.trackScores());
		builder.trackTotalHits(searchRequest.trackTotalHits());

		return RequestItem.of(
			requestItem -> requestItem.body(
				builder.build()
			).header(
				MultisearchHeader.of(multisearchHeader -> multisearchHeader)
			));
	}

	private static final Log _log = LogFactoryUtil.getLog(
		MultisearchSearchRequestExecutor.class);

	private final ElasticsearchClientResolver _elasticsearchClientResolver;

	private class SearchRequestHolder {

		public SearchRequestHolder(
			SearchRequest searchRequest,
			SearchSearchRequest searchSearchRequest) {

			_searchRequest = searchRequest;
			_searchSearchRequest = searchSearchRequest;
		}

		public SearchRequest getSearchRequest() {
			return _searchRequest;
		}

		public SearchSearchRequest getSearchSearchRequest() {
			return _searchSearchRequest;
		}

		private final SearchRequest _searchRequest;
		private final SearchSearchRequest _searchSearchRequest;

	}

}