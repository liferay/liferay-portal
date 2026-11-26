/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.entry.processor.helper;

import aQute.bnd.annotation.ProviderType;

import com.liferay.fragment.processor.FragmentEntryProcessorContext;
import com.liferay.info.item.InfoItemFieldValues;
import com.liferay.info.item.InfoItemReference;
import com.liferay.info.type.WebImage;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONObject;

import java.util.Locale;
import java.util.Map;

/**
 * @author Eudaldo Alonso
 */
@ProviderType
public interface FragmentEntryProcessorHelper {

	public String getEditableValue(JSONObject jsonObject, Locale locale);

	public Object getFieldValue(
			JSONObject editableValueJSONObject,
			Map<InfoItemReference, InfoItemFieldValues> infoDisplaysFieldValues,
			FragmentEntryProcessorContext fragmentEntryProcessorContext)
		throws PortalException;

	public long getFileEntryId(
		InfoItemReference infoItemReference, String fieldName, Locale locale);

	public default long getFileEntryId(long groupId, JSONObject jsonObject) {
		return getFileEntryId(
			jsonObject.getString("className"), jsonObject.getLong("classPK"));
	}

	public long getFileEntryId(
		long classNameId, long classPK, String fieldName, Locale locale);

	public long getFileEntryId(String className, long classPK);

	public default long getFileEntryId(
		String fieldName, long groupId, JSONObject jsonObject, Locale locale) {

		return getFileEntryId(
			jsonObject.getLong("classNameId"), jsonObject.getLong("classPK"),
			fieldName, locale);
	}

	public long getFileEntryId(WebImage webImage);

	public InfoItemReference getImageFieldsInfoItemReference(long fileEntryId);

	public InfoItemFieldMapped getInfoItemFieldMapped(
		JSONObject editableValueJSONObject,
		FragmentEntryProcessorContext fragmentEntryProcessorContext);

	public Object getMappedInfoItemFieldValue(
		JSONObject editableValueJSONObject, String fieldName,
		FragmentEntryProcessorContext fragmentEntryProcessorContext,
		InfoItemFieldValues infoItemFieldValues);

	public boolean hasViewPermission(
		JSONObject editableValueJSONObject,
		FragmentEntryProcessorContext fragmentEntryProcessorContext);

	public boolean isMapped(JSONObject jsonObject);

	public boolean isMappedCollection(JSONObject jsonObject);

	public boolean isMappedDisplayPage(JSONObject jsonObject);

}