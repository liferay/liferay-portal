/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch8.internal.connection;

import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.search.elasticsearch8.configuration.ElasticsearchConnectionConfiguration;
import com.liferay.portal.security.key.secret.SecretContextFactory;
import com.liferay.portal.security.key.secret.SecretResolver;

import java.util.Map;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Bryan Engler
 */
@Component(
	configurationPid = "com.liferay.portal.search.elasticsearch8.configuration.ElasticsearchConnectionConfiguration",
	service = {}
)
public class ElasticsearchConnectionConfigurationActivationHandler {

	@Activate
	protected void activate(Map<String, Object> properties) {
		ElasticsearchConnectionConfiguration
			elasticsearchConnectionConfiguration =
				ConfigurableUtil.createConfigurable(
					ElasticsearchConnectionConfiguration.class, properties);

		_connectionId = elasticsearchConnectionConfiguration.connectionId();

		ElasticsearchConnection.Builder builder =
			new ElasticsearchConnection.Builder(
				elasticsearchConnectionConfiguration::networkHostAddresses);

		builder.active(
			elasticsearchConnectionConfiguration.active()
		).authenticationEnabled(
			elasticsearchConnectionConfiguration.authenticationEnabled()
		).compressionEnabled(
			elasticsearchConnectionConfiguration.compressionEnabled()
		).connectionId(
			_connectionId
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
			createProxyConfig(elasticsearchConnectionConfiguration, properties)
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
		);

		elasticsearchConnectionManager.addElasticsearchConnection(
			builder.build());
	}

	protected ProxyConfig createProxyConfig(
		ElasticsearchConnectionConfiguration
			elasticsearchConnectionConfiguration,
		Map<String, Object> properties) {

		ProxyConfig.Builder proxyConfigBuilder = ProxyConfig.builder(http);

		return proxyConfigBuilder.host(
			elasticsearchConnectionConfiguration.proxyHost()
		).networkAddresses(
			elasticsearchConnectionConfiguration.networkHostAddresses()
		).password(
			_secretResolver.resolve(
				CompanyConstants.SYSTEM,
				SecretContextFactory.fromConfiguration(
					"proxyPassword", properties),
				elasticsearchConnectionConfiguration.proxyPassword())
		).port(
			elasticsearchConnectionConfiguration.proxyPort()
		).userName(
			elasticsearchConnectionConfiguration.proxyUserName()
		).build();
	}

	@Deactivate
	protected void deactivate() {
		elasticsearchConnectionManager.removeElasticsearchConnection(
			_connectionId);
	}

	@Reference
	protected ElasticsearchConnectionManager elasticsearchConnectionManager;

	@Reference
	protected Http http;

	private String _connectionId;

	@Reference
	private SecretResolver _secretResolver;

}