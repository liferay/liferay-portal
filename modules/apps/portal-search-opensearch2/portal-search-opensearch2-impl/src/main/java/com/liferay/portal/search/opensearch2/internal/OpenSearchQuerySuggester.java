/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.opensearch2.internal;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.search.suggest.PhraseSuggester;
import com.liferay.portal.kernel.search.suggest.QuerySuggester;
import com.liferay.portal.kernel.search.suggest.Suggester;
import com.liferay.portal.kernel.search.suggest.SuggesterResult;
import com.liferay.portal.kernel.search.suggest.SuggesterResults;
import com.liferay.portal.kernel.search.suggest.TermSuggester;
import com.liferay.portal.kernel.util.Localization;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.search.engine.adapter.SearchEngineAdapter;
import com.liferay.portal.search.engine.adapter.search.SuggestSearchRequest;
import com.liferay.portal.search.engine.adapter.search.SuggestSearchResponse;
import com.liferay.portal.search.engine.adapter.search.SuggestSearchResult;
import com.liferay.portal.search.index.IndexNameBuilder;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang.time.StopWatch;

/**
 * @author Michael C. Han
 * @author Petteri Karttunen
 */
public class OpenSearchQuerySuggester implements QuerySuggester {

	public OpenSearchQuerySuggester(
		IndexNameBuilder indexNameBuilder, Localization localization,
		SearchEngineAdapter searchEngineAdapter) {

		_indexNameBuilder = indexNameBuilder;
		_localization = localization;
		_searchEngineAdapter = searchEngineAdapter;
	}

	@Override
	public String spellCheckKeywords(SearchContext searchContext) {
		Suggester suggester = _createSpellCheckSuggester(1, searchContext);

		SuggestSearchResponse suggestSearchResponse =
			_executeSuggestSearchRequest(searchContext, suggester);

		if (suggestSearchResponse == null) {
			return StringPool.BLANK;
		}

		SuggestSearchResult suggestSearchResult =
			suggestSearchResponse.getSuggesterResult(_SPELL_CHECK_REQUEST_NAME);

		if (suggestSearchResult == null) {
			return StringPool.BLANK;
		}

		return StringUtil.merge(
			_getHighestRankedSuggestions(suggestSearchResult),
			StringPool.SPACE);
	}

	@Override
	public Map<String, List<String>> spellCheckKeywords(
		SearchContext searchContext, int max) {

		Suggester suggester = _createSpellCheckSuggester(max, searchContext);

		SuggestSearchResponse suggestSearchResponse =
			_executeSuggestSearchRequest(searchContext, suggester);

		if (suggestSearchResponse == null) {
			return Collections.emptyMap();
		}

		SuggestSearchResult suggestSearchResult =
			suggestSearchResponse.getSuggesterResult(_SPELL_CHECK_REQUEST_NAME);

		if (suggestSearchResult == null) {
			return Collections.emptyMap();
		}

		Map<String, List<String>> results = new LinkedHashMap<>();

		List<SuggestSearchResult.Entry> entries =
			suggestSearchResult.getEntries();

		entries.forEach(
			suggestSearchResultEntry -> {
				List<SuggestSearchResult.Entry.Option> options =
					suggestSearchResultEntry.getOptions();

				String keyword = suggestSearchResultEntry.getText();

				List<String> words = results.computeIfAbsent(
					keyword, keywords -> new ArrayList<>());

				options.forEach(
					option -> {
						String word = option.getText();

						if (!words.contains(word)) {
							words.add(word);
						}
					});
			});

		return results;
	}

	@Override
	public SuggesterResults suggest(
		SearchContext searchContext, Suggester suggester) {

		SuggestSearchResponse suggestSearchResponse =
			_executeSuggestSearchRequest(searchContext, suggester);

		if (suggestSearchResponse == null) {
			return new SuggesterResults();
		}

		return translate(suggestSearchResponse);
	}

	@Override
	public String[] suggestKeywordQueries(
		SearchContext searchContext, int max) {

		SuggestSearchResponse suggestSearchResponse =
			_executeSuggestSearchRequest(
				searchContext, _createQuerySuggester(max, searchContext));

		if (suggestSearchResponse == null) {
			return StringPool.EMPTY_ARRAY;
		}

		SuggestSearchResult suggestSearchResult =
			suggestSearchResponse.getSuggesterResult(_KEY_WORD_REQUEST_NAME);

		if (suggestSearchResult == null) {
			return StringPool.EMPTY_ARRAY;
		}

		List<String> keywordQueries = _getHighestRankedSuggestions(
			suggestSearchResult);

		return keywordQueries.toArray(new String[0]);
	}

