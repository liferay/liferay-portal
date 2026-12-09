/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.internal.environment;

import com.liferay.portal.k8s.agent.environment.KubernetesEnvironment;
import com.liferay.portal.k8s.agent.environment.KubernetesEnvironmentDetector;
import com.liferay.portal.k8s.agent.environment.KubernetesEnvironmentReason;
import com.liferay.portal.k8s.agent.internal.constants.ResourceDefinitionContextConstants;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Validator;

import io.fabric8.kubernetes.api.model.GenericKubernetesResource;
import io.fabric8.kubernetes.api.model.GenericKubernetesResourceList;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;

/**
 * @author Brian Greenwald
 */
@Component(service = KubernetesEnvironmentDetector.class)
public class KubernetesEnvironmentDetectorImpl
	implements KubernetesEnvironmentDetector {

	public KubernetesEnvironmentDetectorImpl() {
		this(Clock.systemUTC(), new KubernetesClientProvider());
	}

	public KubernetesEnvironmentDetectorImpl(
		Clock clock, KubernetesClientProvider kubernetesClientProvider) {

		_clock = clock;
		_kubernetesClientProvider = kubernetesClientProvider;
	}

	@Override
	public KubernetesEnvironment getKubernetesEnvironment() {
		KubernetesEnvironmentReason kubernetesEnvironmentReason =
			_kubernetesClientProvider.getKubernetesEnvironmentReason();

		if (kubernetesEnvironmentReason != null) {
			return new KubernetesEnvironment(null, kubernetesEnvironmentReason);
		}

		if (!_lock.tryLock()) {
			KubernetesEnvironment kubernetesEnvironment =
				_kubernetesEnvironment;

			if (kubernetesEnvironment == null) {
				return new KubernetesEnvironment(
					null, KubernetesEnvironmentReason.API_UNAVAILABLE);
			}

			return kubernetesEnvironment;
		}

		try {
			return _getKubernetesEnvironment();
		}
		finally {
			_lock.unlock();
		}
	}

	@Deactivate
	protected void deactivate() {
		_kubernetesClientProvider.close();
	}

	private KubernetesEnvironment _detect(Instant instant) {
		GenericKubernetesResourceList genericKubernetesResourceList = null;

		try {
			KubernetesClient kubernetesClient =
				_kubernetesClientProvider.getKubernetesClient();

			if (kubernetesClient == null) {
				return new KubernetesEnvironment(
					null, KubernetesEnvironmentReason.SERVICE_ACCOUNT_MISSING);
			}

			genericKubernetesResourceList =
				kubernetesClient.genericKubernetesResources(
					ResourceDefinitionContextConstants.LIFERAY_ENVIRONMENT
				).inNamespace(
					_kubernetesClientProvider.getNamespace()
				).list();
		}
		catch (KubernetesClientException kubernetesClientException) {
			int code = kubernetesClientException.getCode();

			if ((code == 401) || (code == 403)) {
				return new KubernetesEnvironment(
					null, KubernetesEnvironmentReason.ACCESS_DENIED);
			}

			if (code == 404) {
				return new KubernetesEnvironment(
					null,
					KubernetesEnvironmentReason.
						CUSTOM_RESOURCE_DEFINITION_MISSING);
			}

			if (_log.isDebugEnabled()) {
				_log.debug(
					"Unable to list \"LiferayEnvironments\"",
					kubernetesClientException);
			}

			return null;
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug("Unable to list \"LiferayEnvironments\"", exception);
			}

			return null;
		}

		List<GenericKubernetesResource> genericKubernetesResources =
			genericKubernetesResourceList.getItems();

		if (genericKubernetesResources.isEmpty()) {
			return new KubernetesEnvironment(
				null, KubernetesEnvironmentReason.LIFERAY_ENVIRONMENT_MISSING);
		}

		GenericKubernetesResource genericKubernetesResource =
			genericKubernetesResources.get(0);

		Map<String, Object> additionalProperties =
			genericKubernetesResource.getAdditionalProperties();

		Object status = additionalProperties.get("status");

		if (!(status instanceof Map)) {
			return new KubernetesEnvironment(
				null, KubernetesEnvironmentReason.HANDSHAKE_PENDING);
		}

		Map<?, ?> statusMap = (Map<?, ?>)status;

		String environmentId = GetterUtil.getString(
			statusMap.get("environmentId"));

		if (Validator.isNull(environmentId)) {
			return new KubernetesEnvironment(
				null, KubernetesEnvironmentReason.HANDSHAKE_PENDING);
		}

		if (GetterUtil.getInteger(statusMap.get("contractVersion")) < 1) {
			return new KubernetesEnvironment(
				environmentId, KubernetesEnvironmentReason.OPERATOR_OUTDATED);
		}

		Instant lastHeartbeatInstant = _toInstant(
			GetterUtil.getString(statusMap.get("lastHeartbeatTime")));

		if (_isStale(instant, lastHeartbeatInstant)) {
			return new KubernetesEnvironment(
				environmentId,
				KubernetesEnvironmentReason.OPERATOR_UNRESPONSIVE);
		}

		_lastHeartbeatInstant = lastHeartbeatInstant;

		return new KubernetesEnvironment(
			environmentId, KubernetesEnvironmentReason.OPERATOR_VALID);
	}

	private KubernetesEnvironment _getKubernetesEnvironment() {
		Instant instant = _clock.instant();

		if ((_kubernetesEnvironment != null) &&
			instant.isBefore(_expirationInstant)) {

			return _kubernetesEnvironment;
		}

		KubernetesEnvironment kubernetesEnvironment = _detect(instant);

		if (kubernetesEnvironment != null) {
			_definitiveKubernetesEnvironment = kubernetesEnvironment;
		}
		else if (_definitiveKubernetesEnvironment == null) {
			kubernetesEnvironment = new KubernetesEnvironment(
				null, KubernetesEnvironmentReason.API_UNAVAILABLE);
		}
		else {
			kubernetesEnvironment = _definitiveKubernetesEnvironment;

			if ((kubernetesEnvironment.getKubernetesEnvironmentReason() ==
					KubernetesEnvironmentReason.OPERATOR_VALID) &&
				_isStale(instant, _lastHeartbeatInstant)) {

				kubernetesEnvironment = new KubernetesEnvironment(
					kubernetesEnvironment.getEnvironmentId(),
					KubernetesEnvironmentReason.OPERATOR_UNRESPONSIVE);
			}
		}

		if (_log.isInfoEnabled() &&
			((_kubernetesEnvironment == null) ||
			 (_kubernetesEnvironment.getKubernetesEnvironmentReason() !=
				 kubernetesEnvironment.getKubernetesEnvironmentReason()))) {

			_log.info(
				"Kubernetes environment reason is " +
					kubernetesEnvironment.getKubernetesEnvironmentReason());
		}

		_expirationInstant = instant.plus(Duration.ofMinutes(1));

		_kubernetesEnvironment = kubernetesEnvironment;

		return _kubernetesEnvironment;
	}

	private boolean _isStale(Instant instant, Instant lastHeartbeatInstant) {
		if ((lastHeartbeatInstant == null) ||
			lastHeartbeatInstant.isAfter(instant.plus(Duration.ofMinutes(5)))) {

			return true;
		}

		return lastHeartbeatInstant.isBefore(
			instant.minus(Duration.ofMinutes(30)));
	}

	private Instant _toInstant(String lastHeartbeatTime) {
		if (Validator.isNull(lastHeartbeatTime)) {
			return null;
		}

		try {
			return Instant.parse(lastHeartbeatTime);
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			return null;
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		KubernetesEnvironmentDetectorImpl.class);

	private final Clock _clock;
	private KubernetesEnvironment _definitiveKubernetesEnvironment;
	private Instant _expirationInstant;
	private final KubernetesClientProvider _kubernetesClientProvider;
	private volatile KubernetesEnvironment _kubernetesEnvironment;
	private Instant _lastHeartbeatInstant;
	private final Lock _lock = new ReentrantLock();

}