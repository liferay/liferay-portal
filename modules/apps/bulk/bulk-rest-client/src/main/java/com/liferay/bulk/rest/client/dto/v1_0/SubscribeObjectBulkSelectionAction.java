/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.bulk.rest.client.dto.v1_0;

import com.liferay.bulk.rest.client.serdes.v1_0.SubscribeObjectBulkSelectionActionSerDes;

import jakarta.annotation.Generated;

import java.io.Serializable;

import java.util.Objects;

/**
 * @author Alejandro Tardín
 * @generated
 */
@Generated("")
public class SubscribeObjectBulkSelectionAction
	extends BulkAction implements Cloneable, Serializable {

	public static SubscribeObjectBulkSelectionAction toDTO(String json) {
		return SubscribeObjectBulkSelectionActionSerDes.toDTO(json);
	}

	@Override
	public SubscribeObjectBulkSelectionAction clone()
		throws CloneNotSupportedException {

		return (SubscribeObjectBulkSelectionAction)super.clone();
	}

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof SubscribeObjectBulkSelectionAction)) {
			return false;
		}

		SubscribeObjectBulkSelectionAction subscribeObjectBulkSelectionAction =
			(SubscribeObjectBulkSelectionAction)object;

		return Objects.equals(
			toString(), subscribeObjectBulkSelectionAction.toString());
	}

	@Override
	public int hashCode() {
		String string = toString();

		return string.hashCode();
	}

	public String toString() {
		return SubscribeObjectBulkSelectionActionSerDes.toJSON(this);
	}

}
// LIFERAY-REST-BUILDER-HASH:760031805