	protected SuggesterResults translate(
		SuggestSearchResponse suggestSearchResponse) {

		SuggesterResults suggesterResults = new SuggesterResults();

		Collection<SuggestSearchResult> suggestSearchResults =
			suggestSearchResponse.getSuggestSearchResults();

		suggestSearchResults.forEach(
			suggestSearchResult -> {
				SuggesterResult suggesterResult = new SuggesterResult(
					suggestSearchResult.getName());

				suggesterResults.addSuggesterResult(suggesterResult);

				List<SuggestSearchResult.Entry> suggestSearchResultEntries =
					suggestSearchResult.getEntries();

				suggestSearchResultEntries.forEach(
					suggestSearchResultEntry -> {
						SuggesterResult.Entry suggesterResultEntry =
							new SuggesterResult.Entry(
								suggestSearchResultEntry.getText());

						suggesterResult.addEntry(suggesterResultEntry);

						List<SuggestSearchResult.Entry.Option>
							suggestSearchResultEntryOptions =
								suggestSearchResultEntry.getOptions();

						suggestSearchResultEntryOptions.forEach(
							suggestSearchResultEntryOption -> {
								SuggesterResult.Entry.Option
									suggesterResultEntryOption =
										new SuggesterResult.Entry.Option(
											suggestSearchResultEntryOption.
												getText(),
											suggestSearchResultEntryOption.
												getScore());

								suggesterResultEntry.addOption(
									suggesterResultEntryOption);

								suggesterResultEntryOption.setFrequency(
									suggestSearchResultEntryOption.
										getFrequency());
								suggesterResultEntryOption.setHighlightedText(
									suggestSearchResultEntryOption.
										getHighlightedText());
							});
					});
			});

		return suggesterResults;
	}

	private PhraseSuggester _createQuerySuggester(
		int max, SearchContext searchContext) {

		PhraseSuggester phraseSuggester = new PhraseSuggester(
			_KEY_WORD_REQUEST_NAME,
			_localization.getLocalizedName(
				Field.KEYWORD_SEARCH, searchContext.getLanguageId()),
			searchContext.getKeywords());

		phraseSuggester.setSize(max);

		return phraseSuggester;
	}

	private Suggester _createSpellCheckSuggester(
		int max, SearchContext searchContext) {

		TermSuggester termSuggester = new TermSuggester(
			_SPELL_CHECK_REQUEST_NAME,
			_localization.getLocalizedName(
				Field.SPELL_CHECK_WORD, searchContext.getLanguageId()),
			searchContext.getKeywords());

		termSuggester.setSize(max);

		return termSuggester;
	}

	private SuggestSearchResponse _executeSuggestSearchRequest(
		SearchContext searchContext, Suggester suggester) {

		StopWatch stopWatch = new StopWatch();

		stopWatch.start();

		try {
			SuggestSearchRequest suggestSearchRequest =
				new SuggestSearchRequest(
					_indexNameBuilder.getIndexName(
						searchContext.getCompanyId()));

			suggestSearchRequest.addSuggester(suggester);

			return _searchEngineAdapter.execute(suggestSearchRequest);
		}
		catch (RuntimeException runtimeException) {
			String message = runtimeException.getMessage();

			if (message.contains("no mapping found for field")) {
				if (_log.isWarnEnabled()) {
					_log.warn("No dictionary indexed", runtimeException);
				}

				return null;
			}

			throw runtimeException;
		}
		finally {
			if (_log.isInfoEnabled()) {
				stopWatch.stop();

				_log.info(
					"Spell checked keywords in " + stopWatch.getTime() + "ms");
			}
		}
	}

	private List<String> _getHighestRankedSuggestions(
		SuggestSearchResult suggestSearchResult) {

		List<String> suggestions = new ArrayList<>();

		boolean hasDifferences = false;

		for (SuggestSearchResult.Entry suggestSearchResultEntry :
				suggestSearchResult.getEntries()) {

			List<SuggestSearchResult.Entry.Option> options =
				suggestSearchResultEntry.getOptions();

			if (!options.isEmpty()) {
				hasDifferences = true;

				for (SuggestSearchResult.Entry.Option option : options) {
					suggestions.add(option.getText());
				}
			}
			else {
				suggestions.add(suggestSearchResultEntry.getText());
			}
		}

		if (hasDifferences) {
			return suggestions;
		}

		return new ArrayList<>();
	}

	private static final String _KEY_WORD_REQUEST_NAME = "keywordQueryRequest";

	private static final String _SPELL_CHECK_REQUEST_NAME = "spellCheckRequest";

	private static final Log _log = LogFactoryUtil.getLog(
		OpenSearchQuerySuggester.class);

	private final IndexNameBuilder _indexNameBuilder;
	private final Localization _localization;
	private final SearchEngineAdapter _searchEngineAdapter;

}