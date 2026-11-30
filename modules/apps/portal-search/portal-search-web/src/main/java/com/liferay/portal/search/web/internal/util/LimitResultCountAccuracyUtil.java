/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.util;

import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.search.facet.Facet;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.search.constants.SearchContextAttributes;

/**
 * @author Rodrigo Guedes de Souza
 */
public class LimitResultCountAccuracyUtil {

	public static boolean isLimitResultCountAccuracy(Facet facet) {
		if (facet == null) {
			return false;
		}

		SearchContext searchContext = facet.getSearchContext();

		if (searchContext == null) {
			return false;
		}

		return GetterUtil.getBoolean(
			searchContext.getAttribute(
				SearchContextAttributes.
					ATTRIBUTE_KEY_LIMIT_RESULT_COUNT_ACCURACY));
	}

}