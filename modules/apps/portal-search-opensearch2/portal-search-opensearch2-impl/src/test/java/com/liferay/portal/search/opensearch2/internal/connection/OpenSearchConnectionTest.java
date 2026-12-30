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

import org.junit.Assert;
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

	@Test
	public void testConnectAndClose() throws Exception {
		Assert.assertFalse(_openSearchConnection.isConnected());

		_openSearchConnection.connect();

		Assert.assertTrue(_openSearchConnection.isConnected());

		_openSearchConnection.close();

		Assert.assertFalse(_openSearchConnection.isConnected());

		_testConnectAndCloseWithFailedClose();
	}

	private void _testConnectAndCloseWithFailedClose() throws Exception {
		String connectionId = RandomTestUtil.randomString();

		OpenSearchConnection openSearchConnection =
			new OpenSearchConnection.Builder(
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

	private final OpenSearchConnection _openSearchConnection =
		new OpenSearchConnection.Builder(
			RandomTestUtil.randomString()
		).networkHostAddresses(
			new String[] {"http://localhost:9200"}
		).build();

}