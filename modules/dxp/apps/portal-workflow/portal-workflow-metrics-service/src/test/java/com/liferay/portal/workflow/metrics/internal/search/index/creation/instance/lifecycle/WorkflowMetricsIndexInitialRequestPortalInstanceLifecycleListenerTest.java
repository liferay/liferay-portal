/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.metrics.internal.search.index.creation.instance.lifecycle;

import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.search.Query;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.search.capabilities.SearchCapabilities;
import com.liferay.portal.search.engine.adapter.SearchEngineAdapter;
import com.liferay.portal.search.engine.adapter.ccr.CCRRequest;
import com.liferay.portal.search.engine.adapter.ccr.CCRResponse;
import com.liferay.portal.search.engine.adapter.cluster.ClusterRequest;
import com.liferay.portal.search.engine.adapter.cluster.ClusterResponse;
import com.liferay.portal.search.engine.adapter.document.DocumentRequest;
import com.liferay.portal.search.engine.adapter.document.DocumentResponse;
import com.liferay.portal.search.engine.adapter.index.IndexRequest;
import com.liferay.portal.search.engine.adapter.index.IndexResponse;
import com.liferay.portal.search.engine.adapter.index.IndicesExistsIndexRequest;
import com.liferay.portal.search.engine.adapter.index.IndicesExistsIndexResponse;
import com.liferay.portal.search.engine.adapter.search.SearchRequest;
import com.liferay.portal.search.engine.adapter.search.SearchResponse;
import com.liferay.portal.search.engine.adapter.snapshot.SnapshotRequest;
import com.liferay.portal.search.engine.adapter.snapshot.SnapshotResponse;
import com.liferay.portal.search.index.IndexNameBuilder;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.workflow.metrics.search.index.constants.WorkflowMetricsIndexNameConstants;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class
	WorkflowMetricsIndexInitialRequestPortalInstanceLifecycleListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());

		Mockito.when(
			_searchCapabilities.isWorkflowMetricsSupported()
		).thenReturn(
			true
		);
	}

	@Test
	public void testPortalInstancePreregistered() throws Exception {
		WorkflowMetricsIndexInitialRequestPortalInstanceLifecycleListener
			workflowMetricsIndexInitialRequestPortalInstanceLifecycleListener =
				new WorkflowMetricsIndexInitialRequestPortalInstanceLifecycleListener();

		ReflectionTestUtil.setFieldValue(
			workflowMetricsIndexInitialRequestPortalInstanceLifecycleListener,
			"_indexNameBuilder", _indexNameBuilder);
		ReflectionTestUtil.setFieldValue(
			workflowMetricsIndexInitialRequestPortalInstanceLifecycleListener,
			"_searchCapabilities", _searchCapabilities);

		List<String> indexRequests = new ArrayList<>();

		ReflectionTestUtil.setFieldValue(
			workflowMetricsIndexInitialRequestPortalInstanceLifecycleListener,
			"_searchEngineAdapter",
			_createSearchEngineAdapter(
				indexRequests,
				WorkflowMetricsIndexNameConstants.SUFFIX_INSTANCE));

		Company company = Mockito.mock(Company.class);

		Mockito.when(
			company.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		workflowMetricsIndexInitialRequestPortalInstanceLifecycleListener.
			portalInstancePreregistered(company);

		Assert.assertEquals(
			Arrays.asList(
				"CreateIndexRequest " + _INDEX_NAME_PREFIX +
					WorkflowMetricsIndexNameConstants.SUFFIX_NODE,
				"CreateIndexRequest " + _INDEX_NAME_PREFIX +
					WorkflowMetricsIndexNameConstants.SUFFIX_PROCESS,
				"CreateIndexRequest " + _INDEX_NAME_PREFIX +
					WorkflowMetricsIndexNameConstants.
						SUFFIX_SLA_INSTANCE_RESULT,
				"CreateIndexRequest " + _INDEX_NAME_PREFIX +
					WorkflowMetricsIndexNameConstants.SUFFIX_SLA_TASK_RESULT,
				"CreateIndexRequest " + _INDEX_NAME_PREFIX +
					WorkflowMetricsIndexNameConstants.SUFFIX_TASK,
				"CreateIndexRequest " + _INDEX_NAME_PREFIX +
					WorkflowMetricsIndexNameConstants.SUFFIX_TRANSITION),
			indexRequests);
	}

	private SearchEngineAdapter _createSearchEngineAdapter(
		List<String> indexRequests, String... indexNameSuffixes) {

		Set<String> indexNames = new HashSet<>();

		for (String indexNameSuffix : indexNameSuffixes) {
			indexNames.add(_INDEX_NAME_PREFIX + indexNameSuffix);
		}

		return new SearchEngineAdapter() {

			@Override
			public <T extends CCRResponse> T execute(CCRRequest<T> ccrRequest) {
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

				indexRequests.add(
					clazz.getSimpleName() + " " + requestIndexNames[0]);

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

		};
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final String _INDEX_NAME_PREFIX = "liferay-" + _COMPANY_ID;

	private final IndexNameBuilder _indexNameBuilder = new IndexNameBuilder() {

		@Override
		public String getIndexName(long companyId) {
			return "liferay-" + companyId;
		}

		@Override
		public String getIndexNamePrefix() {
			return "liferay";
		}

	};

	private final SearchCapabilities _searchCapabilities = Mockito.mock(
		SearchCapabilities.class);

}