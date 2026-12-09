/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.internal.environment;

import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.k8s.agent.environment.LiferayEnvironment;
import com.liferay.portal.k8s.agent.environment.LiferayEnvironmentCondition;
import com.liferay.portal.k8s.agent.environment.LiferayEnvironmentProvider;
import com.liferay.portal.k8s.agent.internal.constants.ResourceDefinitionContextConstants;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Validator;

import io.fabric8.kubernetes.api.model.GenericKubernetesResource;
import io.fabric8.kubernetes.api.model.GenericKubernetesResourceList;
import io.fabric8.kubernetes.api.model.ObjectMeta;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;

/**
 * @author Brian Greenwald
 */
@Component(service = LiferayEnvironmentProvider.class)
public class LiferayEnvironmentProviderImpl
	implements LiferayEnvironmentProvider {

	public LiferayEnvironmentProviderImpl() {
		this(Clock.systemUTC(), new KubernetesClientProvider());
	}

	public LiferayEnvironmentProviderImpl(
		Clock clock, KubernetesClientProvider kubernetesClientProvider) {

		_clock = clock;
		_kubernetesClientProvider = kubernetesClientProvider;
	}

	@Override
	public LiferayEnvironment getLiferayEnvironment() {
		if (_kubernetesClientProvider.getKubernetesEnvironmentReason() !=
				null) {

			return null;
		}

		if (!_lock.tryLock()) {
			return _liferayEnvironment;
		}

		try {
			Instant instant = _clock.instant();

			if ((_expirationInstant == null) ||
				!instant.isBefore(_expirationInstant)) {

				_liferayEnvironment = _getLiferayEnvironment();

				_expirationInstant = instant.plus(Duration.ofSeconds(10));
			}

			return _liferayEnvironment;
		}
		finally {
			_lock.unlock();
		}
	}

	@Deactivate
	protected void deactivate() {
		_kubernetesClientProvider.close();
	}

	private Integer _getInteger(String key, Map<?, ?> map) {
		Object value = map.get(key);

		if (value instanceof Number) {
			Number number = (Number)value;

			return number.intValue();
		}

		return null;
	}

	private LiferayEnvironment _getLiferayEnvironment() {
		GenericKubernetesResourceList genericKubernetesResourceList = null;

		try {
			KubernetesClient kubernetesClient =
				_kubernetesClientProvider.getKubernetesClient();

			if (kubernetesClient == null) {
				return null;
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

			if ((code == 401) || (code == 403) || (code == 404)) {
				return null;
			}

			if (_log.isDebugEnabled()) {
				_log.debug(
					"Unable to list \"LiferayEnvironments\"",
					kubernetesClientException);
			}

			return _liferayEnvironment;
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug("Unable to list \"LiferayEnvironments\"", exception);
			}

			return _liferayEnvironment;
		}

		List<GenericKubernetesResource> genericKubernetesResources =
			genericKubernetesResourceList.getItems();

		if (genericKubernetesResources.isEmpty()) {
			return null;
		}

		return _toLiferayEnvironment(genericKubernetesResources.get(0));
	}

	private Map<?, ?> _getMap(String key, Map<?, ?> map) {
		Object value = map.get(key);

		if (value instanceof Map) {
			return (Map<?, ?>)value;
		}

		return Collections.emptyMap();
	}

	private String _getString(String key, Map<?, ?> map) {
		return GetterUtil.getString(map.get(key), null);
	}

	private Date _toDate(Object value) {
		if (Validator.isNull(value)) {
			return null;
		}

		try {
			Instant instant = Instant.parse(GetterUtil.getString(value));

			return Date.from(instant);
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			return null;
		}
	}

	private LiferayEnvironment _toLiferayEnvironment(
		GenericKubernetesResource genericKubernetesResource) {

		Map<String, Object> additionalProperties =
			genericKubernetesResource.getAdditionalProperties();

		Map<?, ?> spec = _getMap("spec", additionalProperties);

		Map<?, ?> status = _getMap("status", additionalProperties);

		Map<?, ?> license = _getMap("license", status);

		ObjectMeta objectMeta = genericKubernetesResource.getMetadata();

		return new LiferayEnvironment(
			_toDate(status.get("activatedAt")),
			_getInteger("effectiveReplicas", status),
			_getString("environmentId", status),
			_getString("environmentName", spec),
			_getString("lastActivationWorkflowName", status),
			_toDate(license.get("lastVerified")),
			_toLiferayEnvironmentConditions(status.get("conditions")),
			_getInteger("maxClusterNodes", license), objectMeta.getName(),
			objectMeta.getNamespace(),
			GetterUtil.getBoolean(spec.get("offline")),
			_getString("phase", status), _toDate(license.get("validUntil")));
	}

	private List<LiferayEnvironmentCondition> _toLiferayEnvironmentConditions(
		Object conditions) {

		if (!(conditions instanceof List)) {
			return Collections.emptyList();
		}

		return TransformUtil.transform(
			(List<?>)conditions,
			condition -> {
				if (!(condition instanceof Map)) {
					return null;
				}

				Map<?, ?> conditionMap = (Map<?, ?>)condition;

				return new LiferayEnvironmentCondition(
					_toDate(conditionMap.get("lastTransitionTime")),
					_getString("message", conditionMap),
					_getString("reason", conditionMap),
					_getString("status", conditionMap),
					_getString("type", conditionMap));
			});
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LiferayEnvironmentProviderImpl.class);

	private final Clock _clock;
	private Instant _expirationInstant;
	private final KubernetesClientProvider _kubernetesClientProvider;
	private volatile LiferayEnvironment _liferayEnvironment;
	private final Lock _lock = new ReentrantLock();

}