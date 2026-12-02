/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.discount.internal.application.strategy;

import com.liferay.commerce.discount.application.strategy.CommerceDiscountApplicationStrategy;
import com.liferay.commerce.discount.application.strategy.CommerceDiscountApplicationStrategyRegistry;
import com.liferay.commerce.pricing.constants.CommercePricingConstants;
import com.liferay.portal.kernel.util.HashMapBuilder;

import java.util.Map;

import org.osgi.service.component.annotations.Component;

/**
 * @author Jiaxu Wei
 */
@Component(service = CommerceDiscountApplicationStrategyRegistry.class)
public class CommerceDiscountApplicationStrategyRegistryImpl
	implements CommerceDiscountApplicationStrategyRegistry {

	@Override
	public CommerceDiscountApplicationStrategy get(
		String commerceDiscountApplicationStrategyKey) {

		return _commerceDiscountApplicationStrategies.get(
			commerceDiscountApplicationStrategyKey);
	}

	private final Map<String, CommerceDiscountApplicationStrategy>
		_commerceDiscountApplicationStrategies =
			HashMapBuilder.<String, CommerceDiscountApplicationStrategy>put(
				CommercePricingConstants.DISCOUNT_ADDITION_METHOD,
				new AdditionCommerceDiscountApplicationStrategyImpl()
			).put(
				CommercePricingConstants.DISCOUNT_CHAIN_METHOD,
				new ChainCommerceDiscountApplicationStrategyImpl()
			).build();

}