/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch8.internal;

import com.liferay.portal.kernel.exception.SystemException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.search.BaseIndexWriter;
import com.liferay.portal.kernel.search.BooleanClauseOccur;
import com.liferay.portal.kernel.search.BooleanQuery;
import com.liferay.portal.kernel.search.Document;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.MatchAllQuery;
import com.liferay.portal.kernel.search.ReindexCacheThreadLocal;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.search.filter.BooleanFilter;
import com.liferay.portal.kernel.search.filter.TermFilter;
import com.liferay.portal.kernel.search.suggest.SpellCheckIndexWriter;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.search.elasticsearch8.internal.configuration.ElasticsearchConfigurationWrapper;
import com.liferay.portal.search.elasticsearch8.internal.logging.ElasticsearchExceptionHandler;
import com.liferay.portal.search.elasticsearch8.internal.util.DocumentTypes;
import com.liferay.portal.search.engine.adapter.SearchEngineAdapter;
import com.liferay.portal.search.engine.adapter.document.BulkDocumentRequest;
import com.liferay.portal.search.engine.adapter.document.BulkDocumentResponse;
import com.liferay.portal.search.engine.adapter.document.DeleteByQueryDocumentRequest;
import com.liferay.portal.search.engine.adapter.document.DeleteDocumentRequest;
import com.liferay.portal.search.engine.adapter.document.IndexDocumentRequest;
import com.liferay.portal.search.engine.adapter.document.UpdateDocumentRequest;
import com.liferay.portal.search.engine.adapter.index.RefreshIndexRequest;
import com.liferay.portal.search.index.IndexNameBuilder;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * @author Michael C. Han
 * @author Milen Dyankov
 */
public class ElasticsearchIndexWriter extends BaseIndexWriter {

	public ElasticsearchIndexWriter(
		CompanyLocalService companyLocalService,
		ElasticsearchConfigurationWrapper elasticsearchConfigurationWrapper,
		IndexNameBuilder indexNameBuilder,
		SearchEngineAdapter searchEngineAdapter,
		SpellCheckIndexWriter spellCheckIndexWriter) {

		_companyLocalService = companyLocalService;
		_elasticsearchConfigurationWrapper = elasticsearchConfigurationWrapper;
		_indexNameBuilder = indexNameBuilder;
		_searchEngineAdapter = searchEngineAdapter;
		_spellCheckIndexWriter = spellCheckIndexWriter;
	}

	@Override
	public void addDocument(SearchContext searchContext, Document document) {
		for (String indexName : _getIndexNames(searchContext)) {
			IndexDocumentRequest indexDocumentRequest =
				new IndexDocumentRequest(indexName, document);

			indexDocumentRequest.setType(DocumentTypes.LIFERAY);

			if (searchContext.isCommitImmediately()) {
				indexDocumentRequest.setRefresh(true);
			}

			try {
				_searchEngineAdapter.execute(indexDocumentRequest);
			}
			catch (RuntimeException runtimeException) {
				if (_elasticsearchConfigurationWrapper.logExceptionsOnly()) {
					_log.error(runtimeException);
				}
				else {
					throw runtimeException;
				}
			}
		}
	}

	@Override
	public void addDocuments(
		SearchContext searchContext, Collection<Document> documents) {

		BulkDocumentRequest bulkDocumentRequest = new BulkDocumentRequest();

		if (searchContext.isCommitImmediately()) {
			bulkDocumentRequest.setRefresh(true);
		}

		for (String indexName : _getIndexNames(searchContext)) {
			documents.forEach(
				document -> {
					IndexDocumentRequest indexDocumentRequest =
						new IndexDocumentRequest(indexName, document);

					indexDocumentRequest.setType(DocumentTypes.LIFERAY);

					bulkDocumentRequest.addBulkableDocumentRequest(
						indexDocumentRequest);
				});
		}

		_executeBulkDocumentRequest(bulkDocumentRequest, "Bulk add failed");
	}

	@Override
	public void commit(SearchContext searchContext) {
		for (String indexName : _getIndexNames(searchContext)) {
			RefreshIndexRequest refreshIndexRequest = new RefreshIndexRequest(
				indexName);

			try {
				_searchEngineAdapter.execute(refreshIndexRequest);
			}
			catch (RuntimeException runtimeException) {
				if (_elasticsearchConfigurationWrapper.logExceptionsOnly()) {
					_log.error(runtimeException);
				}
				else {
					throw runtimeException;
				}
			}
		}
	}

