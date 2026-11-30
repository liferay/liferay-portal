/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.pricing.internal.type;

import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.pricing.constants.CommercePriceModifierConstants;
import com.liferay.commerce.pricing.model.CommercePriceModifier;
import com.liferay.commerce.pricing.type.CommercePriceModifierType;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.util.ResourceBundleUtil;

import java.math.BigDecimal;

import java.util.Locale;
import java.util.ResourceBundle;

/**
 * @author Riccardo Alberti
 */
public class FixedAmountCommercePriceModifierTypeImpl
	implements CommercePriceModifierType {

	public FixedAmountCommercePriceModifierTypeImpl(Language language) {
		_language = language;
	}

	@Override
	public BigDecimal evaluate(
			CommerceCurrency commerceCurrency, BigDecimal originalPrice,
			CommercePriceModifier commercePriceModifier)
		throws PortalException {

		BigDecimal amount = commercePriceModifier.getModifierAmount();

		BigDecimal modifiedPrice = originalPrice.add(amount);

		if (modifiedPrice.compareTo(BigDecimal.ZERO) < 0) {
			return amount;
		}

		return modifiedPrice;
	}

	@Override
	public String getKey() {
		return CommercePriceModifierConstants.MODIFIER_TYPE_FIXED_AMOUNT;
	}

	@Override
	public String getLabel(Locale locale) {
		ResourceBundle resourceBundle = ResourceBundleUtil.getBundle(
			"content.Language", locale, getClass());

		return _language.get(
			resourceBundle,
			CommercePriceModifierConstants.MODIFIER_TYPE_FIXED_AMOUNT);
	}

	private final Language _language;

}