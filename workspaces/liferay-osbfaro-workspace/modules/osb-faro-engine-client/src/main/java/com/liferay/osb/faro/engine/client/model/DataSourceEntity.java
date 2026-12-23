/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.model;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Set;

/**
 * @author Rachael Koestartyo
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DataSourceEntity {

	public String getEntityType() {
		return _entityType;
	}

	public Set<String> getFilterValues() {
		return _filterValues;
	}

	public String getLabel() {
		return _label;
	}

	public MarketoActivitiesImport getMarketoActivitiesImport() {
		return _marketoActivitiesImport;
	}

	public String getParentEntityType() {
		return _parentEntityType;
	}

	public List<String> getRequiredEntityTypes() {
		return _requiredEntityTypes;
	}

	public boolean isEnabled() {
		return _enabled;
	}

	public void setEnabled(boolean enabled) {
		_enabled = enabled;
	}

	public void setEntityType(String entityType) {
		_entityType = entityType;
	}

	public void setFilterValues(Set<String> filterValues) {
		_filterValues = filterValues;
	}

	public void setLabel(String label) {
		_label = label;
	}

	public void setMarketoActivitiesImport(
		MarketoActivitiesImport marketoActivitiesImport) {

		_marketoActivitiesImport = marketoActivitiesImport;
	}

	public void setParentEntityType(String parentEntityType) {
		_parentEntityType = parentEntityType;
	}

	public void setRequiredEntityTypes(List<String> requiredEntityTypes) {
		_requiredEntityTypes = requiredEntityTypes;
	}

	private boolean _enabled;
	private String _entityType;
	private Set<String> _filterValues;
	private String _label;
	private MarketoActivitiesImport _marketoActivitiesImport;
	private String _parentEntityType;
	private List<String> _requiredEntityTypes;

}