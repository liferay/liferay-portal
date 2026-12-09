/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.channel.internal.resource.v1_0;

import com.liferay.commerce.exception.NoSuchShippingMethodException;
import com.liferay.commerce.model.CommerceShippingEngine;
import com.liferay.commerce.model.CommerceShippingMethod;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.service.CommerceChannelLocalService;
import com.liferay.commerce.product.service.CommerceChannelService;
import com.liferay.commerce.service.CommerceShippingMethodService;
import com.liferay.commerce.shipping.engine.fixed.service.CommerceShippingFixedOptionService;
import com.liferay.commerce.shipping.engine.fixed.util.comparator.CommerceShippingFixedOptionPriorityComparator;
import com.liferay.commerce.util.CommerceShippingEngineRegistry;
import com.liferay.commerce.util.comparator.CommerceShippingMethodPriorityComparator;
import com.liferay.headless.commerce.admin.channel.dto.v1_0.ShippingMethod;
import com.liferay.headless.commerce.admin.channel.dto.v1_0.ShippingOption;
import com.liferay.headless.commerce.admin.channel.resource.v1_0.ShippingMethodResource;
import com.liferay.headless.commerce.core.util.LanguageUtils;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;
import com.liferay.portal.vulcan.util.ActionUtil;

import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author Andrea Sbarra
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v1_0/shipping-method.properties",
	scope = ServiceScope.PROTOTYPE, service = ShippingMethodResource.class
)
public class ShippingMethodResourceImpl extends BaseShippingMethodResourceImpl {

	@Override
	public Page<ShippingMethod>
			getChannelByExternalReferenceCodeShippingMethodsPage(
				String externalReferenceCode, Pagination pagination)
		throws Exception {

		CommerceChannel commerceChannel =
			_commerceChannelLocalService.
				getCommerceChannelByExternalReferenceCode(
					externalReferenceCode, contextCompany.getCompanyId());

		return getChannelShippingMethodsPage(
			commerceChannel.getCommerceChannelId(), pagination);
	}

	@Override
	public Page<ShippingMethod> getChannelShippingMethodsPage(
			Long channelId, Pagination pagination)
		throws Exception {

		CommerceChannel commerceChannel =
			_commerceChannelService.getCommerceChannel(channelId);

		return Page.of(
			HashMapBuilder.put(
				"createBatch",
				ActionUtil.addAction(
					ActionKeys.UPDATE, getClass(), channelId,
					"postChannelShippingMethodBatch", contextScopeChecker,
					contextUser.getUserId(), CommerceChannel.class.getName(),
					commerceChannel.getGroupId(),
					HashMapBuilder.put(
						"channelId", String.valueOf(channelId)
					).build(),
					contextUriInfo)
			).build(),
			transform(
				_commerceShippingMethodService.getCommerceShippingMethods(
					commerceChannel.getGroupId(), pagination.getStartPosition(),
					pagination.getEndPosition(),
					CommerceShippingMethodPriorityComparator.getInstance(
						false)),
				this::_toShippingMethod),
			pagination,
			_commerceShippingMethodService.getCommerceShippingMethodsCount(
				commerceChannel.getGroupId()));
	}

	@Override
	public ShippingMethod getShippingMethodByExternalReferenceCode(
			String externalReferenceCode)
		throws Exception {

		return _toShippingMethod(
			_getCommerceShippingMethod(externalReferenceCode));
	}

	@Override
	public ShippingMethod patchShippingMethodByExternalReferenceCode(
			String externalReferenceCode, ShippingMethod shippingMethod)
		throws Exception {

		return _toShippingMethod(
			_updateCommerceShippingMethod(
				_getCommerceShippingMethod(externalReferenceCode),
				shippingMethod));
	}

	@Override
	public ShippingMethod postChannelByExternalReferenceCodeShippingMethod(
			String externalReferenceCode, ShippingMethod shippingMethod)
		throws Exception {

		CommerceChannel commerceChannel =
			_commerceChannelLocalService.
				getCommerceChannelByExternalReferenceCode(
					externalReferenceCode, contextCompany.getCompanyId());

		return postChannelShippingMethod(
			commerceChannel.getCommerceChannelId(), shippingMethod);
	}

	@Override
	public ShippingMethod postChannelShippingMethod(
			Long channelId, ShippingMethod shippingMethod)
		throws Exception {

		CommerceChannel commerceChannel =
			_commerceChannelService.getCommerceChannel(channelId);

		CommerceShippingMethod commerceShippingMethod = null;

		if (Validator.isNotNull(shippingMethod.getExternalReferenceCode())) {
			commerceShippingMethod =
				_commerceShippingMethodService.
					fetchCommerceShippingMethodByExternalReferenceCode(
						shippingMethod.getExternalReferenceCode(),
						contextCompany.getCompanyId());
		}

		if ((commerceShippingMethod != null) &&
			(commerceShippingMethod.getGroupId() ==
				commerceChannel.getGroupId())) {

			return _toShippingMethod(
				_updateCommerceShippingMethod(
					commerceShippingMethod, shippingMethod));
		}

		return _toShippingMethod(
			_commerceShippingMethodService.addCommerceShippingMethod(
				shippingMethod.getExternalReferenceCode(),
				commerceChannel.getGroupId(),
				LanguageUtils.getLocalizedMap(shippingMethod.getName()),
				LanguageUtils.getLocalizedMap(shippingMethod.getDescription()),
				GetterUtil.getBoolean(shippingMethod.getActive()),
				shippingMethod.getEngineKey(), null,
				GetterUtil.getDouble(shippingMethod.getPriority()),
				shippingMethod.getTrackingURL()));
	}

