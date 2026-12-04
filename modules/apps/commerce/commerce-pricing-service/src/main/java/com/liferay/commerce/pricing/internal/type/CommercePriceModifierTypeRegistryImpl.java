/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.pricing.internal.type;

import com.liferay.commerce.pricing.constants.CommercePriceModifierConstants;
import com.liferay.commerce.pricing.type.CommercePriceModifierType;
import com.liferay.commerce.pricing.type.CommercePriceModifierTypeRegistry;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.LinkedHashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Riccardo Alberti
 */
@Component(service = CommercePriceModifierTypeRegistry.class)
public class CommercePriceModifierTypeRegistryImpl
	implements CommercePriceModifierTypeRegistry {

	@Override
	public CommercePriceModifierType getCommercePriceModifierType(String key) {
		CommercePriceModifierType commercePriceModifierType =
			_commercePriceModifierTypes.get(key);

		if (commercePriceModifierType == null) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					"No commerce price modifier type registered with key " +
						key);
			}

			return null;
		}

		return commercePriceModifierType;
	}

	@Override
	public List<CommercePriceModifierType> getCommercePriceModifierTypes() {
		return Collections.unmodifiableList(
			ListUtil.fromMapValues(_commercePriceModifierTypes));
	}

	@Activate
	protected void activate() {
		_commercePriceModifierTypes =
			LinkedHashMapBuilder.<String, CommercePriceModifierType>put(
				CommercePriceModifierConstants.MODIFIER_TYPE_PERCENTAGE,
				new PercentageCommercePriceModifierTypeImpl(_language)
			).put(
				CommercePriceModifierConstants.MODIFIER_TYPE_REPLACE,
				new ReplaceCommercePriceModifierTypeImpl(_language)
			).put(
				CommercePriceModifierConstants.MODIFIER_TYPE_FIXED_AMOUNT,
				new FixedAmountCommercePriceModifierTypeImpl(_language)
			).build();
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CommercePriceModifierTypeRegistryImpl.class);

	private Map<String, CommercePriceModifierType> _commercePriceModifierTypes;

	@Reference
	private Language _language;

}