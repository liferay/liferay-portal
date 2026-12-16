/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.service.builder.test.model;

import com.liferay.portal.kernel.model.ModelWrapper;
import com.liferay.portal.kernel.model.wrapper.BaseModelWrapper;

import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 * This class is a wrapper for {@link ToStringMaskedEntry}.
 * </p>
 *
 * @author Brian Wing Shun Chan
 * @see ToStringMaskedEntry
 * @generated
 */
public class ToStringMaskedEntryWrapper
	extends BaseModelWrapper<ToStringMaskedEntry>
	implements ModelWrapper<ToStringMaskedEntry>, ToStringMaskedEntry {

	public ToStringMaskedEntryWrapper(ToStringMaskedEntry toStringMaskedEntry) {
		super(toStringMaskedEntry);
	}

	@Override
	public Map<String, Object> getModelAttributes() {
		Map<String, Object> attributes = new HashMap<String, Object>();

		attributes.put("toStringMaskedEntryId", getToStringMaskedEntryId());
		attributes.put("toStringMaskedColumn", getToStringMaskedColumn());
		attributes.put("toStringUnmaskedColumn", getToStringUnmaskedColumn());

		return attributes;
	}

	@Override
	public void setModelAttributes(Map<String, Object> attributes) {
		Long toStringMaskedEntryId = (Long)attributes.get(
			"toStringMaskedEntryId");

		if (toStringMaskedEntryId != null) {
			setToStringMaskedEntryId(toStringMaskedEntryId);
		}

		String toStringMaskedColumn = (String)attributes.get(
			"toStringMaskedColumn");

		if (toStringMaskedColumn != null) {
			setToStringMaskedColumn(toStringMaskedColumn);
		}

		String toStringUnmaskedColumn = (String)attributes.get(
			"toStringUnmaskedColumn");

		if (toStringUnmaskedColumn != null) {
			setToStringUnmaskedColumn(toStringUnmaskedColumn);
		}
	}

	@Override
	public ToStringMaskedEntry cloneWithOriginalValues() {
		return wrap(model.cloneWithOriginalValues());
	}

	/**
	 * Returns the primary key of this to string masked entry.
	 *
	 * @return the primary key of this to string masked entry
	 */
	@Override
	public long getPrimaryKey() {
		return model.getPrimaryKey();
	}

	/**
	 * Returns the to string masked column of this to string masked entry.
	 *
	 * @return the to string masked column of this to string masked entry
	 */
	@Override
	public String getToStringMaskedColumn() {
		return model.getToStringMaskedColumn();
	}

	/**
	 * Returns the to string masked entry ID of this to string masked entry.
	 *
	 * @return the to string masked entry ID of this to string masked entry
	 */
	@Override
	public long getToStringMaskedEntryId() {
		return model.getToStringMaskedEntryId();
	}

	/**
	 * Returns the to string unmasked column of this to string masked entry.
	 *
	 * @return the to string unmasked column of this to string masked entry
	 */
	@Override
	public String getToStringUnmaskedColumn() {
		return model.getToStringUnmaskedColumn();
	}

	/**
	 * Sets the primary key of this to string masked entry.
	 *
	 * @param primaryKey the primary key of this to string masked entry
	 */
	@Override
	public void setPrimaryKey(long primaryKey) {
		model.setPrimaryKey(primaryKey);
	}

	/**
	 * Sets the to string masked column of this to string masked entry.
	 *
	 * @param toStringMaskedColumn the to string masked column of this to string masked entry
	 */
	@Override
	public void setToStringMaskedColumn(String toStringMaskedColumn) {
		model.setToStringMaskedColumn(toStringMaskedColumn);
	}

	/**
	 * Sets the to string masked entry ID of this to string masked entry.
	 *
	 * @param toStringMaskedEntryId the to string masked entry ID of this to string masked entry
	 */
	@Override
	public void setToStringMaskedEntryId(long toStringMaskedEntryId) {
		model.setToStringMaskedEntryId(toStringMaskedEntryId);
	}

	/**
	 * Sets the to string unmasked column of this to string masked entry.
	 *
	 * @param toStringUnmaskedColumn the to string unmasked column of this to string masked entry
	 */
	@Override
	public void setToStringUnmaskedColumn(String toStringUnmaskedColumn) {
		model.setToStringUnmaskedColumn(toStringUnmaskedColumn);
	}

	@Override
	public String toXmlString() {
		return model.toXmlString();
	}

	@Override
	protected ToStringMaskedEntryWrapper wrap(
		ToStringMaskedEntry toStringMaskedEntry) {

		return new ToStringMaskedEntryWrapper(toStringMaskedEntry);
	}

}
// LIFERAY-SERVICE-BUILDER-HASH:-1848396479