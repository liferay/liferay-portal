/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.saml.util;

import com.liferay.portal.kernel.util.DigesterUtil;

/**
 * @author Pedro Victor Silvestre
 */
public class SamlIdpSsoSessionKeyUtil {

	public static String getSamlIdpSsoSessionKey(String samlSsoSessionId) {
		return DigesterUtil.digestHex(DigesterUtil.SHA_256, samlSsoSessionId);
	}

}