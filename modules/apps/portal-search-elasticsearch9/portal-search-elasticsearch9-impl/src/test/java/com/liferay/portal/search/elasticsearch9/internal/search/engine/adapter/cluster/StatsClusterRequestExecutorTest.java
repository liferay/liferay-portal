/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.search.engine.adapter.cluster;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.JsonpDeserializer;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.JsonEndpoint;

import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.search.elasticsearch9.internal.connection.ElasticsearchClientResolver;
import com.liferay.portal.search.elasticsearch9.internal.connection.ElasticsearchConnectionFixture;
import com.liferay.portal.search.engine.adapter.cluster.StatsClusterRequest;
import com.liferay.portal.search.engine.adapter.cluster.StatsClusterResponse;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.json.spi.JsonProvider;
import jakarta.json.stream.JsonParser;

import java.io.StringReader;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Dylan Rebelak
 */
public class StatsClusterRequestExecutorTest {

	@ClassRule
	public static LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-112597")
	public void testClusterRequestExecution() {
		ElasticsearchConnectionFixture elasticsearchConnectionFixture =
			ElasticsearchConnectionFixture.builder(
			).clusterName(
				StatsClusterRequestExecutorTest.class.getSimpleName()
			).build();

		try {
			elasticsearchConnectionFixture.createNode();

			StatsClusterRequest statsClusterRequest = new StatsClusterRequest(
				new String[] {_NODE_ID});

			StatsClusterRequestExecutor statsClusterRequestExecutor =
				new StatsClusterRequestExecutor(elasticsearchConnectionFixture);

			StatsClusterResponse statsClusterResponse =
				statsClusterRequestExecutor.execute(statsClusterRequest);

			Assert.assertNotEquals(
				0, statsClusterResponse.getAvailableSpaceInBytes());
			Assert.assertNotNull(statsClusterResponse.getClusterHealthStatus());
			Assert.assertTrue(statsClusterResponse.isNodeStatsReported());
			Assert.assertTrue(statsClusterResponse.getUsedSpaceInBytes() > 0);
		}
		finally {
			elasticsearchConnectionFixture.destroyNode();
		}
	}

	@Test
	@TestInfo("LPD-112597")
	public void testExecuteWithoutNodes() throws Exception {
		ElasticsearchClientResolver elasticsearchClientResolver = Mockito.mock(
			ElasticsearchClientResolver.class);

		ElasticsearchTransport elasticsearchTransport = Mockito.mock(
			ElasticsearchTransport.class);
		JacksonJsonpMapper jacksonJsonpMapper = new JacksonJsonpMapper();

		Mockito.when(
			elasticsearchTransport.jsonpMapper()
		).thenReturn(
			jacksonJsonpMapper
		);

		String json = StringUtil.read(
			getClass(),
			"dependencies/StatsClusterRequestExecutorTest." +
				"testExecuteWithoutNodes.json");

		Mockito.when(
			elasticsearchTransport.performRequest(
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
			elasticsearchClientResolver.getElasticsearchClient(
				Mockito.any(), Mockito.anyBoolean())
		).thenReturn(
			new ElasticsearchClient(elasticsearchTransport)
		);

		StatsClusterRequestExecutor statsClusterRequestExecutor =
			new StatsClusterRequestExecutor(elasticsearchClientResolver);

		StatsClusterResponse statsClusterResponse =
			statsClusterRequestExecutor.execute(
				new StatsClusterRequest(new String[0]));

		Assert.assertEquals(0, statsClusterResponse.getAvailableSpaceInBytes());
		Assert.assertNull(statsClusterResponse.getClusterHealthStatus());
		Assert.assertFalse(statsClusterResponse.isNodeStatsReported());
		Assert.assertEquals(0, statsClusterResponse.getUsedSpaceInBytes());
	}

	private static final String _NODE_ID = "liferay_sidecar";

}