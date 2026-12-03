/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.shipment.internal.dto.v1_0.converter.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.model.CommerceAddress;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.headless.commerce.admin.shipment.dto.v1_0.ShippingAddress;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Address;
import com.liferay.portal.kernel.model.Country;
import com.liferay.portal.kernel.model.Region;
import com.liferay.portal.kernel.service.AddressLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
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
public class ShippingAddressDTOConverterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testToDTO() throws Exception {
		CommerceAddress commerceAddress =
			CommerceTestUtil.addUserCommerceAddress(
				TestPropsValues.getGroupId(), TestPropsValues.getUserId());

		ShippingAddress shippingAddress = _toDTO(commerceAddress);

		Country country = commerceAddress.getCountry();

		Assert.assertEquals(
			country.getA2(), shippingAddress.getCountryISOCode());

		Region region = commerceAddress.getRegion();

		Assert.assertEquals(
			region.getRegionCode(), shippingAddress.getRegionISOCode());

		Address address = _addressLocalService.getAddress(
			commerceAddress.getCommerceAddressId());

		address.setCountryId(0);
		address.setRegionId(RandomTestUtil.nextLong());

		_addressLocalService.updateAddress(address);

		shippingAddress = _toDTO(commerceAddress);

		Assert.assertEquals(
			StringPool.BLANK, shippingAddress.getCountryISOCode());
		Assert.assertEquals(
			StringPool.BLANK, shippingAddress.getRegionISOCode());
	}

	private ShippingAddress _toDTO(CommerceAddress commerceAddress)
		throws Exception {

		return _dtoConverter.toDTO(
			new DefaultDTOConverterContext(
				false, null, commerceAddress.getCommerceAddressId(),
				LocaleUtil.getDefault(), null, null));
	}

	@Inject
	private AddressLocalService _addressLocalService;

	@Inject(
		filter = "component.name=com.liferay.headless.commerce.admin.shipment.internal.dto.v1_0.converter.ShippingAddressDTOConverter"
	)
	private DTOConverter<CommerceAddress, ShippingAddress> _dtoConverter;

}