/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch8.internal.index;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.indices.CloseIndexRequest;
import co.elastic.clients.elasticsearch.indices.CreateIndexRequest;
import co.elastic.clients.elasticsearch.indices.CreateIndexResponse;
import co.elastic.clients.elasticsearch.indices.DeleteIndexRequest;
import co.elastic.clients.elasticsearch.indices.ElasticsearchIndicesClient;
import co.elastic.clients.elasticsearch.indices.ExistsRequest;
import co.elastic.clients.elasticsearch.indices.GetAliasRequest;
import co.elastic.clients.elasticsearch.indices.GetAliasResponse;
import co.elastic.clients.elasticsearch.indices.IndexSettings;
import co.elastic.clients.elasticsearch.indices.OpenRequest;
import co.elastic.clients.elasticsearch.indices.PutIndicesSettingsRequest;
import co.elastic.clients.json.JsonpMapper;
import co.elastic.clients.transport.endpoints.BooleanResponse;

import com.liferay.osgi.service.tracker.collections.ActivationScope;
import com.liferay.osgi.service.tracker.collections.EagerServiceTrackerCustomizer;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.petra.io.unsync.UnsyncStringReader;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.search.elasticsearch8.internal.configuration.ElasticsearchConfigurationWrapper;
import com.liferay.portal.search.elasticsearch8.internal.connection.ElasticsearchConnectionManager;
import com.liferay.portal.search.elasticsearch8.internal.connection.ElasticsearchConnectionNotInitializedException;
import com.liferay.portal.search.elasticsearch8.internal.index.constants.IndexSettingsConstants;
import com.liferay.portal.search.elasticsearch8.internal.settings.SettingsHelper;
import com.liferay.portal.search.elasticsearch8.internal.util.JsonpUtil;
import com.liferay.portal.search.elasticsearch8.internal.util.ResourceUtil;
import com.liferay.portal.search.engine.SearchEngineInformation;
import com.liferay.portal.search.index.IndexNameBuilder;
import com.liferay.portal.search.spi.index.configuration.contributor.CompanyIndexMappingsContributor;
import com.liferay.portal.search.spi.index.configuration.contributor.CompanyIndexSettingsContributor;
import com.liferay.portal.search.spi.index.listener.CompanyIndexListener;

import jakarta.json.spi.JsonProvider;

import java.io.IOException;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;

/**
 * @author João Victor Alves
 */
public class CompanyIndexHelper {

	public CompanyIndexHelper(
		ActivationScope activationScope, BundleContext bundleContext,
		CompanyLocalService companyLocalService,
		ElasticsearchConfigurationWrapper elasticsearchConfigurationWrapper,
		ElasticsearchConnectionManager elasticsearchConnectionManager,
		IndexNameBuilder indexNameBuilder, JSONFactory jsonFactory,
		SearchEngineInformation searchEngineInformation) {

		_companyLocalService = companyLocalService;
		_elasticsearchConfigurationWrapper = elasticsearchConfigurationWrapper;
		_elasticsearchConnectionManager = elasticsearchConnectionManager;
		_indexNameBuilder = indexNameBuilder;
		_jsonFactory = jsonFactory;
		_searchEngineInformation = searchEngineInformation;

		_companyIndexListenerServiceTrackerList = activationScope.add(
			ServiceTrackerListFactory.open(
				bundleContext, CompanyIndexListener.class));
		_companyIndexMappingsContributorServiceTrackerList =
			activationScope.add(
				_openServiceTrackerList(
					bundleContext, CompanyIndexMappingsContributor.class,
					this::_processCompanyIndexMappingsContributor));
		_companyIndexSettingsContributorServiceTrackerList =
			activationScope.add(
				_openServiceTrackerList(
					bundleContext, CompanyIndexSettingsContributor.class,
					this::_processCompanyIndexSettingsContributor));
	}

	public void createIndex(
		long companyId, ElasticsearchIndicesClient elasticsearchIndicesClient,
		String indexName) {

		CreateIndexRequest.Builder builder = new CreateIndexRequest.Builder(
		).index(
			indexName
		);

		_setSettings(builder, companyId);

		MappingsHelper mappingsHelper = new MappingsHelper(
			elasticsearchIndicesClient, indexName, _jsonFactory,
			_elasticsearchConnectionManager.getJsonpMapper(null),
			_elasticsearchConfigurationWrapper.overrideTypeMappings(),
			_searchEngineInformation);

		mappingsHelper.setDefaultOrOverrideMappings(builder);

		try {
			CreateIndexResponse createIndexResponse =
				elasticsearchIndicesClient.create(builder.build());

			JsonpUtil.logInfoResponse(createIndexResponse, _log);
		}
		catch (IOException ioException) {
			throw new RuntimeException(ioException);
		}

		_putNondefaultMappings(mappingsHelper);

		_executeCompanyIndexListenersAfterCreate(indexName);
	}

