/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.internal.searcher;

import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.search.Hits;
import com.liferay.portal.kernel.search.HitsImpl;
import com.liferay.portal.kernel.search.Indexer;
import com.liferay.portal.kernel.search.IndexerRegistry;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.search.SearchException;
import com.liferay.portal.kernel.search.facet.faceted.searcher.FacetedSearcher;
import com.liferay.portal.kernel.search.facet.faceted.searcher.FacetedSearcherManager;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.search.constants.SearchContextAttributes;
import com.liferay.portal.search.internal.searcher.helper.IndexSearcherHelper;
import com.liferay.portal.search.searcher.SearchRequest;
import com.liferay.portal.search.searcher.SearchResponse;
import com.liferay.portal.search.searcher.SearchResponseBuilder;
import com.liferay.portal.search.searcher.Searcher;
import com.liferay.portal.search.spi.searcher.SearchRequestContributor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author André de Oliveira
 */
@Component(service = Searcher.class)
public class SearcherImpl implements Searcher {

	@Override
	public SearchResponse search(SearchRequest searchRequest) {
		return doSearch(_transformSearchRequest(searchRequest));
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_serviceTrackerMap = ServiceTrackerMapFactory.openMultiValueMap(
			bundleContext, SearchRequestContributor.class,
			"search.request.contributor.id");
	}

	@Deactivate
	protected void deactivate() {
		_serviceTrackerMap.close();
	}

	protected SearchResponse doSearch(SearchRequest searchRequest) {
		SearchResponseBuilder searchResponseBuilder = new SearchResponseBuilder(
			searchRequest.getSearchContext());

		SearchContext searchContext = searchRequest.getSearchContext();

		if ((Validator.isBlank(StringUtil.trim(searchContext.getKeywords())) &&
			 !GetterUtil.getBoolean(
				 searchContext.getAttribute(
					 SearchContextAttributes.ATTRIBUTE_KEY_EMPTY_SEARCH))) ||
			!GetterUtil.getBoolean(
				searchContext.getAttribute(
					SearchContextAttributes.ATTRIBUTE_KEY_EXECUTE_SEARCH),
				true)) {

			searchResponseBuilder.hits(new HitsImpl());
		}
		else {
			_smartSearch(searchRequest, searchResponseBuilder);
		}

		_federatedSearches(searchRequest, searchResponseBuilder);

		String exceptionMessage = (String)searchContext.getAttribute(
			"search.exception.message");

		if (Validator.isNotNull(exceptionMessage)) {
			searchResponseBuilder.responseString(exceptionMessage);
		}

		return searchResponseBuilder.federatedSearchKey(
			searchRequest.getFederatedSearchKey()
		).request(
			searchRequest
		).build();
	}

	protected Hits search(
		FacetedSearcher facetedSearcher, SearchContext searchContext) {

		try {
			return facetedSearcher.search(searchContext);
		}
		catch (SearchException searchException) {
			throw _uncheck(searchException);
		}
	}

	protected Hits search(Indexer<?> indexer, SearchContext searchContext) {
		try {
			return indexer.search(searchContext);
		}
		catch (SearchException searchException) {
			throw _uncheck(searchException);
		}
	}

	@Reference
	protected FacetedSearcherManager facetedSearcherManager;

	@Reference
	protected IndexSearcherHelper indexSearcherHelper;

	private void _federatedSearches(
		SearchRequest searchRequest,
		SearchResponseBuilder searchResponseBuilder) {

		List<SearchRequest> federatedSearchRequests =
			searchRequest.getFederatedSearchRequests();

		for (SearchRequest federatedSearchRequest : federatedSearchRequests) {
			searchResponseBuilder.addFederatedSearchResponse(
				search(federatedSearchRequest));
		}
	}

	private Collection<Function<SearchRequest, SearchRequest>> _getContributors(
		SearchRequest searchRequest) {

		List<String> contributors = new ArrayList<>(
			searchRequest.getIncludeContributors());

		if (ListUtil.isEmpty(contributors)) {
			contributors = new ArrayList<>(_serviceTrackerMap.keySet());
		}

		contributors.removeAll(searchRequest.getExcludeContributors());

		Collection<SearchRequestContributor> collection = new ArrayList<>();

		for (String contributor : contributors) {
			collection.addAll(_serviceTrackerMap.getService(contributor));
		}

		return TransformUtil.transform(
			collection,
			searchRequestContributor -> searchRequestContributor::contribute);
	}

