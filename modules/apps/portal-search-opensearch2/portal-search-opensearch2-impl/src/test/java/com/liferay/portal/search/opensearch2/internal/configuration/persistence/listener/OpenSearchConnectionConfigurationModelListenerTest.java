/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.opensearch2.internal.configuration.persistence.listener;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListenerException;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.search.opensearch2.configuration.OpenSearchConnectionConfiguration;
import com.liferay.portal.search.opensearch2.internal.connection.OpenSearchConnection;
import com.liferay.portal.search.opensearch2.internal.connection.OpenSearchConnectionManagerImpl;
import com.liferay.portal.search.opensearch2.internal.connection.OpenSearchConnectionsHolderImpl;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Selena Aungst
 */
public class OpenSearchConnectionConfigurationModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_openSearchConnectionConfigurationModelListener.configurationAdmin =
			_configurationAdmin;
		_openSearchConnectionConfigurationModelListener.
			openSearchConnectionManager = _openSearchConnectionManagerImpl;

		ReflectionTestUtil.setFieldValue(
			_openSearchConnectionManagerImpl, "openSearchConnectionsHolder",
			_openSearchConnectionsHolderImpl);
	}

	@Test
	public void testOnBeforeDelete() throws Exception {
		String connectionId = RandomTestUtil.randomString();

		_addOpenSearchConnection(connectionId);

		String pid = RandomTestUtil.randomString();

		_mockConfiguration(connectionId, pid);

		_openSearchConnectionConfigurationModelListener.onBeforeDelete(pid);

		Assert.assertNull(
			_openSearchConnectionsHolderImpl.getOpenSearchConnection(
				connectionId));
	}

	@Test
	public void testOnBeforeSaveWithBlankConnectionId() throws Exception {
		_assertOnBeforeSaveThrows(
			"Connection ID is blank", RandomTestUtil.randomString(),
			_createProperties(StringPool.BLANK));
	}

	@Test
	public void testOnBeforeSaveWithBlankNetworkHostAddresses()
		throws Exception {

		String connectionId = RandomTestUtil.randomString();

		_addOpenSearchConnection(connectionId);

		String pid = RandomTestUtil.randomString();

		_mockConfiguration(connectionId, pid);

		Dictionary<String, Object> properties = _createProperties(
			RandomTestUtil.randomString());

		properties.put("networkHostAddresses", new String[] {StringPool.BLANK});

		_assertOnBeforeSaveThrows(
			"Unable to validate network host addresses", pid, properties);

		Assert.assertNotNull(
			_openSearchConnectionsHolderImpl.getOpenSearchConnection(
				connectionId));
	}

	@Test
	public void testOnBeforeSaveWithChangedConnectionId() throws Exception {
		String connectionId = RandomTestUtil.randomString();

		_addOpenSearchConnection(connectionId);

		String pid = RandomTestUtil.randomString();

		_mockConfiguration(connectionId, pid);

		_openSearchConnectionConfigurationModelListener.onBeforeSave(
			pid, _createProperties(RandomTestUtil.randomString()));

		Assert.assertNull(
			_openSearchConnectionsHolderImpl.getOpenSearchConnection(
				connectionId));
	}

	@Test
	public void testOnBeforeSaveWithDuplicateConnectionId() throws Exception {
		String connectionId = RandomTestUtil.randomString();

		Mockito.when(
			_configurationAdmin.listConfigurations(
				_getFilterString(connectionId))
		).thenReturn(
			new Configuration[] {Mockito.mock(Configuration.class)}
		);

		_assertOnBeforeSaveThrows(
			"There is already a connection with the ID: " + connectionId,
			RandomTestUtil.randomString(), _createProperties(connectionId));
	}

	@Test
	public void testOnBeforeSaveWithNewConfiguration() throws Exception {
		String pid = RandomTestUtil.randomString();

		Mockito.when(
			_configurationAdmin.getConfiguration(pid, StringPool.QUESTION)
		).thenReturn(
			Mockito.mock(Configuration.class)
		);

		_openSearchConnectionConfigurationModelListener.onBeforeSave(
			pid, _createProperties(RandomTestUtil.randomString()));
	}

	@Test
	public void testOnBeforeSaveWithUnchangedConnectionId() throws Exception {
		String connectionId = RandomTestUtil.randomString();

		_addOpenSearchConnection(connectionId);

		String pid = RandomTestUtil.randomString();

		Configuration configuration = _mockConfiguration(connectionId, pid);

		Mockito.when(
			_configurationAdmin.listConfigurations(
				_getFilterString(connectionId))
		).thenReturn(
			new Configuration[] {configuration}
		);

		_openSearchConnectionConfigurationModelListener.onBeforeSave(
			pid, _createProperties(connectionId));

		Assert.assertNotNull(
			_openSearchConnectionsHolderImpl.getOpenSearchConnection(
				connectionId));
	}

	private void _addOpenSearchConnection(String connectionId) {
		OpenSearchConnection.Builder openSearchConnectionBuilder =
			new OpenSearchConnection.Builder();

		_openSearchConnectionsHolderImpl.addOpenSearchConnection(
			openSearchConnectionBuilder.connectionId(
				connectionId
			).build());
	}

	private void _assertOnBeforeSaveThrows(
			String message, String pid, Dictionary<String, Object> properties)
		throws Exception {

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				OpenSearchConnectionConfigurationModelListener.class.getName(),
				LoggerTestUtil.ERROR)) {

			try {
				_openSearchConnectionConfigurationModelListener.onBeforeSave(
					pid, properties);

				Assert.fail();
			}
			catch (ConfigurationModelListenerException
						configurationModelListenerException) {

				List<LogEntry> logEntries = logCapture.getLogEntries();

				LogEntry logEntry = logEntries.get(0);

				Assert.assertEquals(message, logEntry.getMessage());

				Assert.assertEquals(
					logEntries.toString(), 1, logEntries.size());
			}
		}
	}

	private Dictionary<String, Object> _createProperties(String connectionId) {
		Dictionary<String, Object> properties = new Hashtable<>();

		properties.put("connectionId", connectionId);
		properties.put(
			"networkHostAddresses",
			new String[] {RandomTestUtil.randomString()});

		return properties;
	}

	private String _getFilterString(String connectionId) {
		return StringBundler.concat(
			"(&(service.factoryPid=",
			OpenSearchConnectionConfiguration.class.getName(),
			")(connectionId=", connectionId, "))");
	}

	private Configuration _mockConfiguration(String connectionId, String pid)
		throws Exception {

		Configuration configuration = Mockito.mock(Configuration.class);

		Mockito.when(
			configuration.getPid()
		).thenReturn(
			pid
		);

		Mockito.when(
			configuration.getProperties()
		).thenReturn(
			_createProperties(connectionId)
		);

		Mockito.when(
			_configurationAdmin.getConfiguration(pid, StringPool.QUESTION)
		).thenReturn(
			configuration
		);

		return configuration;
	}

	private final ConfigurationAdmin _configurationAdmin = Mockito.mock(
		ConfigurationAdmin.class);
	private final OpenSearchConnectionConfigurationModelListener
		_openSearchConnectionConfigurationModelListener =
			new OpenSearchConnectionConfigurationModelListener();
	private final OpenSearchConnectionManagerImpl
		_openSearchConnectionManagerImpl =
			new OpenSearchConnectionManagerImpl();
	private final OpenSearchConnectionsHolderImpl
		_openSearchConnectionsHolderImpl =
			new OpenSearchConnectionsHolderImpl();

}