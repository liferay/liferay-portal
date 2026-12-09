/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.internal.environment;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.k8s.agent.environment.KubernetesEnvironmentReason;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.Validator;

import io.fabric8.kubernetes.client.Config;
import io.fabric8.kubernetes.client.DefaultKubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.http.HttpClient;
import io.fabric8.kubernetes.client.utils.HttpClientUtils;
import io.fabric8.kubernetes.client.utils.TokenRefreshInterceptor;

import java.io.IOException;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import java.util.Map;

/**
 * @author Brian Greenwald
 */
public class KubernetesClientProvider {

	public KubernetesClientProvider() {
		this(
			System.getenv(),
			Paths.get("/var/run/secrets/kubernetes.io/serviceaccount"));
	}

	public KubernetesClientProvider(
		Map<String, String> environmentVariables, Path serviceAccountPath) {

		String kubernetesServiceHost = environmentVariables.get(
			"KUBERNETES_SERVICE_HOST");

		if (Validator.isNull(kubernetesServiceHost)) {
			_config = null;
			_kubernetesEnvironmentReason =
				KubernetesEnvironmentReason.KUBERNETES_SERVICE_HOST_MISSING;
			_namespace = null;
			_tokenPath = null;

			return;
		}

		Path caCertPath = serviceAccountPath.resolve("ca.crt");
		Path namespacePath = serviceAccountPath.resolve("namespace");
		Path tokenPath = serviceAccountPath.resolve("token");

		String namespace = null;

		if (Files.isReadable(caCertPath) && Files.isReadable(tokenPath)) {
			namespace = _read(namespacePath);
		}

		if (Validator.isNull(namespace)) {
			_config = null;
			_kubernetesEnvironmentReason =
				KubernetesEnvironmentReason.SERVICE_ACCOUNT_MISSING;
			_namespace = null;
			_tokenPath = null;

			return;
		}

		_kubernetesEnvironmentReason = null;
		_namespace = namespace;
		_tokenPath = tokenPath;

		if (kubernetesServiceHost.contains(StringPool.COLON)) {
			kubernetesServiceHost = StringBundler.concat(
				StringPool.OPEN_BRACKET, kubernetesServiceHost,
				StringPool.CLOSE_BRACKET);
		}

		_config = Config.empty();

		_config.setCaCertFile(String.valueOf(caCertPath));
		_config.setConnectionTimeout(_TIMEOUT_MILLIS);
		_config.setMasterUrl(
			StringBundler.concat(
				Http.HTTPS_WITH_SLASH, kubernetesServiceHost, StringPool.COLON,
				GetterUtil.getString(
					environmentVariables.get("KUBERNETES_SERVICE_PORT"),
					"443")));
		_config.setNamespace(_namespace);
		_config.setRequestRetryBackoffLimit(0);
		_config.setRequestTimeout(_TIMEOUT_MILLIS);
	}

	public synchronized void close() {
		if (_kubernetesClient != null) {
			_kubernetesClient.close();

			_kubernetesClient = null;
		}
	}

	public synchronized KubernetesClient getKubernetesClient() {
		if (_config == null) {
			return null;
		}

		String token = _read(_tokenPath);

		if (Validator.isNull(token)) {
			return null;
		}

		_config.setOauthToken(token);

		if (_kubernetesClient == null) {
			HttpClient httpClient = HttpClientUtils.createHttpClient(_config);

			HttpClient.Builder builder = httpClient.newBuilder();

			_kubernetesClient = new DefaultKubernetesClient(
				builder.addOrReplaceInterceptor(
					TokenRefreshInterceptor.NAME, null
				).build(),
				_config);
		}

		return _kubernetesClient;
	}

	public KubernetesEnvironmentReason getKubernetesEnvironmentReason() {
		return _kubernetesEnvironmentReason;
	}

	public String getNamespace() {
		return _namespace;
	}

	private String _read(Path path) {
		try {
			String content = new String(
				Files.readAllBytes(path), StandardCharsets.UTF_8);

			return content.trim();
		}
		catch (IOException ioException) {
			if (_log.isDebugEnabled()) {
				_log.debug(ioException);
			}

			return null;
		}
	}

	private static final int _TIMEOUT_MILLIS = 5000;

	private static final Log _log = LogFactoryUtil.getLog(
		KubernetesClientProvider.class);

	private final Config _config;
	private KubernetesClient _kubernetesClient;
	private final KubernetesEnvironmentReason _kubernetesEnvironmentReason;
	private final String _namespace;
	private final Path _tokenPath;

}