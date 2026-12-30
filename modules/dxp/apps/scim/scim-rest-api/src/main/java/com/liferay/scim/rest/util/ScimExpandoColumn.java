/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.scim.rest.util;

/**
 * @author Shuyang Zhou
 */
public enum ScimExpandoColumn {

	DELETED_BY_SCIM(false, "deletedBySCIM", false),
	SCIM_CLIENT_ID(true, "scimClientId", false),
	SCIM_DISPLAY_NAME(false, "scimDisplayName", false),
	SCIM_ENTITLEMENTS(false, "scimEntitlements", true),
	SCIM_NICK_NAME(false, "scimNickName", false),
	SCIM_PHOTOS(false, "scimPhotos", true),
	SCIM_PREFERRED_LANGUAGE(false, "scimPreferredLanguage", false),
	SCIM_USER_TYPE(false, "scimUserType", false),
	SCIM_X509_CERTIFICATES(false, "scimX509Certificates", true);

	public String getName() {
		return _name;
	}

	public boolean isHidden() {
		return _hidden;
	}

	public boolean isTextBox() {
		return _textBox;
	}

	private ScimExpandoColumn(boolean hidden, String name, boolean textBox) {
		_hidden = hidden;
		_name = name;
		_textBox = textBox;
	}

	private final boolean _hidden;
	private final String _name;
	private final boolean _textBox;

}