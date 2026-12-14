/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.audit.event.generators.internal.security.auth.util;

import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * @author Lucas Miranda
 */
public class AuditHeaderMapUtil {

	public static Map<String, String[]> filterHeaderMap(
		Map<String, String[]> headerMap) {

		if (headerMap == null) {
			return Collections.emptyMap();
		}

		Map<String, String[]> filteredHeaderMap = new HashMap<>();

		for (Map.Entry<String, String[]> entry : headerMap.entrySet()) {
			String name = entry.getKey();

			if (!_headerNames.contains(StringUtil.toLowerCase(name))) {
				continue;
			}

			filteredHeaderMap.put(name, entry.getValue());
		}

		return filteredHeaderMap;
	}

	private static final Set<String> _headerNames = SetUtil.fromArray(
		"accept-language", "forwarded", "origin", "referer", "user-agent",
		"x-forwarded-for", "x-real-ip");

}