	private CommerceShippingMethod _getCommerceShippingMethod(
			String externalReferenceCode)
		throws Exception {

		CommerceShippingMethod commerceShippingMethod =
			_commerceShippingMethodService.
				fetchCommerceShippingMethodByExternalReferenceCode(
					externalReferenceCode, contextCompany.getCompanyId());

		if (commerceShippingMethod == null) {
			throw new NoSuchShippingMethodException();
		}

		return commerceShippingMethod;
	}

	private ShippingOption[] _getShippingOptions(long shippingMethodId)
		throws PortalException {

		return transformToArray(
			_commerceShippingFixedOptionService.getCommerceShippingFixedOptions(
				shippingMethodId, QueryUtil.ALL_POS, QueryUtil.ALL_POS,
				CommerceShippingFixedOptionPriorityComparator.getInstance(
					false)),
			commerceShippingFixedOption -> new ShippingOption() {
				{
					setDescription(
						() -> LanguageUtils.getLanguageIdMap(
							commerceShippingFixedOption.getDescriptionMap()));
					setId(
						() ->
							commerceShippingFixedOption.
								getCommerceShippingFixedOptionId());
					setName(
						() -> LanguageUtils.getLanguageIdMap(
							commerceShippingFixedOption.getNameMap()));
					setPriority(commerceShippingFixedOption::getPriority);
				}
			},
			ShippingOption.class);
	}

	private ShippingMethod _toShippingMethod(
			CommerceShippingMethod commerceShippingMethod)
		throws PortalException {

		Map<String, CommerceShippingEngine> commerceShippingEngines =
			_commerceShippingEngineRegistry.getCommerceShippingEngines();

		return new ShippingMethod() {
			{
				setActive(commerceShippingMethod::isActive);
				setDescription(
					() -> {
						if (Validator.isNotNull(
								commerceShippingMethod.getDescriptionMap())) {

							return LanguageUtils.getLanguageIdMap(
								commerceShippingMethod.getDescriptionMap());
						}

						CommerceShippingEngine commerceShippingEngine =
							commerceShippingEngines.get(
								commerceShippingMethod.getEngineKey());

						return HashMapBuilder.put(
							contextAcceptLanguage.getPreferredLanguageId(),
							commerceShippingEngine.getDescription(
								contextAcceptLanguage.getPreferredLocale())
						).build();
					});
				setEngineKey(commerceShippingMethod::getEngineKey);
				setExternalReferenceCode(
					commerceShippingMethod::getExternalReferenceCode);
				setId(commerceShippingMethod::getCommerceShippingMethodId);
				setName(
					() -> {
						if (Validator.isNotNull(
								commerceShippingMethod.getNameMap())) {

							return LanguageUtils.getLanguageIdMap(
								commerceShippingMethod.getNameMap());
						}

						CommerceShippingEngine commerceShippingEngine =
							commerceShippingEngines.get(
								commerceShippingMethod.getEngineKey());

						return HashMapBuilder.put(
							contextAcceptLanguage.getPreferredLanguageId(),
							commerceShippingEngine.getName(
								contextAcceptLanguage.getPreferredLocale())
						).build();
					});
				setPriority(commerceShippingMethod::getPriority);
				setShippingOptions(
					() -> _getShippingOptions(
						commerceShippingMethod.getCommerceShippingMethodId()));
				setTrackingURL(commerceShippingMethod::getTrackingURL);
			}
		};
	}

	private CommerceShippingMethod _updateCommerceShippingMethod(
			CommerceShippingMethod commerceShippingMethod,
			ShippingMethod shippingMethod)
		throws Exception {

		Map<String, String> nameMap = shippingMethod.getName();

		if (nameMap == null) {
			nameMap = LanguageUtils.getLanguageIdMap(
				commerceShippingMethod.getNameMap());
		}

		Map<String, String> descriptionMap = shippingMethod.getDescription();

		if (descriptionMap == null) {
			descriptionMap = LanguageUtils.getLanguageIdMap(
				commerceShippingMethod.getDescriptionMap());
		}

		return _commerceShippingMethodService.updateCommerceShippingMethod(
			commerceShippingMethod.getCommerceShippingMethodId(),
			LanguageUtils.getLocalizedMap(nameMap),
			LanguageUtils.getLocalizedMap(descriptionMap),
			GetterUtil.getBoolean(
				shippingMethod.getActive(), commerceShippingMethod.isActive()),
			null,
			GetterUtil.getDouble(
				shippingMethod.getPriority(),
				commerceShippingMethod.getPriority()),
			GetterUtil.getString(
				shippingMethod.getTrackingURL(),
				commerceShippingMethod.getTrackingURL()));
	}

	@Reference
	private CommerceChannelLocalService _commerceChannelLocalService;

	@Reference
	private CommerceChannelService _commerceChannelService;

	@Reference
	private CommerceShippingEngineRegistry _commerceShippingEngineRegistry;

	@Reference
	private CommerceShippingFixedOptionService
		_commerceShippingFixedOptionService;

	@Reference
	private CommerceShippingMethodService _commerceShippingMethodService;

}