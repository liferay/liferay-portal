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

	public static class Builder {

		public Builder add(FDSCardSchemaLabelField fdsCardSchemaLabelField) {
			_fdsCardSchemaLabelFields.add(fdsCardSchemaLabelField);

			return this;
		}

		public Builder add(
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

		public Builder add(String displayType, String value) {
			FDSCardSchemaLabelField fdsCardSchemaLabelField =
				new FDSCardSchemaLabelField();

			fdsCardSchemaLabelField.setDisplayType(displayType);
			fdsCardSchemaLabelField.setValue(value);

			_fdsCardSchemaLabelFields.add(fdsCardSchemaLabelField);

			return this;
		}

		public FDSCardSchema build() {
			return new FDSCardSchema(this);
		}

		private final List<FDSCardSchemaLabelField> _fdsCardSchemaLabelFields =
			new ArrayList<>();

	}

	private FDSCardSchema(Builder builder) {
		_fdsCardSchemaLabelFields = builder._fdsCardSchemaLabelFields;
	}

	private final List<FDSCardSchemaLabelField> _fdsCardSchemaLabelFields;

}