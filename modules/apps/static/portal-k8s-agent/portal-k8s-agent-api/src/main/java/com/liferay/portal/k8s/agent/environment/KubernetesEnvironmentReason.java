/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.environment;

/**
 * @author Brian Greenwald
 */
public enum KubernetesEnvironmentReason {

	ACCESS_DENIED(KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR),
	API_UNAVAILABLE(KubernetesEnvironmentStatus.UNKNOWN),
	CUSTOM_RESOURCE_DEFINITION_MISSING(
		KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR),
	HANDSHAKE_PENDING(KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR),
	KUBERNETES_SERVICE_HOST_MISSING(KubernetesEnvironmentStatus.NOT_KUBERNETES),
	LIFERAY_ENVIRONMENT_MISSING(
		KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR),
	OPERATOR_OUTDATED(KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR),
	OPERATOR_UNRESPONSIVE(
		KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR),
	OPERATOR_VALID(KubernetesEnvironmentStatus.KUBERNETES_WITH_OPERATOR),
	SERVICE_ACCOUNT_MISSING(
		KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR);

	public KubernetesEnvironmentStatus getKubernetesEnvironmentStatus() {
		return _kubernetesEnvironmentStatus;
	}

	private KubernetesEnvironmentReason(
		KubernetesEnvironmentStatus kubernetesEnvironmentStatus) {

		_kubernetesEnvironmentStatus = kubernetesEnvironmentStatus;
	}

	private final KubernetesEnvironmentStatus _kubernetesEnvironmentStatus;

}