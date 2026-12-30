/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.connection;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.transport.rest_client.RestClientTransport;

import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.IOException;

import java.util.List;

import org.apache.http.HttpHost;

import org.elasticsearch.client.Node;
import org.elasticsearch.client.RestClient;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author André de Oliveira
 */
public class ElasticsearchConnectionTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testConnectAndClose() throws Exception {
		Runnable postCloseRunnable = Mockito.mock(Runnable.class);
		Runnable preConnectRunnable = Mockito.mock(Runnable.class);

		_elasticsearchConnection = new ElasticsearchConnection.Builder(
			RandomTestUtil.randomString(),
			() -> new String[] {"http://localhost:9200"}
		).postCloseRunnable(
			postCloseRunnable
		).preConnectRunnable(
			preConnectRunnable
		).build();

		Assert.assertFalse(_elasticsearchConnection.isConnected());

		_elasticsearchConnection.connect();

		Assert.assertTrue(_elasticsearchConnection.isConnected());

		Mockito.verify(
			preConnectRunnable
		).run();

		_assertNetworkHostAddress("localhost", 9200);

		_elasticsearchConnection.close();

		Assert.assertFalse(_elasticsearchConnection.isConnected());

		Mockito.verify(
			postCloseRunnable
		).run();

		_elasticsearchConnection = new ElasticsearchConnection.Builder(
			RandomTestUtil.randomString(),
			() -> new String[] {"http://127.0.0.1:9999"}
		).build();

		_elasticsearchConnection.connect();

		Assert.assertTrue(_elasticsearchConnection.isConnected());

		_assertNetworkHostAddress("127.0.0.1", 9999);

		_testConnectAndCloseWithFailedClose();
	}

	private void _assertNetworkHostAddress(String hostString, int port) {
		RestClientTransport restClientTransport =
			_elasticsearchConnection.getRestClientTransport();

		RestClient restClient = restClientTransport.restClient();

		List<Node> nodes = restClient.getNodes();

		Node node = nodes.get(0);

		HttpHost httpHost = node.getHost();

		Assert.assertEquals(hostString, httpHost.getHostName());
		Assert.assertEquals(port, httpHost.getPort());

		Assert.assertEquals(nodes.toString(), 1, nodes.size());
	}

	private void _testConnectAndCloseWithFailedClose() throws Exception {
		String connectionId = RandomTestUtil.randomString();

		_elasticsearchConnection = new ElasticsearchConnection.Builder(
			connectionId, () -> new String[] {"http://localhost:9200"}
		).build();

		ElasticsearchClient elasticsearchClient = Mockito.mock(
			ElasticsearchClient.class);

		IOException ioException = new IOException();

		Mockito.doThrow(
			ioException
		).when(
			elasticsearchClient
		).close();

		ReflectionTestUtil.setFieldValue(
			_elasticsearchConnection, "_elasticsearchClient",
			elasticsearchClient);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				ElasticsearchConnection.class.getName(),
				LoggerTestUtil.ERROR)) {

			_elasticsearchConnection.close();

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Unable to close connection " + connectionId,
				logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.ERROR, logEntry.getPriority());
			Assert.assertSame(ioException, logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		Assert.assertFalse(_elasticsearchConnection.isConnected());
	}

	private ElasticsearchConnection _elasticsearchConnection;

}