	private String _getSingleIndexerClassName(SearchRequest searchRequest) {
		List<String> modelIndexerClassNames =
			searchRequest.getModelIndexerClassNames();

		if (modelIndexerClassNames.size() == 1) {
			return modelIndexerClassNames.get(0);
		}

		return null;
	}

	private void _indexerSearch(
		SearchRequest searchRequest,
		SearchResponseBuilder searchResponseBuilder) {

		String singleIndexerClassName = _getSingleIndexerClassName(
			searchRequest);

		if (singleIndexerClassName != null) {
			_singleIndexerSearch(
				singleIndexerClassName, searchRequest, searchResponseBuilder);
		}
		else {
			_multiIndexerSearch(searchRequest, searchResponseBuilder);
		}
	}

	private boolean _isCount(SearchRequest searchRequest) {
		if ((searchRequest.getSize() != null) &&
			(searchRequest.getSize() == 0)) {

			return true;
		}

		return false;
	}

	private void _lowLevelSearch(
		SearchRequest searchRequest,
		SearchResponseBuilder searchResponseBuilder) {

		SearchContext searchContext = searchRequest.getSearchContext();

		if (_isCount(searchRequest)) {
			indexSearcherHelper.searchCount(searchContext, null);

			return;
		}

		Hits hits = indexSearcherHelper.search(searchContext, null);

		searchResponseBuilder.hits(hits);
	}

	private void _multiIndexerSearch(
		SearchRequest searchRequest,
		SearchResponseBuilder searchResponseBuilder) {

		FacetedSearcher facetedSearcher =
			facetedSearcherManager.createFacetedSearcher();

		Hits hits = search(facetedSearcher, searchRequest.getSearchContext());

		if (_isCount(searchRequest)) {
			searchResponseBuilder.count(hits.getLength());

			return;
		}

		searchResponseBuilder.hits(hits);
	}

	private long _searchCount(Indexer<?> indexer, SearchContext searchContext) {
		try {
			return indexer.searchCount(searchContext);
		}
		catch (SearchException searchException) {
			throw _uncheck(searchException);
		}
	}

	private void _singleIndexerSearch(
		String singleIndexerClassName, SearchRequest searchRequest,
		SearchResponseBuilder searchResponseBuilder) {

		Indexer<?> indexer = _indexerRegistry.getIndexer(
			singleIndexerClassName);

		SearchContext searchContext = searchRequest.getSearchContext();

		if (_isCount(searchRequest)) {
			searchResponseBuilder.count(_searchCount(indexer, searchContext));

			return;
		}

		Hits hits = search(indexer, searchContext);

		searchResponseBuilder.hits(hits);
	}

	private void _smartSearch(
		SearchRequest searchRequest,
		SearchResponseBuilder searchResponseBuilder) {

		List<String> indexes = searchRequest.getIndexes();

		if (indexes.isEmpty()) {
			_indexerSearch(searchRequest, searchResponseBuilder);
		}
		else {
			_lowLevelSearch(searchRequest, searchResponseBuilder);
		}
	}

	private <T> T _transform(T t, Collection<Function<T, T>> collection) {
		Function<T, T> function = Function.identity();

		for (Function<T, T> curFunction : collection) {
			function = function.andThen(curFunction);
		}

		return function.apply(t);
	}

	private SearchRequest _transformSearchRequest(SearchRequest searchRequest) {
		return _transform(searchRequest, _getContributors(searchRequest));
	}

	private RuntimeException _uncheck(SearchException searchException) {
		if (searchException.getCause() instanceof RuntimeException) {
			return (RuntimeException)searchException.getCause();
		}

		if (searchException.getCause() != null) {
			return new RuntimeException(searchException.getCause());
		}

		return new RuntimeException(searchException);
	}

	@Reference
	private IndexerRegistry _indexerRegistry;

	private ServiceTrackerMap<String, List<SearchRequestContributor>>
		_serviceTrackerMap;

}