/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.opensearch2.internal.connection;

import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.search.opensearch2.internal.OpenSearchTestRule;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.IOException;

import java.util.List;
import java.util.function.Consumer;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.Mockito;

import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.transport.OpenSearchTransport;

/**
 * @author André de Oliveira
 * @author Petteri Karttunen
 */
public class OpenSearchConnectionTest {

	@ClassRule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@ClassRule
	public static final OpenSearchTestRule openSearchTestRule =
		OpenSearchTestRule.INSTANCE;

	@Before
	public void setUp() {
		OpenSearchConnection.Builder openSearchConnectionBuilder =
			new OpenSearchConnection.Builder(
			).networkHostAddresses(
				new String[] {"http://localhost:9200"}
			);

		_postCloseRunnable = Mockito.mock(Runnable.class);

		openSearchConnectionBuilder.postCloseRunnable(_postCloseRunnable);

		_preConnectOpenSearchConnectionConsumer = Mockito.mock(Consumer.class);

		openSearchConnectionBuilder.preConnectOpenSearchConnectionConsumer(
			_preConnectOpenSearchConnectionConsumer);

		_openSearchConnection = openSearchConnectionBuilder.build();
	}

	@Test
	public void testConnectAndClose() throws Exception {
		Assert.assertFalse(_openSearchConnection.isConnected());

		_openSearchConnection.connect();

		Assert.assertTrue(_openSearchConnection.isConnected());

		Mockito.verify(
			_preConnectOpenSearchConnectionConsumer
		).accept(
			Mockito.any()
		);

		_openSearchConnection.close();

		Assert.assertFalse(_openSearchConnection.isConnected());

		Mockito.verify(
			_postCloseRunnable
		).run();

		_testConnectAndCloseWithFailedClose();
	}

	private void _testConnectAndCloseWithFailedClose() throws Exception {
		String connectionId = RandomTestUtil.randomString();

		OpenSearchConnection openSearchConnection =
			new OpenSearchConnection.Builder(
			).connectionId(
				connectionId
			).build();

		ReflectionTestUtil.setFieldValue(
			openSearchConnection, "_openSearchClient",
			Mockito.mock(OpenSearchClient.class));

		OpenSearchTransport openSearchTransport = Mockito.mock(
			OpenSearchTransport.class);

		IOException ioException = new IOException();

		Mockito.doThrow(
			ioException
		).when(
			openSearchTransport
		).close();

		ReflectionTestUtil.setFieldValue(
			openSearchConnection, "_openSearchTransport", openSearchTransport);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				OpenSearchConnection.class.getName(), LoggerTestUtil.ERROR)) {

			openSearchConnection.close();

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Unable to close connection " + connectionId,
				logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.ERROR, logEntry.getPriority());
			Assert.assertSame(ioException, logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		Assert.assertFalse(openSearchConnection.isConnected());
	}

	private OpenSearchConnection _openSearchConnection;
	private Runnable _postCloseRunnable;
	private Consumer<OpenSearchConnection>
		_preConnectOpenSearchConnectionConsumer;

}