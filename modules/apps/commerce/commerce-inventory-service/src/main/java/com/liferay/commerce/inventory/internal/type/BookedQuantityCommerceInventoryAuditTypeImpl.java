/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.inventory.internal.type;

import com.liferay.commerce.inventory.constants.CommerceInventoryConstants;
import com.liferay.commerce.inventory.type.CommerceInventoryAuditType;
import com.liferay.commerce.inventory.type.constants.CommerceInventoryAuditTypeConstants;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.Language;

import java.math.BigDecimal;

import java.util.Locale;
import java.util.Map;

/**
 * @author Alessio Antonio Rendina
 * @author Luca Pellizzon
 */
public class BookedQuantityCommerceInventoryAuditTypeImpl
	implements CommerceInventoryAuditType {

	public BookedQuantityCommerceInventoryAuditTypeImpl(
		JSONFactory jsonFactory, Language language) {

		_jsonFactory = jsonFactory;
		_language = language;
	}

	@Override
	public String formatLog(long userId, String context, Locale locale)
		throws Exception {

		JSONObject jsonObject = _jsonFactory.createJSONObject(context);

		return _language.format(
			locale, "x-placed-order-x-booking-quantity",
			new Object[] {
				jsonObject.get(
					CommerceInventoryAuditTypeConstants.ACCOUNT_NAME),
				jsonObject.get(CommerceInventoryAuditTypeConstants.ORDER_ID)
			});
	}

	@Override
	public String formatQuantity(BigDecimal quantity, Locale locale) {
		return StringPool.MINUS + StringPool.SPACE + quantity;
	}

	@Override
	public String getLog(Map<String, String> context) {
		JSONObject jsonObject = _jsonFactory.createJSONObject();

		for (Map.Entry<String, String> entry : context.entrySet()) {
			jsonObject.put(entry.getKey(), entry.getValue());
		}

		return jsonObject.toString();
	}

	@Override
	public String getType() {
		return CommerceInventoryConstants.AUDIT_TYPE_BOOKED_QUANTITY;
	}

	private final JSONFactory _jsonFactory;
	private final Language _language;

}