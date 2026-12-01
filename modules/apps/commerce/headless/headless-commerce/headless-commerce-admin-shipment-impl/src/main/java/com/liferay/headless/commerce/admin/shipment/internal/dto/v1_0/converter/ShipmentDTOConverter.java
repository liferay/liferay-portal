/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.shipment.internal.dto.v1_0.converter;

import com.liferay.commerce.constants.CommerceShipmentConstants;
import com.liferay.commerce.model.CommerceAddress;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.model.CommerceOrderItem;
import com.liferay.commerce.model.CommerceShipment;
import com.liferay.commerce.model.CommerceShipmentItem;
import com.liferay.commerce.model.CommerceShippingMethod;
import com.liferay.commerce.service.CommerceOrderItemLocalService;
import com.liferay.commerce.service.CommerceShipmentItemLocalService;
import com.liferay.commerce.service.CommerceShipmentLocalService;
import com.liferay.headless.commerce.admin.shipment.dto.v1_0.Shipment;
import com.liferay.headless.commerce.admin.shipment.dto.v1_0.Status;
import com.liferay.headless.commerce.admin.shipment.internal.dto.v1_0.util.CreatorUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.OrderByComparatorFactoryUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.language.LanguageResources;
import com.liferay.portal.vulcan.custom.field.CustomFieldsUtil;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;
import com.liferay.portal.vulcan.fields.NestedFieldsSupplier;

import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Andrea Sbarra
 * @author Alessio Antonio Rendina
 */
@Component(
	property = {
		"default=true",
		"dto.class.name=com.liferay.commerce.model.CommerceShipment"
	},
	service = DTOConverter.class
)
public class ShipmentDTOConverter
	implements DTOConverter<CommerceShipment, Shipment> {

	@Override
	public String getContentType() {
		return Shipment.class.getSimpleName();
	}

	@Override
	public Shipment toDTO(DTOConverterContext dtoConverterContext)
		throws Exception {

		CommerceShipment commerceShipment =
			_commerceShipmentLocalService.getCommerceShipment(
				(Long)dtoConverterContext.getId());

		CommerceOrder commerceOrder = _getCommerceOrder(
			commerceShipment.getCommerceShipmentId());

		return new Shipment() {
			{
				setAccountId(commerceShipment::getCommerceAccountId);
				setActions(dtoConverterContext::getActions);
				setCarrier(commerceShipment::getCarrier);
				setCreateDate(commerceShipment::getCreateDate);
				setCreator(
					() -> NestedFieldsSupplier.supply(
						"creator",
						fieldName -> CreatorUtil.toCreator(
							_portal,
							_userLocalService.fetchUser(
								commerceShipment.getUserId()))));
				setCustomFields(
					() -> CustomFieldsUtil.toCustomFields(
						dtoConverterContext.isAcceptAllLanguages(),
						CommerceShipment.class.getName(),
						commerceShipment.getCommerceShipmentId(),
						commerceShipment.getCompanyId(),
						dtoConverterContext.getLocale()));
				setDateCreated(commerceShipment::getCreateDate);
				setDateModified(commerceShipment::getModifiedDate);
				setExpectedDate(commerceShipment::getExpectedDate);
				setExternalReferenceCode(
					commerceShipment::getExternalReferenceCode);
				setId(commerceShipment::getCommerceShipmentId);
				setModifiedDate(commerceShipment::getModifiedDate);
				setOrderExternalReferenceCode(
					() -> {
						if (commerceOrder == null) {
							return null;
						}

						return commerceOrder.getExternalReferenceCode();
					});
				setOrderId(
					() -> {
						if (commerceOrder == null) {
							return null;
						}

						return commerceOrder.getCommerceOrderId();
					});
				setShippingAddressExternalReferenceCode(
					() -> {
						CommerceAddress commerceAddress =
							commerceShipment.fetchCommerceAddress();

						if (commerceAddress == null) {
							return null;
						}

						return commerceAddress.getExternalReferenceCode();
					});
				setShippingAddressId(commerceShipment::getCommerceAddressId);
				setShippingDate(commerceShipment::getShippingDate);
				setShippingMethodExternalReferenceCode(
					() -> {
						CommerceShippingMethod commerceShippingMethod =
							commerceShipment.fetchCommerceShippingMethod();

						if (commerceShippingMethod == null) {
							return null;
						}

						return commerceShippingMethod.
							getExternalReferenceCode();
					});
				setShippingMethodId(
					commerceShipment::getCommerceShippingMethodId);
				setShippingOptionName(commerceShipment::getShippingOptionName);
				setStatus(
					() -> new Status() {
						{
							setCode(commerceShipment::getStatus);
							setLabel(
								() ->
									CommerceShipmentConstants.
										getShipmentStatusLabel(
											commerceShipment.getStatus()));
							setLabel_i18n(
								() -> _language.get(
									LanguageResources.getResourceBundle(
										dtoConverterContext.getLocale()),
									CommerceShipmentConstants.
										getShipmentStatusLabel(
											commerceShipment.getStatus())));
						}
					});
				setTrackingNumber(commerceShipment::getTrackingNumber);
				setTrackingURL(commerceShipment::getTrackingURL);
				setUserName(commerceShipment::getUserName);
			}
		};
	}

	private CommerceOrder _getCommerceOrder(long commerceShipmentId)
		throws Exception {

		List<CommerceShipmentItem> commerceShipmentItems =
			_commerceShipmentItemLocalService.getCommerceShipmentItems(
				commerceShipmentId, 0, 1,
				OrderByComparatorFactoryUtil.create(
					"CommerceShipmentItem", "commerceShipmentItemId", true));

		if (commerceShipmentItems.isEmpty()) {
			return null;
		}

		CommerceShipmentItem commerceShipmentItem = commerceShipmentItems.get(
			0);

		CommerceOrderItem commerceOrderItem =
			_commerceOrderItemLocalService.fetchCommerceOrderItem(
				commerceShipmentItem.getCommerceOrderItemId());

		if (commerceOrderItem == null) {
			return null;
		}

		return commerceOrderItem.getCommerceOrder();
	}

	@Reference
	private CommerceOrderItemLocalService _commerceOrderItemLocalService;

	@Reference
	private CommerceShipmentItemLocalService _commerceShipmentItemLocalService;

	@Reference
	private CommerceShipmentLocalService _commerceShipmentLocalService;

	@Reference
	private Language _language;

	@Reference
	private Portal _portal;

	@Reference
	private UserLocalService _userLocalService;

}