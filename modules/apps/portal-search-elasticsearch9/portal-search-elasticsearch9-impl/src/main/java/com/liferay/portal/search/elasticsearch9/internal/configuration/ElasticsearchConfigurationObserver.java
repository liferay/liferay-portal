/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.configuration;

/**
 * @author Bryan Engler
 */
public interface ElasticsearchConfigurationObserver
	extends Comparable<ElasticsearchConfigurationObserver> {

	public int getPriority();

	public void onElasticsearchConfigurationUpdate();

}