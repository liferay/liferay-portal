/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.metrics.service.internal.search.index.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.scheduler.SchedulerJobConfiguration;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowThreadLocal;
import com.liferay.portal.search.document.Document;
import com.liferay.portal.search.engine.adapter.search.SearchSearchRequest;
import com.liferay.portal.search.engine.adapter.search.SearchSearchResponse;
import com.liferay.portal.search.hits.SearchHit;
import com.liferay.portal.search.hits.SearchHits;
import com.liferay.portal.search.index.IndexNameBuilder;
import com.liferay.portal.search.query.BooleanQuery;
import com.liferay.portal.search.query.QueriesUtil;
import com.liferay.portal.search.spi.model.index.contributor.ModelDocumentContributor;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.workflow.kaleo.model.KaleoInstance;
import com.liferay.portal.workflow.kaleo.model.KaleoTaskInstanceToken;
import com.liferay.portal.workflow.kaleo.service.KaleoTaskInstanceTokenLocalService;
import com.liferay.portal.workflow.metrics.model.WorkflowMetricsSLADefinition;
import com.liferay.portal.workflow.metrics.search.index.constants.WorkflowMetricsIndexNameConstants;
import com.liferay.portal.workflow.metrics.service.WorkflowMetricsSLADefinitionLocalService;
import com.liferay.portal.workflow.metrics.service.util.BaseWorkflowMetricsIndexerTestCase;
import com.liferay.portal.workflow.metrics.sla.task.WorkflowMetricsSLATaskResultProvider;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Mikel Lorza
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class SLAKaleoTaskInstanceTokenReindexerTest
	extends BaseWorkflowMetricsIndexerTestCase {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testReindex() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(
			SLAKaleoTaskInstanceTokenReindexerTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		ServiceRegistration<ModelDocumentContributor<?>> serviceRegistration =
			bundleContext.registerService(
				(Class<ModelDocumentContributor<?>>)
					(Class<?>)ModelDocumentContributor.class,
				(ModelDocumentContributor<KaleoTaskInstanceToken>)
					(document, kaleoTaskInstanceToken) -> document.addKeyword(
						"breachedSLADefinitionIds",
						_getBreachedSLADefinitionIds(
							kaleoTaskInstanceToken.
								getKaleoTaskInstanceTokenId())),
				MapUtil.singletonDictionary(
					"indexer.class.name",
					KaleoTaskInstanceToken.class.getName()));

		try {
			WorkflowMetricsSLADefinition workflowMetricsSLADefinition1 =
				_addWorkflowMetricsSLADefinition(Time.SECOND * 10);
			WorkflowMetricsSLADefinition workflowMetricsSLADefinition2 =
				_addWorkflowMetricsSLADefinition(Time.SECOND * 11);

			_addWorkflowMetricsSLADefinition(Time.DAY);

			KaleoTaskInstanceToken kaleoTaskInstanceToken1 =
				_addKaleoTaskInstanceToken();
			KaleoTaskInstanceToken kaleoTaskInstanceToken2 =
				_addKaleoTaskInstanceToken();

			_assertBreachedSLADefinitionIds(
				Collections.emptyList(), kaleoTaskInstanceToken1,
				kaleoTaskInstanceToken2);

			UnsafeRunnable<Exception> jobExecutorUnsafeRunnable =
				_schedulerJobConfiguration.getJobExecutorUnsafeRunnable();

			try (SafeCloseable safeCloseable =
					WorkflowThreadLocal.setWaitForCompletionWithSafeCloseable(
						true)) {

				jobExecutorUnsafeRunnable.run();
			}

			_assertBreachedSLADefinitionIds(
				Collections.emptyList(), kaleoTaskInstanceToken1,
				kaleoTaskInstanceToken2);

			Thread.sleep(Time.SECOND * 12);

			try (SafeCloseable safeCloseable =
					WorkflowThreadLocal.setWaitForCompletionWithSafeCloseable(
						true)) {

				jobExecutorUnsafeRunnable.run();
			}

			_assertBreachedSLADefinitionIds(
				Arrays.asList(
					workflowMetricsSLADefinition1.
						getWorkflowMetricsSLADefinitionId(),
					workflowMetricsSLADefinition2.
						getWorkflowMetricsSLADefinitionId()),
				kaleoTaskInstanceToken1, kaleoTaskInstanceToken2);

			try (SafeCloseable safeCloseable =
					WorkflowThreadLocal.setWaitForCompletionWithSafeCloseable(
						true)) {

				_kaleoTaskInstanceTokenLocalService.
					assignKaleoTaskInstanceToken(
						kaleoTaskInstanceToken2.getKaleoTaskInstanceTokenId(),
						User.class.getName(), TestPropsValues.getUserId(), null,
						ServiceContextTestUtil.getServiceContext());

				kaleoTaskInstanceToken2 =
					_kaleoTaskInstanceTokenLocalService.
						completeKaleoTaskInstanceToken(
							kaleoTaskInstanceToken2.
								getKaleoTaskInstanceTokenId(),
							ServiceContextTestUtil.getServiceContext());
			}

			Assert.assertTrue(kaleoTaskInstanceToken2.isCompleted());

			_assertBreachedSLADefinitionIds(
				Arrays.asList(
					workflowMetricsSLADefinition1.
						getWorkflowMetricsSLADefinitionId(),
					workflowMetricsSLADefinition2.
						getWorkflowMetricsSLADefinitionId()),
				kaleoTaskInstanceToken2);

			try (SafeCloseable safeCloseable =
					WorkflowThreadLocal.setWaitForCompletionWithSafeCloseable(
						true)) {

				_workflowMetricsSLADefinitionLocalService.
					deactivateWorkflowMetricsSLADefinition(
						workflowMetricsSLADefinition1.
							getWorkflowMetricsSLADefinitionId(),
						ServiceContextTestUtil.getServiceContext());
			}

			_assertBreachedSLADefinitionIds(
				Arrays.asList(
					workflowMetricsSLADefinition2.
						getWorkflowMetricsSLADefinitionId()),
				kaleoTaskInstanceToken1, kaleoTaskInstanceToken2);

			try (SafeCloseable safeCloseable =
					WorkflowThreadLocal.setWaitForCompletionWithSafeCloseable(
						true)) {

				_workflowMetricsSLADefinitionLocalService.
					updateWorkflowMetricsSLADefinition(
						workflowMetricsSLADefinition2.
							getWorkflowMetricsSLADefinitionId(),
						StringPool.BLANK, StringPool.BLANK, Time.DAY,
						workflowMetricsSLADefinition2.getName(), new String[0],
						new String[] {getInitialNodeKey(workflowDefinition)},
						new String[] {getTerminalNodeKey(workflowDefinition)},
						WorkflowConstants.STATUS_APPROVED,
						ServiceContextTestUtil.getServiceContext());
			}

			_assertBreachedSLADefinitionIds(
				Collections.emptyList(), kaleoTaskInstanceToken1,
				kaleoTaskInstanceToken2);
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	@Test
	public void testReindexWhenSLABreachIsUnchanged() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(
			SLAKaleoTaskInstanceTokenReindexerTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		Map<Long, Integer> reindexesCounts = new ConcurrentHashMap<>();

		ServiceRegistration<ModelDocumentContributor<?>> serviceRegistration =
			bundleContext.registerService(
				(Class<ModelDocumentContributor<?>>)
					(Class<?>)ModelDocumentContributor.class,
				(ModelDocumentContributor<KaleoTaskInstanceToken>)
					(document, kaleoTaskInstanceToken) -> {
						document.addKeyword(
							"breachedSLADefinitionIds",
							_getBreachedSLADefinitionIds(
								kaleoTaskInstanceToken.
									getKaleoTaskInstanceTokenId()));

						reindexesCounts.merge(
							kaleoTaskInstanceToken.
								getKaleoTaskInstanceTokenId(),
							1, Integer::sum);
					},
				MapUtil.singletonDictionary(
					"indexer.class.name",
					KaleoTaskInstanceToken.class.getName()));

		try {
			WorkflowMetricsSLADefinition workflowMetricsSLADefinition =
				_addWorkflowMetricsSLADefinition(Time.SECOND * 3);

			KaleoTaskInstanceToken kaleoTaskInstanceToken =
				_addKaleoTaskInstanceToken();

			Thread.sleep(Time.SECOND * 4);

			UnsafeRunnable<Exception> jobExecutorUnsafeRunnable =
				_schedulerJobConfiguration.getJobExecutorUnsafeRunnable();

			try (SafeCloseable safeCloseable =
					WorkflowThreadLocal.setWaitForCompletionWithSafeCloseable(
						true)) {

				jobExecutorUnsafeRunnable.run();
			}

			_assertBreachedSLADefinitionIds(
				Arrays.asList(
					workflowMetricsSLADefinition.
						getWorkflowMetricsSLADefinitionId()),
				kaleoTaskInstanceToken);

			Integer reindexesCount = reindexesCounts.get(
				kaleoTaskInstanceToken.getKaleoTaskInstanceTokenId());

			Thread.sleep(Time.SECOND * 2);

			LocalDateTime localDateTime = LocalDateTime.now();

			try (SafeCloseable safeCloseable =
					WorkflowThreadLocal.setWaitForCompletionWithSafeCloseable(
						true)) {

				jobExecutorUnsafeRunnable.run();
			}

			String indexName = _indexNameBuilder.getIndexName(
				kaleoTaskInstanceToken.getCompanyId());

			assertCount(
				booleanQuery -> booleanQuery.addMustQueryClauses(
					QueriesUtil.rangeTerm(
						"modifiedDate", true, true,
						_dateTimeFormatter.format(localDateTime), null)),
				1,
				indexName +
					WorkflowMetricsIndexNameConstants.
						SUFFIX_SLA_INSTANCE_RESULT,
				"WorkflowMetricsSLAInstanceResultType", "slaDefinitionId",
				workflowMetricsSLADefinition.
					getWorkflowMetricsSLADefinitionId());

			Assert.assertEquals(
				reindexesCount,
				reindexesCounts.get(
					kaleoTaskInstanceToken.getKaleoTaskInstanceTokenId()));
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	private KaleoTaskInstanceToken _addKaleoTaskInstanceToken()
		throws Exception {

		KaleoInstance kaleoInstance = null;

		try (SafeCloseable safeCloseable =
				WorkflowThreadLocal.setWaitForCompletionWithSafeCloseable(
					true)) {

			kaleoInstance = getKaleoInstance(addBlogsEntry());
		}

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setUserId(0);

		List<KaleoTaskInstanceToken> kaleoTaskInstanceTokens =
			_kaleoTaskInstanceTokenLocalService.getKaleoTaskInstanceTokens(
				kaleoInstance.getKaleoInstanceId(), false, -1, -1, null,
				serviceContext);

		return kaleoTaskInstanceTokens.get(0);
	}

	private WorkflowMetricsSLADefinition _addWorkflowMetricsSLADefinition(
			long duration)
		throws Exception {

		return _workflowMetricsSLADefinitionLocalService.
			addWorkflowMetricsSLADefinition(
				StringPool.BLANK, StringPool.BLANK, duration,
				RandomTestUtil.randomString(), new String[0],
				workflowDefinition.getWorkflowDefinitionId(),
				new String[] {getInitialNodeKey(workflowDefinition)},
				new String[] {getTerminalNodeKey(workflowDefinition)},
				ServiceContextTestUtil.getServiceContext());
	}

	private void _assertBreachedSLADefinitionIds(
			List<Long> expectedBreachedSLADefinitionIds,
			KaleoTaskInstanceToken kaleoTaskInstanceToken)
		throws Exception {

		SearchSearchRequest searchSearchRequest = new SearchSearchRequest();

		searchSearchRequest.setIndexNames(
			_indexNameBuilder.getIndexName(
				kaleoTaskInstanceToken.getCompanyId()));

		BooleanQuery booleanQuery = QueriesUtil.booleanQuery();

		searchSearchRequest.setQuery(
			booleanQuery.addFilterQueryClauses(
				QueriesUtil.term(
					Field.ENTRY_CLASS_NAME,
					KaleoTaskInstanceToken.class.getName()),
				QueriesUtil.term(
					Field.ENTRY_CLASS_PK,
					kaleoTaskInstanceToken.getKaleoTaskInstanceTokenId())));

		SearchSearchResponse searchSearchResponse = searchEngineAdapter.execute(
			searchSearchRequest);

		SearchHits searchHits = searchSearchResponse.getSearchHits();

		List<SearchHit> searchHitsList = searchHits.getSearchHits();

		SearchHit searchHit = searchHitsList.get(0);

		Document document = searchHit.getDocument();

		Assert.assertEquals(
			expectedBreachedSLADefinitionIds,
			document.getLongs("breachedSLADefinitionIds"));

		Assert.assertEquals(
			searchHitsList.toString(), 1, searchHitsList.size());
	}

	private void _assertBreachedSLADefinitionIds(
			List<Long> expectedBreachedSLADefinitionIds,
			KaleoTaskInstanceToken... kaleoTaskInstanceTokens)
		throws Exception {

		for (KaleoTaskInstanceToken kaleoTaskInstanceToken :
				kaleoTaskInstanceTokens) {

			_assertBreachedSLADefinitionIds(
				expectedBreachedSLADefinitionIds, kaleoTaskInstanceToken);
		}
	}

	private long[] _getBreachedSLADefinitionIds(long taskId) {
		return TransformUtil.transformToLongArray(
			_workflowMetricsSLATaskResultProvider.
				getWorkflowMetricsSLATaskResults(taskId),
			workflowMetricsSLATaskResult -> {
				if (!workflowMetricsSLATaskResult.isBreached()) {
					return null;
				}

				return workflowMetricsSLATaskResult.getSLADefinitionId();
			});
	}

	private final DateTimeFormatter _dateTimeFormatter =
		DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	@Inject
	private IndexNameBuilder _indexNameBuilder;

	@Inject
	private KaleoTaskInstanceTokenLocalService
		_kaleoTaskInstanceTokenLocalService;

	@Inject(
		filter = "component.name=com.liferay.portal.workflow.metrics.internal.scheduler.WorkflowMetricsSLAProcessSchedulerJobConfiguration"
	)
	private SchedulerJobConfiguration _schedulerJobConfiguration;

	@Inject
	private WorkflowMetricsSLADefinitionLocalService
		_workflowMetricsSLADefinitionLocalService;

	@Inject
	private WorkflowMetricsSLATaskResultProvider
		_workflowMetricsSLATaskResultProvider;

}