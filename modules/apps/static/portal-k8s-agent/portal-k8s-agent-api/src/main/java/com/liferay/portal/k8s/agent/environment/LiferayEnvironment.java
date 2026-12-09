/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.environment;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * @author Brian Greenwald
 */
public class LiferayEnvironment {

	public LiferayEnvironment(
		Date activatedDate, Integer effectiveReplicas, String environmentId,
		String environmentName, String lastActivationWorkflowName,
		Date lastVerifiedDate,
		List<LiferayEnvironmentCondition> liferayEnvironmentConditions,
		Integer maxClusterNodes, String name, String namespace, boolean offline,
		String phase, Date validUntilDate) {

		_activatedDate = activatedDate;
		_effectiveReplicas = effectiveReplicas;
		_environmentId = environmentId;
		_environmentName = environmentName;
		_lastActivationWorkflowName = lastActivationWorkflowName;
		_lastVerifiedDate = lastVerifiedDate;
		_liferayEnvironmentConditions = Collections.unmodifiableList(
			liferayEnvironmentConditions);
		_maxClusterNodes = maxClusterNodes;
		_name = name;
		_namespace = namespace;
		_offline = offline;
		_phase = phase;
		_validUntilDate = validUntilDate;
	}

	public Date getActivatedDate() {
		return _activatedDate;
	}

	public Integer getEffectiveReplicas() {
		return _effectiveReplicas;
	}

	public String getEnvironmentId() {
		return _environmentId;
	}

	public String getEnvironmentName() {
		return _environmentName;
	}

	public String getLastActivationWorkflowName() {
		return _lastActivationWorkflowName;
	}

	public Date getLastVerifiedDate() {
		return _lastVerifiedDate;
	}

	public LiferayEnvironmentCondition getLiferayEnvironmentCondition(
		String type) {

		for (LiferayEnvironmentCondition liferayEnvironmentCondition :
				_liferayEnvironmentConditions) {

			if (Objects.equals(liferayEnvironmentCondition.getType(), type)) {
				return liferayEnvironmentCondition;
			}
		}

		return null;
	}

	public List<LiferayEnvironmentCondition> getLiferayEnvironmentConditions() {
		return _liferayEnvironmentConditions;
	}

	public Integer getMaxClusterNodes() {
		return _maxClusterNodes;
	}

	public String getName() {
		return _name;
	}

	public String getNamespace() {
		return _namespace;
	}

	public String getPhase() {
		return _phase;
	}

	public Date getValidUntilDate() {
		return _validUntilDate;
	}

	public boolean isOffline() {
		return _offline;
	}

	private final Date _activatedDate;
	private final Integer _effectiveReplicas;
	private final String _environmentId;
	private final String _environmentName;
	private final String _lastActivationWorkflowName;
	private final Date _lastVerifiedDate;
	private final List<LiferayEnvironmentCondition>
		_liferayEnvironmentConditions;
	private final Integer _maxClusterNodes;
	private final String _name;
	private final String _namespace;
	private final boolean _offline;
	private final String _phase;
	private final Date _validUntilDate;

}