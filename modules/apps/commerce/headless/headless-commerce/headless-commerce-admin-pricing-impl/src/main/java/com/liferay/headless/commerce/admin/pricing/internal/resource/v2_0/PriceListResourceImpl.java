/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.pricing.internal.resource.v2_0;

import com.liferay.account.service.AccountEntryService;
import com.liferay.account.service.AccountGroupService;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetCategoryService;
import com.liferay.asset.kernel.service.AssetVocabularyService;
import com.liferay.commerce.currency.exception.NoSuchCurrencyException;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.service.CommerceCurrencyService;
import com.liferay.commerce.discount.service.CommerceDiscountService;
import com.liferay.commerce.price.list.constants.CommercePriceListConstants;
import com.liferay.commerce.price.list.exception.NoSuchPriceListException;
import com.liferay.commerce.price.list.model.CommercePriceEntry;
import com.liferay.commerce.price.list.model.CommercePriceList;
import com.liferay.commerce.price.list.service.CommercePriceEntryService;
import com.liferay.commerce.price.list.service.CommercePriceListAccountRelService;
import com.liferay.commerce.price.list.service.CommercePriceListChannelRelService;
import com.liferay.commerce.price.list.service.CommercePriceListCommerceAccountGroupRelService;
import com.liferay.commerce.price.list.service.CommercePriceListDiscountRelService;
import com.liferay.commerce.price.list.service.CommercePriceListOrderTypeRelService;
import com.liferay.commerce.price.list.service.CommercePriceListService;
import com.liferay.commerce.price.list.service.CommerceTierPriceEntryService;
import com.liferay.commerce.pricing.constants.CommercePricingPortletKeys;
import com.liferay.commerce.pricing.model.CommercePriceModifier;
import com.liferay.commerce.pricing.service.CommercePriceModifierRelService;
import com.liferay.commerce.pricing.service.CommercePriceModifierService;
import com.liferay.commerce.pricing.service.CommercePricingClassService;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CPInstance;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.service.CPDefinitionService;
import com.liferay.commerce.product.service.CPInstanceService;
import com.liferay.commerce.product.service.CProductLocalService;
import com.liferay.commerce.product.service.CommerceCatalogService;
import com.liferay.commerce.product.service.CommerceChannelService;
import com.liferay.commerce.service.CommerceOrderTypeService;
import com.liferay.exportimport.constants.ExportImportConstants;
import com.liferay.exportimport.vulcan.batch.engine.ExportImportVulcanBatchEngineTaskItemDelegate;
import com.liferay.headless.commerce.admin.pricing.dto.v2_0.PriceEntry;
import com.liferay.headless.commerce.admin.pricing.dto.v2_0.PriceList;
import com.liferay.headless.commerce.admin.pricing.dto.v2_0.PriceListAccount;
import com.liferay.headless.commerce.admin.pricing.dto.v2_0.PriceListAccountGroup;
import com.liferay.headless.commerce.admin.pricing.dto.v2_0.PriceListChannel;
import com.liferay.headless.commerce.admin.pricing.dto.v2_0.PriceListDiscount;
import com.liferay.headless.commerce.admin.pricing.dto.v2_0.PriceListOrderType;
import com.liferay.headless.commerce.admin.pricing.dto.v2_0.PriceModifier;
import com.liferay.headless.commerce.admin.pricing.dto.v2_0.TierPrice;
import com.liferay.headless.commerce.admin.pricing.internal.odata.entity.v2_0.PriceListEntityModel;
import com.liferay.headless.commerce.admin.pricing.internal.util.CatalogUtil;
import com.liferay.headless.commerce.admin.pricing.internal.util.SkuUtil;
import com.liferay.headless.commerce.admin.pricing.internal.util.v2_0.PriceListAccountGroupUtil;
import com.liferay.headless.commerce.admin.pricing.internal.util.v2_0.PriceListAccountUtil;
import com.liferay.headless.commerce.admin.pricing.internal.util.v2_0.PriceListChannelUtil;
import com.liferay.headless.commerce.admin.pricing.internal.util.v2_0.PriceListDiscountUtil;
import com.liferay.headless.commerce.admin.pricing.internal.util.v2_0.PriceListOrderTypeUtil;
import com.liferay.headless.commerce.admin.pricing.internal.util.v2_0.PriceModifierUtil;
import com.liferay.headless.commerce.admin.pricing.internal.util.v2_0.TierPriceUtil;
import com.liferay.headless.commerce.admin.pricing.resource.v2_0.PriceListResource;
import com.liferay.headless.commerce.core.helper.ServiceContextHelper;
import com.liferay.headless.commerce.core.util.CommerceCurrencyUtil;
import com.liferay.headless.commerce.core.util.DateConfig;
import com.liferay.headless.commerce.core.util.ExpandoUtil;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.kernel.search.filter.Filter;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.odata.entity.EntityModel;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;
import com.liferay.portal.vulcan.dto.converter.DTOConverterRegistry;
import com.liferay.portal.vulcan.dto.converter.DefaultDTOConverterContext;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;
import com.liferay.portal.vulcan.util.SearchUtil;

