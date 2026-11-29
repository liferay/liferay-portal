/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.engine;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * @author Bryan Engler
 */
public class ConnectionInformation {

	public String getClusterName() {
		return _clusterName;
	}

	public String getConnectionId() {
		return _connectionId;
	}

	public String getError() {
		return _error;
	}

	public String getHealth() {
		return _health;
	}

	public Set<String> getLabels() {
		return _labels;
	}

	public List<NodeInformation> getNodeInformationList() {
		return _nodeInformationList;
	}

	public static class Builder implements ConnectionInformationBuilder {

		@Override
		public ConnectionInformation build() {
			return new ConnectionInformation(this);
		}

		@Override
		public void clusterName(String clusterName) {
			_clusterName = clusterName;
		}

		@Override
		public void connectionId(String connectionId) {
			_connectionId = connectionId;
		}

		@Override
		public void error(String error) {
			_error = error;
		}

		@Override
		public void health(String health) {
			_health = health;
		}

		@Override
		public void labels(Set<String> labels) {
			_labels = labels;
		}

		@Override
		public void nodeInformationList(
			List<NodeInformation> nodeInformationList) {

			_nodeInformationList = nodeInformationList;
		}

		private String _clusterName;
		private String _connectionId;
		private String _error;
		private String _health;
		private Set<String> _labels = new HashSet<>();
		private List<NodeInformation> _nodeInformationList = new ArrayList<>();

	}

	private ConnectionInformation(Builder builder) {
		_clusterName = builder._clusterName;
		_connectionId = builder._connectionId;
		_error = builder._error;
		_health = builder._health;
		_labels = builder._labels;
		_nodeInformationList = builder._nodeInformationList;
	}

	private final String _clusterName;
	private final String _connectionId;
	private final String _error;
	private final String _health;
	private final Set<String> _labels;
	private final List<NodeInformation> _nodeInformationList;

}