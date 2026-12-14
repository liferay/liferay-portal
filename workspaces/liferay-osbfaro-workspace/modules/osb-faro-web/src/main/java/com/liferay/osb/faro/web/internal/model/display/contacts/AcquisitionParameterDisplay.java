/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.AcquisitionParameter;

/**
 * @author Caio Pinheiro
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class AcquisitionParameterDisplay {

	public AcquisitionParameterDisplay() {
		this(null, null, null, null);
	}

	public AcquisitionParameterDisplay(
		AcquisitionParameter acquisitionParameter) {

		this(
			acquisitionParameter.getFieldName(), acquisitionParameter.getName(),
			acquisitionParameter.getStandard(), acquisitionParameter.getType());
	}

	private AcquisitionParameterDisplay(
		String fieldName, String name, Boolean standard, String type) {

		_fieldName = fieldName;
		_name = name;
		_standard = standard;
		_type = type;
	}

	private final String _fieldName;
	private final String _name;
	private final Boolean _standard;
	private final String _type;

}