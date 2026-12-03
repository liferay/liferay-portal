/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.machine.learning.internal.search.index;

import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.search.Query;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.search.capabilities.SearchCapabilities;
import com.liferay.portal.search.engine.adapter.SearchEngineAdapter;
import com.liferay.portal.search.engine.adapter.ccr.CCRRequest;
import com.liferay.portal.search.engine.adapter.ccr.CCRResponse;
import com.liferay.portal.search.engine.adapter.cluster.ClusterRequest;
import com.liferay.portal.search.engine.adapter.cluster.ClusterResponse;
import com.liferay.portal.search.engine.adapter.document.DocumentRequest;
import com.liferay.portal.search.engine.adapter.document.DocumentResponse;
import com.liferay.portal.search.engine.adapter.index.CreateIndexRequest;
import com.liferay.portal.search.engine.adapter.index.CreateIndexResponse;
import com.liferay.portal.search.engine.adapter.index.IndexRequest;
import com.liferay.portal.search.engine.adapter.index.IndexResponse;
import com.liferay.portal.search.engine.adapter.index.IndicesExistsIndexRequest;
import com.liferay.portal.search.engine.adapter.index.IndicesExistsIndexResponse;
import com.liferay.portal.search.engine.adapter.search.SearchRequest;
import com.liferay.portal.search.engine.adapter.search.SearchResponse;
import com.liferay.portal.search.engine.adapter.snapshot.SnapshotRequest;
import com.liferay.portal.search.engine.adapter.snapshot.SnapshotResponse;
import com.liferay.portal.search.index.IndexNameBuilder;
import com.liferay.portal.search.spi.reindexer.IndexReindexer;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class CommerceMLIndexReindexerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testReindex() throws Exception {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());

		for (IndexReindexer.ExecutionMode executionMode :
				IndexReindexer.ExecutionMode.values()) {

			_testReindex(executionMode);
		}
	}

	private void _testReindex(IndexReindexer.ExecutionMode executionMode)
		throws Exception {

		long companyId = RandomTestUtil.randomLong();

		String indexNamePrefix = "liferay-" + companyId;

		Set<String> indexNames = SetUtil.fromArray(
			indexNamePrefix + "-commerce-ml-forecast");

		List<String> indexRequestStrings = new ArrayList<>();

		CommerceMLIndexReindexer commerceMLIndexReindexer =
			new CommerceMLIndexReindexer();

		ReflectionTestUtil.setFieldValue(
			commerceMLIndexReindexer, "_indexNameBuilder",
			new IndexNameBuilder() {

				@Override
				public String getIndexName(long companyId) {
					return "liferay-" + companyId;
				}

				@Override
				public String getIndexNamePrefix() {
					return "liferay";
				}

			});
		ReflectionTestUtil.setFieldValue(
			commerceMLIndexReindexer, "_searchCapabilities",
			new SearchCapabilities() {

				@Override
				public boolean isAnalyticsSupported() {
					return true;
				}

				@Override
				public boolean isCommerceSupported() {
					return true;
				}

				@Override
				public boolean isConcurrentModeSupported() {
					return true;
				}

				@Override
				public boolean isMCPToolSearchSupported() {
					return true;
				}

				@Override
				public boolean isResultRankingsSupported() {
					return true;
				}

				@Override
				public boolean isSearchExperiencesSupported() {
					return true;
				}

				@Override
				public boolean isSynonymsSupported() {
					return true;
				}

				@Override
				public boolean isWorkflowMetricsSupported() {
					return true;
				}

			});
		ReflectionTestUtil.setFieldValue(
			commerceMLIndexReindexer, "_searchEngineAdapter",
			new SearchEngineAdapter() {

				@Override
				public <T extends CCRResponse> T execute(
					CCRRequest<T> ccrRequest) {

					return null;
				}

				@Override
				public <T extends ClusterResponse> T execute(
					ClusterRequest<T> clusterRequest) {

					return null;
				}

				@Override
				public <S extends DocumentResponse> S execute(
					DocumentRequest<S> documentRequest) {

					return null;
				}

				@Override
				public <U extends IndexResponse> U execute(
					IndexRequest<U> indexRequest) {

					String[] requestIndexNames = indexRequest.getIndexNames();

					if (indexRequest instanceof IndicesExistsIndexRequest) {
						return (U)new IndicesExistsIndexResponse(
							indexNames.contains(requestIndexNames[0]));
					}

					Class<?> clazz = indexRequest.getClass();

					indexRequestStrings.add(
						clazz.getSimpleName() + " " + requestIndexNames[0]);

					if (indexRequest instanceof CreateIndexRequest) {
						indexNames.add(requestIndexNames[0]);

						return (U)new CreateIndexResponse(
							true, requestIndexNames[0]);
					}

					return null;
				}

				@Override
				public <V extends SearchResponse> V execute(
					SearchRequest<V> searchRequest) {

					return null;
				}

				@Override
				public <W extends SnapshotResponse> W execute(
					SnapshotRequest<W> snapshotRequest) {

					return null;
				}

				@Override
				public String getQueryString(Query query) {
					return null;
				}

			});

		commerceMLIndexReindexer.reindex(companyId, executionMode);

		Assert.assertEquals(
			Arrays.asList(
				"CreateIndexRequest " + indexNamePrefix +
					"-frequent-pattern-commerce-ml-recommendation",
				"CreateIndexRequest " + indexNamePrefix +
					"-product-content-commerce-ml-recommendation",
				"CreateIndexRequest " + indexNamePrefix +
					"-product-interaction-commerce-ml-recommendation",
				"CreateIndexRequest " + indexNamePrefix +
					"-user-commerce-ml-recommendation"),
			indexRequestStrings);
	}

}