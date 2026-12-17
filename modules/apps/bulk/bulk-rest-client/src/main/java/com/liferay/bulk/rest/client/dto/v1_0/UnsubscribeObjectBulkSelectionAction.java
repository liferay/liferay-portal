/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.bulk.rest.client.dto.v1_0;

import com.liferay.bulk.rest.client.serdes.v1_0.UnsubscribeObjectBulkSelectionActionSerDes;

import jakarta.annotation.Generated;

import java.io.Serializable;

import java.util.Objects;

/**
 * @author Alejandro Tardín
 * @generated
 */
@Generated("")
public class UnsubscribeObjectBulkSelectionAction
	extends BulkAction implements Cloneable, Serializable {

	public static UnsubscribeObjectBulkSelectionAction toDTO(String json) {
		return UnsubscribeObjectBulkSelectionActionSerDes.toDTO(json);
	}

	@Override
	public UnsubscribeObjectBulkSelectionAction clone()
		throws CloneNotSupportedException {

		return (UnsubscribeObjectBulkSelectionAction)super.clone();
	}

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof UnsubscribeObjectBulkSelectionAction)) {
			return false;
		}

		UnsubscribeObjectBulkSelectionAction
			unsubscribeObjectBulkSelectionAction =
				(UnsubscribeObjectBulkSelectionAction)object;

		return Objects.equals(
			toString(), unsubscribeObjectBulkSelectionAction.toString());
	}

	@Override
	public int hashCode() {
		String string = toString();

		return string.hashCode();
	}

	public String toString() {
		return UnsubscribeObjectBulkSelectionActionSerDes.toJSON(this);
	}

}
// LIFERAY-REST-BUILDER-HASH:1030071118