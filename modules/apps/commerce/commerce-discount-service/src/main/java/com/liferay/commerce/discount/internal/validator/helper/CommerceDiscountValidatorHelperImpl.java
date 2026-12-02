/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.discount.internal.validator.helper;

import com.liferay.commerce.context.CommerceContext;
import com.liferay.commerce.discount.constants.CommerceDiscountConstants;
import com.liferay.commerce.discount.exception.CommerceDiscountValidatorException;
import com.liferay.commerce.discount.internal.validator.DefaultCommerceDiscountValidator;
import com.liferay.commerce.discount.internal.validator.OrderCommerceDiscountValidator;
import com.liferay.commerce.discount.internal.validator.QualifiersCommerceDiscountValidator;
import com.liferay.commerce.discount.internal.validator.RulesCommerceDiscountValidator;
import com.liferay.commerce.discount.model.CommerceDiscount;
import com.liferay.commerce.discount.rule.type.CommerceDiscountRuleTypeRegistry;
import com.liferay.commerce.discount.service.CommerceDiscountLocalService;
import com.liferay.commerce.discount.service.CommerceDiscountRuleLocalService;
import com.liferay.commerce.discount.validator.CommerceDiscountValidator;
import com.liferay.commerce.discount.validator.CommerceDiscountValidatorResult;
import com.liferay.commerce.discount.validator.helper.CommerceDiscountValidatorHelper;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.LinkedHashMapBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Riccardo Alberti
 */
@Component(service = CommerceDiscountValidatorHelper.class)
public class CommerceDiscountValidatorHelperImpl
	implements CommerceDiscountValidatorHelper {

	@Override
	public void checkValid(
			CommerceContext commerceContext, CommerceDiscount commerceDiscount,
			String... types)
		throws PortalException {

		List<CommerceDiscountValidator> commerceDiscountValidators =
			_getCommerceDiscountValidators(types);

		for (CommerceDiscountValidator commerceDiscountValidator :
				commerceDiscountValidators) {

			CommerceDiscountValidatorResult commerceDiscountValidatorResult =
				commerceDiscountValidator.validate(
					commerceContext, commerceDiscount);

			if (!commerceDiscountValidatorResult.isValid()) {
				throw new CommerceDiscountValidatorException(
					commerceDiscountValidatorResult.getMessage());
			}
		}
	}

	@Override
	public boolean isValid(
			CommerceContext commerceContext, CommerceDiscount commerceDiscount,
			String... types)
		throws PortalException {

		List<CommerceDiscountValidatorResult> commerceDiscountValidatorResults =
			validate(commerceContext, commerceDiscount, types);

		return commerceDiscountValidatorResults.isEmpty();
	}

	@Override
	public List<CommerceDiscountValidatorResult> validate(
			CommerceContext commerceContext, CommerceDiscount commerceDiscount,
			String... types)
		throws PortalException {

		return TransformUtil.transform(
			_getCommerceDiscountValidators(types),
			commerceDiscountValidator -> {
				CommerceDiscountValidatorResult
					commerceDiscountValidatorResult =
						commerceDiscountValidator.validate(
							commerceContext, commerceDiscount);

				if (!commerceDiscountValidatorResult.isValid()) {
					return commerceDiscountValidatorResult;
				}

				return null;
			});
	}

	@Activate
	protected void activate() {
		_commerceDiscountValidators =
			LinkedHashMapBuilder.<String, List<CommerceDiscountValidator>>put(
				CommerceDiscountConstants.VALIDATOR_TYPE_PRE_QUALIFICATION,
				Arrays.asList(
					new DefaultCommerceDiscountValidator(),
					new QualifiersCommerceDiscountValidator(
						_commerceDiscountLocalService))
			).put(
				CommerceDiscountConstants.VALIDATOR_TYPE_POST_QUALIFICATION,
				Collections.singletonList(
					new RulesCommerceDiscountValidator(
						_commerceDiscountRuleLocalService,
						_commerceDiscountRuleTypeRegistry))
			).put(
				CommerceDiscountConstants.VALIDATOR_TYPE_TARGET,
				Collections.singletonList(
					new OrderCommerceDiscountValidator(
						_commerceDiscountLocalService))
			).build();
	}

	private List<CommerceDiscountValidator> _getCommerceDiscountValidators(
		String... types) {

		List<CommerceDiscountValidator> commerceDiscountValidators =
			new ArrayList<>();

		if (ArrayUtil.isEmpty(types)) {
			for (List<CommerceDiscountValidator>
					typeCommerceDiscountValidators :
						_commerceDiscountValidators.values()) {

				commerceDiscountValidators.addAll(
					typeCommerceDiscountValidators);
			}

			return commerceDiscountValidators;
		}

		for (String type : types) {
			List<CommerceDiscountValidator> typeCommerceDiscountValidators =
				_commerceDiscountValidators.get(type);

			if (typeCommerceDiscountValidators == null) {
				continue;
			}

			commerceDiscountValidators.addAll(typeCommerceDiscountValidators);
		}

		return commerceDiscountValidators;
	}

	@Reference
	private CommerceDiscountLocalService _commerceDiscountLocalService;

	@Reference
	private CommerceDiscountRuleLocalService _commerceDiscountRuleLocalService;

	@Reference
	private CommerceDiscountRuleTypeRegistry _commerceDiscountRuleTypeRegistry;

	private Map<String, List<CommerceDiscountValidator>>
		_commerceDiscountValidators;

}