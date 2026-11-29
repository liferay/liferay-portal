/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.data.set.view.cards;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author Mikel Lorza
 */
public class FDSCardSchema {

	public List<FDSCardSchemaLabelField> getFDSCardSchemaLabelFieldsList() {
		return _fdsCardSchemaLabelFields;
	}

	public void setFDSCardSchemaLabelFieldsList(
		List<FDSCardSchemaLabelField> fdsCardSchemaLabelFieldsList) {

		_fdsCardSchemaLabelFields = fdsCardSchemaLabelFieldsList;
	}

	public static class Builder implements FDSCardSchemaBuilder {

		@Override
		public FDSCardSchemaBuilder add(
			FDSCardSchemaLabelField fdsCardSchemaLabelField) {

			_fdsCardSchemaLabelFields.add(fdsCardSchemaLabelField);

			return this;
		}

		@Override
		public FDSCardSchemaBuilder add(
			String displayTypeKey, Map<String, String> displayTypeValues,
			String value) {

			FDSCardSchemaLabelField fdsCardSchemaLabelField =
				new FDSCardSchemaLabelField();

			fdsCardSchemaLabelField.setDisplayTypeKey(displayTypeKey);
			fdsCardSchemaLabelField.setDisplayTypeValues(displayTypeValues);
			fdsCardSchemaLabelField.setValue(value);

			_fdsCardSchemaLabelFields.add(fdsCardSchemaLabelField);

			return this;
		}

		@Override
		public FDSCardSchemaBuilder add(String displayType, String value) {
			FDSCardSchemaLabelField fdsCardSchemaLabelField =
				new FDSCardSchemaLabelField();

			fdsCardSchemaLabelField.setDisplayType(displayType);
			fdsCardSchemaLabelField.setValue(value);

			_fdsCardSchemaLabelFields.add(fdsCardSchemaLabelField);

			return this;
		}

		@Override
		public FDSCardSchema build() {
			_fdsCardSchema.setFDSCardSchemaLabelFieldsList(
				_fdsCardSchemaLabelFields);

			return _fdsCardSchema;
		}

		private final FDSCardSchema _fdsCardSchema = new FDSCardSchema();
		private final List<FDSCardSchemaLabelField> _fdsCardSchemaLabelFields =
			new ArrayList<>();

	}

	private List<FDSCardSchemaLabelField> _fdsCardSchemaLabelFields;

}