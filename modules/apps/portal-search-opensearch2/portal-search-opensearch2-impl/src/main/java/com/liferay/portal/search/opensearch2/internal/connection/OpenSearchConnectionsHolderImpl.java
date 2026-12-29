/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.opensearch2.internal.connection;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;

/**
 * @author Bryan Engler
 * @author Petteri Karttunen
 */
@Component(service = OpenSearchConnectionsHolder.class)
public class OpenSearchConnectionsHolderImpl
	implements OpenSearchConnectionsHolder {

	@Override
	public void addOpenSearchConnection(
		OpenSearchConnection openSearchConnection) {

		String connectionId = openSearchConnection.getConnectionId();

		if (connectionId == null) {
			if (_log.isWarnEnabled()) {
				_log.warn("Skipping connection because connection ID is null");
			}

			return;
		}

		_connect(openSearchConnection);

		_openSearchConnections.put(connectionId, openSearchConnection);
	}

	@Override
	public OpenSearchConnection getOpenSearchConnection(String connectionId) {
		return _openSearchConnections.get(connectionId);
	}

	@Override
	public Collection<OpenSearchConnection> getOpenSearchConnections() {
		return _openSearchConnections.values();
	}

	@Override
	public void removeOpenSearchConnection(String connectionId) {
		if (connectionId == null) {
			return;
		}

		OpenSearchConnection openSearchConnection = _openSearchConnections.get(
			connectionId);

		if (openSearchConnection == null) {
			return;
		}

		openSearchConnection.close();

		_openSearchConnections.remove(connectionId);
	}

	@Deactivate
	protected void deactivate() {
		Collection<OpenSearchConnection> openSearchConnections =
			_openSearchConnections.values();

		for (OpenSearchConnection openSearchConnection :
				openSearchConnections) {

			openSearchConnection.close();
		}
	}

	private void _connect(OpenSearchConnection openSearchConnection) {
		if (!openSearchConnection.isActive()) {
			return;
		}

		try {
			openSearchConnection.connect();
		}
		catch (Exception exception) {
			_log.error(
				StringBundler.concat(
					"OpenSearch connection ",
					openSearchConnection.getConnectionId(),
					" could not be established. Search will be unavailable."),
				exception);
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		OpenSearchConnectionsHolderImpl.class);

	private final Map<String, OpenSearchConnection> _openSearchConnections =
		new ConcurrentHashMap<>();

}