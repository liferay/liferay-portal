/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.Channel;
import com.liferay.osb.faro.engine.client.model.ChannelDataSource;

import java.util.List;
import java.util.Map;

/**
 * @author Marcos Martins
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class ChannelDataSourceDisplay {

	public ChannelDataSourceDisplay() {
		this(null, false, null);
	}

	public ChannelDataSourceDisplay(
		Channel channel, ChannelDataSource channelDataSource) {

		this(channelDataSource);

		for (Map<String, Object> dataSource : channel.getDataSources()) {
			List<String> groupIds = (List<String>)dataSource.get("groupIds");

			_groupsCount += groupIds.size();

			Boolean individualEnabled = (Boolean)dataSource.get(
				"individualEnabled");

			if (!individualEnabled) {
				continue;
			}

			_individualDataSourcesCount += 1;
		}
	}

	public ChannelDataSourceDisplay(ChannelDataSource channelDataSource) {
		this(
			channelDataSource.getChannelId(), channelDataSource.isEnabled(),
			channelDataSource.getName());
	}

	private ChannelDataSourceDisplay(
		String channelId, boolean enabled, String name) {

		_channelId = channelId;
		_enabled = enabled;
		_name = name;
	}

	private final String _channelId;
	private final boolean _enabled;
	private int _groupsCount;
	private int _individualDataSourcesCount;
	private final String _name;

}