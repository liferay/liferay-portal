/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.payment.internal.dto.v1_0.converter;

import com.liferay.commerce.constants.CommercePaymentEntryConstants;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.service.CommerceCurrencyLocalService;
import com.liferay.commerce.currency.util.CommercePriceFormatter;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.payment.model.CommercePaymentEntry;
import com.liferay.commerce.payment.service.CommercePaymentEntryLocalService;
import com.liferay.commerce.payment.service.CommercePaymentEntryService;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.service.CommerceChannelLocalService;
import com.liferay.commerce.service.CommerceOrderLocalService;
import com.liferay.headless.commerce.admin.payment.dto.v1_0.Payment;
import com.liferay.headless.commerce.admin.payment.dto.v1_0.Status;
import com.liferay.headless.commerce.admin.payment.internal.dto.v1_0.util.CreatorUtil;
import com.liferay.headless.commerce.core.util.LanguageUtils;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.language.LanguageResources;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;
import com.liferay.portal.vulcan.fields.NestedFieldsSupplier;

import java.math.BigDecimal;

import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Alessio Antonio Rendina
 */
@Component(
	property = {
		"application.name=Liferay.Headless.Commerce.Admin.Payment",
		"default=true",
		"dto.class.name=com.liferay.commerce.model.CommercePayment",
		"version=v1.0"
	},
	service = DTOConverter.class
)
public class PaymentDTOConverter
	implements DTOConverter<CommercePaymentEntry, Payment> {

	@Override
	public String getContentType() {
		return Payment.class.getSimpleName();
	}

	@Override
	public Payment toDTO(DTOConverterContext dtoConverterContext)
		throws Exception {

		CommercePaymentEntry commercePaymentEntry =
			_commercePaymentService.getCommercePaymentEntry(
				GetterUtil.getLong(dtoConverterContext.getId()));

		CommerceCurrency commerceCurrency =
			_commerceCurrencyLocalService.getCommerceCurrency(
				commercePaymentEntry.getCompanyId(),
				commercePaymentEntry.getCurrencyCode());

		Locale locale = dtoConverterContext.getLocale();

		ResourceBundle resourceBundle = LanguageResources.getResourceBundle(
			locale);

		return new Payment() {
			{
				setActions(dtoConverterContext::getActions);
				setAmount(commercePaymentEntry::getAmount);
				setAmountFormatted(
					() -> _formatAmount(
						commercePaymentEntry.getAmount(), commerceCurrency,
						locale));
				setAuthor(commercePaymentEntry::getUserName);
				setCallbackURL(commercePaymentEntry::getCallbackURL);
				setCancelURL(commercePaymentEntry::getCancelURL);
				setChannelExternalReferenceCode(
					() -> {
						CommerceChannel commerceChannel =
							_commerceChannelLocalService.fetchCommerceChannel(
								commercePaymentEntry.getCommerceChannelId());

						if (commerceChannel == null) {
							return null;
						}

						return commerceChannel.getExternalReferenceCode();
					});
				setChannelId(commercePaymentEntry::getCommerceChannelId);
				setComment(commercePaymentEntry::getNote);
				setCreateDate(commercePaymentEntry::getCreateDate);
				setCreator(
					() -> NestedFieldsSupplier.supply(
						"creator",
						fieldName -> CreatorUtil.toCreator(
							_portal,
							_userLocalService.fetchUser(
								commercePaymentEntry.getUserId()))));
				setCurrencyCode(commercePaymentEntry::getCurrencyCode);
				setCurrencyExternalReferenceCode(
					commerceCurrency::getExternalReferenceCode);
				setCurrencyId(commerceCurrency::getCommerceCurrencyId);
				setDateCreated(commercePaymentEntry::getCreateDate);
				setDateModified(commercePaymentEntry::getModifiedDate);
				setErrorMessages(commercePaymentEntry::getErrorMessages);
				setExternalReferenceCode(
					commercePaymentEntry::getExternalReferenceCode);
				setId(commercePaymentEntry::getCommercePaymentEntryId);
				setLanguageId(commercePaymentEntry::getLanguageId);
				setPayload(commercePaymentEntry::getPayload);
				setPaymentIntegrationKey(
					commercePaymentEntry::getPaymentIntegrationKey);
				setPaymentIntegrationType(
					commercePaymentEntry::getPaymentIntegrationType);
				setPaymentStatus(commercePaymentEntry::getPaymentStatus);
				setPaymentStatusStatus(
					() -> _toPaymentStatusStatus(
						commercePaymentEntry.getPaymentStatus(),
						CommercePaymentEntryConstants.getPaymentStatusLabel(
							commercePaymentEntry.getPaymentStatus()),
						_language.get(
							resourceBundle,
							CommercePaymentEntryConstants.getPaymentStatusLabel(
								commercePaymentEntry.getPaymentStatus()))));
				setReasonKey(commercePaymentEntry::getReasonKey);
				setReasonName(
					() -> LanguageUtils.getLanguageIdMap(
						commercePaymentEntry.getReasonNameMap()));
				setRedirectURL(commercePaymentEntry::getRedirectURL);
				setRelatedItemExternalReferenceCode(
					() -> _getRelatedItemExternalReferenceCode(
						commercePaymentEntry));
				setRelatedItemId(commercePaymentEntry::getClassPK);
				setRelatedItemName(commercePaymentEntry::getClassName);
				setRelatedItemNameLabel(
					() -> _language.get(
						resourceBundle,
						"model.resource." +
							commercePaymentEntry.getClassName()));
				setTransactionCode(commercePaymentEntry::getTransactionCode);
				setType(commercePaymentEntry::getType);
				setTypeLabel(
					() -> _language.get(
						resourceBundle,
						CommercePaymentEntryConstants.getTypeLabel(
							commercePaymentEntry.getType())));
			}
		};
	}

	private String _formatAmount(
			BigDecimal amount, CommerceCurrency commerceCurrency, Locale locale)
		throws Exception {

		if (amount == null) {
			amount = BigDecimal.ZERO;
		}

		return _commercePriceFormatter.format(
			commerceCurrency, true, locale, amount);
	}

	private String _getRelatedItemExternalReferenceCode(
		CommercePaymentEntry commercePaymentEntry) {

		if (Objects.equals(
				commercePaymentEntry.getClassName(),
				CommerceOrder.class.getName())) {

			CommerceOrder commerceOrder =
				_commerceOrderLocalService.fetchCommerceOrder(
					commercePaymentEntry.getClassPK());

			if (commerceOrder == null) {
				return null;
			}

			return commerceOrder.getExternalReferenceCode();
		}

		if (Objects.equals(
				commercePaymentEntry.getClassName(),
				CommercePaymentEntry.class.getName())) {

			CommercePaymentEntry relatedCommercePaymentEntry =
				_commercePaymentEntryLocalService.fetchCommercePaymentEntry(
					commercePaymentEntry.getClassPK());

			if (relatedCommercePaymentEntry == null) {
				return null;
			}

			return relatedCommercePaymentEntry.getExternalReferenceCode();
		}

		return null;
	}

	private Status _toPaymentStatusStatus(
		int paymentStatus, String commercePaymentEntryPaymentStatusLabel,
		String commercePaymentEntryPaymentStatusLabelI18n) {

		return new Status() {
			{
				setCode(() -> paymentStatus);
				setLabel(() -> commercePaymentEntryPaymentStatusLabel);
				setLabel_i18n(() -> commercePaymentEntryPaymentStatusLabelI18n);
			}
		};
	}

	@Reference
	private CommerceChannelLocalService _commerceChannelLocalService;

	@Reference
	private CommerceCurrencyLocalService _commerceCurrencyLocalService;

	@Reference
	private CommerceOrderLocalService _commerceOrderLocalService;

	@Reference
	private CommercePaymentEntryLocalService _commercePaymentEntryLocalService;

	@Reference
	private CommercePaymentEntryService _commercePaymentService;

	@Reference
	private CommercePriceFormatter _commercePriceFormatter;

	@Reference
	private Language _language;

	@Reference
	private Portal _portal;

	@Reference
	private UserLocalService _userLocalService;

}