	public void deleteIndex(
		long companyId, ElasticsearchIndicesClient elasticsearchIndicesClient,
		String indexName, boolean resetBothIndexNames) {

		_executeCompanyIndexListenersBeforeDelete(indexName);

		try {
			JsonpUtil.logInfoResponse(
				elasticsearchIndicesClient.delete(
					DeleteIndexRequest.of(
						deleteIndexRequest -> deleteIndexRequest.index(
							indexName))),
				_log);

			if (companyId != CompanyConstants.SYSTEM) {
				if (resetBothIndexNames) {
					_companyLocalService.updateIndexNames(
						companyId, null, null);
				}
				else {
					_companyLocalService.updateIndexNameNext(companyId, null);
				}
			}
		}
		catch (PortalException portalException) {
			if (_log.isInfoEnabled()) {
				_log.info(
					"Unable to update company index names", portalException);
			}
		}
		catch (Exception exception) {
			throw new RuntimeException(exception);
		}
	}

	public String fetchIndexName(
			long companyId,
			ElasticsearchIndicesClient elasticsearchIndicesClient)
		throws IOException {

		GetAliasResponse getAliasResponse = elasticsearchIndicesClient.getAlias(
			GetAliasRequest.of(
				getAliasRequest -> getAliasRequest.ignoreUnavailable(
					true
				).index(
					getIndexName(companyId)
				)));

		List<String> indexNames = ListUtil.fromMapKeys(
			getAliasResponse.result());

		if (indexNames.isEmpty()) {
			return null;
		}

		return indexNames.get(0);
	}

	public Set<Long> getCompanyIds() {
		return _companyIds;
	}

	public String getIndexName(long companyId) {
		return _indexNameBuilder.getIndexName(companyId);
	}

	public boolean hasIndex(
		ElasticsearchIndicesClient elasticsearchIndicesClient,
		String indexName) {

		try {
			BooleanResponse booleanResponse = elasticsearchIndicesClient.exists(
				ExistsRequest.of(
					existRequest -> existRequest.index(indexName)));

			return booleanResponse.value();
		}
		catch (IOException ioException) {
			throw new RuntimeException(ioException);
		}
	}

	public void registerCompanyId(long companyId) {
		_companyIds.add(companyId);
	}

	public void unregisterCompanyId(long companyId) {
		_companyIds.remove(companyId);
	}

	public void updateIndex(
		long companyId, ElasticsearchIndicesClient elasticsearchIndicesClient,
		String indexName) {

		_updateSettings(companyId, elasticsearchIndicesClient, indexName);

		MappingsHelper mappingsHelper = new MappingsHelper(
			elasticsearchIndicesClient, indexName, _jsonFactory,
			_elasticsearchConnectionManager.getJsonpMapper(null),
			_elasticsearchConfigurationWrapper.overrideTypeMappings(),
			_searchEngineInformation);

		mappingsHelper.putDefaultOrOverrideMappings();

		_putNondefaultMappings(mappingsHelper);
	}

	private PutIndicesSettingsRequest _buildPutIndicesSettingsRequest(
		String indexName, String settings) {

		PutIndicesSettingsRequest.Builder builder =
			new PutIndicesSettingsRequest.Builder(
			).index(
				indexName
			);

		builder.settings(_getIndexSettings(settings));

		return builder.build();
	}

	private void _executeCompanyIndexListenerAfterCreate(
		CompanyIndexListener companyIndexListener, String indexName) {

		try {
			companyIndexListener.onAfterCreate(indexName);
		}
		catch (Throwable throwable) {
			_log.error(
				StringBundler.concat(
					"Unable to apply listener ", companyIndexListener,
					" after creating index ", indexName),
				throwable);
		}
	}

	private void _executeCompanyIndexListenerBeforeDelete(
		CompanyIndexListener companyIndexListener, String indexName) {

		try {
			companyIndexListener.onBeforeDelete(indexName);
		}
		catch (Throwable throwable) {
			_log.error(
				StringBundler.concat(
					"Unable to apply listener ", companyIndexListener,
					" before deleting index ", indexName),
				throwable);
		}
	}

	private void _executeCompanyIndexListenersAfterCreate(String indexName) {
		for (CompanyIndexListener companyIndexListener :
				_companyIndexListenerServiceTrackerList) {

			_executeCompanyIndexListenerAfterCreate(
				companyIndexListener, indexName);
		}
	}

