/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.internal.engine;

import com.liferay.portal.search.engine.ConnectionInformation;
import com.liferay.portal.search.engine.ConnectionInformationBuilder;
import com.liferay.portal.search.engine.NodeInformation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * @author Bryan Engler
 */
public class ConnectionInformationImpl implements ConnectionInformation {

	@Override
	public String getClusterName() {
		return _clusterName;
	}

	@Override
	public String getConnectionId() {
		return _connectionId;
	}

	@Override
	public String getError() {
		return _error;
	}

	@Override
	public String getHealth() {
		return _health;
	}

	@Override
	public Set<String> getLabels() {
		return _labels;
	}

	@Override
	public List<NodeInformation> getNodeInformationList() {
		return _nodeInformationList;
	}

	protected static class Builder implements ConnectionInformationBuilder {

		@Override
		public ConnectionInformation build() {
			return new ConnectionInformationImpl(this);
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

	private ConnectionInformationImpl(Builder builder) {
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