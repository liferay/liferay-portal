/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.client.dto.v1_0;

import com.liferay.headless.delivery.client.function.UnsafeSupplier;
import com.liferay.headless.delivery.client.serdes.v1_0.RepeatableFieldContentSetProviderSerDes;

import jakarta.annotation.Generated;

import java.io.Serializable;

import java.util.Objects;

/**
 * @author Javier Gamarra
 * @generated
 */
@Generated("")
public class RepeatableFieldContentSetProvider
	extends ContentSetProvider implements Cloneable, Serializable {

	public static RepeatableFieldContentSetProvider toDTO(String json) {
		return RepeatableFieldContentSetProviderSerDes.toDTO(json);
	}

	public String getFieldName() {
		return fieldName;
	}

	public void setFieldName(String fieldName) {
		this.fieldName = fieldName;
	}

	public void setFieldName(
		UnsafeSupplier<String, Exception> fieldNameUnsafeSupplier) {

		try {
			fieldName = fieldNameUnsafeSupplier.get();
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	protected String fieldName;

	public String getSourceItemSubtype() {
		return sourceItemSubtype;
	}

	public void setSourceItemSubtype(String sourceItemSubtype) {
		this.sourceItemSubtype = sourceItemSubtype;
	}

	public void setSourceItemSubtype(
		UnsafeSupplier<String, Exception> sourceItemSubtypeUnsafeSupplier) {

		try {
			sourceItemSubtype = sourceItemSubtypeUnsafeSupplier.get();
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	protected String sourceItemSubtype;

	public String getSourceItemType() {
		return sourceItemType;
	}

	public void setSourceItemType(String sourceItemType) {
		this.sourceItemType = sourceItemType;
	}

	public void setSourceItemType(
		UnsafeSupplier<String, Exception> sourceItemTypeUnsafeSupplier) {

		try {
			sourceItemType = sourceItemTypeUnsafeSupplier.get();
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	protected String sourceItemType;

	@Override
	public RepeatableFieldContentSetProvider clone()
		throws CloneNotSupportedException {

		return (RepeatableFieldContentSetProvider)super.clone();
	}

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof RepeatableFieldContentSetProvider)) {
			return false;
		}

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider =
			(RepeatableFieldContentSetProvider)object;

		return Objects.equals(
			toString(), repeatableFieldContentSetProvider.toString());
	}

	@Override
	public int hashCode() {
		String string = toString();

		return string.hashCode();
	}

	public String toString() {
		return RepeatableFieldContentSetProviderSerDes.toJSON(this);
	}

}
// LIFERAY-REST-BUILDER-HASH:515746178