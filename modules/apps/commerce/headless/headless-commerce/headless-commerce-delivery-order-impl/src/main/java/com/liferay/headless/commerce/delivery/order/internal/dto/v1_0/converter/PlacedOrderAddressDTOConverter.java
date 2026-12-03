/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.delivery.order.internal.dto.v1_0.converter;

import com.liferay.commerce.model.CommerceAddress;
import com.liferay.commerce.service.CommerceAddressService;
import com.liferay.headless.commerce.core.util.CommerceAddressUtil;
import com.liferay.headless.commerce.delivery.order.dto.v1_0.PlacedOrderAddress;
import com.liferay.portal.kernel.model.Country;
import com.liferay.portal.kernel.model.Region;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Andrea Sbarra
 */
@Component(
	property = {
		"default=true",
		"dto.class.name=com.liferay.headless.commerce.delivery.order.dto.v1_0.PlacedOrderAddress"
	},
	service = DTOConverter.class
)
public class PlacedOrderAddressDTOConverter
	implements DTOConverter<CommerceAddress, PlacedOrderAddress> {

	@Override
	public String getContentType() {
		return PlacedOrderAddress.class.getSimpleName();
	}

	@Override
	public PlacedOrderAddress toDTO(DTOConverterContext dtoConverterContext)
		throws Exception {

		CommerceAddress commerceAddress =
			_commerceAddressService.fetchCommerceAddress(
				(Long)dtoConverterContext.getId());

		if (commerceAddress == null) {
			return new PlacedOrderAddress();
		}

		return new PlacedOrderAddress() {
			{
				setCity(commerceAddress::getCity);
				setCountry(
					() -> {
						Country country = commerceAddress.fetchCountry();

						if (country == null) {
							return null;
						}

						return country.getTitle(
							dtoConverterContext.getLocale());
					});
				setCountryISOCode(
					() -> CommerceAddressUtil.getCountryA2(commerceAddress));
				setDescription(commerceAddress::getDescription);
				setExternalReferenceCode(
					commerceAddress::getExternalReferenceCode);
				setId(commerceAddress::getCommerceAddressId);
				setLatitude(commerceAddress::getLatitude);
				setLongitude(commerceAddress::getLongitude);
				setName(commerceAddress::getName);
				setPhoneNumber(commerceAddress::getPhoneNumber);
				setRegion(
					() -> {
						Region region = commerceAddress.fetchRegion();

						if (region == null) {
							return null;
						}

						return region.getName();
					});
				setRegionISOCode(
					() -> CommerceAddressUtil.getRegionCode(commerceAddress));
				setStreet1(commerceAddress::getStreet1);
				setStreet2(commerceAddress::getStreet2);
				setStreet3(commerceAddress::getStreet3);
				setSubtype(commerceAddress::getSubtype);
				setTypeId(commerceAddress::getType);
				setZip(commerceAddress::getZip);
			}
		};
	}

	@Reference
	private CommerceAddressService _commerceAddressService;

}