/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.asset;

import com.liferay.portal.kernel.util.StringUtil;

/**
 * @author Joshua Cords
 */
public class AssetSubtypeIdentifier {

	public AssetSubtypeIdentifier(String searchableAssetType) {
		String[] assetSubtypeIdentifierParts = StringUtil.split(
			searchableAssetType, "&&");

		_className = assetSubtypeIdentifierParts[0];

		if (assetSubtypeIdentifierParts.length == 3) {
			_groupExternalReferenceCode = assetSubtypeIdentifierParts[1];
			_subtypeExternalReferenceCode = assetSubtypeIdentifierParts[2];
		}
		else {
			_groupExternalReferenceCode = null;
			_subtypeExternalReferenceCode = null;
		}
	}

	public String getClassName() {
		return _className;
	}

	public String getGroupExternalReferenceCode() {
		return _groupExternalReferenceCode;
	}

	public String getSubtypeExternalReferenceCode() {
		return _subtypeExternalReferenceCode;
	}

	private final String _className;
	private final String _groupExternalReferenceCode;
	private final String _subtypeExternalReferenceCode;

}