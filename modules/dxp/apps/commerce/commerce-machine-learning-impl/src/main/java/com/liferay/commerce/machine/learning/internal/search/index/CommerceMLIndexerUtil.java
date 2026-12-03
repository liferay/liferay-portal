/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.machine.learning.internal.search.index;

import com.liferay.commerce.machine.learning.internal.search.constants.IndexNamePatterns;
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
public class CommerceMLIndexerUtil {

	public static void createIndexes(
		long companyId, IndexNameBuilder indexNameBuilder,
		SearchCapabilities searchCapabilities,
		SearchEngineAdapter searchEngineAdapter) {

		if (!searchCapabilities.isCommerceSupported()) {
			return;
		}

		for (CommerceMLIndexer commerceMLIndexer : CommerceMLIndexer.values()) {
			_createIndex(
				commerceMLIndexer, companyId, indexNameBuilder,
				searchEngineAdapter);
		}
	}

	public static void dropIndexes(
		long companyId, IndexNameBuilder indexNameBuilder,
		SearchCapabilities searchCapabilities,
		SearchEngineAdapter searchEngineAdapter) {

		if (!searchCapabilities.isCommerceSupported()) {
			return;
		}

		for (CommerceMLIndexer commerceMLIndexer : CommerceMLIndexer.values()) {
			_dropIndex(
				commerceMLIndexer, companyId, indexNameBuilder,
				searchEngineAdapter);
		}
	}

	private static void _createIndex(
		CommerceMLIndexer commerceMLIndexer, long companyId,
		IndexNameBuilder indexNameBuilder,
		SearchEngineAdapter searchEngineAdapter) {

		String indexName = IndexNamePatterns.getIndexName(
			indexNameBuilder, commerceMLIndexer.getIndexNamePattern(),
			companyId);

		if (_hasIndex(indexName, searchEngineAdapter)) {
			if (_log.isDebugEnabled()) {
				_log.debug(String.format("Index %s already exists", indexName));
			}

			return;
		}

		CreateIndexRequest createIndexRequest = new CreateIndexRequest(
			indexName);

		createIndexRequest.setMappings(
			_readJSON(commerceMLIndexer.getIndexMappingFileName()));
		createIndexRequest.setSettings(_readJSON("settings.json"));

		searchEngineAdapter.execute(createIndexRequest);

		if (_log.isDebugEnabled()) {
			_log.debug(
				String.format("Index %s was created successfully", indexName));
		}
	}

	private static void _dropIndex(
		CommerceMLIndexer commerceMLIndexer, long companyId,
		IndexNameBuilder indexNameBuilder,
		SearchEngineAdapter searchEngineAdapter) {

		String indexName = IndexNamePatterns.getIndexName(
			indexNameBuilder, commerceMLIndexer.getIndexNamePattern(),
			companyId);

		if (!_hasIndex(indexName, searchEngineAdapter)) {
			if (_log.isDebugEnabled()) {
				_log.debug(String.format("Index %s does not exist", indexName));
			}

			return;
		}

		DeleteIndexRequest deleteIndexRequest = new DeleteIndexRequest(
			indexName);

		searchEngineAdapter.execute(deleteIndexRequest);

		if (_log.isDebugEnabled()) {
			_log.debug(
				String.format("Index %s was dropped successfully", indexName));
		}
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
					CommerceMLIndexerUtil.class,
					"/META-INF/search/" + fileName));

			return jsonObject.toString();
		}
		catch (JSONException jsonException) {
			_log.error(jsonException);
		}

		return null;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CommerceMLIndexerUtil.class);

}