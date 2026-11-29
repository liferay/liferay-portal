/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.engine;

/**
 * @author Bryan Engler
 */
public class NodeInformation {

	public String getName() {
		return _name;
	}

	public String getVersion() {
		return _version;
	}

	public static class Builder implements NodeInformationBuilder {

		@Override
		public NodeInformation build() {
			return new NodeInformation(_nodeInformation);
		}

		@Override
		public void name(String name) {
			_nodeInformation._setName(name);
		}

		@Override
		public void version(String version) {
			_nodeInformation._setVersion(version);
		}

		private final NodeInformation _nodeInformation = new NodeInformation();

	}

	protected NodeInformation(NodeInformation nodeInformation) {
		_name = nodeInformation._name;
		_version = nodeInformation._version;
	}

	private NodeInformation() {
	}

	private void _setName(String name) {
		_name = name;
	}

	private void _setVersion(String version) {
		_version = version;
	}

	private String _name;
	private String _version;

}