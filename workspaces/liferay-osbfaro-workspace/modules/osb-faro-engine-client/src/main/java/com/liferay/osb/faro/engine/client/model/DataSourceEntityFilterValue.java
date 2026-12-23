/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.model;

/**
 * @author Nilton Vieira
 */
public class DataSourceEntityFilterValue {

	public String getDescription() {
		return _description;
	}

	public String getLabel() {
		return _label;
	}

	public String getValue() {
		return _value;
	}

	public void setDescription(String description) {
		_description = description;
	}

	public void setLabel(String label) {
		_label = label;
	}

	public void setValue(String value) {
		_value = value;
	}

	private String _description;
	private String _label;
	private String _value;

}