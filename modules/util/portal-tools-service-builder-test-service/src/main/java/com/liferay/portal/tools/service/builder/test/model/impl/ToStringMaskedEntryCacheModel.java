/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.service.builder.test.model.impl;

import com.liferay.petra.lang.HashUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.CacheModel;
import com.liferay.portal.tools.service.builder.test.model.ToStringMaskedEntry;

import java.io.Externalizable;
import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectOutput;

/**
 * The cache model class for representing ToStringMaskedEntry in entity cache.
 *
 * @author Brian Wing Shun Chan
 * @generated
 */
public class ToStringMaskedEntryCacheModel
	implements CacheModel<ToStringMaskedEntry>, Externalizable {

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof ToStringMaskedEntryCacheModel)) {
			return false;
		}

		ToStringMaskedEntryCacheModel toStringMaskedEntryCacheModel =
			(ToStringMaskedEntryCacheModel)object;

		if (toStringMaskedEntryId ==
				toStringMaskedEntryCacheModel.toStringMaskedEntryId) {

			return true;
		}

		return false;
	}

	@Override
	public int hashCode() {
		return HashUtil.hash(0, toStringMaskedEntryId);
	}

	@Override
	public String toString() {
		StringBundler sb = new StringBundler(7);

		sb.append("{toStringMaskedEntryId=");
		sb.append(toStringMaskedEntryId);
		sb.append(", toStringMaskedColumn=");
		sb.append(toStringMaskedColumn);
		sb.append(", toStringUnmaskedColumn=");
		sb.append(toStringUnmaskedColumn);
		sb.append("}");

		return sb.toString();
	}

	@Override
	public ToStringMaskedEntry toEntityModel() {
		ToStringMaskedEntryImpl toStringMaskedEntryImpl =
			new ToStringMaskedEntryImpl();

		toStringMaskedEntryImpl.setToStringMaskedEntryId(toStringMaskedEntryId);

		if (toStringMaskedColumn == null) {
			toStringMaskedEntryImpl.setToStringMaskedColumn("");
		}
		else {
			toStringMaskedEntryImpl.setToStringMaskedColumn(
				toStringMaskedColumn);
		}

		if (toStringUnmaskedColumn == null) {
			toStringMaskedEntryImpl.setToStringUnmaskedColumn("");
		}
		else {
			toStringMaskedEntryImpl.setToStringUnmaskedColumn(
				toStringUnmaskedColumn);
		}

		toStringMaskedEntryImpl.resetOriginalValues();

		return toStringMaskedEntryImpl;
	}

	@Override
	public void readExternal(ObjectInput objectInput) throws IOException {
		toStringMaskedEntryId = objectInput.readLong();
		toStringMaskedColumn = objectInput.readUTF();
		toStringUnmaskedColumn = objectInput.readUTF();
	}

	@Override
	public void writeExternal(ObjectOutput objectOutput) throws IOException {
		objectOutput.writeLong(toStringMaskedEntryId);

		if (toStringMaskedColumn == null) {
			objectOutput.writeUTF("");
		}
		else {
			objectOutput.writeUTF(toStringMaskedColumn);
		}

		if (toStringUnmaskedColumn == null) {
			objectOutput.writeUTF("");
		}
		else {
			objectOutput.writeUTF(toStringUnmaskedColumn);
		}
	}

	public long toStringMaskedEntryId;
	public String toStringMaskedColumn;
	public String toStringUnmaskedColumn;

}
// LIFERAY-SERVICE-BUILDER-HASH:1497877889