	private void _executeCompanyIndexListenersBeforeDelete(String indexName) {
		for (CompanyIndexListener companyIndexListener :
				_companyIndexListenerServiceTrackerList) {

			_executeCompanyIndexListenerBeforeDelete(
				companyIndexListener, indexName);
		}
	}

	private ElasticsearchIndicesClient _getElasticsearchIndicesClient() {
		try {
			ElasticsearchClient elasticsearchClient =
				_elasticsearchConnectionManager.getElasticsearchClient();

			return elasticsearchClient.indices();
		}
		catch (ElasticsearchConnectionNotInitializedException
					elasticsearchConnectionNotInitializedException) {

			_log.error(elasticsearchConnectionNotInitializedException);
		}

		return null;
	}

	private IndexSettings _getIndexSettings(String settingsJSON) {
		JsonpMapper jsonpMapper =
			_elasticsearchConnectionManager.getJsonpMapper(null);

		JsonProvider jsonProvider = jsonpMapper.jsonProvider();

		return IndexSettings._DESERIALIZER.deserialize(
			jsonProvider.createParser(new UnsyncStringReader(settingsJSON)),
			jsonpMapper);
	}

	private void _loadAdditionalSettings(
		long companyId, SettingsHelper settingsHelper,
		boolean includeStaticProperties) {

		_loadContributedSettings(companyId, settingsHelper);

		_loadConfigurationSettings(settingsHelper, includeStaticProperties);

		if (Validator.isNotNull(
				settingsHelper.get("index.number_of_replicas"))) {

			settingsHelper.put("index.auto_expand_replicas", false);
		}
	}

	private void _loadConfigurationSettings(
		SettingsHelper settingsHelper, boolean includeStaticProperties) {

		settingsHelper.put(
			"index.max_result_window",
			String.valueOf(
				_elasticsearchConfigurationWrapper.indexMaxResultWindow()));
		settingsHelper.put(
			"index.number_of_replicas",
			_elasticsearchConfigurationWrapper.indexNumberOfReplicas());

		if (includeStaticProperties) {
			settingsHelper.put(
				"index.number_of_shards",
				_elasticsearchConfigurationWrapper.indexNumberOfShards());
		}

		settingsHelper.loadFromSource(
			_elasticsearchConfigurationWrapper.additionalIndexConfigurations());
	}

	private void _loadContributedSettings(
		long companyId, SettingsHelper settingsHelper) {

		for (CompanyIndexSettingsContributor companyIndexSettingsContributor :
				_companyIndexSettingsContributorServiceTrackerList) {

			settingsHelper.loadFromSource(
				companyIndexSettingsContributor.contributeSettings(companyId));
		}
	}

	private void _loadDefaultSettings(SettingsHelper settingsHelper) {
		settingsHelper.loadFromSource(
			ResourceUtil.getResourceAsString(
				getClass(), IndexSettingsConstants.INDEX_SETTINGS_FILE_NAME));
	}

	private <T> ServiceTrackerList<T> _openServiceTrackerList(
		BundleContext bundleContext, Class<T> clazz, Consumer<T> consumer) {

		return ServiceTrackerListFactory.open(
			bundleContext, clazz, null,
			new EagerServiceTrackerCustomizer<T, T>() {

				@Override
				public T addingService(ServiceReference<T> serviceReference) {
					T service = bundleContext.getService(serviceReference);

					consumer.accept(service);

					return service;
				}

				@Override
				public void modifiedService(
					ServiceReference<T> serviceReference, T service) {
				}

				@Override
				public void removedService(
					ServiceReference<T> serviceReference, T service) {

					bundleContext.ungetService(serviceReference);
				}

			});
	}

	private void _processCompanyIndexMappingsContributor(
		CompanyIndexMappingsContributor companyIndexMappingsContributor) {

		ElasticsearchIndicesClient elasticsearchIndicesClient =
			_getElasticsearchIndicesClient();

		if (elasticsearchIndicesClient == null) {
			return;
		}

		String mappings = companyIndexMappingsContributor.contributeMappings();

		for (long companyId : _companyIds) {
			String indexName = getIndexName(companyId);

			MappingsHelper mappingsHelper = new MappingsHelper(
				elasticsearchIndicesClient, indexName, _jsonFactory,
				_elasticsearchConnectionManager.getJsonpMapper(null),
				_elasticsearchConfigurationWrapper.overrideTypeMappings(),
				_searchEngineInformation);

			try {
				mappingsHelper.putMappings(mappings);
			}
			catch (Exception exception) {
				_log.error(
					StringBundler.concat(
						"Unable to put mappings for index ", indexName,
						" with contributor ", companyIndexMappingsContributor),
					exception);
			}
		}
	}

