/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.metrics.internal.search.index;

import com.liferay.petra.string.CharPool;
import com.liferay.portal.kernel.json.JSONException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.search.capabilities.SearchCapabilities;
import com.liferay.portal.search.engine.adapter.SearchEngineAdapter;
import com.liferay.portal.search.engine.adapter.index.CreateIndexRequest;
import com.liferay.portal.search.engine.adapter.index.DeleteIndexRequest;
import com.liferay.portal.search.engine.adapter.index.IndicesExistsIndexRequest;
import com.liferay.portal.search.engine.adapter.index.IndicesExistsIndexResponse;
import com.liferay.portal.search.index.IndexNameBuilder;

/**
 * @author Shuyang Zhou
 */
public class WorkflowMetricsIndexUtil {

	public static boolean createIndex(
		long companyId, IndexNameBuilder indexNameBuilder,
		SearchCapabilities searchCapabilities,
		SearchEngineAdapter searchEngineAdapter,
		WorkflowMetricsIndex workflowMetricsIndex) {

		if (!searchCapabilities.isWorkflowMetricsSupported()) {
			return false;
		}

		String indexName = getIndexName(
			companyId, indexNameBuilder,
			workflowMetricsIndex.getIndexNameSuffix());

		if (_hasIndex(indexName, searchEngineAdapter)) {
			return false;
		}

		CreateIndexRequest createIndexRequest = new CreateIndexRequest(
			indexName);

		createIndexRequest.setMappings(
			_readJSON(workflowMetricsIndex.getIndexType() + "-mappings.json"));
		createIndexRequest.setSettings(_readJSON("settings.json"));

		try {
			searchEngineAdapter.execute(createIndexRequest);
		}
		catch (RuntimeException runtimeException) {
			if (_hasIndex(indexName, searchEngineAdapter)) {
				return false;
			}

			throw runtimeException;
		}

		return true;
	}

	public static void createIndexes(
		long companyId, IndexNameBuilder indexNameBuilder,
		SearchCapabilities searchCapabilities,
		SearchEngineAdapter searchEngineAdapter) {

		for (WorkflowMetricsIndex workflowMetricsIndex :
				WorkflowMetricsIndex.values()) {

			createIndex(
				companyId, indexNameBuilder, searchCapabilities,
				searchEngineAdapter, workflowMetricsIndex);
		}
	}

	public static String getIndexName(
		long companyId, IndexNameBuilder indexNameBuilder,
		String indexNameSuffix) {

		return indexNameBuilder.getIndexName(companyId) + indexNameSuffix;
	}

	public static boolean removeIndex(
		long companyId, IndexNameBuilder indexNameBuilder,
		SearchCapabilities searchCapabilities,
		SearchEngineAdapter searchEngineAdapter,
		WorkflowMetricsIndex workflowMetricsIndex) {

		if (!searchCapabilities.isWorkflowMetricsSupported()) {
			return false;
		}

		String indexName = getIndexName(
			companyId, indexNameBuilder,
			workflowMetricsIndex.getIndexNameSuffix());

		if (!_hasIndex(indexName, searchEngineAdapter)) {
			return false;
		}

		searchEngineAdapter.execute(new DeleteIndexRequest(indexName));

		return true;
	}

	public static void removeIndexes(
		long companyId, IndexNameBuilder indexNameBuilder,
		SearchCapabilities searchCapabilities,
		SearchEngineAdapter searchEngineAdapter) {

		for (WorkflowMetricsIndex workflowMetricsIndex :
				WorkflowMetricsIndex.values()) {

			boolean indexRemoved = removeIndex(
				companyId, indexNameBuilder, searchCapabilities,
				searchEngineAdapter, workflowMetricsIndex);

			if (!indexRemoved) {
				return;
			}
		}
	}

	public static WorkflowMetricsIndex toWorkflowMetricsIndex(
		String indexEntityName) {

		indexEntityName = StringUtil.toUpperCase(indexEntityName);

		return WorkflowMetricsIndex.valueOf(
			StringUtil.replace(
				indexEntityName, CharPool.DASH, CharPool.UNDERLINE));
	}

	private static boolean _hasIndex(
		String indexName, SearchEngineAdapter searchEngineAdapter) {

		IndicesExistsIndexRequest indicesExistsIndexRequest =
			new IndicesExistsIndexRequest(indexName);

		IndicesExistsIndexResponse indicesExistsIndexResponse =
			searchEngineAdapter.execute(indicesExistsIndexRequest);

		return indicesExistsIndexResponse.isExists();
	}

	private static String _readJSON(String fileName) {
		try {
			JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
				StringUtil.read(
					WorkflowMetricsIndexUtil.class,
					"/META-INF/search/" + fileName));

			return jsonObject.toString();
		}
		catch (JSONException jsonException) {
			_log.error(jsonException);
		}

		return null;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		WorkflowMetricsIndexUtil.class);

}