/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.facet;

import co.elastic.clients.elasticsearch._types.aggregations.Aggregation;

import com.liferay.portal.kernel.search.facet.Facet;

/**
 * @author Michael C. Han
 */
public interface FacetProcessor<T> {

	public Aggregation.Builder.ContainerBuilder processFacet(Facet facet);

}