	@Override
	public void deleteDocument(SearchContext searchContext, String uid) {
		for (String indexName : _getIndexNames(searchContext)) {
			DeleteDocumentRequest deleteDocumentRequest =
				new DeleteDocumentRequest(indexName, uid);

			if (searchContext.isCommitImmediately()) {
				deleteDocumentRequest.setRefresh(true);
			}

			deleteDocumentRequest.setType(DocumentTypes.LIFERAY);

			try {
				_searchEngineAdapter.execute(deleteDocumentRequest);
			}
			catch (RuntimeException runtimeException) {
				ElasticsearchExceptionHandler elasticsearchExceptionHandler =
					new ElasticsearchExceptionHandler(
						_log,
						_elasticsearchConfigurationWrapper.logExceptionsOnly());

				elasticsearchExceptionHandler.handleDeleteDocumentException(
					runtimeException);
			}
		}
	}

	@Override
	public void deleteDocuments(
		SearchContext searchContext, Collection<String> uids) {

		BulkDocumentRequest bulkDocumentRequest = new BulkDocumentRequest();

		if (searchContext.isCommitImmediately()) {
			bulkDocumentRequest.setRefresh(true);
		}

		for (String indexName : _getIndexNames(searchContext)) {
			uids.forEach(
				uid -> {
					DeleteDocumentRequest deleteDocumentRequest =
						new DeleteDocumentRequest(indexName, uid);

					deleteDocumentRequest.setType(DocumentTypes.LIFERAY);

					bulkDocumentRequest.addBulkableDocumentRequest(
						deleteDocumentRequest);
				});
		}

		_executeBulkDocumentRequest(bulkDocumentRequest, "Bulk delete failed");
	}

	@Override
	public void deleteEntityDocuments(
		SearchContext searchContext, String className) {

		for (String indexName : _getIndexNames(searchContext)) {
			try {
				BooleanQuery booleanQuery = new BooleanQuery();

				booleanQuery.add(new MatchAllQuery(), BooleanClauseOccur.MUST);

				BooleanFilter booleanFilter = new BooleanFilter();

				booleanFilter.add(
					new TermFilter(Field.ENTRY_CLASS_NAME, className),
					BooleanClauseOccur.MUST);

				booleanQuery.setPreBooleanFilter(booleanFilter);

				DeleteByQueryDocumentRequest deleteByQueryDocumentRequest =
					new DeleteByQueryDocumentRequest(booleanQuery, indexName);

				if (searchContext.isCommitImmediately()) {
					deleteByQueryDocumentRequest.setRefresh(true);
				}

				_searchEngineAdapter.execute(deleteByQueryDocumentRequest);
			}
			catch (RuntimeException runtimeException) {
				if (_elasticsearchConfigurationWrapper.logExceptionsOnly()) {
					_log.error(runtimeException);
				}
				else {
					throw runtimeException;
				}
			}
		}
	}

	@Override
	public void partiallyUpdateDocument(
		SearchContext searchContext, Document document) {

		for (String indexName : _getIndexNames(searchContext)) {
			UpdateDocumentRequest updateDocumentRequest =
				new UpdateDocumentRequest(
					indexName, document.getUID(), document);

			updateDocumentRequest.setType(DocumentTypes.LIFERAY);

			if (searchContext.isCommitImmediately()) {
				updateDocumentRequest.setRefresh(true);
			}

			updateDocumentRequest.setUpsert(true);

			try {
				_searchEngineAdapter.execute(updateDocumentRequest);
			}
			catch (RuntimeException runtimeException) {
				if (_elasticsearchConfigurationWrapper.logExceptionsOnly()) {
					_log.error(runtimeException);
				}
				else {
					throw runtimeException;
				}
			}
		}
	}

	@Override
	public void partiallyUpdateDocuments(
		SearchContext searchContext, Collection<Document> documents) {

		BulkDocumentRequest bulkDocumentRequest = new BulkDocumentRequest();

		if (searchContext.isCommitImmediately()) {
			bulkDocumentRequest.setRefresh(true);
		}

		for (String indexName : _getIndexNames(searchContext)) {
			documents.forEach(
				document -> {
					UpdateDocumentRequest updateDocumentRequest =
						new UpdateDocumentRequest(
							indexName, document.getUID(), document);

					updateDocumentRequest.setType(DocumentTypes.LIFERAY);

					bulkDocumentRequest.addBulkableDocumentRequest(
						updateDocumentRequest);
				});
		}

		_executeBulkDocumentRequest(
			bulkDocumentRequest, "Bulk partial update failed");
	}

