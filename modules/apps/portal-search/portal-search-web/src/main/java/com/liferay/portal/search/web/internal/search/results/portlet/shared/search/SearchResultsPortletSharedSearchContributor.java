/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.search.results.portlet.shared.search;

import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.dao.search.SearchPaginationUtil;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.module.configuration.ConfigurationException;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.search.constants.SearchContextAttributes;
import com.liferay.portal.search.engine.SearchEngineInformation;
import com.liferay.portal.search.searcher.SearchRequestBuilder;
import com.liferay.portal.search.searcher.SearchRequestBuilderFactory;
import com.liferay.portal.search.web.constants.SearchResultsPortletKeys;
import com.liferay.portal.search.web.internal.search.results.configuration.SearchResultsPortletInstanceConfiguration;
import com.liferay.portal.search.web.internal.search.results.portlet.SearchResultsPortletPreferences;
import com.liferay.portal.search.web.internal.search.results.portlet.SearchResultsPortletPreferencesImpl;
import com.liferay.portal.search.web.internal.util.SearchStringUtil;
import com.liferay.portal.search.web.portlet.shared.search.PortletSharedSearchContributor;
import com.liferay.portal.search.web.portlet.shared.search.PortletSharedSearchSettings;

import java.util.function.Function;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author André de Oliveira
 */
