/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.delivery.cart.internal.dto.v1_0.converter.test;

import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.model.CommerceAddress;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.service.CommerceOrderLocalService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.headless.commerce.delivery.cart.dto.v1_0.Address;
import com.liferay.headless.commerce.delivery.cart.dto.v1_0.Cart;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Country;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Region;
import com.liferay.portal.kernel.service.AddressLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;
import com.liferay.portal.vulcan.dto.converter.DefaultDTOConverterContext;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class CartDTOConverterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testToDTO() throws Exception {
		Group group = GroupTestUtil.addGroup();

		AccountEntry accountEntry = _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, TestPropsValues.getUserId(), 0,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			RandomTestUtil.randomString() + "@liferay.com", null, null,
			"business", 1,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(group.getCompanyId());

		CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), commerceCurrency.getCode());

		CommerceOrder commerceOrder = CommerceTestUtil.addB2BCommerceOrder(
			group.getGroupId(), TestPropsValues.getUserId(),
			accountEntry.getAccountEntryId(),
			commerceCurrency.getCommerceCurrencyId());

		CommerceAddress commerceAddress =
			CommerceTestUtil.addUserCommerceAddress(
				group.getGroupId(), TestPropsValues.getUserId());

		commerceOrder.setBillingAddressId(
			commerceAddress.getCommerceAddressId());

		commerceOrder = _commerceOrderLocalService.updateCommerceOrder(
			commerceOrder);

		Cart cart = _toDTO(commerceOrder);

		Address billingAddress = cart.getBillingAddress();

		Country country = commerceAddress.getCountry();

		Assert.assertEquals(
			country.getA2(), billingAddress.getCountryISOCode());

		Region region = commerceAddress.getRegion();

		Assert.assertEquals(
			region.getRegionCode(), billingAddress.getRegionISOCode());

		com.liferay.portal.kernel.model.Address serviceBuilderAddress =
			_addressLocalService.getAddress(
				commerceAddress.getCommerceAddressId());

		serviceBuilderAddress.setCountryId(0);
		serviceBuilderAddress.setRegionId(RandomTestUtil.nextLong());

		_addressLocalService.updateAddress(serviceBuilderAddress);

		cart = _toDTO(commerceOrder);

		billingAddress = cart.getBillingAddress();

		Assert.assertNull(billingAddress.getCountry());
		Assert.assertEquals(
			StringPool.BLANK, billingAddress.getCountryISOCode());
		Assert.assertNull(billingAddress.getRegion());
		Assert.assertEquals(
			StringPool.BLANK, billingAddress.getRegionISOCode());
	}

	private Cart _toDTO(CommerceOrder commerceOrder) throws Exception {
		return _dtoConverter.toDTO(
			new DefaultDTOConverterContext(
				false, null, commerceOrder.getCommerceOrderId(),
				LocaleUtil.getDefault(), null, null));
	}

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AddressLocalService _addressLocalService;

	@Inject
	private CommerceOrderLocalService _commerceOrderLocalService;

	@Inject(
		filter = "component.name=com.liferay.headless.commerce.delivery.cart.internal.dto.v1_0.converter.CartDTOConverter"
	)
	private DTOConverter<CommerceOrder, Cart> _dtoConverter;

}