	@Override
	public void updateDocument(SearchContext searchContext, Document document) {
		BulkDocumentRequest bulkDocumentRequest = new BulkDocumentRequest();

		if (searchContext.isCommitImmediately()) {
			bulkDocumentRequest.setRefresh(true);
		}

		for (String indexName : _getIndexNames(searchContext)) {
			DeleteDocumentRequest deleteDocumentRequest =
				new DeleteDocumentRequest(indexName, document.getUID());

			deleteDocumentRequest.setType(DocumentTypes.LIFERAY);

			bulkDocumentRequest.addBulkableDocumentRequest(
				deleteDocumentRequest);

			IndexDocumentRequest indexDocumentRequest =
				new IndexDocumentRequest(indexName, document);

			indexDocumentRequest.setType(DocumentTypes.LIFERAY);

			bulkDocumentRequest.addBulkableDocumentRequest(
				indexDocumentRequest);
		}

		_executeBulkDocumentRequest(bulkDocumentRequest, "Update failed");
	}

	@Override
	public void updateDocuments(
		SearchContext searchContext, Collection<Document> documents) {

		BulkDocumentRequest bulkDocumentRequest = new BulkDocumentRequest();

		if (searchContext.isCommitImmediately()) {
			bulkDocumentRequest.setRefresh(true);
		}

		boolean fullMode = ReindexCacheThreadLocal.isFullMode();

		for (String indexName : _getIndexNames(searchContext)) {
			documents.forEach(
				document -> {
					if (!fullMode) {
						DeleteDocumentRequest deleteDocumentRequest =
							new DeleteDocumentRequest(
								indexName, document.getUID());

						deleteDocumentRequest.setType(DocumentTypes.LIFERAY);

						bulkDocumentRequest.addBulkableDocumentRequest(
							deleteDocumentRequest);
					}

					IndexDocumentRequest indexDocumentRequest =
						new IndexDocumentRequest(indexName, document);

					indexDocumentRequest.setType(DocumentTypes.LIFERAY);

					bulkDocumentRequest.addBulkableDocumentRequest(
						indexDocumentRequest);
				});
		}

		_executeBulkDocumentRequest(bulkDocumentRequest, "Bulk update failed");
	}

	@Override
	protected SpellCheckIndexWriter getSpellCheckIndexWriter() {
		return _spellCheckIndexWriter;
	}

	private void _executeBulkDocumentRequest(
		BulkDocumentRequest bulkDocumentRequest, String failureMessage) {

		BulkDocumentResponse bulkDocumentResponse = null;

		try {
			bulkDocumentResponse = _searchEngineAdapter.execute(
				bulkDocumentRequest);
		}
		catch (RuntimeException runtimeException) {
			if (_elasticsearchConfigurationWrapper.logExceptionsOnly()) {
				_log.error(runtimeException);
			}
			else {
				throw runtimeException;
			}
		}

		if ((bulkDocumentResponse != null) &&
			bulkDocumentResponse.hasErrors()) {

			if (_elasticsearchConfigurationWrapper.logExceptionsOnly()) {
				_log.error(failureMessage);
			}
			else {
				throw new SystemException(failureMessage);
			}
		}
	}

	private String _getIndexNameNext(long companyId) {
		Company company = _companyLocalService.fetchCompany(companyId);

		if (company == null) {
			return null;
		}

		String indexNameNext = company.getIndexNameNext();

		if (Validator.isBlank(indexNameNext)) {
			return null;
		}

		return indexNameNext;
	}

	private Set<String> _getIndexNames(SearchContext searchContext) {
		Set<String> indexNames = new HashSet<>();

		String indexNameCurrent = _indexNameBuilder.getIndexName(
			searchContext.getCompanyId());

		indexNames.add(indexNameCurrent);

		String indexNameNext = _getIndexNameNext(searchContext.getCompanyId());

		if (indexNameNext != null) {
			indexNames.add(indexNameNext);
		}

		return indexNames;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ElasticsearchIndexWriter.class);

	private final CompanyLocalService _companyLocalService;
	private final ElasticsearchConfigurationWrapper
		_elasticsearchConfigurationWrapper;
	private final IndexNameBuilder _indexNameBuilder;
	private final SearchEngineAdapter _searchEngineAdapter;
	private final SpellCheckIndexWriter _spellCheckIndexWriter;

}