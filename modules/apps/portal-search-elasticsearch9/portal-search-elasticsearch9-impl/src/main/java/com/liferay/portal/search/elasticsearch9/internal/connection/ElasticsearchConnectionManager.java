/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.connection;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.JsonpMapper;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;

import com.liferay.osgi.service.tracker.collections.ActivationScope;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.concurrent.SystemExecutorServiceUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.PortalInetSocketAddressEventListener;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.search.ccr.CrossClusterReplicationConfigurationHelper;
import com.liferay.portal.search.elasticsearch9.configuration.ElasticsearchConnectionConfiguration;
import com.liferay.portal.search.elasticsearch9.internal.configuration.ElasticsearchConfigurationObserver;
import com.liferay.portal.search.elasticsearch9.internal.configuration.ElasticsearchConfigurationWrapper;
import com.liferay.portal.search.elasticsearch9.internal.connection.constants.ConnectionConstants;
import com.liferay.portal.security.key.secret.SecretContextFactory;
import com.liferay.portal.security.key.secret.SecretResolver;

import java.net.InetSocketAddress;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Dictionary;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.FutureTask;
import java.util.function.Supplier;

import org.osgi.framework.BundleContext;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.cm.ConfigurationListener;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Michael C. Han
 */
@Component(service = ElasticsearchConnectionManager.class)
public class ElasticsearchConnectionManager
	implements ElasticsearchClientResolver, ElasticsearchConfigurationObserver {

	public void addElasticsearchConnection(
		ElasticsearchConnection elasticsearchConnection) {

		String connectionId = elasticsearchConnection.getConnectionId();

		if (connectionId == null) {
			if (_log.isWarnEnabled()) {
				_log.warn("Skipping connection because connection ID is null");
			}

			return;
		}

		if (connectionId.equals(ConnectionConstants.SIDECAR_CONNECTION_ID)) {
			_elasticsearchConnectionSuppliers.compute(
				connectionId,
				(key, previousElasticsearchConnectionSupplier) ->
					_createElasticsearchConnectionSupplier(
						elasticsearchConnection,
						previousElasticsearchConnectionSupplier));
		}
		else {
			_connect(elasticsearchConnection);

			Supplier<ElasticsearchConnection>
				previousElasticsearchConnectionSupplier =
					_elasticsearchConnectionSuppliers.put(
						connectionId, () -> elasticsearchConnection);

			if (previousElasticsearchConnectionSupplier != null) {
				_close(previousElasticsearchConnectionSupplier);
			}
		}
	}

	@Override
	public int compareTo(
		ElasticsearchConfigurationObserver elasticsearchConfigurationObserver) {

		return elasticsearchConfigurationWrapper.compare(
			this, elasticsearchConfigurationObserver);
	}

	@Override
	public ElasticsearchClient getElasticsearchClient() {
		return getElasticsearchClient(null);
	}

	@Override
	public ElasticsearchClient getElasticsearchClient(String connectionId) {
		return getElasticsearchClient(connectionId, false);
	}

	@Override
	public ElasticsearchClient getElasticsearchClient(
		String connectionId, boolean preferLocalCluster) {

		ElasticsearchConnection elasticsearchConnection =
			getElasticsearchConnection(connectionId, preferLocalCluster);

		if (elasticsearchConnection == null) {
			throw new ElasticsearchConnectionNotInitializedException(
				_getExceptionMessage(
					"Elasticsearch connection not found.", connectionId,
					preferLocalCluster));
		}

		ElasticsearchClient elasticsearchClient =
			elasticsearchConnection.getElasticsearchClient();

		if (elasticsearchClient == null) {
			throw new ElasticsearchConnectionNotInitializedException(
				_getExceptionMessage(
					"Elasticsearch client not found.",
					elasticsearchConnection.getConnectionId(),
					preferLocalCluster));
		}

		return elasticsearchClient;
	}

	public ElasticsearchConnection getElasticsearchConnection() {
		return getElasticsearchConnection(null, false);
	}

	public ElasticsearchConnection getElasticsearchConnection(
		boolean preferLocalCluster) {

		return getElasticsearchConnection(null, preferLocalCluster);
	}

	public ElasticsearchConnection getElasticsearchConnection(
		String connectionId) {

		Supplier<ElasticsearchConnection> elasticsearchConnectionSupplier =
			_elasticsearchConnectionSuppliers.get(connectionId);

		if (_log.isDebugEnabled()) {
			if (elasticsearchConnectionSupplier != null) {
				_log.debug("Returning connection with ID: " + connectionId);
			}
			else {
				_log.debug(
					"Connection not found. Returning null for ID: " +
						connectionId);
			}
		}

		if (elasticsearchConnectionSupplier == null) {
			return null;
		}

		return elasticsearchConnectionSupplier.get();
	}

	public Collection<ElasticsearchConnection> getElasticsearchConnections() {
		List<ElasticsearchConnection> elasticsearchConnections =
			new ArrayList<>();

		for (Supplier<ElasticsearchConnection> supplier :
				_elasticsearchConnectionSuppliers.values()) {

			elasticsearchConnections.add(supplier.get());
		}

		return elasticsearchConnections;
	}

	@Override
	public JsonpMapper getJsonpMapper(String connectionId) {
		ElasticsearchConnection elasticsearchConnection;

		if (connectionId == null) {
			elasticsearchConnection = getElasticsearchConnection();
		}
		else {
			elasticsearchConnection = getElasticsearchConnection(connectionId);
		}

		if ((elasticsearchConnection != null) &&
			elasticsearchConnection.isConnected()) {

			return elasticsearchConnection.getJsonpMapper();
		}

		return new JacksonJsonpMapper();
	}

	public String getLocalClusterConnectionId() {
		InetSocketAddress portalInetSocketAddress = _portalInetSocketAddress;

		CrossClusterReplicationConfigurationHelper
			currentCrossClusterReplicationConfigurationHelper =
				_crossClusterReplicationConfigurationHelperSnapshot.get();

		if (portalInetSocketAddress == null) {
			if (currentCrossClusterReplicationConfigurationHelper == null) {
				return null;
			}

			List<String> localClusterConnectionIds =
				currentCrossClusterReplicationConfigurationHelper.
					getLocalClusterConnectionIds();

			if (localClusterConnectionIds.isEmpty()) {
				return null;
			}

			return localClusterConnectionIds.get(0);
		}

		Map<String, String> localClusterConnectionConfigurations =
			currentCrossClusterReplicationConfigurationHelper.
				getLocalClusterConnectionIdsMap();

		String localClusterNodeHostName =
			portalInetSocketAddress.getHostName() + StringPool.COLON +
				portalInetSocketAddress.getPort();

		return localClusterConnectionConfigurations.get(
			localClusterNodeHostName);
	}

	@Override
	public int getPriority() {
		return 2;
	}

	public boolean isCrossClusterReplicationEnabled() {
		CrossClusterReplicationConfigurationHelper
			currentCrossClusterReplicationConfigurationHelper =
				_crossClusterReplicationConfigurationHelperSnapshot.get();

		if (currentCrossClusterReplicationConfigurationHelper == null) {
			return false;
		}

		return currentCrossClusterReplicationConfigurationHelper.
			isCrossClusterReplicationEnabled();
	}

	@Override
	public void onElasticsearchConfigurationUpdate() {
		applyConfigurations();
	}

	public void removeElasticsearchConnection(String connectionId) {
		if (connectionId == null) {
			return;
		}

		Supplier<ElasticsearchConnection> elasticsearchConnectionSupplier =
			_elasticsearchConnectionSuppliers.remove(connectionId);

		if (elasticsearchConnectionSupplier != null) {
			_close(elasticsearchConnectionSupplier);
		}
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_activationScope.add(
			bundleContext.registerService(
				PortalInetSocketAddressEventListener.class,
				new ElasticsearchPortalInetSocketAddressEventListener(), null));

		elasticsearchConfigurationWrapper.register(this);

		applyConfigurations();

		_activationScope.add(
			bundleContext.registerService(
				ConfigurationListener.class,
				configurationEvent -> {
					if (Objects.equals(
							configurationEvent.getFactoryPid(),
							ElasticsearchConnectionConfiguration.class.
								getName())) {

						_applyConfiguration(configurationEvent.getPid());
					}
				},
				null));

		try {
			Configuration[] configurations =
				_configurationAdmin.listConfigurations(
					"(service.factoryPid=" +
						ElasticsearchConnectionConfiguration.class.getName() +
							")");

			if (configurations != null) {
				for (Configuration configuration : configurations) {
					_applyConfiguration(configuration.getPid());
				}
			}
		}
		catch (Exception exception) {
			_log.error("Unable to read connection configurations", exception);
		}
	}

	protected synchronized void applyConfigurations() {
		if (elasticsearchConfigurationWrapper.productionModeEnabled()) {
			if (Validator.isBlank(
					elasticsearchConfigurationWrapper.
						remoteClusterConnectionId())) {

				addElasticsearchConnection(
					_createRemoteElasticsearchConnection());
			}
		}
		else {
			removeElasticsearchConnection(
				ConnectionConstants.REMOTE_CONNECTION_ID);
		}
	}

	@Deactivate
	protected void deactivate() {
		elasticsearchConfigurationWrapper.unregister(this);

		_activationScope.close();

		for (String connectionId : _elasticsearchConnectionSuppliers.keySet()) {
			removeElasticsearchConnection(connectionId);
		}
	}

	protected ElasticsearchConnection getElasticsearchConnection(
		String connectionId, boolean preferLocalCluster) {

		if (_log.isDebugEnabled()) {
			_log.debug("Connection requested for ID: " + connectionId);
		}

		if (!Validator.isBlank(connectionId)) {
			if (_log.isDebugEnabled()) {
				_log.debug("Getting connection with ID: " + connectionId);
			}

			return getElasticsearchConnection(connectionId);
		}

		if (!elasticsearchConfigurationWrapper.productionModeEnabled()) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					"Getting " + ConnectionConstants.SIDECAR_CONNECTION_ID +
						" connection");
			}

			return getElasticsearchConnection(
				ConnectionConstants.SIDECAR_CONNECTION_ID);
		}

		if (preferLocalCluster && isCrossClusterReplicationEnabled()) {
			String localClusterConnectionId = getLocalClusterConnectionId();

			if (localClusterConnectionId != null) {
				if (_log.isDebugEnabled()) {
					_log.debug(
						"Getting local cluster connection with ID: " +
							localClusterConnectionId);
				}

				return getElasticsearchConnection(localClusterConnectionId);
			}
		}

		String remoteClusterConnectionId =
			elasticsearchConfigurationWrapper.remoteClusterConnectionId();

		if (Validator.isBlank(remoteClusterConnectionId)) {
			remoteClusterConnectionId =
				ConnectionConstants.REMOTE_CONNECTION_ID;
		}

		if (_log.isDebugEnabled()) {
			_log.debug(
				"Getting remote cluster connection with ID: " +
					remoteClusterConnectionId);
		}

		return getElasticsearchConnection(remoteClusterConnectionId);
	}

	@Reference
	protected ElasticsearchConfigurationWrapper
		elasticsearchConfigurationWrapper;

	@Reference
	protected Http http;

	private synchronized void _applyConfiguration(String pid) {
		String connectionId = null;

		try {
			Configuration[] configurations =
				_configurationAdmin.listConfigurations(
					"(service.pid=" + SystemBundleUtil.escapeFilterValue(pid) +
						")");

			if (configurations != null) {
				ElasticsearchConnection elasticsearchConnection =
					_createElasticsearchConnection(
						configurations[0].getProcessedProperties(null));

				addElasticsearchConnection(elasticsearchConnection);

				connectionId = elasticsearchConnection.getConnectionId();
			}
		}
		catch (Exception exception) {
			_log.error(
				"Unable to apply connection configuration " + pid, exception);
		}

		String previousConnectionId = _connectionIds.remove(pid);

		if (connectionId != null) {
			_connectionIds.put(pid, connectionId);
		}

		if (!Objects.equals(connectionId, previousConnectionId)) {
			removeElasticsearchConnection(previousConnectionId);
		}
	}

	private void _close(
		Supplier<ElasticsearchConnection> elasticsearchConnectionSupplier) {

		try {
			ElasticsearchConnection elasticsearchConnection =
				elasticsearchConnectionSupplier.get();

			elasticsearchConnection.close();
		}
		catch (Exception exception) {
			_log.error("Unable to close connection", exception);
		}
	}

	private void _connect(ElasticsearchConnection elasticsearchConnection) {
		if (!elasticsearchConnection.isActive()) {
			return;
		}

		try {
			elasticsearchConnection.connect();
		}
		catch (Exception exception) {
			_log.error(
				StringBundler.concat(
					"Elasticsearch connection ",
					elasticsearchConnection.getConnectionId(),
					" could not be established. Search will be unavailable."),
				exception);
		}
	}

	private ElasticsearchConnection _createElasticsearchConnection(
		Dictionary<String, ?> properties) {

		ElasticsearchConnectionConfiguration
			elasticsearchConnectionConfiguration =
				ConfigurableUtil.createConfigurable(
					ElasticsearchConnectionConfiguration.class, properties);

		return new ElasticsearchConnection.Builder(
			elasticsearchConnectionConfiguration::networkHostAddresses
		).active(
			elasticsearchConnectionConfiguration.active()
		).authenticationEnabled(
			elasticsearchConnectionConfiguration.authenticationEnabled()
		).compressionEnabled(
			elasticsearchConnectionConfiguration.compressionEnabled()
		).connectionId(
			elasticsearchConnectionConfiguration.connectionId()
		).httpSSLEnabled(
			elasticsearchConnectionConfiguration.httpSSLEnabled()
		).maxConnections(
			elasticsearchConnectionConfiguration.maxConnections()
		).maxConnectionsPerRoute(
			elasticsearchConnectionConfiguration.maxConnectionsPerRoute()
		).password(
			_secretResolver.resolve(
				CompanyConstants.SYSTEM,
				SecretContextFactory.fromConfiguration("password", properties),
				elasticsearchConnectionConfiguration.password())
		).proxyConfig(
			_createProxyConfig(
				elasticsearchConnectionConfiguration.proxyHost(),
				elasticsearchConnectionConfiguration.networkHostAddresses(),
				_secretResolver.resolve(
					CompanyConstants.SYSTEM,
					SecretContextFactory.fromConfiguration(
						"proxyPassword", properties),
					elasticsearchConnectionConfiguration.proxyPassword()),
				elasticsearchConnectionConfiguration.proxyPort(),
				elasticsearchConnectionConfiguration.proxyUserName())
		).truststorePassword(
			_secretResolver.resolve(
				CompanyConstants.SYSTEM,
				SecretContextFactory.fromConfiguration(
					"truststorePassword", properties),
				elasticsearchConnectionConfiguration.truststorePassword())
		).truststorePath(
			elasticsearchConnectionConfiguration.truststorePath()
		).truststoreType(
			elasticsearchConnectionConfiguration.truststoreType()
		).userName(
			elasticsearchConnectionConfiguration.username()
		).build();
	}

	private Supplier<ElasticsearchConnection>
		_createElasticsearchConnectionSupplier(
			ElasticsearchConnection elasticsearchConnection,
			Supplier<ElasticsearchConnection>
				previousElasticsearchConnectionSupplier) {

		FutureTask<ElasticsearchConnection> futureTask = new FutureTask<>(
			() -> {
				if (previousElasticsearchConnectionSupplier != null) {
					_close(previousElasticsearchConnectionSupplier);
				}

				_connect(elasticsearchConnection);

				return elasticsearchConnection;
			});

		ExecutorService executorService =
			SystemExecutorServiceUtil.getExecutorService();

		executorService.submit(futureTask);

		return () -> {
			try {
				return futureTask.get();
			}
			catch (Exception exception) {
				return ReflectionUtil.throwException(exception);
			}
		};
	}

	private ProxyConfig _createProxyConfig(
		String host, String[] networkHostAddresses, String password, int port,
		String userName) {

		ProxyConfig.Builder proxyConfigBuilder = ProxyConfig.builder(http);

		return proxyConfigBuilder.host(
			host
		).networkAddresses(
			networkHostAddresses
		).password(
			password
		).port(
			port
		).userName(
			userName
		).build();
	}

	private ElasticsearchConnection _createRemoteElasticsearchConnection() {
		return new ElasticsearchConnection.Builder(
			elasticsearchConfigurationWrapper::networkHostAddresses
		).active(
			true
		).authenticationEnabled(
			elasticsearchConfigurationWrapper.authenticationEnabled()
		).connectionId(
			ConnectionConstants.REMOTE_CONNECTION_ID
		).compressionEnabled(
			elasticsearchConfigurationWrapper.compressionEnabled()
		).httpSSLEnabled(
			elasticsearchConfigurationWrapper.httpSSLEnabled()
		).maxConnections(
			elasticsearchConfigurationWrapper.maxConnections()
		).maxConnectionsPerRoute(
			elasticsearchConfigurationWrapper.maxConnectionsPerRoute()
		).password(
			elasticsearchConfigurationWrapper.password()
		).proxyConfig(
			_createProxyConfig(
				elasticsearchConfigurationWrapper.proxyHost(),
				elasticsearchConfigurationWrapper.networkHostAddresses(),
				elasticsearchConfigurationWrapper.proxyPassword(),
				elasticsearchConfigurationWrapper.proxyPort(),
				elasticsearchConfigurationWrapper.proxyUserName())
		).truststorePassword(
			elasticsearchConfigurationWrapper.truststorePassword()
		).truststorePath(
			elasticsearchConfigurationWrapper.truststorePath()
		).truststoreType(
			elasticsearchConfigurationWrapper.truststoreType()
		).userName(
			elasticsearchConfigurationWrapper.userName()
		).build();
	}

	private String _getExceptionMessage(
		String message, String connectionId, boolean preferLocalCluster) {

		return StringBundler.concat(
			message, " Production Mode Enabled: ",
			elasticsearchConfigurationWrapper.productionModeEnabled(),
			", Connection ID: ", connectionId, ", Prefer Local Cluster: ",
			preferLocalCluster, ", Cross-Cluster Replication Enabled: ",
			isCrossClusterReplicationEnabled(), ". Enable INFO logs on ",
			ElasticsearchConnectionManager.class, " for more information");
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ElasticsearchConnectionManager.class);

	private static final Snapshot<CrossClusterReplicationConfigurationHelper>
		_crossClusterReplicationConfigurationHelperSnapshot = new Snapshot<>(
			ElasticsearchConnectionManager.class,
			CrossClusterReplicationConfigurationHelper.class, null, true);

	private final ActivationScope _activationScope = new ActivationScope();

	@Reference
	private ConfigurationAdmin _configurationAdmin;

	private final Map<String, String> _connectionIds = new HashMap<>();
	private final Map<String, Supplier<ElasticsearchConnection>>
		_elasticsearchConnectionSuppliers = new ConcurrentHashMap<>();
	private volatile InetSocketAddress _portalInetSocketAddress;

	@Reference
	private SecretResolver _secretResolver;

	private class ElasticsearchPortalInetSocketAddressEventListener
		implements PortalInetSocketAddressEventListener {

		@Override
		public void portalLocalInetSocketAddressConfigured(
			InetSocketAddress inetSocketAddress, boolean secure) {

			_portalInetSocketAddress = inetSocketAddress;
		}

		@Override
		public void portalServerInetSocketAddressConfigured(
			InetSocketAddress inetSocketAddress, boolean secure) {
		}

	}

}