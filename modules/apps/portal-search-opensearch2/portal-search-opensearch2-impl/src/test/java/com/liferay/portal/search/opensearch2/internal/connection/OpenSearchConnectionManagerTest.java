/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.opensearch2.internal.connection;

import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.search.opensearch2.configuration.OpenSearchConnectionConfiguration;
import com.liferay.portal.search.opensearch2.internal.OpenSearchTestRule;
import com.liferay.portal.search.opensearch2.internal.configuration.OpenSearchConfigurationWrapper;
import com.liferay.portal.search.opensearch2.internal.configuration.OpenSearchConfigurationWrapperImpl;
import com.liferay.portal.security.key.secret.SecretContext;
import com.liferay.portal.security.key.secret.SecretResolver;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.IOException;

import java.util.Dictionary;
import java.util.List;

import org.hamcrest.CoreMatchers;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.opensearch.client.opensearch.OpenSearchClient;

import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.cm.ConfigurationEvent;
import org.osgi.service.cm.ConfigurationListener;

/**
 * @author André de Oliveira
 * @author Petteri Karttunen
 */
public class OpenSearchConnectionManagerTest {

	@ClassRule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@ClassRule
	public static final OpenSearchTestRule openSearchTestRule =
		OpenSearchTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		_frameworkUtilMockedStatic.when(
			() -> FrameworkUtil.getBundle(Mockito.any())
		).thenReturn(
			bundleContext.getBundle()
		);
	}

	@AfterClass
	public static void tearDownClass() {
		_frameworkUtilMockedStatic.close();
	}

	@Before
	public void setUp() {
		_resetAndSetUpMocks();

		_openSearchConnectionManagerImpl = _createOpenSearchConnectionManager(
			_remoteOpenSearchConnection1, _remoteOpenSearchConnection2,
			_remoteOpenSearchConnection3);
	}

	@Test
	public void testActivate() throws Exception {
		_testActivateWithConnectionConfigurations();

		_testActivateWithUnreadableConnectionConfigurations();
	}

	@Test
	public void testAddConnectionNoConnectionIdAndIsActive() {
		OpenSearchConnection openSearchConnection = Mockito.mock(
			OpenSearchConnection.class);

		Mockito.when(
			openSearchConnection.getConnectionId()
		).thenReturn(
			null
		);

		Mockito.when(
			openSearchConnection.isActive()
		).thenReturn(
			true
		);

		_openSearchConnectionManagerImpl.addOpenSearchConnection(
			openSearchConnection);

		Mockito.verify(
			openSearchConnection, Mockito.never()
		).isActive();

		Mockito.verify(
			openSearchConnection, Mockito.never()
		).connect();
	}

	@Test
	public void testAddConnectionNoConnectionIdAndIsNotActive() {
		OpenSearchConnection openSearchConnection = Mockito.mock(
			OpenSearchConnection.class);

		Mockito.when(
			openSearchConnection.getConnectionId()
		).thenReturn(
			null
		);

		Mockito.when(
			openSearchConnection.isActive()
		).thenReturn(
			false
		);

		_openSearchConnectionManagerImpl.addOpenSearchConnection(
			openSearchConnection);

		Mockito.verify(
			openSearchConnection, Mockito.never()
		).isActive();

		Mockito.verify(
			openSearchConnection, Mockito.never()
		).connect();
	}

	@Test
	public void testAddConnectionWithConnectionIdAndIsActive() {
		OpenSearchConnection openSearchConnection = Mockito.mock(
			OpenSearchConnection.class);

		Mockito.when(
			openSearchConnection.getConnectionId()
		).thenReturn(
			"test"
		);

		Mockito.when(
			openSearchConnection.isActive()
		).thenReturn(
			true
		);

		_openSearchConnectionManagerImpl.addOpenSearchConnection(
			openSearchConnection);

		Mockito.verify(
			openSearchConnection
		).isActive();

		Mockito.verify(
			openSearchConnection
		).connect();

		_testAddConnectionWithConnectionIdInUse();
		_testAddConnectionWithFailedConnect();
	}

	@Test
	public void testAddConnectionWithConnectionIdAndIsNotActive() {
		OpenSearchConnection openSearchConnection = Mockito.mock(
			OpenSearchConnection.class);

		Mockito.when(
			openSearchConnection.getConnectionId()
		).thenReturn(
			"test"
		);

		Mockito.when(
			openSearchConnection.isActive()
		).thenReturn(
			false
		);

		_openSearchConnectionManagerImpl.addOpenSearchConnection(
			openSearchConnection);

		Mockito.verify(
			openSearchConnection
		).isActive();

		Mockito.verify(
			openSearchConnection, Mockito.never()
		).connect();
	}

	@Test
	public void testDeactivate() {
		_openSearchConnectionManagerImpl.deactivate();

		Mockito.verify(
			_remoteOpenSearchConnection1
		).close();

		Mockito.verify(
			_remoteOpenSearchConnection2
		).close();

		Mockito.verify(
			_remoteOpenSearchConnection3
		).close();
	}

	@Test
	public void testGetExplicitOpenSearchClient() {
		Assert.assertEquals(
			_remoteOpenSearchConnection1.getOpenSearchClient(),
			_openSearchConnectionManagerImpl.getOpenSearchClient(
				_REMOTE_1_CONNECTION_ID));

		Assert.assertEquals(
			_remoteOpenSearchConnection2.getOpenSearchClient(),
			_openSearchConnectionManagerImpl.getOpenSearchClient(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitOpenSearchClientWhenRestClientNull() {
		try {
			_openSearchConnectionManagerImpl.getOpenSearchClient(
				_REMOTE_3_CONNECTION_ID);

			Assert.fail();
		}
		catch (OpenSearchConnectionNotInitializedException
					openSearchConnectionNotInitializedException) {

			String message =
				openSearchConnectionNotInitializedException.getMessage();

			Assert.assertTrue(message.contains("OpenSearch client not found"));
		}
	}

	@Test
	public void testGetExplicitOpenSearchClientWithConnectionDoesNotExist() {
		try {
			_openSearchConnectionManagerImpl.getOpenSearchClient("none");

			Assert.fail();
		}
		catch (OpenSearchConnectionNotInitializedException
					openSearchConnectionNotInitializedException) {

			String message =
				openSearchConnectionNotInitializedException.getMessage();

			Assert.assertTrue(
				message.contains("OpenSearch connection not found"));
		}
	}

	@Test
	public void testGetExplicitOpenSearchClientWithDifferentConnectionId() {
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteOpenSearchConnection2.getOpenSearchClient(),
			_openSearchConnectionManagerImpl.getOpenSearchClient(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitOpenSearchConnection() {
		Assert.assertEquals(
			_remoteOpenSearchConnection1,
			_openSearchConnectionManagerImpl.getOpenSearchConnection(
				_REMOTE_1_CONNECTION_ID));

		Assert.assertEquals(
			_remoteOpenSearchConnection2,
			_openSearchConnectionManagerImpl.getOpenSearchConnection(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitOpenSearchConnectionWhenConnectionDoesNotExist() {
		expectedException.expect(
			OpenSearchConnectionNotInitializedException.class);
		expectedException.expectMessage(
			CoreMatchers.containsString("OpenSearch connection not found"));

		_openSearchConnectionManagerImpl.getOpenSearchConnection("none");
	}

	@Test
	public void testGetExplicitOpenSearchConnectionWhenConnectionIdNull() {
		expectedException.expect(RuntimeException.class);
		expectedException.expectMessage(
			CoreMatchers.containsString(
				"OpenSearch connection not configured"));

		_openSearchConnectionManagerImpl.getOpenSearchConnection(null);
	}

	@Test
	public void testGetExplicitOpenSearchConnectionWithDifferentConnectionId() {
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteOpenSearchConnection2,
			_openSearchConnectionManagerImpl.getOpenSearchConnection(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetOpenSearchClientWithConnectionId() {
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteOpenSearchConnection1.getOpenSearchClient(),
			_openSearchConnectionManagerImpl.getOpenSearchClient());

		_setRemoteConnectionId(_REMOTE_2_CONNECTION_ID);

		Assert.assertEquals(
			_remoteOpenSearchConnection2.getOpenSearchClient(),
			_openSearchConnectionManagerImpl.getOpenSearchClient());
	}

	@Test
	public void testGetOpenSearchClientWithoutConnectionId() {
		expectedException.expect(RuntimeException.class);
		expectedException.expectMessage(
			CoreMatchers.containsString(
				"OpenSearch connection not configured"));

		_openSearchConnectionManagerImpl.getOpenSearchClient();
	}

	@Test
	public void testGetOpenSearchConnectionWithConnectionId() throws Exception {
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteOpenSearchConnection1,
			_openSearchConnectionManagerImpl.getOpenSearchConnection());

		_setRemoteConnectionId(_REMOTE_2_CONNECTION_ID);

		Assert.assertEquals(
			_remoteOpenSearchConnection2,
			_openSearchConnectionManagerImpl.getOpenSearchConnection());

		_testGetOpenSearchConnectionWithChangedConnectionId();

		_testGetOpenSearchConnectionWithConnectionConfiguration();

		_testGetOpenSearchConnectionWithDeletedConnectionConfiguration();

		_testGetOpenSearchConnectionWithUnchangedConnectionId();

		_testGetOpenSearchConnectionWithUnreadableConnectionConfiguration();
	}

	@Test
	public void testRemoveConnectionThatDoesNotExistWithConnectionId() {
		OpenSearchConnection openSearchConnection = Mockito.mock(
			OpenSearchConnection.class);

		Mockito.when(
			openSearchConnection.getConnectionId()
		).thenReturn(
			"test"
		);

		_openSearchConnectionManagerImpl.removeOpenSearchConnection(
			openSearchConnection.getConnectionId());

		Mockito.verify(
			openSearchConnection, Mockito.never()
		).close();
	}

	@Test
	public void testRemoveConnectionThatExistsWithConnectionId() {
		_openSearchConnectionManagerImpl.removeOpenSearchConnection(
			_remoteOpenSearchConnection1.getConnectionId());

		Mockito.verify(
			_remoteOpenSearchConnection1
		).close();
	}

	@Test
	public void testRemoveConnectionWithNullConnectionId() {
		_openSearchConnectionManagerImpl.removeOpenSearchConnection(null);
	}

	@Rule
	public ExpectedException expectedException = ExpectedException.none();

	private OpenSearchConnection _assertConnected(String connectionId) {
		OpenSearchConnection openSearchConnection =
			_openSearchConnectionManagerImpl.getOpenSearchConnection(
				connectionId);

		Assert.assertTrue(openSearchConnection.isConnected());

		return openSearchConnection;
	}

	private void _assertOpenSearchConnectionNotFound(String connectionId) {
		try {
			_openSearchConnectionManagerImpl.getOpenSearchConnection(
				connectionId);

			Assert.fail();
		}
		catch (OpenSearchConnectionNotInitializedException
					openSearchConnectionNotInitializedException) {
		}
	}

	private OpenSearchConnectionManagerImpl _createOpenSearchConnectionManager(
		OpenSearchConnection remoteOpenSearchConnection1,
		OpenSearchConnection remoteOpenSearchConnection2,
		OpenSearchConnection remoteOpenSearchConnection3) {

		OpenSearchConnectionManagerImpl openSearchConnectionManagerImpl =
			new OpenSearchConnectionManagerImpl() {
				{
					openSearchConfigurationWrapper =
						_openSearchConfigurationWrapper;
				}
			};

		ReflectionTestUtil.setFieldValue(
			openSearchConnectionManagerImpl, "_configurationAdmin",
			_configurationAdmin);
		ReflectionTestUtil.setFieldValue(
			openSearchConnectionManagerImpl, "_http", _http);
		ReflectionTestUtil.setFieldValue(
			openSearchConnectionManagerImpl, "_secretResolver",
			_secretResolver);

		openSearchConnectionManagerImpl.addOpenSearchConnection(
			remoteOpenSearchConnection1);
		openSearchConnectionManagerImpl.addOpenSearchConnection(
			remoteOpenSearchConnection2);
		openSearchConnectionManagerImpl.addOpenSearchConnection(
			remoteOpenSearchConnection3);

		BundleContext bundleContext = Mockito.mock(
			BundleContext.class, Mockito.RETURNS_MOCKS);

		Mockito.when(
			bundleContext.registerService(
				Mockito.eq(ConfigurationListener.class),
				Mockito.any(ConfigurationListener.class), Mockito.isNull())
		).thenAnswer(
			invocation -> {
				_configurationListener = invocation.getArgument(1);

				return Mockito.mock(ServiceRegistration.class);
			}
		);

		openSearchConnectionManagerImpl.activate(bundleContext);

		return openSearchConnectionManagerImpl;
	}

	@SuppressWarnings("unchecked")
	private void _fireConfigurationEvent(String pid, int type) {
		_configurationListener.configurationEvent(
			new ConfigurationEvent(
				Mockito.mock(ServiceReference.class), type,
				OpenSearchConnectionConfiguration.class.getName(), pid));
	}

	private Configuration _mockConfiguration(
			String pid, Dictionary<String, Object> properties)
		throws Exception {

		Configuration configuration = Mockito.mock(Configuration.class);

		Mockito.when(
			configuration.getPid()
		).thenReturn(
			pid
		);

		Mockito.when(
			configuration.getProcessedProperties(null)
		).thenReturn(
			properties
		);

		Mockito.when(
			_configurationAdmin.listConfigurations("(service.pid=" + pid + ")")
		).thenReturn(
			new Configuration[] {configuration}
		);

		return configuration;
	}

	private OpenSearchConnection _mockOpenSearchConnection(
		String connectionId) {

		OpenSearchConnection openSearchConnection = Mockito.mock(
			OpenSearchConnection.class);

		Mockito.when(
			openSearchConnection.getConnectionId()
		).thenReturn(
			connectionId
		);

		return openSearchConnection;
	}

	private void _resetAndSetUpMocks() {
		Mockito.reset(
			_configurationAdmin, _defaultOpenSearchConnection,
			_openSearchConfigurationWrapper, _remoteOpenSearchConnection1,
			_remoteOpenSearchConnection2, _remoteOpenSearchConnection3);

		_setUpRemoteConnection1();
		_setUpRemoteConnection2();
		_setUpRemoteConnection3();
	}

	private String _resolve(String value) {
		return "resolved:" + value;
	}

	private void _setRemoteConnectionId(String connectionId) {
		Mockito.when(
			_openSearchConfigurationWrapper.remoteClusterConnectionId()
		).thenReturn(
			connectionId
		);
	}

	private void _setUpRemoteConnection1() {
		Mockito.when(
			_remoteOpenSearchConnection1.getConnectionId()
		).thenReturn(
			_REMOTE_1_CONNECTION_ID
		);

		Mockito.when(
			_remoteOpenSearchConnection1.getOpenSearchClient()
		).thenReturn(
			Mockito.mock(OpenSearchClient.class)
		);

		Mockito.when(
			_remoteOpenSearchConnection1.isActive()
		).thenReturn(
			true
		);
	}

	private void _setUpRemoteConnection2() {
		Mockito.when(
			_remoteOpenSearchConnection2.getConnectionId()
		).thenReturn(
			_REMOTE_2_CONNECTION_ID
		);

		Mockito.when(
			_remoteOpenSearchConnection2.getOpenSearchClient()
		).thenReturn(
			Mockito.mock(OpenSearchClient.class)
		);

		Mockito.when(
			_remoteOpenSearchConnection2.isActive()
		).thenReturn(
			true
		);
	}

	private void _setUpRemoteConnection3() {
		Mockito.when(
			_remoteOpenSearchConnection3.getConnectionId()
		).thenReturn(
			_REMOTE_3_CONNECTION_ID
		);

		Mockito.when(
			_remoteOpenSearchConnection3.getOpenSearchClient()
		).thenReturn(
			null
		);

		Mockito.when(
			_remoteOpenSearchConnection3.isActive()
		).thenReturn(
			false
		);
	}

	private void _testActivateWithConnectionConfigurations() throws Exception {
		setUp();

		String pid = RandomTestUtil.randomString();

		Configuration configuration1 = _mockConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"connectionId", RandomTestUtil.randomString()
			).put(
				"maxConnections", RandomTestUtil.randomString()
			).build());

		String connectionId = RandomTestUtil.randomString();

		Configuration configuration2 = _mockConfiguration(
			RandomTestUtil.randomString(),
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		Mockito.when(
			_configurationAdmin.listConfigurations(
				"(service.factoryPid=" +
					OpenSearchConnectionConfiguration.class.getName() + ")")
		).thenReturn(
			new Configuration[] {configuration1, configuration2}
		);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				OpenSearchConnectionManagerImpl.class.getName(),
				LoggerTestUtil.ERROR)) {

			_openSearchConnectionManagerImpl =
				_createOpenSearchConnectionManager(
					_remoteOpenSearchConnection1, _remoteOpenSearchConnection2,
					_remoteOpenSearchConnection3);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Unable to apply connection configuration " + pid,
				logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.ERROR, logEntry.getPriority());
			Assert.assertNotNull(logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		_assertConnected(connectionId);
	}

	private void _testActivateWithUnreadableConnectionConfigurations()
		throws Exception {

		setUp();

		IOException ioException = new IOException();

		Mockito.when(
			_configurationAdmin.listConfigurations(
				"(service.factoryPid=" +
					OpenSearchConnectionConfiguration.class.getName() + ")")
		).thenThrow(
			ioException
		);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				OpenSearchConnectionManagerImpl.class.getName(),
				LoggerTestUtil.ERROR)) {

			_openSearchConnectionManagerImpl =
				_createOpenSearchConnectionManager(
					_remoteOpenSearchConnection1, _remoteOpenSearchConnection2,
					_remoteOpenSearchConnection3);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Unable to read connection configurations",
				logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.ERROR, logEntry.getPriority());
			Assert.assertSame(ioException, logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		Assert.assertSame(
			_remoteOpenSearchConnection1,
			_openSearchConnectionManagerImpl.getOpenSearchConnection(
				_REMOTE_1_CONNECTION_ID));
	}

	private void _testAddConnectionWithConnectionIdInUse() {
		OpenSearchConnection openSearchConnection = _mockOpenSearchConnection(
			_REMOTE_1_CONNECTION_ID);

		_openSearchConnectionManagerImpl.addOpenSearchConnection(
			openSearchConnection);

		Assert.assertSame(
			openSearchConnection,
			_openSearchConnectionManagerImpl.getOpenSearchConnection(
				_REMOTE_1_CONNECTION_ID));

		Mockito.verify(
			_remoteOpenSearchConnection1
		).close();
	}

	private void _testAddConnectionWithFailedConnect() {
		String connectionId = RandomTestUtil.randomString();

		OpenSearchConnection openSearchConnection = _mockOpenSearchConnection(
			connectionId);

		Mockito.when(
			openSearchConnection.isActive()
		).thenReturn(
			true
		);

		RuntimeException runtimeException = new RuntimeException();

		Mockito.doThrow(
			runtimeException
		).when(
			openSearchConnection
		).connect();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				OpenSearchConnectionManagerImpl.class.getName(),
				LoggerTestUtil.ERROR)) {

			_openSearchConnectionManagerImpl.addOpenSearchConnection(
				openSearchConnection);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"OpenSearch connection " + connectionId +
					" could not be established. Search will be unavailable.",
				logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.ERROR, logEntry.getPriority());
			Assert.assertSame(runtimeException, logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		Assert.assertSame(
			openSearchConnection,
			_openSearchConnectionManagerImpl.getOpenSearchConnection(
				connectionId));

		try {
			_openSearchConnectionManagerImpl.getOpenSearchClient(connectionId);

			Assert.fail();
		}
		catch (OpenSearchConnectionNotInitializedException
					openSearchConnectionNotInitializedException) {
		}
	}

	private void _testGetOpenSearchConnectionWithChangedConnectionId()
		throws Exception {

		setUp();

		String connectionId1 = RandomTestUtil.randomString();
		String pid = RandomTestUtil.randomString();

		_updateOpenSearchConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId1
			).build());

		OpenSearchConnection openSearchConnection = _assertConnected(
			connectionId1);

		String connectionId2 = RandomTestUtil.randomString();

		_updateOpenSearchConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId2
			).build());

		Assert.assertFalse(openSearchConnection.isConnected());

		_assertOpenSearchConnectionNotFound(connectionId1);

		_assertConnected(connectionId2);
	}

	private void _testGetOpenSearchConnectionWithConnectionConfiguration()
		throws Exception {

		setUp();

		boolean authenticationEnabled = RandomTestUtil.randomBoolean();
		boolean compressionEnabled = RandomTestUtil.randomBoolean();
		String connectionId = RandomTestUtil.randomString();
		boolean httpSSLEnabled = RandomTestUtil.randomBoolean();
		int maxConnections = RandomTestUtil.randomInt();
		int maxConnectionsPerRoute = RandomTestUtil.randomInt();
		String[] networkHostAddresses = RandomTestUtil.randomStrings(10);
		String password = RandomTestUtil.randomString();
		String proxyHost = RandomTestUtil.randomString();
		String proxyPassword = RandomTestUtil.randomString();
		int proxyPort = RandomTestUtil.randomInt();
		String proxyUserName = RandomTestUtil.randomString();
		String truststorePassword = RandomTestUtil.randomString();
		String truststorePath = RandomTestUtil.randomString();
		String truststoreType = RandomTestUtil.randomString();
		String userName = RandomTestUtil.randomString();

		_updateOpenSearchConnectionConfiguration(
			RandomTestUtil.randomString(),
			HashMapDictionaryBuilder.<String, Object>put(
				"active", false
			).put(
				"authenticationEnabled", authenticationEnabled
			).put(
				"compressionEnabled", compressionEnabled
			).put(
				"connectionId", connectionId
			).put(
				"httpSSLEnabled", httpSSLEnabled
			).put(
				"maxConnections", maxConnections
			).put(
				"maxConnectionsPerRoute", maxConnectionsPerRoute
			).put(
				"networkHostAddresses", networkHostAddresses
			).put(
				"password", password
			).put(
				"proxyHost", proxyHost
			).put(
				"proxyPassword", proxyPassword
			).put(
				"proxyPort", proxyPort
			).put(
				"proxyUserName", proxyUserName
			).put(
				"truststorePassword", truststorePassword
			).put(
				"truststorePath", truststorePath
			).put(
				"truststoreType", truststoreType
			).put(
				"username", userName
			).build());

		OpenSearchConnection openSearchConnection =
			_openSearchConnectionManagerImpl.getOpenSearchConnection(
				connectionId);

		Assert.assertFalse(openSearchConnection.isActive());
		Assert.assertEquals(
			Boolean.valueOf(authenticationEnabled),
			ReflectionTestUtil.getFieldValue(
				openSearchConnection, "_authenticationEnabled"));
		Assert.assertEquals(
			Boolean.valueOf(compressionEnabled),
			ReflectionTestUtil.getFieldValue(
				openSearchConnection, "_compressionEnabled"));
		Assert.assertFalse(openSearchConnection.isConnected());
		Assert.assertEquals(
			connectionId, openSearchConnection.getConnectionId());
		Assert.assertEquals(
			Boolean.valueOf(httpSSLEnabled),
			ReflectionTestUtil.getFieldValue(
				openSearchConnection, "_httpSSLEnabled"));
		Assert.assertEquals(
			Integer.valueOf(maxConnections),
			ReflectionTestUtil.getFieldValue(
				openSearchConnection, "_maxConnections"));
		Assert.assertEquals(
			Integer.valueOf(maxConnectionsPerRoute),
			ReflectionTestUtil.getFieldValue(
				openSearchConnection, "_maxConnectionsPerRoute"));
		Assert.assertArrayEquals(
			networkHostAddresses,
			ReflectionTestUtil.getFieldValue(
				openSearchConnection, "_networkHostAddresses"));
		Assert.assertEquals(
			_resolve(password),
			ReflectionTestUtil.getFieldValue(
				openSearchConnection, "_password"));
		Assert.assertEquals(
			_resolve(truststorePassword),
			ReflectionTestUtil.getFieldValue(
				openSearchConnection, "_truststorePassword"));
		Assert.assertEquals(
			truststorePath,
			ReflectionTestUtil.getFieldValue(
				openSearchConnection, "_truststorePath"));
		Assert.assertEquals(
			truststoreType,
			ReflectionTestUtil.getFieldValue(
				openSearchConnection, "_truststoreType"));
		Assert.assertEquals(
			userName,
			ReflectionTestUtil.getFieldValue(
				openSearchConnection, "_userName"));

		ProxyConfig proxyConfig = ReflectionTestUtil.getFieldValue(
			openSearchConnection, "_proxyConfig");

		Assert.assertEquals(proxyHost, proxyConfig.getHost());
		Assert.assertEquals(_resolve(proxyPassword), proxyConfig.getPassword());
		Assert.assertEquals(proxyPort, proxyConfig.getPort());
		Assert.assertTrue(proxyConfig.shouldApplyCredentials());
		Assert.assertEquals(proxyUserName, proxyConfig.getUserName());
	}

	private void _testGetOpenSearchConnectionWithDeletedConnectionConfiguration()
		throws Exception {

		setUp();

		String connectionId = RandomTestUtil.randomString();
		String pid = RandomTestUtil.randomString();

		_updateOpenSearchConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		OpenSearchConnection openSearchConnection = _assertConnected(
			connectionId);

		Mockito.when(
			_configurationAdmin.listConfigurations("(service.pid=" + pid + ")")
		).thenReturn(
			null
		);

		_fireConfigurationEvent(pid, ConfigurationEvent.CM_DELETED);

		Assert.assertFalse(openSearchConnection.isConnected());

		_assertOpenSearchConnectionNotFound(connectionId);
	}

	private void _testGetOpenSearchConnectionWithUnchangedConnectionId()
		throws Exception {

		setUp();

		String connectionId = RandomTestUtil.randomString();
		String pid = RandomTestUtil.randomString();

		_updateOpenSearchConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		OpenSearchConnection openSearchConnection = _assertConnected(
			connectionId);

		_updateOpenSearchConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		Assert.assertFalse(openSearchConnection.isConnected());
		Assert.assertNotSame(
			openSearchConnection, _assertConnected(connectionId));
	}

	private void _testGetOpenSearchConnectionWithUnreadableConnectionConfiguration()
		throws Exception {

		setUp();

		String connectionId = RandomTestUtil.randomString();
		String pid = RandomTestUtil.randomString();

		_updateOpenSearchConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		OpenSearchConnection openSearchConnection = _assertConnected(
			connectionId);

		IOException ioException = new IOException();

		Mockito.when(
			_configurationAdmin.listConfigurations("(service.pid=" + pid + ")")
		).thenThrow(
			ioException
		);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				OpenSearchConnectionManagerImpl.class.getName(),
				LoggerTestUtil.ERROR)) {

			_fireConfigurationEvent(pid, ConfigurationEvent.CM_UPDATED);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Unable to apply connection configuration " + pid,
				logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.ERROR, logEntry.getPriority());
			Assert.assertSame(ioException, logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		Assert.assertFalse(openSearchConnection.isConnected());

		_assertOpenSearchConnectionNotFound(connectionId);
	}

	private void _updateOpenSearchConnectionConfiguration(
			String pid, Dictionary<String, Object> properties)
		throws Exception {

		_mockConfiguration(pid, properties);

		_fireConfigurationEvent(pid, ConfigurationEvent.CM_UPDATED);
	}

	private static final String _REMOTE_1_CONNECTION_ID = "remote 1";

	private static final String _REMOTE_2_CONNECTION_ID = "remote 2";

	private static final String _REMOTE_3_CONNECTION_ID = "remote 3";

	private static final MockedStatic<FrameworkUtil>
		_frameworkUtilMockedStatic = Mockito.mockStatic(FrameworkUtil.class);

	private final ConfigurationAdmin _configurationAdmin = Mockito.mock(
		ConfigurationAdmin.class);
	private ConfigurationListener _configurationListener;
	private final OpenSearchConnection _defaultOpenSearchConnection =
		Mockito.mock(OpenSearchConnection.class);
	private final Http _http = Mockito.mock(Http.class);
	private final OpenSearchConfigurationWrapper
		_openSearchConfigurationWrapper = Mockito.mock(
			OpenSearchConfigurationWrapperImpl.class);
	private OpenSearchConnectionManagerImpl _openSearchConnectionManagerImpl;
	private final OpenSearchConnection _remoteOpenSearchConnection1 =
		Mockito.mock(OpenSearchConnection.class);
	private final OpenSearchConnection _remoteOpenSearchConnection2 =
		Mockito.mock(OpenSearchConnection.class);
	private final OpenSearchConnection _remoteOpenSearchConnection3 =
		Mockito.mock(OpenSearchConnection.class);

	private final SecretResolver _secretResolver = new SecretResolver() {

		@Override
		public void delete(
			long companyId, SecretContext secretContext, String value) {
		}

		@Override
		public String resolve(
			long companyId, SecretContext secretContext, String value) {

			return _resolve(value);
		}

		@Override
		public String resolve(long companyId, String value) {
			return _resolve(value);
		}

		@Override
		public String resolve(long companyId, String identifier, String value) {
			return _resolve(value);
		}

		@Override
		public String store(
			long companyId, SecretContext secretContext, String value) {

			return value;
		}

		@Override
		public String store(long companyId, String identifier, String value) {
			return value;
		}

	};

}