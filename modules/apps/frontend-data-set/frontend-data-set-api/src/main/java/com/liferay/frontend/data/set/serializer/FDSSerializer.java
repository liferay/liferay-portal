/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.data.set.serializer;

import com.liferay.frontend.data.set.filter.FDSFilter;
import com.liferay.frontend.data.set.model.FDSActionDropdownItem;
import com.liferay.frontend.data.set.model.FDSSortItem;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenu;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Map;

/**
 * @author Daniel Sanz
 */
public interface FDSSerializer {

	public default String serializeAPIURL(
		String fdsName, HttpServletRequest httpServletRequest) {

		return serializeAPIURL(fdsName, httpServletRequest, true, null);
	}

	public String serializeAPIURL(
		String fdsName, HttpServletRequest httpServletRequest,
		boolean interpolate, JSONObject tokenResolutionsJSONObject);

	public default String serializeAdditionalAPIURLParameters(
		String fdsName, HttpServletRequest httpServletRequest) {

		return serializeAdditionalAPIURLParameters(
			fdsName, httpServletRequest, true, null);
	}

	public String serializeAdditionalAPIURLParameters(
		String fdsName, HttpServletRequest httpServletRequest,
		boolean interpolate, JSONObject tokenResolutionsJSONObject);

	public List<FDSActionDropdownItem> serializeBulkActions(
		String fdsName, HttpServletRequest httpServletRequest);

	public CreationMenu serializeCreationMenu(
		String fdsName, HttpServletRequest httpServletRequest);

	public JSONArray serializeFilters(
		List<FDSFilter> fdsFilters, String fdsName,
		HttpServletRequest httpServletRequest);

	public default JSONArray serializeFilters(
		String fdsName, HttpServletRequest httpServletRequest) {

		return serializeFilters(fdsName, httpServletRequest, null);
	}

	public JSONArray serializeFilters(
		String fdsName, HttpServletRequest httpServletRequest,
		JSONObject selectionFilterTokenResolutionsJSONObject);

	public JSONArray serializeGroupedFilters(
		String fdsName, HttpServletRequest httpServletRequest);

	public boolean serializeHideManagementBarInEmptyState(
		String fdsName, HttpServletRequest httpServletRequest);

	public List<FDSActionDropdownItem> serializeItemsActions(
		String fdsName, HttpServletRequest httpServletRequest);

	public JSONObject serializePagination(
		String fdsName, HttpServletRequest httpServletRequest);

	public String serializePropsTransformer(
		String fdsName, HttpServletRequest httpServletRequest);

	public boolean serializeSearchAsYouType(
		String fdsName, HttpServletRequest httpServletRequest);

	public boolean serializeSearchSuggestionsEnabled(
		String fdsName, HttpServletRequest httpServletRequest);

	public Map<String, String> serializeSelectionFilterAPIURLs(
		String fdsName, HttpServletRequest httpServletRequest,
		boolean interpolate,
		JSONObject selectionFilterTokenResolutionsJSONObject);

	public boolean serializeShowColumnsVisibility(
		String fdsName, HttpServletRequest httpServletRequest);

	public default boolean serializeShowPagination(
		String fdsName, HttpServletRequest httpServletRequest) {

		return true;
	}

	public boolean serializeShowSearch(
		String fdsName, HttpServletRequest httpServletRequest);

	public JSONArray serializeSnapshots(
		String fdsName, HttpServletRequest httpServletRequest);

	public boolean serializeSnapshotsEnabled(
		String fdsName, HttpServletRequest httpServletRequest);

	public List<FDSSortItem> serializeSorts(
		String fdsName, HttpServletRequest httpServletRequest);

	public JSONObject serializeUserConfiguration(
		String fdsName, HttpServletRequest httpServletRequest);

	public JSONArray serializeViews(
		String fdsName, HttpServletRequest httpServletRequest);

}