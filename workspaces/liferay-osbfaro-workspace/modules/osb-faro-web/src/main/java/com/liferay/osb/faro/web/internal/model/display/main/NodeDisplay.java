/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.main;

import com.liferay.osb.faro.engine.client.model.Node;

/**
 * @author Shinn Lok
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class NodeDisplay {

	public NodeDisplay() {
		this(0, null, null, null);
	}

	public NodeDisplay(Node node) {
		this(node.getCount(), node.getId(), node.getName(), node.getParentId());
	}

	private NodeDisplay(int count, String id, String name, String parentId) {
		_count = count;
		_id = id;
		_name = name;
		_parentId = parentId;
	}

	private final int _count;
	private final String _id;
	private final String _name;
	private final String _parentId;

}