/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.util;

import com.liferay.portal.search.web.internal.facet.display.context.BucketDisplayContext;

import java.util.List;

/**
 * @author Rodrigo Guedes de Souza
 */
public class BucketDisplayContextUtil {

	public static String fetchOrder(
		boolean limitResultCountAccuracy, String order) {

		if (limitResultCountAccuracy) {
			return "key:asc";
		}

		return order;
	}

	public static void hideFrequencies(
		List<BucketDisplayContext> bucketDisplayContexts) {

		for (BucketDisplayContext bucketDisplayContext :
				bucketDisplayContexts) {

			hideFrequency(bucketDisplayContext);
		}
	}

	public static void hideFrequency(
		BucketDisplayContext bucketDisplayContext) {

		bucketDisplayContext.setFrequency(0);
		bucketDisplayContext.setFrequencyVisible(false);
		bucketDisplayContext.setPopularity(1);
	}

}