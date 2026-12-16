/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.opensearch2.internal.search.engine.adapter.cluster;

import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.search.engine.adapter.cluster.StatsClusterRequest;
import com.liferay.portal.search.engine.adapter.cluster.StatsClusterResponse;
import com.liferay.portal.search.opensearch2.internal.connection.OpenSearchConnectionManager;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.json.spi.JsonProvider;
import jakarta.json.stream.JsonParser;

import java.io.StringReader;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.Mockito;

import org.opensearch.client.json.JsonpDeserializer;
import org.opensearch.client.json.jackson.JacksonJsonpMapper;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.transport.JsonEndpoint;
import org.opensearch.client.transport.OpenSearchTransport;

/**
 * @author Brian Wulbern
 */
public class StatsClusterRequestExecutorWithoutNodesTest {

	@ClassRule
	public static LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-112597")
	public void testExecute() throws Exception {
		OpenSearchConnectionManager openSearchConnectionManager = Mockito.mock(
			OpenSearchConnectionManager.class);

		JacksonJsonpMapper jacksonJsonpMapper = new JacksonJsonpMapper();
		OpenSearchTransport openSearchTransport = Mockito.mock(
			OpenSearchTransport.class);

		Mockito.when(
			openSearchTransport.jsonpMapper()
		).thenReturn(
			jacksonJsonpMapper
		);

		String json = StringUtil.read(
			getClass(),
			"dependencies/StatsClusterRequestExecutorWithoutNodesTest." +
				"testExecute.json");

		Mockito.when(
			openSearchTransport.performRequest(
				Mockito.any(), Mockito.any(), Mockito.any())
		).then(
			invocation -> {
				JsonEndpoint<StatsClusterRequest, ?, ?> jsonEndpoint =
					invocation.getArgument(1);

				Assert.assertEquals(
					"/_cluster/stats",
					jsonEndpoint.requestUrl(invocation.getArgument(0)));

				JsonProvider jsonProvider = jacksonJsonpMapper.jsonProvider();

				try (JsonParser jsonParser = jsonProvider.createParser(
						new StringReader(json))) {

					JsonpDeserializer<?> jsonpDeserializer =
						jsonEndpoint.responseDeserializer();

					return jsonpDeserializer.deserialize(
						jsonParser, jacksonJsonpMapper);
				}
			}
		);

		Mockito.when(
			openSearchConnectionManager.getOpenSearchClient(
				Mockito.any(), Mockito.anyBoolean())
		).thenReturn(
			new OpenSearchClient(openSearchTransport)
		);

		StatsClusterRequestExecutor statsClusterRequestExecutor =
			new StatsClusterRequestExecutor(openSearchConnectionManager);

		StatsClusterResponse statsClusterResponse =
			statsClusterRequestExecutor.execute(
				new StatsClusterRequest(new String[0]));

		Assert.assertEquals(0, statsClusterResponse.getAvailableSpaceInBytes());
		Assert.assertNull(statsClusterResponse.getClusterHealthStatus());
		Assert.assertFalse(statsClusterResponse.isNodeStatsReported());
		Assert.assertEquals(0, statsClusterResponse.getUsedSpaceInBytes());
	}

}