import jakarta.ws.rs.core.MultivaluedMap;

import java.math.BigDecimal;

import java.util.List;
import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author Riccardo Alberti
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v2_0/price-list.properties",
	property = "export.import.vulcan.batch.engine.task.item.delegate=true",
	scope = ServiceScope.PROTOTYPE, service = PriceListResource.class
)
public class PriceListResourceImpl
	extends BasePriceListResourceImpl
	implements ExportImportVulcanBatchEngineTaskItemDelegate<PriceList> {

	@Override
	public void deletePriceList(Long id) throws Exception {
		_commercePriceListService.deleteCommercePriceList(id);
	}

	@Override
	public void deletePriceListByExternalReferenceCode(
			String externalReferenceCode)
		throws Exception {

		CommercePriceList commercePriceList =
			_commercePriceListService.
				fetchCommercePriceListByExternalReferenceCode(
					externalReferenceCode, contextCompany.getCompanyId());

		if (commercePriceList == null) {
			throw new NoSuchPriceListException(
				"Unable to find price list with external reference code " +
					externalReferenceCode);
		}

		_commercePriceListService.deleteCommercePriceList(
			commercePriceList.getCommercePriceListId());
	}

	@Override
	public EntityModel getEntityModel(MultivaluedMap multivaluedMap)
		throws Exception {

		return _entityModel;
	}

	@Override
	public ExportImportDescriptor<CommercePriceList>
		getExportImportDescriptor() {

		return new ExportImportDescriptor<>() {

			@Override
			public String getKey() {
				return PriceListResourceImpl.class.getName();
			}

			@Override
			public String getLabelLanguageKey() {
				return "price-lists";
			}

			@Override
			public Class<CommercePriceList> getModelClass() {
				return CommercePriceList.class;
			}

			@Override
			public List<String> getNestedFields() {
				return List.of(
					"creator", "priceEntries.tierPrices",
					"priceListAccountGroups", "priceListAccounts",
					"priceListChannels", "priceListDiscounts",
					"priceListOrderTypes",
					"priceModifiers.priceModifierProducts");
			}

			@Override
			public String getPortletId() {
				return CommercePricingPortletKeys.COMMERCE_PRICE_LIST;
			}

			@Override
			public Scope getScope() {
				return Scope.COMPANY;
			}

			@Override
			public String getSectionKey() {
				return ExportImportConstants.SECTION_KEY_PRICING;
			}

		};
	}

	@Override
	public PriceList getPriceList(Long id) throws Exception {
		return _toPriceList(GetterUtil.getLong(id));
	}

	@Override
	public PriceList getPriceListByExternalReferenceCode(
			String externalReferenceCode)
		throws Exception {

		CommercePriceList commercePriceList =
			_commercePriceListService.
				fetchCommercePriceListByExternalReferenceCode(
					externalReferenceCode, contextCompany.getCompanyId());

		if (commercePriceList == null) {
			throw new NoSuchPriceListException(
				"Unable to find price list with external reference code " +
					externalReferenceCode);
		}

		return _toPriceList(commercePriceList.getCommercePriceListId());
	}

	@Override
	public Page<PriceList> getPriceListsPage(
			String search, Filter filter, Pagination pagination, Sort[] sorts)
		throws Exception {

		return SearchUtil.search(
			null, booleanQuery -> booleanQuery.getPreBooleanFilter(), filter,
			CommercePriceList.class.getName(), search, pagination,
			queryConfig -> queryConfig.setSelectedFieldNames(
				Field.ENTRY_CLASS_PK),
			searchContext -> {
				searchContext.setAttribute(
					"status", WorkflowConstants.STATUS_ANY);
				searchContext.setCompanyId(contextCompany.getCompanyId());
			},
			sorts,
			document -> _toPriceList(
				GetterUtil.getLong(document.get(Field.ENTRY_CLASS_PK))));
	}

	@Override
	public PriceList patchPriceList(Long id, PriceList priceList)
		throws Exception {

		return _toPriceList(
			_updatePriceList(
				_commercePriceListService.getCommercePriceList(id), priceList));
	}

	@Override
	public PriceList patchPriceListByExternalReferenceCode(
			String externalReferenceCode, PriceList priceList)
		throws Exception {

		CommercePriceList commercePriceList =
			_commercePriceListService.
				fetchCommercePriceListByExternalReferenceCode(
					externalReferenceCode, contextCompany.getCompanyId());

		if (commercePriceList == null) {
			throw new NoSuchPriceListException(
				"Unable to find price list with external reference code " +
					externalReferenceCode);
		}

		return _toPriceList(_updatePriceList(commercePriceList, priceList));
	}

	@Override
	public PriceList postPriceList(PriceList priceList) throws Exception {
		CommercePriceList commercePriceList = _addOrUpdatePriceList(
			priceList.getExternalReferenceCode(), priceList);

		return _toPriceList(commercePriceList.getCommercePriceListId());
	}

	@Override
	public PriceList putPriceListByExternalReferenceCode(
			String externalReferenceCode, PriceList priceList)
		throws Exception {

		CommercePriceList commercePriceList = _addOrUpdatePriceList(
			externalReferenceCode, priceList);

		return _toPriceList(commercePriceList.getCommercePriceListId());
	}

	private CommercePriceList _addOrUpdatePriceList(
			String externalReferenceCode, PriceList priceList)
		throws Exception {

		ServiceContext serviceContext =
			_serviceContextHelper.getServiceContext();

		CommerceCatalog commerceCatalog = CatalogUtil.getCommerceCatalog(
			GetterUtil.getLong(priceList.getCatalogId()),
			priceList.getCatalogCurrencyCode(),
			priceList.getCatalogCurrencyExternalReferenceCode(),
			priceList.getCatalogExternalReferenceCode(),
			priceList.getCatalogName(), _commerceCatalogService,
			_commerceCurrencyService, serviceContext);

		CommerceCurrency commerceCurrency = _getCommerceCurrency(priceList);

		DateConfig displayDateConfig = DateConfig.toDisplayDateConfig(
			priceList.getDisplayDate(), serviceContext.getTimeZone());
		DateConfig expirationDateConfig = DateConfig.toExpirationDateConfig(
			priceList.getExpirationDate(), serviceContext.getTimeZone());

		long catalogBaseCommercePriceListId =
			_getCatalogBaseCommercePriceListId(
				commerceCatalog, externalReferenceCode, priceList);

		CommercePriceList commercePriceList =
			_commercePriceListService.addOrUpdateCommercePriceList(
				externalReferenceCode, commerceCatalog.getGroupId(),
				catalogBaseCommercePriceListId,
				_getParentCommercePriceListId(0, priceList),
				GetterUtil.get(priceList.getCatalogBasePriceList(), false),
				commerceCurrency.getCode(), displayDateConfig.getDay(),
				displayDateConfig.getHour(), displayDateConfig.getMinute(),
				displayDateConfig.getMonth(), displayDateConfig.getYear(),
				expirationDateConfig.getDay(), expirationDateConfig.getHour(),
				expirationDateConfig.getMinute(),
				expirationDateConfig.getMonth(), expirationDateConfig.getYear(),
				priceList.getName(),
				GetterUtil.get(priceList.getNetPrice(), true),
				GetterUtil.getBoolean(priceList.getNeverExpire(), true),
				GetterUtil.get(priceList.getPriority(), 0D),
				GetterUtil.get(
					priceList.getTypeAsString(),
					CommercePriceListConstants.TYPE_PRICE_LIST),
				serviceContext);

		if (catalogBaseCommercePriceListId > 0) {
			commercePriceList =
				_commercePriceListService.updateExternalReferenceCode(
					commercePriceList, externalReferenceCode,
					serviceContext.getCompanyId());
		}

		// Expando

		Map<String, ?> customFields = priceList.getCustomFields();

		if ((customFields != null) && !customFields.isEmpty()) {
			ExpandoUtil.updateExpando(
				serviceContext.getCompanyId(), CommercePriceList.class,
				commercePriceList.getPrimaryKey(), customFields);
		}

		// Update nested resources

		return _updateNestedResources(
			priceList, commercePriceList, serviceContext);
	}

	private Map<String, Map<String, String>> _getActions(
			CommercePriceList commercePriceList)
		throws Exception {

		return HashMapBuilder.<String, Map<String, String>>put(
			"delete",
			() -> {
				if (commercePriceList.isCatalogBasePriceList()) {
					return null;
				}

				return addAction(
					"DELETE", commercePriceList.getCommercePriceListId(),
					"deletePriceList",
					_commercePriceListModelResourcePermission);
			}
		).put(
			"get",
			addAction(
				"VIEW", commercePriceList.getCommercePriceListId(),
				"getPriceList", _commercePriceListModelResourcePermission)
		).put(
			"permissions",
			addAction(
				"PERMISSIONS", commercePriceList.getCommercePriceListId(),
				"patchPriceList", _commercePriceListModelResourcePermission)
		).put(
			"update",
			addAction(
				"UPDATE", commercePriceList.getCommercePriceListId(),
				"patchPriceList", _commercePriceListModelResourcePermission)
		).build();
	}

	private long _getCatalogBaseCommercePriceListId(
			CommerceCatalog commerceCatalog, String externalReferenceCode,
			PriceList priceList)
		throws Exception {

		if (!LazyReferencingThreadLocal.isEnabled() ||
			!GetterUtil.get(priceList.getCatalogBasePriceList(), false)) {

			return 0;
		}

		CommercePriceList commercePriceList =
			_commercePriceListService.
				fetchCommercePriceListByExternalReferenceCode(
					externalReferenceCode, commerceCatalog.getCompanyId());

		if (commercePriceList != null) {
			return 0;
		}

		commercePriceList =
			_commercePriceListService.fetchCatalogBaseCommercePriceListByType(
				commerceCatalog.getGroupId(),
				GetterUtil.get(
					priceList.getTypeAsString(),
					CommercePriceListConstants.TYPE_PRICE_LIST));

		if (commercePriceList == null) {
			return 0;
		}

		return commercePriceList.getCommercePriceListId();
	}

	private CommerceCurrency _getCommerceCurrency(PriceList priceList)
		throws Exception {

		String currencyExternalReferenceCode =
			priceList.getCurrencyExternalReferenceCode();

		CommerceCurrency commerceCurrency =
			CommerceCurrencyUtil.fetchCommerceCurrency(
				contextCompany.getCompanyId(), priceList.getCurrencyCode(),
				currencyExternalReferenceCode,
				GetterUtil.getLong(priceList.getCurrencyId()));

		if (commerceCurrency != null) {
			return commerceCurrency;
		}

		if (!LazyReferencingThreadLocal.isEnabled()) {
			return CommerceCurrencyUtil.getCommerceCurrency(
				contextCompany.getCompanyId(), priceList.getCurrencyCode(),
				currencyExternalReferenceCode,
				GetterUtil.getLong(priceList.getCurrencyId()));
		}

		if (Validator.isNull(currencyExternalReferenceCode)) {
			throw new NoSuchCurrencyException(
				"Unable to find currency with external reference code " +
					currencyExternalReferenceCode);
		}

		return _commerceCurrencyService.getOrAddEmptyCommerceCurrency(
			currencyExternalReferenceCode, priceList.getCurrencyCode());
	}

	private long _getParentCommercePriceListId(
			long defaultParentCommercePriceListId, PriceList priceList)
		throws Exception {

		String parentPriceListExternalReferenceCode =
			priceList.getParentPriceListExternalReferenceCode();

		if (Validator.isNull(parentPriceListExternalReferenceCode)) {
			return GetterUtil.get(
				priceList.getParentPriceListId(),
				defaultParentCommercePriceListId);
		}

		CommercePriceList commercePriceList =
			_commercePriceListService.
				fetchCommercePriceListByExternalReferenceCode(
					parentPriceListExternalReferenceCode,
					contextCompany.getCompanyId());

		if (commercePriceList == null) {
			throw new NoSuchPriceListException();
		}

		return commercePriceList.getCommercePriceListId();
	}

	private double _getPriceModifierPriority(
		PriceList priceList, PriceModifier priceModifier) {

		if (LazyReferencingThreadLocal.isEnabled() &&
			(priceModifier.getPriority() != null)) {

			return priceModifier.getPriority();
		}

		return GetterUtil.get(priceList.getPriority(), 0D);
	}

	private PriceList _toPriceList(CommercePriceList commercePriceList)
		throws Exception {

		return _toPriceList(commercePriceList.getCommercePriceListId());
	}

	private PriceList _toPriceList(Long commercePriceListId) throws Exception {
		CommercePriceList commercePriceList =
			_commercePriceListService.getCommercePriceList(commercePriceListId);

		return _priceListDTOConverter.toDTO(
			new DefaultDTOConverterContext(
				contextAcceptLanguage.isAcceptAllLanguages(),
				_getActions(commercePriceList), _dtoConverterRegistry,
				commercePriceListId, contextAcceptLanguage.getPreferredLocale(),
				contextUriInfo, contextUser));
	}

	private CommercePriceList _updateNestedResources(
			PriceList priceList, CommercePriceList commercePriceList,
			ServiceContext serviceContext)
		throws Exception {

		// Price list account groups

		PriceListAccountGroup[] priceListAccountGroups =
			priceList.getPriceListAccountGroups();

		if (priceListAccountGroups != null) {
			for (PriceListAccountGroup priceListAccountGroup :
					priceListAccountGroups) {

				PriceListAccountGroupUtil.addCommercePriceListAccountGroupRel(
					_accountGroupService,
					_commercePriceListCommerceAccountGroupRelService,
					priceListAccountGroup, commercePriceList,
					_serviceContextHelper);
			}
		}

		// Price list accounts

		PriceListAccount[] priceListAccounts = priceList.getPriceListAccounts();

		if (priceListAccounts != null) {
			for (PriceListAccount priceListAccount : priceListAccounts) {
				PriceListAccountUtil.addCommercePriceListAccountRel(
					_accountEntryService, _commercePriceListAccountRelService,
					priceListAccount, commercePriceList, _serviceContextHelper);
			}
		}

		// Price list channels

		PriceListChannel[] priceListChannels = priceList.getPriceListChannels();

		if (priceListChannels != null) {
			for (PriceListChannel priceListChannel : priceListChannels) {
				PriceListChannelUtil.addCommercePriceListChannelRel(
					_commerceChannelService,
					_commercePriceListChannelRelService, priceListChannel,
					commercePriceList, _serviceContextHelper);
			}
		}

		// Price list discounts

		PriceListDiscount[] priceListDiscounts =
			priceList.getPriceListDiscounts();

		if (priceListDiscounts != null) {
			for (PriceListDiscount priceListDiscount : priceListDiscounts) {
				PriceListDiscountUtil.addCommercePriceListDiscountRel(
					_commerceDiscountService,
					_commercePriceListDiscountRelService, priceListDiscount,
					commercePriceList, _serviceContextHelper);
			}
		}

		// Price list order types

		PriceListOrderType[] priceListOrderTypes =
			priceList.getPriceListOrderTypes();

		if (priceListOrderTypes != null) {
			for (PriceListOrderType priceListOrderType : priceListOrderTypes) {
				PriceListOrderTypeUtil.addCommercePriceListOrderTypeRel(
					_commerceOrderTypeService,
					_commercePriceListOrderTypeRelService, priceListOrderType,
					commercePriceList, _serviceContextHelper);
			}
		}

		// Price modifiers

		PriceModifier[] priceModifiers = priceList.getPriceModifiers();

		if (priceModifiers != null) {
			for (PriceModifier priceModifier : priceModifiers) {
				DateConfig displayDateConfig = DateConfig.toDisplayDateConfig(
					priceModifier.getDisplayDate(),
					serviceContext.getTimeZone());
				DateConfig expirationDateConfig =
					DateConfig.toExpirationDateConfig(
						priceModifier.getExpirationDate(),
						serviceContext.getTimeZone());

				long priceModifierId = 0;

				if (Validator.isNull(
						priceModifier.getExternalReferenceCode())) {

					priceModifierId = GetterUtil.getLong(priceModifier.getId());
				}

				CommercePriceModifier commercePriceModifier =
					_commercePriceModifierService.
						addOrUpdateCommercePriceModifier(
							priceModifier.getExternalReferenceCode(),
							priceModifierId, commercePriceList.getGroupId(),
							commercePriceList.getCommercePriceListId(),
							priceModifier.getTitle(), priceModifier.getTarget(),
							priceModifier.getModifierAmount(),
							priceModifier.getModifierType(),
							_getPriceModifierPriority(priceList, priceModifier),
							GetterUtil.getBoolean(
								priceModifier.getActive(), true),
							displayDateConfig.getMonth(),
							displayDateConfig.getDay(),
							displayDateConfig.getYear(),
							displayDateConfig.getHour(),
							displayDateConfig.getMinute(),
							expirationDateConfig.getMonth(),
							expirationDateConfig.getDay(),
							expirationDateConfig.getYear(),
							expirationDateConfig.getHour(),
							expirationDateConfig.getMinute(),
							GetterUtil.getBoolean(
								priceModifier.getNeverExpire(), true),
							serviceContext);

				PriceModifierUtil.addOrUpdateCommercePriceModifierRels(
					_assetCategoryLocalService, _assetCategoryService,
					_assetVocabularyService, _cProductLocalService,
					_commerceCatalogService, _commerceCurrencyService,
					commercePriceModifier, _commercePriceModifierRelService,
					_commercePricingClassService, _cpDefinitionService,
					contextCompany.getGroupId(), priceModifier,
					_serviceContextHelper);
			}
		}

		// Price entries

		PriceEntry[] priceEntries = priceList.getPriceEntries();

		if (priceEntries != null) {
			for (PriceEntry priceEntry : priceEntries) {
				DateConfig displayDateConfig = DateConfig.toDisplayDateConfig(
					priceEntry.getDisplayDate(), serviceContext.getTimeZone());
				DateConfig expirationDateConfig =
					DateConfig.toExpirationDateConfig(
						priceEntry.getExpirationDate(),
						serviceContext.getTimeZone());

				long cProductId = 0;
				String cpInstanceUuid = null;

				CPInstance cpInstance = SkuUtil.fetchCPInstance(
					_cpDefinitionService, _cpInstanceService,
					commercePriceList.getGroupId(),
					priceEntry.getProductExternalReferenceCode(), null,
					priceEntry.getProductType(), serviceContext,
					priceEntry.getSkuExternalReferenceCode(),
					GetterUtil.getLong(priceEntry.getSkuId()));

				if (cpInstance != null) {
					CPDefinition cpDefinition = cpInstance.getCPDefinition();

					cProductId = cpDefinition.getCProductId();

					cpInstanceUuid = cpInstance.getCPInstanceUuid();
				}

				long priceEntryId = 0;

				if (Validator.isNull(priceEntry.getExternalReferenceCode())) {
					priceEntryId = GetterUtil.getLong(
						priceEntry.getPriceEntryId());
				}

				CommercePriceEntry commercePriceEntry =
					_commercePriceEntryService.addOrUpdateCommercePriceEntry(
						priceEntry.getExternalReferenceCode(), priceEntryId,
						cProductId, cpInstanceUuid,
						commercePriceList.getCommercePriceListId(),
						GetterUtil.getBoolean(
							priceEntry.getDiscountDiscovery(), true),
						priceEntry.getDiscountLevel1(),
						priceEntry.getDiscountLevel2(),
						priceEntry.getDiscountLevel3(),
						priceEntry.getDiscountLevel4(),
						displayDateConfig.getMonth(),
						displayDateConfig.getDay(), displayDateConfig.getYear(),
						displayDateConfig.getHour(),
						displayDateConfig.getMinute(),
						expirationDateConfig.getMonth(),
						expirationDateConfig.getDay(),
						expirationDateConfig.getYear(),
						expirationDateConfig.getHour(),
						expirationDateConfig.getMinute(),
						GetterUtil.getBoolean(
							priceEntry.getNeverExpire(), true),
						BigDecimal.valueOf(priceEntry.getPrice()),
						GetterUtil.getBoolean(
							priceEntry.getPriceOnApplication()),
						priceEntry.getSkuExternalReferenceCode(),
						priceEntry.getUnitOfMeasureKey(), serviceContext);

				TierPrice[] tierPrices = priceEntry.getTierPrices();

				if (tierPrices == null) {
					continue;
				}

				for (TierPrice tierPrice : tierPrices) {
					TierPriceUtil.addOrUpdateCommerceTierPriceEntry(
						_commerceTierPriceEntryService, tierPrice,
						commercePriceEntry, _serviceContextHelper);
				}
			}
		}

		return commercePriceList;
	}

	private CommercePriceList _updatePriceList(
			CommercePriceList commercePriceList, PriceList priceList)
		throws Exception {

		CommerceCurrency commerceCurrency =
			commercePriceList.getCommerceCurrency();

		try {
			commerceCurrency = CommerceCurrencyUtil.getCommerceCurrency(
				contextCompany.getCompanyId(), priceList.getCurrencyCode(),
				priceList.getCurrencyExternalReferenceCode(),
				GetterUtil.getLong(priceList.getCurrencyId()));
		}
		catch (NoSuchCurrencyException noSuchCurrencyException) {
			if (_log.isDebugEnabled()) {
				_log.debug(noSuchCurrencyException);
			}
		}

		ServiceContext serviceContext = _serviceContextHelper.getServiceContext(
			commercePriceList.getGroupId());

		DateConfig displayDateConfig = DateConfig.toDisplayDateConfig(
			priceList.getDisplayDate(), serviceContext.getTimeZone());
		DateConfig expirationDateConfig = DateConfig.toExpirationDateConfig(
			priceList.getExpirationDate(), serviceContext.getTimeZone());

		commercePriceList = _commercePriceListService.updateCommercePriceList(
			commercePriceList.getCommercePriceListId(),
			_getParentCommercePriceListId(
				commercePriceList.getParentCommercePriceListId(), priceList),
			commercePriceList.isCatalogBasePriceList(),
			commerceCurrency.getCode(), displayDateConfig.getDay(),
			displayDateConfig.getHour(), displayDateConfig.getMinute(),
			displayDateConfig.getMonth(), displayDateConfig.getYear(),
			expirationDateConfig.getDay(), expirationDateConfig.getHour(),
			expirationDateConfig.getMinute(), expirationDateConfig.getMonth(),
			expirationDateConfig.getYear(),
			GetterUtil.get(priceList.getName(), commercePriceList.getName()),
			GetterUtil.get(
				priceList.getNetPrice(), commercePriceList.isNetPrice()),
			GetterUtil.getBoolean(priceList.getNeverExpire(), true),
			GetterUtil.get(
				priceList.getPriority(), commercePriceList.getPriority()),
			commercePriceList.getType(), serviceContext);

		// Expando

		Map<String, ?> customFields = priceList.getCustomFields();

		if ((customFields != null) && !customFields.isEmpty()) {
			ExpandoUtil.updateExpando(
				serviceContext.getCompanyId(), CommercePriceList.class,
				commercePriceList.getPrimaryKey(), customFields);
		}

		// Update nested resources

		return _updateNestedResources(
			priceList, commercePriceList, serviceContext);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		PriceListResourceImpl.class);

	private static final EntityModel _entityModel = new PriceListEntityModel();

	@Reference
	private AccountEntryService _accountEntryService;

	@Reference
	private AccountGroupService _accountGroupService;

	@Reference
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Reference
	private AssetCategoryService _assetCategoryService;

	@Reference
	private AssetVocabularyService _assetVocabularyService;

	@Reference
	private CProductLocalService _cProductLocalService;

	@Reference
	private CommerceCatalogService _commerceCatalogService;

	@Reference
	private CommerceChannelService _commerceChannelService;

	@Reference
	private CommerceCurrencyService _commerceCurrencyService;

	@Reference
	private CommerceDiscountService _commerceDiscountService;

	@Reference
	private CommerceOrderTypeService _commerceOrderTypeService;

	@Reference
	private CommercePriceEntryService _commercePriceEntryService;

	@Reference
	private CommercePriceListAccountRelService
		_commercePriceListAccountRelService;

	@Reference
	private CommercePriceListChannelRelService
		_commercePriceListChannelRelService;

	@Reference
	private CommercePriceListCommerceAccountGroupRelService
		_commercePriceListCommerceAccountGroupRelService;

	@Reference
	private CommercePriceListDiscountRelService
		_commercePriceListDiscountRelService;

	@Reference(
		target = "(model.class.name=com.liferay.commerce.price.list.model.CommercePriceList)"
	)
	private ModelResourcePermission<CommercePriceList>
		_commercePriceListModelResourcePermission;

	@Reference
	private CommercePriceListOrderTypeRelService
		_commercePriceListOrderTypeRelService;

	@Reference
	private CommercePriceListService _commercePriceListService;

	@Reference
	private CommercePriceModifierRelService _commercePriceModifierRelService;

	@Reference
	private CommercePriceModifierService _commercePriceModifierService;

	@Reference
	private CommercePricingClassService _commercePricingClassService;

	@Reference
	private CommerceTierPriceEntryService _commerceTierPriceEntryService;

	@Reference
	private CPDefinitionService _cpDefinitionService;

	@Reference
	private CPInstanceService _cpInstanceService;

	@Reference
	private DTOConverterRegistry _dtoConverterRegistry;

	@Reference(
		target = "(component.name=com.liferay.headless.commerce.admin.pricing.internal.dto.v2_0.converter.PriceListDTOConverter)"
	)
	private DTOConverter<CommercePriceList, PriceList> _priceListDTOConverter;

	@Reference
	private ServiceContextHelper _serviceContextHelper;

}