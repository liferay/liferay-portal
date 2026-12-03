/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.environment;

/**
 * @author Brian Greenwald
 */
public class KubernetesEnvironment {

	public KubernetesEnvironment(
		String environmentId,
		KubernetesEnvironmentReason kubernetesEnvironmentReason) {

		_environmentId = environmentId;
		_kubernetesEnvironmentReason = kubernetesEnvironmentReason;
	}

	public String getEnvironmentId() {
		return _environmentId;
	}

	public KubernetesEnvironmentReason getKubernetesEnvironmentReason() {
		return _kubernetesEnvironmentReason;
	}

	public KubernetesEnvironmentStatus getKubernetesEnvironmentStatus() {
		return _kubernetesEnvironmentReason.getKubernetesEnvironmentStatus();
	}

	private final String _environmentId;
	private final KubernetesEnvironmentReason _kubernetesEnvironmentReason;

}