/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.connection;

import co.elastic.clients.elasticsearch.ElasticsearchClient;

import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.search.elasticsearch9.configuration.ElasticsearchConnectionConfiguration;
import com.liferay.portal.search.elasticsearch9.internal.configuration.ElasticsearchConfigurationWrapper;
import com.liferay.portal.search.elasticsearch9.internal.connection.constants.ConnectionConstants;
import com.liferay.portal.security.key.secret.SecretContext;
import com.liferay.portal.security.key.secret.SecretResolver;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.IOException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Dictionary;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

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
 */
public class ElasticsearchConnectionManagerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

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
		_events.clear();

		_resetAndSetUpMocks();

		_elasticsearchConnectionManager = _createElasticsearchConnectionManager(
			_sidecarElasticsearchConnection, _remoteElasticsearchConnection1,
			_remoteElasticsearchConnection2, _remoteElasticsearchConnection3);
	}

	@Test
	public void testActivateRemoteModeDisabled() throws Exception {
		ElasticsearchConnectionManager elasticsearchConnectionManager =
			Mockito.spy(_elasticsearchConnectionManager);

		elasticsearchConnectionManager.activate(
			SystemBundleUtil.getBundleContext());

		Mockito.verify(
			elasticsearchConnectionManager, Mockito.never()
		).addElasticsearchConnection(
			Mockito.any()
		);

		Mockito.verify(
			elasticsearchConnectionManager
		).removeElasticsearchConnection(
			Mockito.any()
		);

		_testActivateWithConnectionConfigurations();

		_testActivateWithUnreadableConnectionConfigurations();
	}

	@Test
	public void testActivateRemoteModeEnabledWithConnectionId() {
		Mockito.when(
			_elasticsearchConfigurationWrapper.productionModeEnabled()
		).thenReturn(
			true
		);

		Mockito.when(
			_elasticsearchConfigurationWrapper.remoteClusterConnectionId()
		).thenReturn(
			"test"
		);

		ElasticsearchConnectionManager elasticsearchConnectionManager =
			Mockito.spy(_elasticsearchConnectionManager);

		elasticsearchConnectionManager.activate(
			SystemBundleUtil.getBundleContext());

		Mockito.verify(
			elasticsearchConnectionManager, Mockito.never()
		).addElasticsearchConnection(
			Mockito.any()
		);

		Mockito.verify(
			elasticsearchConnectionManager, Mockito.never()
		).removeElasticsearchConnection(
			Mockito.any()
		);
	}

	@Test
	public void testActivateRemoteModeEnabledWithoutConnectionId() {
		Mockito.when(
			_elasticsearchConfigurationWrapper.productionModeEnabled()
		).thenReturn(
			true
		);

		Mockito.when(
			_elasticsearchConfigurationWrapper.remoteClusterConnectionId()
		).thenReturn(
			null
		);

		Mockito.when(
			_elasticsearchConfigurationWrapper.networkHostAddresses()
		).thenReturn(
			new String[] {"http://localhost:9200"}
		);

		ElasticsearchConnectionManager elasticsearchConnectionManager =
			Mockito.spy(_elasticsearchConnectionManager);

		elasticsearchConnectionManager.activate(
			SystemBundleUtil.getBundleContext());

		Mockito.verify(
			elasticsearchConnectionManager
		).addElasticsearchConnection(
			Mockito.any()
		);

		Mockito.verify(
			elasticsearchConnectionManager, Mockito.never()
		).removeElasticsearchConnection(
			Mockito.any()
		);
	}

	@Test
	public void testAddConnectionNoConnectionIdAndIsActive() {
		ElasticsearchConnection elasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);

		Mockito.when(
			elasticsearchConnection.getConnectionId()
		).thenReturn(
			null
		);

		Mockito.when(
			elasticsearchConnection.isActive()
		).thenReturn(
			true
		);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection);

		Mockito.verify(
			elasticsearchConnection, Mockito.never()
		).isActive();

		Mockito.verify(
			elasticsearchConnection, Mockito.never()
		).connect();
	}

	@Test
	public void testAddConnectionNoConnectionIdAndIsNotActive() {
		ElasticsearchConnection elasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);

		Mockito.when(
			elasticsearchConnection.getConnectionId()
		).thenReturn(
			null
		);

		Mockito.when(
			elasticsearchConnection.isActive()
		).thenReturn(
			false
		);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection);

		Mockito.verify(
			elasticsearchConnection, Mockito.never()
		).isActive();

		Mockito.verify(
			elasticsearchConnection, Mockito.never()
		).connect();
	}

	@Test
	public void testAddConnectionWithConnectionIdAndIsActive()
		throws Exception {

		ElasticsearchConnection elasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);

		Mockito.when(
			elasticsearchConnection.getConnectionId()
		).thenReturn(
			"test"
		);

		Mockito.when(
			elasticsearchConnection.isActive()
		).thenReturn(
			true
		);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection);

		_elasticsearchConnectionManager.getElasticsearchConnection(
			elasticsearchConnection.getConnectionId());

		Mockito.verify(
			elasticsearchConnection
		).isActive();

		Mockito.verify(
			elasticsearchConnection
		).connect();

		_testAddConnectionAfterFailedStart();
		_testAddConnectionWhileAnotherOneConnects();
		_testAddConnectionWhileTwoOthersConnect();
		_testAddConnectionWithConnectionIdInUse();
		_testAddConnectionWithFailedConnect();
	}

	@Test
	public void testAddConnectionWithConnectionIdAndIsNotActive() {
		ElasticsearchConnection elasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);

		Mockito.when(
			elasticsearchConnection.getConnectionId()
		).thenReturn(
			"test"
		);

		Mockito.when(
			elasticsearchConnection.isActive()
		).thenReturn(
			false
		);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection);

		Mockito.verify(
			elasticsearchConnection
		).isActive();

		Mockito.verify(
			elasticsearchConnection, Mockito.never()
		).connect();
	}

	@Test
	public void testApplyProxyConfigurationInElasticsearchConnection() {
		_enableRemoteMode();

		String[] networkHostAddresses = RandomTestUtil.randomStrings(10);

		Mockito.when(
			_elasticsearchConfigurationWrapper.networkHostAddresses()
		).thenReturn(
			networkHostAddresses
		);

		String proxyHost = RandomTestUtil.randomString();

		Mockito.when(
			_elasticsearchConfigurationWrapper.proxyHost()
		).thenReturn(
			proxyHost
		);

		String proxyPassword = RandomTestUtil.randomString();

		Mockito.when(
			_elasticsearchConfigurationWrapper.proxyPassword()
		).thenReturn(
			proxyPassword
		);

		int proxyPort = RandomTestUtil.randomInt();

		Mockito.when(
			_elasticsearchConfigurationWrapper.proxyPort()
		).thenReturn(
			proxyPort
		);

		String proxyUserName = RandomTestUtil.randomString();

		Mockito.when(
			_elasticsearchConfigurationWrapper.proxyUserName()
		).thenReturn(
			proxyUserName
		);

		_elasticsearchConnectionManager.applyConfigurations();

		ProxyConfig proxyConfig = ReflectionTestUtil.getFieldValue(
			_elasticsearchConnectionManager.getElasticsearchConnection(),
			"_proxyConfig");

		Assert.assertEquals(proxyHost, proxyConfig.getHost());
		Assert.assertEquals(proxyPassword, proxyConfig.getPassword());
		Assert.assertEquals(proxyPort, proxyConfig.getPort());
		Assert.assertEquals(proxyUserName, proxyConfig.getUserName());
	}

	@Test
	public void testDeactivate() {
		_elasticsearchConnectionManager.deactivate();

		Mockito.verify(
			_remoteElasticsearchConnection1
		).close();

		Mockito.verify(
			_remoteElasticsearchConnection2
		).close();

		Mockito.verify(
			_remoteElasticsearchConnection3
		).close();

		Mockito.verify(
			_sidecarElasticsearchConnection
		).close();
	}

	@Test
	public void testGetElasticsearchClientWithRemoteModeDisabled() {
		Assert.assertEquals(
			_sidecarElasticsearchConnection.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient());
	}

	@Test
	public void testGetElasticsearchClientWithRemoteModeDisabledAndConnectionId() {
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_sidecarElasticsearchConnection.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient());

		_setRemoteConnectionId(_REMOTE_2_CONNECTION_ID);

		Assert.assertEquals(
			_sidecarElasticsearchConnection.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient());
	}

	@Test
	public void testGetElasticsearchClientWithRemoteModeEnabled() {
		_enableRemoteMode();

		Assert.assertEquals(
			_defaultRemoteElasticsearchConnection.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient());
	}

	@Test
	public void testGetElasticsearchClientWithRemoteModeEnabledAndConnectionId() {
		_enableRemoteMode();
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection1.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient());

		_setRemoteConnectionId(_REMOTE_2_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection2.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient());
	}

	@Test
	public void testGetElasticsearchConnectionWithRemoteModeDisabled()
		throws Exception {

		Assert.assertEquals(
			_sidecarElasticsearchConnection,
			_elasticsearchConnectionManager.getElasticsearchConnection());

		_testGetElasticsearchConnectionWithChangedConnectionId();

		_testGetElasticsearchConnectionWithConnectionConfiguration();

		_testGetElasticsearchConnectionWithDeletedConnectionConfiguration();

		_testGetElasticsearchConnectionWithUnchangedConnectionId();

		_testGetElasticsearchConnectionWithUnreadableConnectionConfiguration();
	}

	@Test
	public void testGetElasticsearchConnectionWithRemoteModeEnabled() {
		_enableRemoteMode();

		Assert.assertEquals(
			_defaultRemoteElasticsearchConnection,
			_elasticsearchConnectionManager.getElasticsearchConnection());
	}

	@Test
	public void testGetElasticsearchConnectionWithRemoteModeEnabledAndConnectionId() {
		_enableRemoteMode();
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection1,
			_elasticsearchConnectionManager.getElasticsearchConnection());

		_setRemoteConnectionId(_REMOTE_2_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection2,
			_elasticsearchConnectionManager.getElasticsearchConnection());
	}

	@Test
	public void testGetExplicitElasticsearchClientWhenRestClientNull() {
		try {
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_3_CONNECTION_ID);

			Assert.fail();
		}
		catch (ElasticsearchConnectionNotInitializedException
					elasticsearchConnectionNotInitializedException) {

			String message =
				elasticsearchConnectionNotInitializedException.getMessage();

			Assert.assertTrue(
				message.contains("Elasticsearch client not found"));
		}
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeDisabled() {
		Assert.assertEquals(
			_remoteElasticsearchConnection1.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_1_CONNECTION_ID));

		Assert.assertEquals(
			_remoteElasticsearchConnection2.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeDisabledAndConnectionDoesNotExist() {
		try {
			_elasticsearchConnectionManager.getElasticsearchClient("none");

			Assert.fail();
		}
		catch (ElasticsearchConnectionNotInitializedException
					elasticsearchConnectionNotInitializedException) {

			String message =
				elasticsearchConnectionNotInitializedException.getMessage();

			Assert.assertTrue(
				message.contains("Elasticsearch connection not found"));
		}
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeDisabledAndDifferentConnectionId() {
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection2.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeDisabledAndIdNull() {
		Assert.assertEquals(
			_sidecarElasticsearchConnection.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(null));
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeEnabled() {
		_enableRemoteMode();

		Assert.assertEquals(
			_remoteElasticsearchConnection1.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_1_CONNECTION_ID));

		Assert.assertEquals(
			_remoteElasticsearchConnection2.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeEnabledAndConnectionDoesNotExist() {
		_enableRemoteMode();

		try {
			_elasticsearchConnectionManager.getElasticsearchClient("none");

			Assert.fail();
		}
		catch (ElasticsearchConnectionNotInitializedException
					elasticsearchConnectionNotInitializedException) {

			String message =
				elasticsearchConnectionNotInitializedException.getMessage();

			Assert.assertTrue(
				message.contains("Elasticsearch connection not found"));
		}
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeEnabledAndDifferentConnectionId() {
		_enableRemoteMode();
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection2.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeEnabledAndIdNull() {
		_enableRemoteMode();

		Assert.assertEquals(
			_defaultRemoteElasticsearchConnection.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(null));
	}

	@Test
	public void testGetExplicitElasticsearchConnectionWhenConnectionDoesNotExist() {
		Assert.assertEquals(
			null,
			_elasticsearchConnectionManager.getElasticsearchConnection("none"));
	}

	@Test
	public void testGetExplicitElasticsearchConnectionWhenConnectionIdNull() {
		try {
			_elasticsearchConnectionManager.getElasticsearchConnection(null);

			Assert.fail();
		}
		catch (NullPointerException nullPointerException) {
		}
	}

	@Test
	public void testGetExplicitElasticsearchConnectionWithDifferentConnectionId() {
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection2,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchConnectionWithRemoteModeDisabled() {
		Assert.assertEquals(
			_remoteElasticsearchConnection1,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_1_CONNECTION_ID));

		Assert.assertEquals(
			_remoteElasticsearchConnection2,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchConnectionWithRemoteModeEnabled() {
		_enableRemoteMode();

		Assert.assertEquals(
			_remoteElasticsearchConnection1,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_1_CONNECTION_ID));

		Assert.assertEquals(
			_remoteElasticsearchConnection2,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchConnectionWithRemoteModeEnabledAndDifferentConnectionId() {
		_enableRemoteMode();
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection2,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testRemoveConnectionThatDoesNotExistWithConnectionId() {
		ElasticsearchConnection elasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);

		Mockito.when(
			elasticsearchConnection.getConnectionId()
		).thenReturn(
			"test"
		);

		_elasticsearchConnectionManager.removeElasticsearchConnection(
			elasticsearchConnection.getConnectionId());

		Mockito.verify(
			elasticsearchConnection, Mockito.never()
		).close();
	}

	@Test
	public void testRemoveConnectionThatExistsWithConnectionId()
		throws Exception {

		_elasticsearchConnectionManager.removeElasticsearchConnection(
			_remoteElasticsearchConnection1.getConnectionId());

		Mockito.verify(
			_remoteElasticsearchConnection1
		).close();

		_testRemoveConnectionWhileAnotherOneIsAdded();
		_testRemoveConnectionWhileConnecting();
	}

	@Test
	public void testRemoveConnectionWithNullConnectionId() {
		_elasticsearchConnectionManager.removeElasticsearchConnection(null);
	}

	private ElasticsearchConnection _assertConnected(String connectionId) {
		ElasticsearchConnection elasticsearchConnection =
			_elasticsearchConnectionManager.getElasticsearchConnection(
				connectionId);

		Assert.assertTrue(elasticsearchConnection.isConnected());

		return elasticsearchConnection;
	}

	private void _assertElasticsearchConnectionNotFound(String connectionId) {
		Assert.assertNull(
			_elasticsearchConnectionManager.getElasticsearchConnection(
				connectionId));
	}

	private ElasticsearchConnectionManager
		_createElasticsearchConnectionManager(
			ElasticsearchConnection remoteElasticsearchConnection1,
			ElasticsearchConnection remoteElasticsearchConnection2,
			ElasticsearchConnection remoteElasticsearchConnection3,
			ElasticsearchConnection sidecarElasticsearchConnection) {

		ElasticsearchConnectionManager elasticsearchConnectionManager =
			new ElasticsearchConnectionManager() {
				{
					elasticsearchConfigurationWrapper =
						_elasticsearchConfigurationWrapper;
					http = _http;
				}
			};

		ReflectionTestUtil.setFieldValue(
			elasticsearchConnectionManager, "_configurationAdmin",
			_configurationAdmin);
		ReflectionTestUtil.setFieldValue(
			elasticsearchConnectionManager, "_secretResolver", _secretResolver);

		elasticsearchConnectionManager.addElasticsearchConnection(
			remoteElasticsearchConnection1);
		elasticsearchConnectionManager.addElasticsearchConnection(
			remoteElasticsearchConnection2);
		elasticsearchConnectionManager.addElasticsearchConnection(
			remoteElasticsearchConnection3);
		elasticsearchConnectionManager.addElasticsearchConnection(
			sidecarElasticsearchConnection);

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

		elasticsearchConnectionManager.activate(bundleContext);

		return elasticsearchConnectionManager;
	}

	private ElasticsearchConnection _createSidecarElasticsearchConnection(
		String name, Runnable runnable) {

		return new ElasticsearchConnection.Builder(
			() -> new String[] {"http://localhost:9200"}
		).active(
			true
		).connectionId(
			ConnectionConstants.SIDECAR_CONNECTION_ID
		).postCloseRunnable(
			() -> _events.add("stopped " + name)
		).preConnectRunnable(
			() -> {
				_events.add("starting " + name);

				runnable.run();

				_events.add("started " + name);
			}
		).build();
	}

	private void _enableRemoteMode() {
		Mockito.when(
			_elasticsearchConfigurationWrapper.productionModeEnabled()
		).thenReturn(
			true
		);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			_defaultRemoteElasticsearchConnection);
	}

	@SuppressWarnings("unchecked")
	private void _fireConfigurationEvent(String pid, int type) {
		_configurationListener.configurationEvent(
			new ConfigurationEvent(
				Mockito.mock(ServiceReference.class), type,
				ElasticsearchConnectionConfiguration.class.getName(), pid));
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

	private ElasticsearchConnection _mockElasticsearchConnection(
		String connectionId) {

		ElasticsearchConnection elasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);

		Mockito.when(
			elasticsearchConnection.getConnectionId()
		).thenReturn(
			connectionId
		);

		return elasticsearchConnection;
	}

	private void _resetAndSetUpMocks() {
		Mockito.reset(
			_configurationAdmin, _defaultRemoteElasticsearchConnection,
			_elasticsearchConfigurationWrapper, _remoteElasticsearchConnection1,
			_remoteElasticsearchConnection2, _remoteElasticsearchConnection3,
			_sidecarElasticsearchConnection);

		_setUpDefaultConnection();
		_setUpOperationModeResolver();
		_setUpRemoteConnection1();
		_setUpRemoteConnection2();
		_setUpRemoteConnection3();
		_setUpSidecarConnection();
	}

	private String _resolve(String value) {
		return "resolved:" + value;
	}

	private void _setRemoteConnectionId(String connectionId) {
		Mockito.when(
			_elasticsearchConfigurationWrapper.remoteClusterConnectionId()
		).thenReturn(
			connectionId
		);
	}

	private void _setUpDefaultConnection() {
		Mockito.when(
			_defaultRemoteElasticsearchConnection.getConnectionId()
		).thenReturn(
			ConnectionConstants.REMOTE_CONNECTION_ID
		);

		Mockito.when(
			_defaultRemoteElasticsearchConnection.getElasticsearchClient()
		).thenReturn(
			Mockito.mock(ElasticsearchClient.class)
		);

		Mockito.when(
			_defaultRemoteElasticsearchConnection.isActive()
		).thenReturn(
			true
		);
	}

	private void _setUpOperationModeResolver() {
		Mockito.when(
			_elasticsearchConfigurationWrapper.productionModeEnabled()
		).thenReturn(
			false
		);
	}

	private void _setUpRemoteConnection1() {
		Mockito.when(
			_remoteElasticsearchConnection1.getConnectionId()
		).thenReturn(
			_REMOTE_1_CONNECTION_ID
		);

		Mockito.when(
			_remoteElasticsearchConnection1.getElasticsearchClient()
		).thenReturn(
			Mockito.mock(ElasticsearchClient.class)
		);

		Mockito.when(
			_remoteElasticsearchConnection1.isActive()
		).thenReturn(
			true
		);
	}

	private void _setUpRemoteConnection2() {
		Mockito.when(
			_remoteElasticsearchConnection2.getConnectionId()
		).thenReturn(
			_REMOTE_2_CONNECTION_ID
		);

		Mockito.when(
			_remoteElasticsearchConnection2.getElasticsearchClient()
		).thenReturn(
			Mockito.mock(ElasticsearchClient.class)
		);

		Mockito.when(
			_remoteElasticsearchConnection2.isActive()
		).thenReturn(
			true
		);
	}

	private void _setUpRemoteConnection3() {
		Mockito.when(
			_remoteElasticsearchConnection3.getConnectionId()
		).thenReturn(
			_REMOTE_3_CONNECTION_ID
		);

		Mockito.when(
			_remoteElasticsearchConnection3.getElasticsearchClient()
		).thenReturn(
			null
		);

		Mockito.when(
			_remoteElasticsearchConnection3.isActive()
		).thenReturn(
			false
		);
	}

	private void _setUpSidecarConnection() {
		Mockito.when(
			_sidecarElasticsearchConnection.getConnectionId()
		).thenReturn(
			ConnectionConstants.SIDECAR_CONNECTION_ID
		);

		Mockito.when(
			_sidecarElasticsearchConnection.getElasticsearchClient()
		).thenReturn(
			Mockito.mock(ElasticsearchClient.class)
		);

		Mockito.when(
			_sidecarElasticsearchConnection.isActive()
		).thenReturn(
			true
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
					ElasticsearchConnectionConfiguration.class.getName() + ")")
		).thenReturn(
			new Configuration[] {configuration1, configuration2}
		);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				ElasticsearchConnectionManager.class.getName(),
				LoggerTestUtil.ERROR)) {

			_elasticsearchConnectionManager =
				_createElasticsearchConnectionManager(
					_sidecarElasticsearchConnection,
					_remoteElasticsearchConnection1,
					_remoteElasticsearchConnection2,
					_remoteElasticsearchConnection3);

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
					ElasticsearchConnectionConfiguration.class.getName() + ")")
		).thenThrow(
			ioException
		);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				ElasticsearchConnectionManager.class.getName(),
				LoggerTestUtil.ERROR)) {

			_elasticsearchConnectionManager =
				_createElasticsearchConnectionManager(
					_sidecarElasticsearchConnection,
					_remoteElasticsearchConnection1,
					_remoteElasticsearchConnection2,
					_remoteElasticsearchConnection3);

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
			_remoteElasticsearchConnection1,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_1_CONNECTION_ID));
	}

	private void _testAddConnectionAfterFailedStart() {
		setUp();

		NoClassDefFoundError noClassDefFoundError = new NoClassDefFoundError();

		_elasticsearchConnectionManager.addElasticsearchConnection(
			_createSidecarElasticsearchConnection(
				"1",
				() -> {
					throw noClassDefFoundError;
				}));

		ElasticsearchConnection elasticsearchConnection =
			_createSidecarElasticsearchConnection(
				"2",
				() -> {
				});

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				ElasticsearchConnectionManager.class.getName(),
				LoggerTestUtil.ERROR)) {

			_elasticsearchConnectionManager.addElasticsearchConnection(
				elasticsearchConnection);

			Assert.assertSame(
				elasticsearchConnection,
				_elasticsearchConnectionManager.getElasticsearchConnection(
					ConnectionConstants.SIDECAR_CONNECTION_ID));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Unable to close connection", logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.ERROR, logEntry.getPriority());

			Throwable throwable = logEntry.getThrowable();

			Assert.assertSame(noClassDefFoundError, throwable.getCause());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		Assert.assertTrue(elasticsearchConnection.isConnected());
	}

	private void _testAddConnectionWhileAnotherOneConnects() throws Exception {
		setUp();

		CountDownLatch countDownLatch = new CountDownLatch(1);
		Semaphore semaphore = new Semaphore(0);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			_createSidecarElasticsearchConnection(
				"1",
				() -> {
					countDownLatch.countDown();

					semaphore.acquireUninterruptibly();
				}));

		countDownLatch.await();

		ElasticsearchConnection elasticsearchConnection =
			_createSidecarElasticsearchConnection(
				"2",
				() -> {
				});

		FutureTask<Void> futureTask = new FutureTask<>(
			() -> _elasticsearchConnectionManager.addElasticsearchConnection(
				elasticsearchConnection),
			null);

		Thread thread = new Thread(futureTask);

		thread.start();

		while ((thread.getState() != Thread.State.WAITING) &&
			   !futureTask.isDone()) {

			Thread.onSpinWait();
		}

		boolean done = futureTask.isDone();

		semaphore.release();

		Assert.assertTrue(done);

		Assert.assertSame(
			elasticsearchConnection,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				ConnectionConstants.SIDECAR_CONNECTION_ID));

		Assert.assertEquals(
			Arrays.asList(
				"starting 1", "started 1", "stopped 1", "starting 2",
				"started 2"),
			_events);
	}

	private void _testAddConnectionWhileTwoOthersConnect() throws Exception {
		setUp();

		CountDownLatch countDownLatch = new CountDownLatch(1);
		Semaphore semaphore = new Semaphore(0);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			_createSidecarElasticsearchConnection(
				"1",
				() -> {
					countDownLatch.countDown();

					semaphore.acquireUninterruptibly();
				}));

		countDownLatch.await();

		_elasticsearchConnectionManager.addElasticsearchConnection(
			_createSidecarElasticsearchConnection(
				"2",
				() -> {
				}));

		ElasticsearchConnection elasticsearchConnection =
			_createSidecarElasticsearchConnection(
				"3",
				() -> {
				});

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection);

		semaphore.release();

		Assert.assertSame(
			elasticsearchConnection,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				ConnectionConstants.SIDECAR_CONNECTION_ID));

		Assert.assertEquals(
			Arrays.asList(
				"starting 1", "started 1", "stopped 1", "starting 2",
				"started 2", "stopped 2", "starting 3", "started 3"),
			_events);
	}

	private void _testAddConnectionWithConnectionIdInUse() {
		ElasticsearchConnection elasticsearchConnection =
			_mockElasticsearchConnection(_REMOTE_1_CONNECTION_ID);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection);

		Assert.assertSame(
			elasticsearchConnection,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_1_CONNECTION_ID));

		Mockito.verify(
			_remoteElasticsearchConnection1
		).close();
	}

	private void _testAddConnectionWithFailedConnect() {
		String connectionId = RandomTestUtil.randomString();

		ElasticsearchConnection elasticsearchConnection =
			_mockElasticsearchConnection(connectionId);

		Mockito.when(
			elasticsearchConnection.isActive()
		).thenReturn(
			true
		);

		RuntimeException runtimeException = new RuntimeException();

		Mockito.doThrow(
			runtimeException
		).when(
			elasticsearchConnection
		).connect();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				ElasticsearchConnectionManager.class.getName(),
				LoggerTestUtil.ERROR)) {

			_elasticsearchConnectionManager.addElasticsearchConnection(
				elasticsearchConnection);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Elasticsearch connection " + connectionId +
					" could not be established. Search will be unavailable.",
				logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.ERROR, logEntry.getPriority());
			Assert.assertSame(runtimeException, logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		Assert.assertSame(
			elasticsearchConnection,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				connectionId));

		try {
			_elasticsearchConnectionManager.getElasticsearchClient(
				connectionId);

			Assert.fail();
		}
		catch (ElasticsearchConnectionNotInitializedException
					elasticsearchConnectionNotInitializedException) {
		}

		Collection<ElasticsearchConnection> elasticsearchConnections =
			_elasticsearchConnectionManager.getElasticsearchConnections();

		Assert.assertTrue(
			elasticsearchConnections.contains(elasticsearchConnection));

		_elasticsearchConnectionManager.removeElasticsearchConnection(
			connectionId);

		Assert.assertNull(
			_elasticsearchConnectionManager.getElasticsearchConnection(
				connectionId));
	}

	private void _testGetElasticsearchConnectionWithChangedConnectionId()
		throws Exception {

		setUp();

		String connectionId1 = RandomTestUtil.randomString();
		String pid = RandomTestUtil.randomString();

		_updateElasticsearchConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId1
			).build());

		ElasticsearchConnection elasticsearchConnection = _assertConnected(
			connectionId1);

		String connectionId2 = RandomTestUtil.randomString();

		_updateElasticsearchConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId2
			).build());

		Assert.assertFalse(elasticsearchConnection.isConnected());

		_assertElasticsearchConnectionNotFound(connectionId1);

		_assertConnected(connectionId2);
	}

	private void _testGetElasticsearchConnectionWithConnectionConfiguration()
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

		_updateElasticsearchConnectionConfiguration(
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

		ElasticsearchConnection elasticsearchConnection =
			_elasticsearchConnectionManager.getElasticsearchConnection(
				connectionId);

		Assert.assertFalse(elasticsearchConnection.isActive());
		Assert.assertEquals(
			Boolean.valueOf(authenticationEnabled),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_authenticationEnabled"));
		Assert.assertEquals(
			Boolean.valueOf(compressionEnabled),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_compressionEnabled"));
		Assert.assertFalse(elasticsearchConnection.isConnected());
		Assert.assertEquals(
			connectionId, elasticsearchConnection.getConnectionId());
		Assert.assertEquals(
			Boolean.valueOf(httpSSLEnabled),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_httpSSLEnabled"));
		Assert.assertEquals(
			Integer.valueOf(maxConnections),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_maxConnections"));
		Assert.assertEquals(
			Integer.valueOf(maxConnectionsPerRoute),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_maxConnectionsPerRoute"));

		Supplier<String[]> networkHostAddressesSupplier =
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_networkHostAddressesSupplier");

		Assert.assertArrayEquals(
			networkHostAddresses, networkHostAddressesSupplier.get());

		Assert.assertEquals(
			_resolve(password),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_password"));
		Assert.assertEquals(
			_resolve(truststorePassword),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_truststorePassword"));
		Assert.assertEquals(
			truststorePath,
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_truststorePath"));
		Assert.assertEquals(
			truststoreType,
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_truststoreType"));
		Assert.assertEquals(
			userName,
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_userName"));

		ProxyConfig proxyConfig = ReflectionTestUtil.getFieldValue(
			elasticsearchConnection, "_proxyConfig");

		Assert.assertEquals(proxyHost, proxyConfig.getHost());
		Assert.assertEquals(_resolve(proxyPassword), proxyConfig.getPassword());
		Assert.assertEquals(proxyPort, proxyConfig.getPort());
		Assert.assertTrue(proxyConfig.shouldApplyCredentials());
		Assert.assertEquals(proxyUserName, proxyConfig.getUserName());
	}

	private void _testGetElasticsearchConnectionWithDeletedConnectionConfiguration()
		throws Exception {

		setUp();

		String connectionId = RandomTestUtil.randomString();
		String pid = RandomTestUtil.randomString();

		_updateElasticsearchConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		ElasticsearchConnection elasticsearchConnection = _assertConnected(
			connectionId);

		Mockito.when(
			_configurationAdmin.listConfigurations("(service.pid=" + pid + ")")
		).thenReturn(
			null
		);

		_fireConfigurationEvent(pid, ConfigurationEvent.CM_DELETED);

		Assert.assertFalse(elasticsearchConnection.isConnected());

		_assertElasticsearchConnectionNotFound(connectionId);
	}

	private void _testGetElasticsearchConnectionWithUnchangedConnectionId()
		throws Exception {

		setUp();

		String connectionId = RandomTestUtil.randomString();
		String pid = RandomTestUtil.randomString();

		_updateElasticsearchConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		ElasticsearchConnection elasticsearchConnection = _assertConnected(
			connectionId);

		_updateElasticsearchConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		Assert.assertNotSame(
			elasticsearchConnection, _assertConnected(connectionId));
		Assert.assertFalse(elasticsearchConnection.isConnected());
	}

	private void _testGetElasticsearchConnectionWithUnreadableConnectionConfiguration()
		throws Exception {

		setUp();

		String connectionId = RandomTestUtil.randomString();
		String pid = RandomTestUtil.randomString();

		_updateElasticsearchConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		ElasticsearchConnection elasticsearchConnection = _assertConnected(
			connectionId);

		IOException ioException = new IOException();

		Mockito.when(
			_configurationAdmin.listConfigurations("(service.pid=" + pid + ")")
		).thenThrow(
			ioException
		);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				ElasticsearchConnectionManager.class.getName(),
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

		Assert.assertFalse(elasticsearchConnection.isConnected());

		_assertElasticsearchConnectionNotFound(connectionId);
	}

	private void _testRemoveConnectionWhileAnotherOneIsAdded() {
		setUp();

		ElasticsearchConnection elasticsearchConnection =
			_mockElasticsearchConnection(_REMOTE_1_CONNECTION_ID);

		Mockito.doAnswer(
			invocationOnMock -> {
				_elasticsearchConnectionManager.addElasticsearchConnection(
					elasticsearchConnection);

				return null;
			}
		).when(
			_remoteElasticsearchConnection1
		).close();

		_elasticsearchConnectionManager.removeElasticsearchConnection(
			_REMOTE_1_CONNECTION_ID);

		Assert.assertSame(
			elasticsearchConnection,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_1_CONNECTION_ID));
	}

	private void _testRemoveConnectionWhileConnecting() throws Exception {
		setUp();

		CountDownLatch countDownLatch = new CountDownLatch(1);
		Semaphore semaphore = new Semaphore(0);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			_createSidecarElasticsearchConnection(
				"1",
				() -> {
					countDownLatch.countDown();

					semaphore.acquireUninterruptibly();
				}));

		countDownLatch.await();

		FutureTask<Void> futureTask = new FutureTask<>(
			() -> _elasticsearchConnectionManager.removeElasticsearchConnection(
				ConnectionConstants.SIDECAR_CONNECTION_ID),
			null);

		Thread thread = new Thread(futureTask);

		thread.start();

		while ((thread.getState() != Thread.State.WAITING) &&
			   !futureTask.isDone()) {

			Thread.onSpinWait();
		}

		semaphore.release();

		futureTask.get();

		Assert.assertEquals(
			Arrays.asList("starting 1", "started 1", "stopped 1"), _events);

		Assert.assertNull(
			_elasticsearchConnectionManager.getElasticsearchConnection(
				ConnectionConstants.SIDECAR_CONNECTION_ID));
	}

	private void _updateElasticsearchConnectionConfiguration(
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
	private final ElasticsearchConnection
		_defaultRemoteElasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);
	private final ElasticsearchConfigurationWrapper
		_elasticsearchConfigurationWrapper = Mockito.mock(
			ElasticsearchConfigurationWrapper.class);
	private ElasticsearchConnectionManager _elasticsearchConnectionManager;
	private final List<String> _events = Collections.synchronizedList(
		new ArrayList<>());
	private final Http _http = Mockito.mock(Http.class);
	private final ElasticsearchConnection _remoteElasticsearchConnection1 =
		Mockito.mock(ElasticsearchConnection.class);
	private final ElasticsearchConnection _remoteElasticsearchConnection2 =
		Mockito.mock(ElasticsearchConnection.class);
	private final ElasticsearchConnection _remoteElasticsearchConnection3 =
		Mockito.mock(ElasticsearchConnection.class);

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

	private final ElasticsearchConnection _sidecarElasticsearchConnection =
		Mockito.mock(ElasticsearchConnection.class);

}