@Component(
	property = "jakarta.portlet.name=" + SearchResultsPortletKeys.SEARCH_RESULTS,
	service = PortletSharedSearchContributor.class
)
public class SearchResultsPortletSharedSearchContributor
	implements PortletSharedSearchContributor {

	public static final int FACET_SAMPLE_SIZE = 1000;

	public static final int RESULT_COUNT_ACCURACY_LIMIT = 10000;

	@Override
	public void contribute(
		PortletSharedSearchSettings portletSharedSearchSettings) {

		SearchResultsPortletPreferences searchResultsPortletPreferences =
			new SearchResultsPortletPreferencesImpl(
				portletSharedSearchSettings.getPortletPreferences());

		SearchRequestBuilder searchRequestBuilder =
			portletSharedSearchSettings.getFederatedSearchRequestBuilder(
				searchResultsPortletPreferences.getFederatedSearchKey());

		_paginate(
			searchResultsPortletPreferences, portletSharedSearchSettings,
			searchRequestBuilder);

		if (searchResultsPortletPreferences.isHighlightEnabled()) {
			searchRequestBuilder.highlightEnabled(true);

			String[] fieldsToDisplay = SearchStringUtil.splitAndUnquote(
				searchResultsPortletPreferences.getFieldsToDisplay());

			searchRequestBuilder.highlightFields(fieldsToDisplay);
		}

		searchRequestBuilder.withSearchContext(
			searchContext -> searchContext.setAttribute(
				SearchContextAttributes.ATTRIBUTE_KEY_EXECUTE_SEARCH,
				Boolean.TRUE));
	}

	@Reference
	protected SearchRequestBuilderFactory searchRequestBuilderFactory;

	private SearchResultsPortletInstanceConfiguration
		_getSearchResultsPortletInstanceConfiguration(
			PortletSharedSearchSettings portletSharedSearchSettings) {

		try {
			ThemeDisplay themeDisplay =
				portletSharedSearchSettings.getThemeDisplay();

			return _configurationProvider.getPortletInstanceConfiguration(
				SearchResultsPortletInstanceConfiguration.class,
				themeDisplay.getLayout(),
				portletSharedSearchSettings.getPortletId());
		}
		catch (ConfigurationException configurationException) {
			throw new RuntimeException(configurationException);
		}
	}

	private void _paginate(
		SearchResultsPortletPreferences searchResultsPortletPreferences,
		PortletSharedSearchSettings portletSharedSearchSettings,
		SearchRequestBuilder searchRequestBuilder) {

		String paginationStartParameterName =
			searchResultsPortletPreferences.getPaginationStartParameterName();

		portletSharedSearchSettings.setPaginationStartParameterName(
			paginationStartParameterName);
		searchRequestBuilder.paginationStartParameterName(
			paginationStartParameterName);

		int paginationDelta = Math.min(
			GetterUtil.getInteger(
				portletSharedSearchSettings.getParameter(
					searchResultsPortletPreferences.
						getPaginationDeltaParameterName()),
				searchResultsPortletPreferences.getPaginationDelta()),
			PropsValues.SEARCH_CONTAINER_PAGE_MAX_DELTA);

		portletSharedSearchSettings.setPaginationDelta(paginationDelta);

		SearchContext searchContext = searchRequestBuilder.withSearchContextGet(
			Function.identity());

		SearchResultsPortletInstanceConfiguration
			searchResultsPortletInstanceConfiguration =
				_getSearchResultsPortletInstanceConfiguration(
					portletSharedSearchSettings);

		int maximumSearchDepth = Integer.MAX_VALUE;
		int resultCountAccuracyLimit = RESULT_COUNT_ACCURACY_LIMIT;

		if (FeatureFlagManagerUtil.isEnabled(
				searchContext.getCompanyId(), "LPD-64988")) {

			maximumSearchDepth = Math.min(
				GetterUtil.getInteger(
					searchContext.getAttribute(
						_ATTRIBUTE_KEY_MAXIMUM_SEARCH_DEPTH),
					Integer.MAX_VALUE),
				searchResultsPortletInstanceConfiguration.maximumSearchDepth());

			SearchEngineInformation searchEngineInformation =
				_searchEngineInformationSnapshot.get();

			if (searchEngineInformation != null) {
				maximumSearchDepth = Math.min(
					maximumSearchDepth,
					searchEngineInformation.getIndexMaxResultWindow());
			}

			resultCountAccuracyLimit = maximumSearchDepth;

			searchContext.setAttribute(
				_ATTRIBUTE_KEY_MAXIMUM_SEARCH_DEPTH, maximumSearchDepth);
		}

		if (FeatureFlagManagerUtil.isEnabled(
				searchContext.getCompanyId(), "LPD-98858") &&
			searchResultsPortletInstanceConfiguration.
				limitResultCountAccuracy()) {

			searchContext.setAttribute(
				SearchContextAttributes.
					ATTRIBUTE_KEY_LIMIT_RESULT_COUNT_ACCURACY,
				Boolean.TRUE);

			searchRequestBuilder.facetSampleSize(
				FACET_SAMPLE_SIZE
			).trackTotalHitsLimit(
				resultCountAccuracyLimit
			);
		}

		int paginationStart = GetterUtil.getInteger(
			portletSharedSearchSettings.getParameter(
				paginationStartParameterName));

		int[] startAndEnd = SearchPaginationUtil.calculateStartAndEnd(
			paginationStart, paginationDelta);

		if (startAndEnd[1] > maximumSearchDepth) {
			startAndEnd = SearchPaginationUtil.calculateStartAndEnd(
				startAndEnd[0], startAndEnd[1], maximumSearchDepth);

			paginationStart = Math.min(
				paginationStart, (startAndEnd[0] / paginationDelta) + 1);
		}

		searchContext.setEnd(startAndEnd[1]);
		searchContext.setStart(startAndEnd[0]);

		if (paginationStart > 0) {
			portletSharedSearchSettings.setPaginationStart(paginationStart);
		}
	}

	private static final String _ATTRIBUTE_KEY_MAXIMUM_SEARCH_DEPTH =
		"searchResults.maximumSearchDepth";

	private static final Snapshot<SearchEngineInformation>
		_searchEngineInformationSnapshot = new Snapshot<>(
			SearchResultsPortletSharedSearchContributor.class,
			SearchEngineInformation.class, null, true);

	@Reference
	private ConfigurationProvider _configurationProvider;

}