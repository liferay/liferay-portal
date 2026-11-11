/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.internal.background.task;

import com.liferay.petra.concurrent.NoticeableExecutorService;
import com.liferay.petra.concurrent.NoticeableFuture;
import com.liferay.petra.executor.PortalExecutorManager;
import com.liferay.portal.kernel.search.background.task.ReindexStatusMessageSender;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.search.spi.reindexer.IndexReindexer;
import com.liferay.portal.search.spi.reindexer.IndexReindexerRegistry;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Arrays;
import java.util.Collection;
import java.util.concurrent.Callable;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Joshua Cords
 */
public class ReindexIndexReindexerBackgroundTaskExecutorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_reindexIndexReindexerBackgroundTaskExecutor =
			new ReindexIndexReindexerBackgroundTaskExecutor();

		Mockito.when(
			_indexReindexer1.isEnabled(Mockito.anyLong())
		).thenReturn(
			true
		);

		Mockito.when(
			_indexReindexer2.isEnabled(Mockito.anyLong())
		).thenReturn(
			true
		);

		Collection<IndexReindexer> indexReindexers = Arrays.asList(
			_indexReindexer1, _indexReindexer2);

		Mockito.when(
			_indexReindexerRegistry.getIndexReindexers()
		).thenReturn(
			indexReindexers
		);

		Mockito.when(
			_indexReindexerRegistry.getIndexReindexer(Mockito.anyString())
		).thenReturn(
			_indexReindexer1
		);

		Mockito.when(
			_portalExecutorManager.getPortalExecutor(Mockito.anyString())
		).thenReturn(
			_noticeableExecutorService
		);

		Mockito.when(
			_noticeableExecutorService.submit(Mockito.any(Callable.class))
		).thenAnswer(
			invocation -> {
				Callable<?> callable = invocation.getArgument(0);

				callable.call();

				return Mockito.mock(NoticeableFuture.class);
			}
		);

		ReflectionTestUtil.setFieldValue(
			_reindexIndexReindexerBackgroundTaskExecutor,
			"_indexReindexerRegistry", _indexReindexerRegistry);
		ReflectionTestUtil.setFieldValue(
			_reindexIndexReindexerBackgroundTaskExecutor,
			"_portalExecutorManager", _portalExecutorManager);
		ReflectionTestUtil.setFieldValue(
			_reindexIndexReindexerBackgroundTaskExecutor,
			"_reindexStatusMessageSender", _reindexStatusMessageSender);
	}

	@Test
	public void testDatabasePartitioning() throws Exception {
		Mockito.doAnswer(
			invocation -> {
				Assert.assertEquals(
					invocation.getArgument(0),
					CompanyThreadLocal.getCompanyId());

				return null;
			}
		).when(
			_indexReindexer1
		).reindex(
			Mockito.anyLong(), Mockito.anyString()
		);

		_reindexIndexReindexerBackgroundTaskExecutor.reindex(
			"", _COMPANY_IDS, _EXECUTION_MODE);
	}

	@Test
	public void testReindexAllClasses() throws Exception {
		_reindexIndexReindexerBackgroundTaskExecutor.reindex(
			"", _COMPANY_IDS, _EXECUTION_MODE);

		_verifyIndexerCalledOnceForEachCompany(_indexReindexer1);
		_verifyIndexerCalledOnceForEachCompany(_indexReindexer2);
	}

	@Test
	public void testReindexAllClassesWithDisabledIndexReindexer()
		throws Exception {

		Mockito.when(
			_indexReindexer2.isEnabled(_COMPANY_IDS[0])
		).thenReturn(
			false
		);

		_reindexIndexReindexerBackgroundTaskExecutor.reindex(
			"", _COMPANY_IDS, _EXECUTION_MODE);

		_verifyIndexerCalledOnceForEachCompany(_indexReindexer1);

		Mockito.verify(
			_indexReindexer2, Mockito.never()
		).reindex(
			_COMPANY_IDS[0], _EXECUTION_MODE
		);

		Mockito.verify(
			_indexReindexer2
		).reindex(
			_COMPANY_IDS[1], _EXECUTION_MODE
		);
	}

	@Test
	public void testReindexSingleClass() throws Exception {
		_reindexIndexReindexerBackgroundTaskExecutor.reindex(
			"className", _COMPANY_IDS, _EXECUTION_MODE);

		_verifyIndexerCalledOnceForEachCompany(_indexReindexer1);

		Mockito.verify(
			_indexReindexer2, Mockito.never()
		).reindex(
			_COMPANY_IDS[0], _EXECUTION_MODE
		);

		Mockito.verify(
			_indexReindexer2, Mockito.never()
		).reindex(
			_COMPANY_IDS[1], _EXECUTION_MODE
		);
	}

	@Test
	public void testReindexSingleClassWithDisabledIndexReindexer()
		throws Exception {

		Mockito.when(
			_indexReindexer1.isEnabled(_COMPANY_IDS[0])
		).thenReturn(
			false
		);

		_reindexIndexReindexerBackgroundTaskExecutor.reindex(
			"className", _COMPANY_IDS, _EXECUTION_MODE);

		Mockito.verify(
			_indexReindexer1, Mockito.never()
		).reindex(
			_COMPANY_IDS[0], _EXECUTION_MODE
		);

		Mockito.verify(
			_indexReindexer1
		).reindex(
			_COMPANY_IDS[1], _EXECUTION_MODE
		);
	}

	private void _verifyIndexerCalledOnceForEachCompany(
			IndexReindexer indexReindexer)
		throws Exception {

		for (long companyId : _COMPANY_IDS) {
			Mockito.verify(
				indexReindexer
			).reindex(
				companyId, _EXECUTION_MODE
			);
		}
	}

	private static final long[] _COMPANY_IDS = {11111L, 22222L};

	private static final String _EXECUTION_MODE = "full";

	private final IndexReindexer _indexReindexer1 = Mockito.mock(
		IndexReindexer.class);
	private final IndexReindexer _indexReindexer2 = Mockito.mock(
		IndexReindexer.class);
	private final IndexReindexerRegistry _indexReindexerRegistry = Mockito.mock(
		IndexReindexerRegistry.class);
	private final NoticeableExecutorService _noticeableExecutorService =
		Mockito.mock(NoticeableExecutorService.class);
	private final PortalExecutorManager _portalExecutorManager = Mockito.mock(
		PortalExecutorManager.class);
	private ReindexIndexReindexerBackgroundTaskExecutor
		_reindexIndexReindexerBackgroundTaskExecutor;
	private final ReindexStatusMessageSender _reindexStatusMessageSender =
		Mockito.mock(ReindexStatusMessageSender.class);

}