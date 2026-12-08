/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.parser;

import com.liferay.portal.kernel.workflow.WorkflowException;
import com.liferay.portal.workflow.kaleo.definition.Definition;
import com.liferay.portal.workflow.kaleo.definition.Node;
import com.liferay.portal.workflow.kaleo.definition.NodeType;

/**
 * @author Michael C. Han
 */
public interface NodeValidator<T extends Node> {

	public default String getKey() {
		NodeType nodeType = getNodeType();

		return nodeType.name();
	}

	public default NodeType getNodeType() {
		return null;
	}

	public void validate(Definition definition, T node)
		throws WorkflowException;

}