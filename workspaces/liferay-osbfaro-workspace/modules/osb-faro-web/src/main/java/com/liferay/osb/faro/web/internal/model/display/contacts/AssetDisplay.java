/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.Asset;
import com.liferay.osb.faro.web.internal.model.display.main.EntityDisplay;

/**
 * @author Matthew Kong
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class AssetDisplay extends EntityDisplay {

	public AssetDisplay() {
		this(null, null, null, null, null, null, null);
	}

	public AssetDisplay(Asset asset) {
		this(
			asset.getCanonicalUrl(), asset.getDataSourceAssetPK(),
			asset.getDataSourceId(), asset.getDescription(), asset.getName(),
			asset.getAssetType(), asset.getUrl());

		setId(asset.getId());
	}

	private AssetDisplay(
		String canonicalUrl, String dataSourceAssetPK, String dataSourceId,
		String description, String name, String type, String url) {

		_canonicalUrl = canonicalUrl;
		_dataSourceAssetPK = dataSourceAssetPK;
		_dataSourceId = dataSourceId;
		_description = description;
		_name = name;
		_type = type;
		_url = url;
	}

	private final String _canonicalUrl;
	private final String _dataSourceAssetPK;
	private final String _dataSourceId;
	private final String _description;
	private final String _name;
	private final String _type;
	private final String _url;

}