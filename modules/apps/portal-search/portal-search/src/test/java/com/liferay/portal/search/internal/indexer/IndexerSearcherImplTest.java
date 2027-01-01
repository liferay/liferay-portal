/**
 * SPDX-FileCopyrightText: (c) 2027 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.internal.indexer;

import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.search.BooleanQuery;
import com.liferay.portal.kernel.search.Hits;
import com.liferay.portal.kernel.search.HitsImpl;
import com.liferay.portal.kernel.search.Query;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.search.hits.HitsProcessorRegistry;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.util.ProxyFactory;
import com.liferay.portal.search.internal.searcher.helper.IndexSearcherHelper;
import com.liferay.portal.search.spi.model.registrar.ModelSearchConfigurator;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class IndexerSearcherImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testSearchCount() {
		_testSearchCount(_SEARCH_COUNT, true);
		_testSearchCount(_SEARCH_LENGTH, false);
	}

	private void _testSearchCount(
		long expectedSearchCount,
		boolean searchResultPermissionFilterSuppressed) {

		PermissionThreadLocal.setPermissionChecker(
			ProxyFactory.newDummyInstance(PermissionChecker.class));

		IndexerSearcherImpl<User> indexerSearcherImpl =
			new IndexerSearcherImpl<>(
				new ModelSearchSettingsImpl(
					new ModelSearchConfigurator<User>() {

						@Override
						public String getClassName() {
							return User.class.getName();
						}

						@Override
						public boolean
							isSearchResultPermissionFilterSuppressed() {

							return searchResultPermissionFilterSuppressed;
						}

					}),
				Collections.emptyList(),
				new IndexerPermissionPostFilterImpl(
					() -> ProxyFactory.newDummyInstance(
						ModelResourcePermission.class),
					() -> null),
				searchContext -> new BooleanQuery(),
				ProxyFactory.newDummyInstance(HitsProcessorRegistry.class),
				new TestIndexSearcherHelper(), Collections.emptyList(),
				(searchResultPermissionFilterSearcher, permissionChecker) ->
					searchResultPermissionFilterSearcher::search);

		try {
			Assert.assertEquals(
				expectedSearchCount,
				indexerSearcherImpl.searchCount(new SearchContext()));
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(null);
		}
	}

	private static final int _SEARCH_COUNT = 7;

	private static final int _SEARCH_LENGTH = 5;

	private static class TestIndexSearcherHelper
		implements IndexSearcherHelper {

		@Override
		public String getQueryString(SearchContext searchContext, Query query) {
			return null;
		}

		@Override
		public Hits search(SearchContext searchContext, Query query) {
			Hits hits = new HitsImpl();

			hits.setLength(_SEARCH_LENGTH);

			return hits;
		}

		@Override
		public long searchCount(SearchContext searchContext, Query query) {
			return _SEARCH_COUNT;
		}

		@Override
		public String spellCheckKeywords(SearchContext searchContext) {
			return null;
		}

		@Override
		public Map<String, List<String>> spellCheckKeywords(
			SearchContext searchContext, int max) {

			return null;
		}

		@Override
		public String[] suggestKeywordQueries(
			SearchContext searchContext, int max) {

			return null;
		}

	}

}