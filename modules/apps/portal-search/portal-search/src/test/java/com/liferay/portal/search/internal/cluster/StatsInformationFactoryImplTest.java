/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.internal.cluster;

import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.search.cluster.StatsInformationFactory;
import com.liferay.portal.search.engine.adapter.SearchEngineAdapter;
import com.liferay.portal.search.engine.adapter.cluster.ClusterHealthStatus;
import com.liferay.portal.search.engine.adapter.cluster.StatsClusterRequest;
import com.liferay.portal.search.engine.adapter.cluster.StatsClusterResponse;
import com.liferay.portal.search.engine.adapter.index.StatsIndexRequest;
import com.liferay.portal.search.engine.adapter.index.StatsIndexResponse;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Brian Wulbern
 */
public class StatsInformationFactoryImplTest {

	@ClassRule
	public static LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		Mockito.when(
			_searchEngineAdapter.execute(Mockito.any(StatsIndexRequest.class))
		).thenReturn(
			new StatsIndexResponse(
				Collections.emptyMap(), RandomTestUtil.randomLong())
		);

		ReflectionTestUtil.setFieldValue(
			_statsInformationFactory, "_searchEngineAdapter",
			_searchEngineAdapter);
	}

	@Test
	@TestInfo("LPD-112597")
	public void testGetStatsInformationWithoutClusterHealthStatus() {
		Mockito.when(
			_searchEngineAdapter.execute(Mockito.any(StatsClusterRequest.class))
		).thenReturn(
			new StatsClusterResponse(
				RandomTestUtil.randomLong(), null, true,
				RandomTestUtil.randomString(), RandomTestUtil.randomLong())
		);

		Assert.assertNotNull(_statsInformationFactory.getStatsInformation());
	}

	@Test
	@TestInfo("LPD-112597")
	public void testGetStatsInformationWithoutNodes() {
		Mockito.when(
			_searchEngineAdapter.execute(Mockito.any(StatsClusterRequest.class))
		).thenReturn(
			new StatsClusterResponse(
				RandomTestUtil.randomLong(),
				RandomTestUtil.randomEnum(ClusterHealthStatus.class), false,
				RandomTestUtil.randomString(), RandomTestUtil.randomLong())
		);

		Assert.assertNull(_statsInformationFactory.getStatsInformation());
	}

	private final SearchEngineAdapter _searchEngineAdapter = Mockito.mock(
		SearchEngineAdapter.class);
	private final StatsInformationFactory _statsInformationFactory =
		new StatsInformationFactoryImpl();

}