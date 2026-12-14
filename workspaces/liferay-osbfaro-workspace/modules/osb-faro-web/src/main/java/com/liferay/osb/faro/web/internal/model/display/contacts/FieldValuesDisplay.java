/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import java.util.List;

/**
 * @author Matthew Kong
 */
public class FieldValuesDisplay {

	public FieldValuesDisplay() {
		this(null, null);
	}

	public FieldValuesDisplay(String name, List<String> values) {
		_name = name;
		_values = values;
	}

	public String getName() {
		return _name;
	}

	public List<String> getValues() {
		return _values;
	}

	private final String _name;
	private final List<String> _values;

}