	private void _processCompanyIndexSettingsContributor(
		CompanyIndexSettingsContributor companyIndexSettingsContributor) {

		ElasticsearchIndicesClient elasticsearchIndicesClient =
			_getElasticsearchIndicesClient();

		if (elasticsearchIndicesClient == null) {
			return;
		}

		for (long companyId : _companyIds) {
			SettingsHelper settingsHelper = new SettingsHelper();

			settingsHelper.loadFromSource(
				companyIndexSettingsContributor.contributeSettings(companyId));

			JSONObject settingsJSONObject =
				settingsHelper.getSettingsJSONObject();

			if (SetUtil.isEmpty(settingsJSONObject.keySet())) {
				continue;
			}

			String indexName = getIndexName(companyId);

			try {
				elasticsearchIndicesClient.close(
					CloseIndexRequest.of(
						closeIndexRequest -> closeIndexRequest.index(
							indexName)));

				elasticsearchIndicesClient.putSettings(
					_buildPutIndicesSettingsRequest(
						indexName, settingsJSONObject.toString()));

				elasticsearchIndicesClient.open(
					OpenRequest.of(
						openRequest -> openRequest.index(indexName)));
			}
			catch (Exception exception) {
				_log.error(
					StringBundler.concat(
						"Unable to put settings for index ", indexName,
						" with contributor ", companyIndexSettingsContributor),
					exception);
			}
		}
	}

	private void _putAdditionalMappings(MappingsHelper mappingsHelper) {
		if (Validator.isNull(
				_elasticsearchConfigurationWrapper.additionalTypeMappings())) {

			return;
		}

		mappingsHelper.putMappings(
			_elasticsearchConfigurationWrapper.additionalTypeMappings());
	}

	private void _putContributedMappings(MappingsHelper mappingsHelper) {
		for (CompanyIndexMappingsContributor companyIndexMappingsContributor :
				_companyIndexMappingsContributorServiceTrackerList) {

			mappingsHelper.putMappings(
				companyIndexMappingsContributor.contributeMappings());
		}
	}

	private void _putNondefaultMappings(MappingsHelper mappingsHelper) {
		if (Validator.isNotNull(
				_elasticsearchConfigurationWrapper.overrideTypeMappings())) {

			return;
		}

		_putContributedMappings(mappingsHelper);

		_putAdditionalMappings(mappingsHelper);
	}

	private void _setSettings(
		CreateIndexRequest.Builder builder, long companyId) {

		SettingsHelper settingsHelper = new SettingsHelper();

		_loadDefaultSettings(settingsHelper);

		_loadAdditionalSettings(companyId, settingsHelper, true);

		builder.settings(
			_getIndexSettings(
				String.valueOf(settingsHelper.getSettingsJSONObject())));
	}

	private void _updateSettings(
		long companyId, ElasticsearchIndicesClient elasticsearchIndicesClient,
		String indexName) {

		SettingsHelper settingsHelper = new SettingsHelper();

		_loadDefaultSettings(settingsHelper);

		_loadAdditionalSettings(companyId, settingsHelper, false);

		JSONObject settingsJSONObject = settingsHelper.getSettingsJSONObject();

		try {
			elasticsearchIndicesClient.close(
				CloseIndexRequest.of(
					closeIndexRequest -> closeIndexRequest.index(indexName)));

			elasticsearchIndicesClient.putSettings(
				_buildPutIndicesSettingsRequest(
					indexName, settingsJSONObject.toString()));

			elasticsearchIndicesClient.open(
				OpenRequest.of(openRequest -> openRequest.index(indexName)));
		}
		catch (Exception exception) {
			_log.error(
				"Unable to put settings for index " + indexName, exception);
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CompanyIndexHelper.class);

	private final Set<Long> _companyIds = ConcurrentHashMap.newKeySet();
	private final ServiceTrackerList<CompanyIndexListener>
		_companyIndexListenerServiceTrackerList;
	private final ServiceTrackerList<CompanyIndexMappingsContributor>
		_companyIndexMappingsContributorServiceTrackerList;
	private final ServiceTrackerList<CompanyIndexSettingsContributor>
		_companyIndexSettingsContributorServiceTrackerList;
	private final CompanyLocalService _companyLocalService;
	private final ElasticsearchConfigurationWrapper
		_elasticsearchConfigurationWrapper;
	private final ElasticsearchConnectionManager
		_elasticsearchConnectionManager;
	private final IndexNameBuilder _indexNameBuilder;
	private final JSONFactory _jsonFactory;
	private final SearchEngineInformation _searchEngineInformation;

}