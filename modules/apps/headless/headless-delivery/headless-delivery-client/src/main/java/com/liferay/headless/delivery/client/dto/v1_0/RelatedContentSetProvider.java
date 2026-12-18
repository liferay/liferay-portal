/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.client.dto.v1_0;

import com.liferay.headless.delivery.client.function.UnsafeSupplier;
import com.liferay.headless.delivery.client.serdes.v1_0.RelatedContentSetProviderSerDes;

import jakarta.annotation.Generated;

import java.io.Serializable;

import java.util.Objects;

/**
 * @author Javier Gamarra
 * @generated
 */
@Generated("")
public class RelatedContentSetProvider
	extends ContentSetProvider implements Cloneable, Serializable {

	public static RelatedContentSetProvider toDTO(String json) {
		return RelatedContentSetProviderSerDes.toDTO(json);
	}

	public String getItemSubtype() {
		return itemSubtype;
	}

	public void setItemSubtype(String itemSubtype) {
		this.itemSubtype = itemSubtype;
	}

	public void setItemSubtype(
		UnsafeSupplier<String, Exception> itemSubtypeUnsafeSupplier) {

		try {
			itemSubtype = itemSubtypeUnsafeSupplier.get();
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	protected String itemSubtype;

	public String getItemType() {
		return itemType;
	}

	public void setItemType(String itemType) {
		this.itemType = itemType;
	}

	public void setItemType(
		UnsafeSupplier<String, Exception> itemTypeUnsafeSupplier) {

		try {
			itemType = itemTypeUnsafeSupplier.get();
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	protected String itemType;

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
	public RelatedContentSetProvider clone() throws CloneNotSupportedException {
		return (RelatedContentSetProvider)super.clone();
	}

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof RelatedContentSetProvider)) {
			return false;
		}

		RelatedContentSetProvider relatedContentSetProvider =
			(RelatedContentSetProvider)object;

		return Objects.equals(toString(), relatedContentSetProvider.toString());
	}

	@Override
	public int hashCode() {
		String string = toString();

		return string.hashCode();
	}

	public String toString() {
		return RelatedContentSetProviderSerDes.toJSON(this);
	}

}
// LIFERAY-REST-BUILDER-HASH:1419803769