/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.bulk.rest.client.dto.v1_0;

import com.liferay.bulk.rest.client.function.UnsafeSupplier;
import com.liferay.bulk.rest.client.serdes.v1_0.ApplyDefaultValuesObjectBulkSelectionActionSerDes;

import jakarta.annotation.Generated;

import java.io.Serializable;

import java.util.Objects;

/**
 * @author Alejandro Tardín
 * @generated
 */
@Generated("")
public class ApplyDefaultValuesObjectBulkSelectionAction
	extends BulkAction implements Cloneable, Serializable {

	public static ApplyDefaultValuesObjectBulkSelectionAction toDTO(
		String json) {

		return ApplyDefaultValuesObjectBulkSelectionActionSerDes.toDTO(json);
	}

	public Boolean getOverrideAll() {
		return overrideAll;
	}

	public void setOverrideAll(Boolean overrideAll) {
		this.overrideAll = overrideAll;
	}

	public void setOverrideAll(
		UnsafeSupplier<Boolean, Exception> overrideAllUnsafeSupplier) {

		try {
			overrideAll = overrideAllUnsafeSupplier.get();
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	protected Boolean overrideAll;

	public String getPreviousDefaultValues() {
		return previousDefaultValues;
	}

	public void setPreviousDefaultValues(String previousDefaultValues) {
		this.previousDefaultValues = previousDefaultValues;
	}

	public void setPreviousDefaultValues(
		UnsafeSupplier<String, Exception> previousDefaultValuesUnsafeSupplier) {

		try {
			previousDefaultValues = previousDefaultValuesUnsafeSupplier.get();
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	protected String previousDefaultValues;

	@Override
	public ApplyDefaultValuesObjectBulkSelectionAction clone()
		throws CloneNotSupportedException {

		return (ApplyDefaultValuesObjectBulkSelectionAction)super.clone();
	}

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof ApplyDefaultValuesObjectBulkSelectionAction)) {
			return false;
		}

		ApplyDefaultValuesObjectBulkSelectionAction
			applyDefaultValuesObjectBulkSelectionAction =
				(ApplyDefaultValuesObjectBulkSelectionAction)object;

		return Objects.equals(
			toString(), applyDefaultValuesObjectBulkSelectionAction.toString());
	}

	@Override
	public int hashCode() {
		String string = toString();

		return string.hashCode();
	}

	public String toString() {
		return ApplyDefaultValuesObjectBulkSelectionActionSerDes.toJSON(this);
	}

}
// LIFERAY-REST-BUILDER-HASH:-902466359