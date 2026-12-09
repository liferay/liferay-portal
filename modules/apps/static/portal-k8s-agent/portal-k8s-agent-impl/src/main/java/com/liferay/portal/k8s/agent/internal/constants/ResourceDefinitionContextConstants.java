/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.internal.constants;

import io.fabric8.kubernetes.client.dsl.base.ResourceDefinitionContext;

/**
 * @author Brian Greenwald
 */
public class ResourceDefinitionContextConstants {

	public static final ResourceDefinitionContext LIFERAY_ENVIRONMENT =
		new ResourceDefinitionContext.Builder(
		).withGroup(
			"licensing.liferay.com"
		).withKind(
			"LiferayEnvironment"
		).withNamespaced(
			true
		).withPlural(
			"liferayenvironments"
		).withVersion(
			"v1alpha1"
		).build();

	public static final ResourceDefinitionContext WORKFLOW =
		new ResourceDefinitionContext.Builder(
		).withGroup(
			"argoproj.io"
		).withKind(
			"Workflow"
		).withNamespaced(
			true
		).withPlural(
			"workflows"
		).withVersion(
			"v1alpha1"
		).build();

	public static final ResourceDefinitionContext WORKFLOW_TEMPLATE =
		new ResourceDefinitionContext.Builder(
		).withGroup(
			"argoproj.io"
		).withKind(
			"WorkflowTemplate"
		).withNamespaced(
			true
		).withPlural(
			"workflowtemplates"
		).withVersion(
			"v1alpha1"
		).build();

}