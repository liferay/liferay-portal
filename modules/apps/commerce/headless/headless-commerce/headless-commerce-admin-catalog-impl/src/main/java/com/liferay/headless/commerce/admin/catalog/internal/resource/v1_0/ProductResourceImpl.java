/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.catalog.internal.resource.v1_0;

import com.liferay.account.model.AccountGroup;
import com.liferay.account.service.AccountGroupRelLocalService;
import com.liferay.account.service.AccountGroupRelService;
import com.liferay.account.service.AccountGroupService;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetTag;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetCategoryService;
import com.liferay.asset.kernel.service.AssetTagService;
import com.liferay.asset.kernel.service.AssetVocabularyService;
import com.liferay.commerce.currency.exception.NoSuchCurrencyException;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.service.CommerceCurrencyService;
import com.liferay.commerce.price.list.service.CommercePriceEntryLocalService;
import com.liferay.commerce.price.list.service.CommercePriceEntryService;
import com.liferay.commerce.price.list.service.CommercePriceListLocalService;
import com.liferay.commerce.pricing.model.CommercePricingClass;
import com.liferay.commerce.pricing.model.CommercePricingClassCPDefinitionRel;
import com.liferay.commerce.pricing.service.CommercePricingClassCPDefinitionRelLocalService;
import com.liferay.commerce.pricing.service.CommercePricingClassCPDefinitionRelService;
import com.liferay.commerce.pricing.service.CommercePricingClassService;
import com.liferay.commerce.product.constants.CPAttachmentFileEntryConstants;
import com.liferay.commerce.product.constants.CPPortletKeys;
import com.liferay.commerce.product.exception.CPDefinitionGroupIdException;
import com.liferay.commerce.product.exception.CPDefinitionProductTypeNameException;
import com.liferay.commerce.product.exception.NoSuchCPDefinitionException;
import com.liferay.commerce.product.exception.NoSuchCatalogException;
import com.liferay.commerce.product.model.CPAttachmentFileEntry;
import com.liferay.commerce.product.model.CPConfigurationEntry;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CPDefinitionOptionRel;
import com.liferay.commerce.product.model.CPInstance;
import com.liferay.commerce.product.model.CProduct;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.service.CPAttachmentFileEntryService;
import com.liferay.commerce.product.service.CPConfigurationEntryService;
import com.liferay.commerce.product.service.CPDefinitionLinkService;
import com.liferay.commerce.product.service.CPDefinitionOptionRelService;
import com.liferay.commerce.product.service.CPDefinitionOptionValueRelService;
import com.liferay.commerce.product.service.CPDefinitionService;
import com.liferay.commerce.product.service.CPDefinitionSpecificationOptionValueService;
import com.liferay.commerce.product.service.CPInstanceService;
import com.liferay.commerce.product.service.CPInstanceUnitOfMeasureService;
import com.liferay.commerce.product.service.CPOptionCategoryService;
import com.liferay.commerce.product.service.CPOptionService;
import com.liferay.commerce.product.service.CPSpecificationOptionService;
import com.liferay.commerce.product.service.CPTaxCategoryService;
import com.liferay.commerce.product.service.CProductLocalService;
import com.liferay.commerce.product.service.CommerceCatalogLocalService;
import com.liferay.commerce.product.service.CommerceCatalogService;
import com.liferay.commerce.product.service.CommerceChannelRelService;
import com.liferay.commerce.product.service.CommerceChannelService;
import com.liferay.commerce.product.type.CPType;
import com.liferay.commerce.product.type.CPTypeRegistry;
import com.liferay.commerce.product.type.grouped.constants.GroupedCPTypeConstants;
import com.liferay.commerce.product.type.grouped.service.CPDefinitionGroupedEntryService;
import com.liferay.commerce.product.type.virtual.constants.VirtualCPTypeConstants;
import com.liferay.commerce.product.type.virtual.service.CPDVirtualSettingFileEntryService;
import com.liferay.commerce.product.type.virtual.service.CPDefinitionVirtualSettingService;
import com.liferay.commerce.service.CPDAvailabilityEstimateService;
import com.liferay.commerce.service.CPDefinitionInventoryService;
import com.liferay.commerce.service.CommerceAvailabilityEstimateService;
import com.liferay.commerce.shop.by.diagram.constants.CSDiagramCPTypeConstants;
import com.liferay.commerce.shop.by.diagram.service.CSDiagramEntryService;
import com.liferay.commerce.shop.by.diagram.service.CSDiagramPinService;
import com.liferay.commerce.shop.by.diagram.service.CSDiagramSettingService;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLAppService;
import com.liferay.expando.kernel.service.ExpandoColumnLocalService;
import com.liferay.expando.kernel.service.ExpandoTableLocalService;
import com.liferay.exportimport.constants.ExportImportConstants;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.exportimport.vulcan.batch.engine.ExportImportVulcanBatchEngineTaskItemDelegate;
import com.liferay.friendly.url.model.FriendlyURLEntry;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.Attachment;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.Category;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.Diagram;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.GroupedProduct;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.MappedProduct;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.Pin;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.Product;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.ProductAccountGroup;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.ProductChannel;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.ProductConfiguration;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.ProductOption;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.ProductOptionValue;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.ProductProductGroup;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.ProductShippingConfiguration;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.ProductSpecification;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.ProductSubscriptionConfiguration;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.ProductTaxConfiguration;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.ProductVirtualSettings;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.RelatedProduct;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.Sku;
import com.liferay.headless.commerce.admin.catalog.dto.v1_0.SkuUnitOfMeasure;
import com.liferay.headless.commerce.admin.catalog.internal.odata.entity.v1_0.ProductEntityModel;
import com.liferay.headless.commerce.admin.catalog.internal.util.DateConfigUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.AttachmentUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.DiagramUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.GroupedProductUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.MappedProductUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.PinUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.ProductConfigurationUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.ProductOptionUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.ProductOptionValueUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.ProductShippingConfigurationUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.ProductSpecificationUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.ProductSubscriptionConfigurationUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.ProductTaxConfigurationUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.ProductUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.ProductVirtualSettingsUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.RelatedProductUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.SkuUnitOfMeasureUtil;
import com.liferay.headless.commerce.admin.catalog.internal.util.v1_0.SkuUtil;
import com.liferay.headless.commerce.admin.catalog.resource.v1_0.ProductResource;
import com.liferay.headless.commerce.core.helper.ServiceContextHelper;
import com.liferay.headless.commerce.core.util.AssetCategoryUtil;
import com.liferay.headless.commerce.core.util.CommerceCurrencyUtil;
import com.liferay.headless.commerce.core.util.DateConfig;
import com.liferay.headless.commerce.core.util.ExpandoUtil;
import com.liferay.headless.commerce.core.util.LanguageUtils;
import com.liferay.headless.common.spi.odata.entity.EntityFieldsUtil;
import com.liferay.journal.service.JournalArticleService;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.change.tracking.CTAware;
import com.liferay.portal.kernel.exception.NoSuchModelException;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.search.Document;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.kernel.search.filter.Filter;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.GroupService;
import com.liferay.portal.kernel.service.RepositoryLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.BigDecimalUtil;
import com.liferay.portal.kernel.util.DateFormatFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowHandlerRegistryUtil;
import com.liferay.portal.odata.entity.EntityModel;
import com.liferay.portal.vulcan.custom.field.CustomField;
import com.liferay.portal.vulcan.custom.field.CustomFieldsUtil;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;
import com.liferay.portal.vulcan.dto.converter.DTOConverterRegistry;
import com.liferay.portal.vulcan.dto.converter.DefaultDTOConverterContext;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;
import com.liferay.portal.vulcan.util.SearchUtil;
import com.liferay.upload.UniqueFileNameProvider;

import jakarta.ws.rs.NotSupportedException;
import jakarta.ws.rs.core.MultivaluedMap;

import java.io.Serializable;

import java.math.BigDecimal;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author Zoltán Takács
 * @author Alessio Antonio Rendina
 * @author Igor Beslic
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v1_0/product.properties",
	property = "export.import.vulcan.batch.engine.task.item.delegate=true",
	scope = ServiceScope.PROTOTYPE, service = ProductResource.class
)
@CTAware
public class ProductResourceImpl
	extends BaseProductResourceImpl
	implements ExportImportVulcanBatchEngineTaskItemDelegate<Product> {

	@Override
	public void create(
			Collection<Product> products, Map<String, Serializable> parameters)
		throws Exception {

		UnsafeFunction<Product, Product, Exception> unsafeFunction = null;

		String createStrategy = (String)parameters.getOrDefault(
			"createStrategy", "INSERT");

		if (StringUtil.equalsIgnoreCase(createStrategy, "INSERT")) {
			unsafeFunction = product -> postProduct(product);
		}

		if (StringUtil.equalsIgnoreCase(createStrategy, "UPSERT")) {
			String updateStrategy = (String)parameters.getOrDefault(
				"updateStrategy", "UPDATE");

			if (StringUtil.equalsIgnoreCase(updateStrategy, "PARTIAL_UPDATE")) {
				unsafeFunction = product -> {
					try {
						Product getProduct = getProductByExternalReferenceCode(
							product.getExternalReferenceCode());

						return patchProduct(getProduct.getProductId(), product);
					}
					catch (NoSuchModelException noSuchModelException) {
						if (_log.isDebugEnabled()) {
							_log.debug(noSuchModelException);
						}

						return postProduct(product);
					}
				};
			}

			if (StringUtil.equalsIgnoreCase(updateStrategy, "UPDATE")) {
				unsafeFunction = product -> putProductByExternalReferenceCode(
					product.getExternalReferenceCode(), product);
			}
		}

		if (unsafeFunction == null) {
			throw new NotSupportedException(
				"Create strategy \"" + createStrategy +
					"\" is not supported for Product");
		}

		if (contextBatchUnsafeBiConsumer != null) {
			contextBatchUnsafeBiConsumer.accept(products, unsafeFunction);
		}
		else if (contextBatchUnsafeConsumer != null) {
			contextBatchUnsafeConsumer.accept(products, unsafeFunction::apply);
		}
		else {
			for (Product product : products) {
				unsafeFunction.apply(product);
			}
		}
	}

	@Override
	public void delete(
			Collection<Product> products, Map<String, Serializable> parameters)
		throws Exception {

		UnsafeFunction<Product, Product, Exception> unsafeFunction =
			product -> {
				if (product.getProductId() != null) {
					try {
						deleteProduct(product.getProductId());

						return product;
					}
					catch (Exception exception) {
						if (_log.isDebugEnabled()) {
							_log.debug(exception);
						}

						if (product.getExternalReferenceCode() != null) {
							deleteProductByExternalReferenceCode(
								product.getExternalReferenceCode());

							return product;
						}

						throw exception;
					}
				}
				else if (product.getExternalReferenceCode() != null) {
					deleteProductByExternalReferenceCode(
						product.getExternalReferenceCode());

					return product;
				}

				throw new UnsupportedOperationException(
					"Unable to delete by external reference code or ID");
			};

		if (contextBatchUnsafeBiConsumer != null) {
			contextBatchUnsafeBiConsumer.accept(products, unsafeFunction);
		}
		else if (contextBatchUnsafeConsumer != null) {
			contextBatchUnsafeConsumer.accept(products, unsafeFunction::apply);
		}
		else {
			for (Product product : products) {
				unsafeFunction.apply(product);
			}
		}
	}

	@Override
	public void deleteProduct(Long id) throws Exception {
		CPDefinition cpDefinition =
			_cpDefinitionService.fetchCPDefinitionByCProductId(id, false);

		if (cpDefinition == null) {
			throw new NoSuchCPDefinitionException(
				"Unable to find product with ID " + id);
		}

		_cpDefinitionService.deleteCPDefinition(
			cpDefinition.getCPDefinitionId());
	}

	@Override
	public void deleteProductByExternalReferenceCode(
			String externalReferenceCode)
		throws Exception {

		CPDefinition cpDefinition =
			_cpDefinitionService.
				fetchCPDefinitionByCProductExternalReferenceCode(
					externalReferenceCode, contextCompany.getCompanyId(),
					false);

		if (cpDefinition == null) {
			throw new NoSuchCPDefinitionException(
				"Unable to find product with external reference code " +
					externalReferenceCode);
		}

		_cpDefinitionService.deleteCPDefinition(
			cpDefinition.getCPDefinitionId());
	}

	@Override
	public void deleteProductByExternalReferenceCodeByVersion(
			String externalReferenceCode, Integer version)
		throws Exception {

		CProduct cProduct =
			_cProductLocalService.fetchCProductByExternalReferenceCode(
				externalReferenceCode, contextCompany.getCompanyId());

		if (cProduct == null) {
			throw new NoSuchCPDefinitionException(
				"Unable to find product with external reference code " +
					externalReferenceCode);
		}

		CPDefinition cpDefinition =
			_cpDefinitionService.getCProductCPDefinition(
				cProduct.getCProductId(), version);

		_cpDefinitionService.deleteCPDefinition(
			cpDefinition.getCPDefinitionId());
	}

	@Override
	public void deleteProductByVersion(Long id, Integer version)
		throws Exception {

		CPDefinition cpDefinition =
			_cpDefinitionService.getCProductCPDefinition(id, version);

		_cpDefinitionService.deleteCPDefinition(
			cpDefinition.getCPDefinitionId());
	}

	@Override
	public EntityModel getEntityModel(MultivaluedMap multivaluedMap)
		throws Exception {

		return new ProductEntityModel(
			EntityFieldsUtil.getEntityFields(
				_portal.getClassNameId(CPDefinition.class.getName()),
				contextCompany.getCompanyId(), _expandoColumnLocalService,
				_expandoTableLocalService));
	}

	@Override
	public ExportImportDescriptor<CProduct> getExportImportDescriptor() {
		return new ExportImportDescriptor<>() {

			@Override
			public String getKey() {
				return ProductResourceImpl.class.getName();
			}

			@Override
			public String getLabelLanguageKey() {
				return "products";
			}

			@Override
			public Class<CProduct> getModelClass() {
				return CProduct.class;
			}

			@Override
			public List<String> getNestedFields() {
				return List.of(
					"attachments", "creator", "diagram", "groupedProducts",
					"images", "mappedProducts", "pins", "productAccountGroups",
					"productChannels", "productConfiguration", "productGroups",
					"productOptions", "productOptions.productOptionValues",
					"productSpecifications", "productVirtualSettings",
					"relatedProducts", "shippingConfiguration", "skus",
					"subscriptionConfiguration", "taxConfiguration");
			}

			@Override
			public String getPortletId() {
				return CPPortletKeys.CP_DEFINITIONS;
			}

			@Override
			public Scope getScope() {
				return Scope.COMPANY;
			}

			@Override
			public String getSectionKey() {
				return ExportImportConstants.SECTION_KEY_PRODUCT_MANAGEMENT;
			}

		};
	}

	@Override
	public Product getProduct(Long id) throws Exception {
		CPDefinition cpDefinition =
			_cpDefinitionService.fetchCPDefinitionByCProductId(id, false);

		if (cpDefinition == null) {
			throw new NoSuchCPDefinitionException(
				"Unable to find product with ID " + id);
		}

		return _toProduct(cpDefinition.getCPDefinitionId());
	}

	@Override
	public Product getProductByExternalReferenceCode(
			String externalReferenceCode)
		throws Exception {

		CPDefinition cpDefinition =
			_cpDefinitionService.
				fetchCPDefinitionByCProductExternalReferenceCode(
					externalReferenceCode, contextCompany.getCompanyId(),
					false);

		if (cpDefinition == null) {
			throw new NoSuchCPDefinitionException(
				"Unable to find product with external reference code " +
					externalReferenceCode);
		}

		return _toProduct(cpDefinition.getCPDefinitionId());
	}

	@Override
	public Product getProductByExternalReferenceCodeByVersion(
			String externalReferenceCode, Integer version)
		throws Exception {

		CProduct cProduct =
			_cProductLocalService.fetchCProductByExternalReferenceCode(
				externalReferenceCode, contextCompany.getCompanyId());

		if (cProduct == null) {
			throw new NoSuchCPDefinitionException(
				"Unable to find product with external reference code " +
					externalReferenceCode);
		}

		CPDefinition cpDefinition =
			_cpDefinitionService.getCProductCPDefinition(
				cProduct.getCProductId(), version);

		return _toProduct(cpDefinition.getCPDefinitionId());
	}

	@Override
	public Product getProductByVersion(Long id, Integer version)
		throws Exception {

		CPDefinition cpDefinition =
			_cpDefinitionService.getCProductCPDefinition(id, version);

		return _toProduct(cpDefinition.getCPDefinitionId());
	}

	@Override
	public Page<Product> getProductsPage(
			String search, Filter filter, Pagination pagination, Sort[] sorts)
		throws Exception {

		return _getProductsPage(
			contextCompany.getCompanyId(), search, filter, pagination, sorts,
			document -> {
				CPDefinition cpDefinition =
					_cpDefinitionService.fetchCPDefinition(
						GetterUtil.getLong(document.get(Field.ENTRY_CLASS_PK)));

				if (cpDefinition == null) {
					return null;
				}

				return _toProduct(cpDefinition);
			},
			contextAcceptLanguage.getPreferredLocale());
	}

	@Override
	public Product patchProduct(Long id, Product product) throws Exception {
		CPDefinition cpDefinition = ProductUtil.fetchCPDefinitionByCProductId(
			id, _cpDefinitionService);

		if (cpDefinition == null) {
			throw new NoSuchCPDefinitionException(
				"Unable to find product with ID " + id);
		}

		CommerceCatalog commerceCatalog = null;

		if (Validator.isNotNull(product.getCatalogExternalReferenceCode())) {
			commerceCatalog =
				_commerceCatalogLocalService.
					getCommerceCatalogByExternalReferenceCode(
						product.getCatalogExternalReferenceCode(),
						contextCompany.getCompanyId());
		}
		else if (product.getCatalogId() != null) {
			commerceCatalog = _commerceCatalogLocalService.getCommerceCatalog(
				product.getCatalogId());
		}

		if ((commerceCatalog != null) &&
			(commerceCatalog.getGroupId() != cpDefinition.getGroupId())) {

			throw new CPDefinitionGroupIdException(
				StringBundler.concat(
					"Product ", cpDefinition.getCProductId(),
					" does not belong to group ",
					commerceCatalog.getGroupId()));
		}

		cpDefinition = _updateProduct(cpDefinition, product);

		return _toProduct(cpDefinition.getCPDefinitionId());
	}

	@Override
	public Product patchProductByExternalReferenceCode(
			String externalReferenceCode, Product product)
		throws Exception {

		CPDefinition cpDefinition =
			ProductUtil.fetchCPDefinitionByCProductExternalReferenceCode(
				externalReferenceCode, contextCompany.getCompanyId(),
				_cpDefinitionService);

		if (cpDefinition == null) {
			throw new NoSuchCPDefinitionException(
				"Unable to find product with external reference code " +
					externalReferenceCode);
		}

		return patchProduct(cpDefinition.getCProductId(), product);
	}

	@Override
	public Product postProduct(Product product) throws Exception {
		CPDefinition cpDefinition = _addOrUpdateProduct(
			product.getExternalReferenceCode(), product);

		return _toProduct(cpDefinition.getCPDefinitionId());
	}

	@Override
	public Product postProductByExternalReferenceCodeClone(
			String externalReferenceCode, String catalogExternalReferenceCode)
		throws Exception {

		CPDefinition cpDefinition =
			_cpDefinitionService.
				fetchCPDefinitionByCProductExternalReferenceCode(
					externalReferenceCode, contextCompany.getCompanyId(),
					false);

		if (cpDefinition == null) {
			throw new NoSuchCPDefinitionException();
		}

		CommerceCatalog commerceCatalog = cpDefinition.getCommerceCatalog();

		if (catalogExternalReferenceCode != null) {
			commerceCatalog =
				_commerceCatalogLocalService.
					fetchCommerceCatalogByExternalReferenceCode(
						catalogExternalReferenceCode,
						contextCompany.getCompanyId());
		}

		if (commerceCatalog == null) {
			throw new NoSuchCatalogException();
		}

		cpDefinition = _cpDefinitionService.cloneCPDefinition(
			cpDefinition.getCPDefinitionId(), commerceCatalog.getGroupId(),
			_serviceContextHelper.getServiceContext(
				commerceCatalog.getGroupId()));

		return _toProduct(cpDefinition.getCPDefinitionId());
	}

	@Override
	public Product postProductClone(Long id, Long catalogId) throws Exception {
		CPDefinition cpDefinition =
			_cpDefinitionService.fetchCPDefinitionByCProductId(id, false);

		if (cpDefinition == null) {
			throw new NoSuchCPDefinitionException(
				"Unable to find product with ID " + id);
		}

		CommerceCatalog commerceCatalog = cpDefinition.getCommerceCatalog();

		if (catalogId != null) {
			commerceCatalog = _commerceCatalogLocalService.getCommerceCatalog(
				catalogId);
		}

		cpDefinition = _cpDefinitionService.cloneCPDefinition(
			cpDefinition.getCPDefinitionId(), commerceCatalog.getGroupId(),
			_serviceContextHelper.getServiceContext(
				commerceCatalog.getGroupId()));

		return _toProduct(cpDefinition.getCPDefinitionId());
	}

	@Override
	public Product putProductByExternalReferenceCode(
			String externalReferenceCode, Product product)
		throws Exception {

		CPDefinition cpDefinition = _addOrUpdateProduct(
			externalReferenceCode, product);

		return _toProduct(cpDefinition.getCPDefinitionId());
	}

	@Override
	public void update(
			Collection<Product> products, Map<String, Serializable> parameters)
		throws Exception {

		UnsafeFunction<Product, Product, Exception> unsafeFunction = null;

		String updateStrategy = (String)parameters.getOrDefault(
			"updateStrategy", "UPDATE");

		if (StringUtil.equalsIgnoreCase(updateStrategy, "PARTIAL_UPDATE")) {
			unsafeFunction = product -> {
				if (product.getProductId() != null) {
					return patchProduct(product.getProductId(), product);
				}

				return patchProductByExternalReferenceCode(
					product.getExternalReferenceCode(), product);
			};
		}

		if (unsafeFunction == null) {
			throw new NotSupportedException(
				"Update strategy \"" + updateStrategy +
					"\" is not supported for Product");
		}

		if (contextBatchUnsafeBiConsumer != null) {
			contextBatchUnsafeBiConsumer.accept(products, unsafeFunction);
		}
		else if (contextBatchUnsafeConsumer != null) {
			contextBatchUnsafeConsumer.accept(products, unsafeFunction::apply);
		}
		else {
			for (Product product : products) {
				unsafeFunction.apply(product);
			}
		}
	}

	private CPDefinition _addOrUpdateProduct(
			String externalReferenceCode, Product product)
		throws Exception {

		String catalogExternalReferenceCode =
			product.getCatalogExternalReferenceCode();

		CommerceCatalog commerceCatalog = null;

		if (Validator.isNull(catalogExternalReferenceCode)) {
			Long catalogId = product.getCatalogId();

			if (catalogId != null) {
				commerceCatalog =
					_commerceCatalogLocalService.fetchCommerceCatalog(
						catalogId);
			}
		}
		else {
			commerceCatalog =
				_commerceCatalogService.
					fetchCommerceCatalogByExternalReferenceCode(
						catalogExternalReferenceCode,
						contextCompany.getCompanyId());

			if (commerceCatalog == null) {
				commerceCatalog = _fetchCommerceCatalog(
					catalogExternalReferenceCode, product);
			}
		}

		if (commerceCatalog == null) {
			throw new NoSuchCatalogException();
		}

		ServiceContext serviceContext = _serviceContextHelper.getServiceContext(
			commerceCatalog.getGroupId());

		String[] assetTagNames = new String[0];

		if (product.getTags() != null) {
			assetTagNames = product.getTags();
		}

		serviceContext.setAssetTagNames(assetTagNames);

		serviceContext.setExpandoBridgeAttributes(
			_getExpandoBridgeAttributes(
				CPDefinition.class.getName(), product.getCustomFields()));

		DateConfig displayDateConfig = DateConfig.toDisplayDateConfig(
			product.getDisplayDate(), serviceContext.getTimeZone());
		DateConfig expirationDateConfig = DateConfig.toExpirationDateConfig(
			product.getExpirationDate(), serviceContext.getTimeZone());

		ProductShippingConfiguration productShippingConfiguration =
			_getProductShippingConfiguration(product);
		ProductSubscriptionConfiguration productSubscriptionConfiguration =
			product.getSubscriptionConfiguration();

		boolean deliverySubscriptionEnable = false;
		int deliverySubscriptionLength = 1;
		long deliverySubscriptionMaxSubscriptionCycles = 0;
		UnicodeProperties deliverySubscriptionTypeSettingsUnicodeProperties =
			null;
		String deliverySubscriptionTypeValue = StringPool.BLANK;
		boolean subscriptionEnable = false;
		int subscriptionLength = 1;
		long subscriptionMaxSubscriptionCycles = 0;
		UnicodeProperties subscriptionTypeSettingsUnicodeProperties = null;
		String subscriptionTypeValue = StringPool.BLANK;

		if (productSubscriptionConfiguration != null) {
			deliverySubscriptionEnable = GetterUtil.getBoolean(
				productSubscriptionConfiguration.
					getDeliverySubscriptionEnable(),
				deliverySubscriptionEnable);
			deliverySubscriptionLength = GetterUtil.getInteger(
				productSubscriptionConfiguration.
					getDeliverySubscriptionLength(),
				deliverySubscriptionLength);
			deliverySubscriptionMaxSubscriptionCycles = GetterUtil.getLong(
				productSubscriptionConfiguration.
					getDeliverySubscriptionNumberOfLength(),
				deliverySubscriptionMaxSubscriptionCycles);

			if (Validator.isNotNull(
					productSubscriptionConfiguration.
						getDeliverySubscriptionTypeSettings())) {

				deliverySubscriptionTypeSettingsUnicodeProperties =
					UnicodePropertiesBuilder.create(
						productSubscriptionConfiguration.
							getDeliverySubscriptionTypeSettings(),
						true
					).build();
			}

			ProductSubscriptionConfiguration.DeliverySubscriptionType
				deliverySubscriptionType =
					productSubscriptionConfiguration.
						getDeliverySubscriptionType();

			if (deliverySubscriptionType != null) {
				deliverySubscriptionTypeValue =
					deliverySubscriptionType.getValue();
			}

			subscriptionEnable = GetterUtil.getBoolean(
				productSubscriptionConfiguration.getEnable(),
				subscriptionEnable);
			subscriptionLength = GetterUtil.getInteger(
				productSubscriptionConfiguration.getLength(),
				subscriptionLength);
			subscriptionMaxSubscriptionCycles = GetterUtil.getLong(
				productSubscriptionConfiguration.getNumberOfLength(),
				subscriptionMaxSubscriptionCycles);

			if (Validator.isNotNull(
					productSubscriptionConfiguration.
						getSubscriptionTypeSettings())) {

				subscriptionTypeSettingsUnicodeProperties =
					UnicodePropertiesBuilder.create(
						productSubscriptionConfiguration.
							getSubscriptionTypeSettings(),
						true
					).build();
			}

			ProductSubscriptionConfiguration.SubscriptionType subscriptionType =
				productSubscriptionConfiguration.getSubscriptionType();

			if (subscriptionType != null) {
				subscriptionTypeValue = subscriptionType.getValue();
			}
		}

		ProductTaxConfiguration productTaxConfiguration =
			_getProductTaxConfiguration(product);

		CPDefinition cpDefinition =
			ProductUtil.fetchCPDefinitionByCProductExternalReferenceCode(
				externalReferenceCode, contextCompany.getCompanyId(),
				_cpDefinitionService);

		Category[] categories = product.getCategories();

		if (categories != null) {
			serviceContext.setAssetCategoryIds(
				transformToLongArray(
					Arrays.asList(categories),
					category -> {
						if (Validator.isNull(
								category.getExternalReferenceCode())) {

							return category.getId();
						}

						AssetCategory assetCategory =
							_assetCategoryLocalService.
								fetchAssetCategoryByExternalReferenceCode(
									category.getExternalReferenceCode(),
									contextCompany.getGroupId());

						if ((assetCategory == null) &&
							LazyReferencingThreadLocal.isEnabled()) {

							assetCategory =
								AssetCategoryUtil.getOrAddEmptyAssetCategory(
									_assetCategoryLocalService,
									_assetCategoryService,
									_assetVocabularyService,
									category.getExternalReferenceCode(),
									contextCompany.getGroupId(),
									category.
										getVocabularyExternalReferenceCode());
						}

						if (assetCategory == null) {
							return null;
						}

						return assetCategory.getCategoryId();
					}));
		}
		else if (cpDefinition != null) {
			serviceContext.setAssetCategoryIds(
				_assetCategoryLocalService.getCategoryIds(
					cpDefinition.getModelClassName(),
					cpDefinition.getCPDefinitionId()));
		}

		Map<String, String> nameMap = product.getName();

		if ((cpDefinition != null) && (nameMap == null)) {
			nameMap = LanguageUtils.getLanguageIdMap(cpDefinition.getNameMap());
		}

		Map<String, String> shortDescriptionMap = product.getShortDescription();

		if ((cpDefinition != null) && (shortDescriptionMap == null)) {
			shortDescriptionMap = LanguageUtils.getLanguageIdMap(
				cpDefinition.getShortDescriptionMap());
		}

		Map<String, String> descriptionMap = product.getDescription();

		if ((cpDefinition != null) && (descriptionMap == null)) {
			descriptionMap = LanguageUtils.getLanguageIdMap(
				cpDefinition.getDescriptionMap());
		}

		Map<String, String> urlTitleMap = product.getUrls();

		if ((cpDefinition != null) && (urlTitleMap == null)) {
			urlTitleMap = LanguageUtils.getLanguageIdMap(
				cpDefinition.getUrlTitleMap());
		}

		Map<String, String> metaTitleMap = product.getMetaTitle();

		if ((cpDefinition != null) && (metaTitleMap == null)) {
			metaTitleMap = LanguageUtils.getLanguageIdMap(
				cpDefinition.getMetaTitleMap());
		}

		Map<String, String> metaDescriptionMap = product.getMetaDescription();

		if ((cpDefinition != null) && (metaDescriptionMap == null)) {
			metaDescriptionMap = LanguageUtils.getLanguageIdMap(
				cpDefinition.getMetaDescriptionMap());
		}

		Map<String, String> metaKeywordsMap = product.getMetaKeyword();

		if ((cpDefinition != null) && (metaKeywordsMap == null)) {
			metaKeywordsMap = LanguageUtils.getLanguageIdMap(
				cpDefinition.getMetaKeywordsMap());
		}

		boolean ignoreSKUCombinations = true;

		if (cpDefinition != null) {
			ignoreSKUCombinations = cpDefinition.isIgnoreSKUCombinations();
		}

		int productStatus = GetterUtil.getInteger(product.getProductStatus());

		if ((productStatus != WorkflowConstants.STATUS_APPROVED) &&
			(productStatus != WorkflowConstants.STATUS_PENDING)) {

			serviceContext.setWorkflowAction(
				WorkflowConstants.ACTION_SAVE_DRAFT);
		}

		int originalWorkflowAction = serviceContext.getWorkflowAction();

		cpDefinition = _cpDefinitionService.addOrUpdateCPDefinition(
			externalReferenceCode, commerceCatalog.getGroupId(),
			(cpDefinition != null) ? cpDefinition.getCPDefinitionId() : 0,
			GetterUtil.getLong(productTaxConfiguration.getId()),
			GetterUtil.getBoolean(product.getProductAccountGroupFilter()),
			GetterUtil.getBoolean(product.getProductChannelFilter()), null,
			product.getDefaultSku(), deliverySubscriptionMaxSubscriptionCycles,
			deliverySubscriptionEnable, deliverySubscriptionLength,
			deliverySubscriptionTypeValue,
			deliverySubscriptionTypeSettingsUnicodeProperties,
			GetterUtil.getDouble(productShippingConfiguration.getDepth()),
			LanguageUtils.getLocalizedMap(descriptionMap),
			displayDateConfig.getDay(), displayDateConfig.getHour(),
			displayDateConfig.getMinute(), displayDateConfig.getMonth(),
			displayDateConfig.getYear(), expirationDateConfig.getDay(),
			expirationDateConfig.getHour(), expirationDateConfig.getMinute(),
			expirationDateConfig.getMonth(), expirationDateConfig.getYear(),
			GetterUtil.getBoolean(
				productShippingConfiguration.getFreeShipping(), true),
			GetterUtil.getDouble(productShippingConfiguration.getHeight()),
			ignoreSKUCombinations, subscriptionMaxSubscriptionCycles,
			LanguageUtils.getLocalizedMap(metaDescriptionMap),
			LanguageUtils.getLocalizedMap(metaKeywordsMap),
			LanguageUtils.getLocalizedMap(metaTitleMap),
			LanguageUtils.getLocalizedMap(nameMap),
			GetterUtil.getBoolean(product.getNeverExpire(), true),
			product.getProductType(), true,
			GetterUtil.getBoolean(
				productShippingConfiguration.getShippingSeparately(), true),
			GetterUtil.getBoolean(
				productShippingConfiguration.getShippable(), true),
			GetterUtil.getDouble(
				productShippingConfiguration.getShippingExtraPrice()),
			LanguageUtils.getLocalizedMap(shortDescriptionMap),
			subscriptionEnable, subscriptionLength, subscriptionTypeValue,
			subscriptionTypeSettingsUnicodeProperties,
			ProductUtil.isTaxExempt(null, productTaxConfiguration), false,
			LanguageUtils.getLocalizedMap(urlTitleMap),
			GetterUtil.getDouble(productShippingConfiguration.getWeight()),
			GetterUtil.getDouble(productShippingConfiguration.getWidth()),
			productStatus, serviceContext);

		if (ExportImportThreadLocal.isImportInProcess()) {
			_setMainFriendlyURLEntry(cpDefinition, urlTitleMap);
		}

		if ((product.getActive() != null) && !product.getActive()) {
			Map<String, Serializable> workflowContext = new HashMap<>();

			_cpDefinitionService.updateStatus(
				cpDefinition.getCPDefinitionId(),
				WorkflowConstants.STATUS_INACTIVE, serviceContext,
				workflowContext);
		}

		Map<String, ?> expando = product.getExpando();

		if ((expando != null) && !expando.isEmpty()) {
			ExpandoUtil.updateExpando(
				serviceContext.getCompanyId(), CPDefinition.class,
				cpDefinition.getPrimaryKey(), expando);
		}

		int currentWorkflowAction = serviceContext.getWorkflowAction();

		serviceContext.setWorkflowAction(originalWorkflowAction);

		_updateNestedResources(product, cpDefinition, serviceContext);

		serviceContext.setWorkflowAction(currentWorkflowAction);

		return cpDefinition;
	}

	private CommerceCatalog _fetchCommerceCatalog(
			String catalogExternalReferenceCode, Product product)
		throws Exception {

		if (!LazyReferencingThreadLocal.isEnabled()) {
			return null;
		}

		CommerceCurrency commerceCurrency = _getCommerceCurrency(product);

		return _commerceCatalogService.getOrAddEmptyCommerceCatalog(
			catalogExternalReferenceCode, null, commerceCurrency.getCode());
	}

	private Map<String, Map<String, String>> _getActions(
		CPDefinition cpDefinition) {

		return HashMapBuilder.<String, Map<String, String>>put(
			"delete",
			() -> {
				Map<String, String> action = addAction(
					"UPDATE", cpDefinition.getCPDefinitionId(), "deleteProduct",
					_cpDefinitionModelResourcePermission);

				if (action == null) {
					return null;
				}

				String href = action.get("href");

				action.put(
					"href",
					StringUtil.replace(
						href, String.valueOf(cpDefinition.getCPDefinitionId()),
						String.valueOf(cpDefinition.getCProductId())));

				return action;
			}
		).put(
			"get",
			() -> {
				Map<String, String> action = addAction(
					"VIEW", cpDefinition.getCPDefinitionId(), "getProduct",
					_cpDefinitionModelResourcePermission);

				if (action == null) {
					return null;
				}

				String href = action.get("href");

				action.put(
					"href",
					StringUtil.replace(
						href, String.valueOf(cpDefinition.getCPDefinitionId()),
						String.valueOf(cpDefinition.getCProductId())));

				return action;
			}
		).put(
			"update",
			() -> {
				Map<String, String> action = addAction(
					"UPDATE", cpDefinition.getCPDefinitionId(), "patchProduct",
					_cpDefinitionModelResourcePermission);

				if (action == null) {
					return null;
				}

				String href = action.get("href");

				action.put(
					"href",
					StringUtil.replace(
						href, String.valueOf(cpDefinition.getCPDefinitionId()),
						String.valueOf(cpDefinition.getCProductId())));

				return action;
			}
		).build();
	}

	private CPDefinition _getCPDefinition(
			CPDefinition cpDefinition, ServiceContext serviceContext)
		throws Exception {

		if (!cpDefinition.isDraft() &&
			(serviceContext.getWorkflowAction() ==
				WorkflowConstants.ACTION_SAVE_DRAFT)) {

			ServiceContextThreadLocal.pushServiceContext(serviceContext);

			try {
				return _cpDefinitionService.copyCPDefinition(
					cpDefinition.getCPDefinitionId(), cpDefinition.getGroupId(),
					WorkflowConstants.STATUS_DRAFT);
			}
			finally {
				ServiceContextThreadLocal.popServiceContext();
			}
		}

		return cpDefinition;
	}

	private CommerceCurrency _getCommerceCurrency(Product product)
		throws Exception {

		String catalogCurrencyCode = product.getCatalogCurrencyCode();
		String catalogCurrencyExternalReferenceCode =
			product.getCatalogCurrencyExternalReferenceCode();

		CommerceCurrency commerceCurrency =
			CommerceCurrencyUtil.fetchCommerceCurrency(
				contextCompany.getCompanyId(), catalogCurrencyCode,
				catalogCurrencyExternalReferenceCode, 0);

		if (commerceCurrency != null) {
			return commerceCurrency;
		}

		if (Validator.isNull(catalogCurrencyExternalReferenceCode)) {
			throw new NoSuchCurrencyException(
				"Unable to find currency with external reference code " +
					catalogCurrencyExternalReferenceCode);
		}

		return _commerceCurrencyService.getOrAddEmptyCommerceCurrency(
			catalogCurrencyExternalReferenceCode, catalogCurrencyCode);
	}

	private Map<String, Serializable> _getExpandoBridgeAttributes(
		String className, CustomField[] customFields) {

		Map<String, Serializable> expandoBridgeAttributes =
			CustomFieldsUtil.toMap(
				className, contextCompany.getCompanyId(), customFields,
				contextAcceptLanguage.getPreferredLocale());

		if (expandoBridgeAttributes == null) {
			expandoBridgeAttributes = new HashMap<>();
		}

		return expandoBridgeAttributes;
	}

	private ProductShippingConfiguration _getProductShippingConfiguration(
		Product product) {

		ProductConfiguration productConfiguration =
			product.getProductConfiguration();

		if (productConfiguration != null) {
			return _getProductShippingConfiguration(productConfiguration);
		}

		ProductShippingConfiguration productShippingConfiguration =
			product.getShippingConfiguration();

		if (productShippingConfiguration != null) {
			return productShippingConfiguration;
		}

		return new ProductShippingConfiguration();
	}

	private ProductShippingConfiguration _getProductShippingConfiguration(
		ProductConfiguration productConfiguration) {

		ProductShippingConfiguration productShippingConfiguration =
			productConfiguration.getProductShippingConfiguration();

		if (productShippingConfiguration == null) {
			return new ProductShippingConfiguration();
		}

		return productShippingConfiguration;
	}

	private ProductTaxConfiguration _getProductTaxConfiguration(
		Product product) {

		ProductConfiguration productConfiguration =
			product.getProductConfiguration();

		if (productConfiguration != null) {
			return _getProductTaxConfiguration(productConfiguration);
		}

		ProductTaxConfiguration productTaxConfiguration =
			product.getTaxConfiguration();

		if (productTaxConfiguration != null) {
			return productTaxConfiguration;
		}

		return new ProductTaxConfiguration();
	}

	private ProductTaxConfiguration _getProductTaxConfiguration(
		ProductConfiguration productConfiguration) {

		ProductTaxConfiguration productTaxConfiguration =
			productConfiguration.getProductTaxConfiguration();

		if (productTaxConfiguration == null) {
			return new ProductTaxConfiguration();
		}

		return productTaxConfiguration;
	}

	private Page<Product> _getProductsPage(
			long companyId, String search, Filter filter, Pagination pagination,
			Sort[] sorts,
			UnsafeFunction<Document, Product, Exception>
				transformUnsafeFunction,
			Locale preferredLocale)
		throws Exception {

		return SearchUtil.search(
			null, booleanQuery -> booleanQuery.getPreBooleanFilter(), filter,
			CPDefinition.class.getName(), search, pagination,
			queryConfig -> queryConfig.setSelectedFieldNames(
				Field.ENTRY_CLASS_PK),
			searchContext -> {
				searchContext.setCompanyId(companyId);

				long[] commerceCatalogGroupIds = transformToLongArray(
					_commerceCatalogLocalService.search(companyId),
					CommerceCatalog::getGroupId);

				if ((commerceCatalogGroupIds != null) &&
					(commerceCatalogGroupIds.length > 0)) {

					searchContext.setGroupIds(commerceCatalogGroupIds);
				}

				searchContext.setAttribute(
					Field.STATUS, WorkflowConstants.STATUS_ANY);

				if (preferredLocale != null) {
					searchContext.setLocale(preferredLocale);
				}
			},
			sorts, transformUnsafeFunction);
	}

	private boolean _isPublishedCPDefinitionVersionable(
			CPDefinition cpDefinition)
		throws Exception {

		CProduct cProduct = cpDefinition.getCProduct();

		CPDefinition publishedCPDefinition =
			_cpDefinitionService.fetchCPDefinition(
				cProduct.getPublishedCPDefinitionId());

		if (publishedCPDefinition == null) {
			return false;
		}

		return _cpDefinitionService.isVersionable(publishedCPDefinition);
	}

	private boolean _isTaxable(
		ProductTaxConfiguration productTaxConfiguration) {

		if (productTaxConfiguration.getTaxable() == null) {
			return true;
		}

		return productTaxConfiguration.getTaxable();
	}

	private void _setMainFriendlyURLEntry(
		CPDefinition cpDefinition, Map<String, String> urlTitleMap) {

		FriendlyURLEntry mainFriendlyURLEntry = null;

		long classNameId = _classNameLocalService.getClassNameId(
			CProduct.class);

		if (urlTitleMap != null) {
			mainFriendlyURLEntry =
				_friendlyURLEntryLocalService.fetchFriendlyURLEntry(
					contextCompany.getGroupId(), classNameId,
					urlTitleMap.get(cpDefinition.getDefaultLanguageId()));
		}

		if ((mainFriendlyURLEntry != null) &&
			(mainFriendlyURLEntry.getClassPK() !=
				cpDefinition.getCProductId())) {

			mainFriendlyURLEntry = null;
		}

		if (mainFriendlyURLEntry == null) {
			for (FriendlyURLEntry friendlyURLEntry :
					_friendlyURLEntryLocalService.getFriendlyURLEntries(
						contextCompany.getGroupId(), classNameId,
						cpDefinition.getCProductId())) {

				if ((mainFriendlyURLEntry != null) &&
					(friendlyURLEntry.getFriendlyURLEntryId() <=
						mainFriendlyURLEntry.getFriendlyURLEntryId())) {

					continue;
				}

				mainFriendlyURLEntry = friendlyURLEntry;
			}
		}

		if (mainFriendlyURLEntry != null) {
			_friendlyURLEntryLocalService.setMainFriendlyURLEntry(
				mainFriendlyURLEntry);
		}
	}

	private Product _toProduct(CPDefinition cpDefinition) throws Exception {
		return _productDTOConverter.toDTO(
			new DefaultDTOConverterContext(
				contextAcceptLanguage.isAcceptAllLanguages(),
				_getActions(cpDefinition), _dtoConverterRegistry,
				cpDefinition.getCPDefinitionId(),
				contextAcceptLanguage.getPreferredLocale(), contextUriInfo,
				contextUser));
	}

	private Product _toProduct(Long cpDefinitionId) throws Exception {
		return _toProduct(_cpDefinitionService.getCPDefinition(cpDefinitionId));
	}

	private CPDefinition _updateNestedResources(
			Product product, CPDefinition cpDefinition,
			ServiceContext serviceContext)
		throws Exception {

		serviceContext.setExpandoBridgeAttributes(null);

		// Product configuration

		ProductConfiguration productConfiguration =
			product.getProductConfiguration();

		if (productConfiguration != null) {
			CPConfigurationEntry masterCPConfigurationEntry =
				cpDefinition.fetchMasterCPConfigurationEntry();

			if (masterCPConfigurationEntry != null) {
				ProductShippingConfiguration productShippingConfiguration =
					_getProductShippingConfiguration(productConfiguration);

				ProductTaxConfiguration productTaxConfiguration =
					_getProductTaxConfiguration(productConfiguration);

				_cpConfigurationEntryService.updateCPConfigurationEntry(
					GetterUtil.getString(
						productConfiguration.getExternalReferenceCode(),
						masterCPConfigurationEntry.getExternalReferenceCode()),
					masterCPConfigurationEntry.getCPConfigurationEntryId(),
					GetterUtil.getLong(
						productTaxConfiguration.getId(),
						masterCPConfigurationEntry.getCPTaxCategoryId()),
					ProductConfigurationUtil.getAllowedOrderQuantities(
						productConfiguration.getAllowedOrderQuantities(),
						masterCPConfigurationEntry.getAllowedOrderQuantities()),
					GetterUtil.getBoolean(
						productConfiguration.getAllowBackOrder(),
						masterCPConfigurationEntry.isBackOrders()),
					ProductConfigurationUtil.getCommerceAvailabilityEstimateId(
						_commerceAvailabilityEstimateService,
						contextCompany.getCompanyId(),
						masterCPConfigurationEntry.
							getCommerceAvailabilityEstimateId(),
						productConfiguration),
					GetterUtil.getString(
						productConfiguration.getInventoryEngine(),
						masterCPConfigurationEntry.
							getCPDefinitionInventoryEngine()),
					GetterUtil.getDouble(
						productShippingConfiguration.getDepth(),
						masterCPConfigurationEntry.getDepth()),
					GetterUtil.getBoolean(
						productConfiguration.getDisplayAvailability(),
						masterCPConfigurationEntry.isDisplayAvailability()),
					GetterUtil.getBoolean(
						productConfiguration.getDisplayStockQuantity(),
						masterCPConfigurationEntry.isDisplayStockQuantity()),
					GetterUtil.getBoolean(
						productShippingConfiguration.getFreeShipping(),
						masterCPConfigurationEntry.isFreeShipping()),
					GetterUtil.getDouble(
						productShippingConfiguration.getHeight(),
						masterCPConfigurationEntry.getHeight()),
					GetterUtil.getString(
						productConfiguration.getLowStockAction(),
						masterCPConfigurationEntry.getLowStockActivity()),
					BigDecimalUtil.get(
						productConfiguration.getMaxOrderQuantity(),
						masterCPConfigurationEntry.getMaxOrderQuantity()),
					BigDecimalUtil.get(
						productConfiguration.getMinOrderQuantity(),
						masterCPConfigurationEntry.getMinOrderQuantity()),
					BigDecimalUtil.get(
						productConfiguration.getMinStockQuantity(),
						masterCPConfigurationEntry.getMinStockQuantity()),
					BigDecimalUtil.get(
						productConfiguration.getMultipleOrderQuantity(),
						masterCPConfigurationEntry.getMultipleOrderQuantity()),
					GetterUtil.getBoolean(
						productConfiguration.getPurchasable(),
						masterCPConfigurationEntry.isPurchasable()),
					GetterUtil.getBoolean(
						productShippingConfiguration.getShippable(),
						masterCPConfigurationEntry.isShippable()),
					GetterUtil.getDouble(
						productShippingConfiguration.getShippingExtraPrice(),
						masterCPConfigurationEntry.getShippingExtraPrice()),
					GetterUtil.getBoolean(
						productShippingConfiguration.getShippingSeparately(),
						masterCPConfigurationEntry.isShipSeparately()),
					GetterUtil.getBoolean(
						!_isTaxable(productTaxConfiguration),
						masterCPConfigurationEntry.isTaxExempt()),
					GetterUtil.getDouble(
						productShippingConfiguration.getWeight(),
						masterCPConfigurationEntry.getWeight()),
					GetterUtil.getDouble(
						productShippingConfiguration.getWidth(),
						masterCPConfigurationEntry.getWidth()));
			}

			ProductConfigurationUtil.updateCPDefinitionInventory(
				_cpDefinitionInventoryService, productConfiguration,
				cpDefinition.getCPDefinitionId());

			ProductConfigurationUtil.updateCPDAvailabilityEstimate(
				_commerceAvailabilityEstimateService,
				cpDefinition.getCompanyId(), _cpdAvailabilityEstimateService,
				productConfiguration, cpDefinition.getCPDefinitionId());
		}

		// Product shipping configuration

		ProductShippingConfiguration productShippingConfiguration =
			product.getShippingConfiguration();

		if (productShippingConfiguration != null) {
			cpDefinition =
				ProductShippingConfigurationUtil.updateCPDefinitionShippingInfo(
					_cpDefinitionService, productShippingConfiguration,
					cpDefinition, serviceContext);
		}

		// Product subscription configuration

		ProductSubscriptionConfiguration productSubscriptionConfiguration =
			product.getSubscriptionConfiguration();

		if (productSubscriptionConfiguration != null) {
			cpDefinition =
				ProductSubscriptionConfigurationUtil.
					updateCPDefinitionSubscriptionInfo(
						_cpDefinitionService, productSubscriptionConfiguration,
						cpDefinition);
		}

		// Product tax configuration

		ProductTaxConfiguration productTaxConfiguration =
			product.getTaxConfiguration();

		if (productTaxConfiguration != null) {
			cpDefinition =
				ProductTaxConfigurationUtil.updateCPDefinitionTaxCategoryInfo(
					cpDefinition, _cpDefinitionService, _cpTaxCategoryService,
					productTaxConfiguration);
		}

		// Product specifications

		ProductSpecification[] productSpecifications =
			product.getProductSpecifications();

		if (productSpecifications != null) {
			_cpDefinitionSpecificationOptionValueService.
				deleteCPDefinitionSpecificationOptionValues(
					cpDefinition.getCPDefinitionId());

			for (ProductSpecification productSpecification :
					productSpecifications) {

				ProductSpecificationUtil.
					addCPDefinitionSpecificationOptionValue(
						_cpDefinitionSpecificationOptionValueService,
						_cpOptionCategoryService, _cpSpecificationOptionService,
						cpDefinition.getCPDefinitionId(), productSpecification,
						serviceContext);
			}
		}

		// Product options

		ProductOption[] productOptions = product.getProductOptions();

		if (productOptions != null) {
			for (ProductOption productOption : productOptions) {
				serviceContext.setExpandoBridgeAttributes(
					_getExpandoBridgeAttributes(
						CPDefinitionOptionRel.class.getName(),
						productOption.getCustomFields()));

				CPDefinitionOptionRel cpDefinitionOptionRel =
					ProductOptionUtil.addOrUpdateCPDefinitionOptionRel(
						_cpDefinitionOptionRelService, _cpOptionService,
						productOption, cpDefinition.getCPDefinitionId(),
						serviceContext);

				serviceContext.setExpandoBridgeAttributes(null);

				ProductOptionValue[] productOptionValues =
					productOption.getProductOptionValues();

				if (productOptionValues == null) {
					continue;
				}

				for (ProductOptionValue productOptionValue :
						productOptionValues) {

					ProductOptionValueUtil.
						addOrUpdateCPDefinitionOptionValueRel(
							_cpDefinitionOptionValueRelService,
							_cpInstanceService, productOptionValue,
							cpDefinitionOptionRel.getCPDefinitionOptionRelId(),
							serviceContext);
				}
			}
		}

		// Related products

		RelatedProduct[] relatedProducts = product.getRelatedProducts();

		if (relatedProducts != null) {
			for (RelatedProduct relatedProduct : relatedProducts) {
				RelatedProductUtil.addOrUpdateCPDefinitionLink(
					_cpDefinitionLinkService, _cpDefinitionService,
					relatedProduct, cpDefinition.getCPDefinitionId(),
					_serviceContextHelper.getServiceContext(
						cpDefinition.getGroupId()));
			}
		}

		// Skus

		Sku[] skus = product.getSkus();

		if (skus != null) {
			for (Sku sku : skus) {
				serviceContext.setExpandoBridgeAttributes(
					_getExpandoBridgeAttributes(
						CPInstance.class.getName(), sku.getCustomFields()));

				CPInstance cpInstance = SkuUtil.addOrUpdateCPInstance(
					cpDefinition, _cpDefinitionOptionRelService,
					_cpDefinitionOptionValueRelService, _cpDefinitionService,
					_cpInstanceService, _cpOptionService,
					sku.getExternalReferenceCode(), serviceContext, sku);

				serviceContext.setExpandoBridgeAttributes(null);

				if (ArrayUtil.isEmpty(sku.getSkuUnitOfMeasures())) {
					SkuUtil.updateCommercePriceEntries(
						_commercePriceEntryLocalService,
						_commercePriceListLocalService, _configurationProvider,
						cpInstance,
						(BigDecimal)GetterUtil.get(
							sku.getPrice(), cpInstance.getPrice()),
						(BigDecimal)GetterUtil.get(
							sku.getPromoPrice(), cpInstance.getPromoPrice()),
						StringPool.BLANK, serviceContext);
				}
				else {
					for (SkuUnitOfMeasure skuUnitOfMeasure :
							sku.getSkuUnitOfMeasures()) {

						SkuUnitOfMeasureUtil.addOrUpdateCPInstanceUnitOfMeasure(
							_cpInstanceUnitOfMeasureService,
							_commercePriceEntryService,
							_commercePriceListLocalService, cpInstance,
							skuUnitOfMeasure, serviceContext);
					}
				}
			}
		}

		// Attachments

		Attachment[] attachments = product.getAttachments();

		if (attachments != null) {
			for (Attachment attachment : attachments) {
				serviceContext.setAssetTagNames(attachment.getTags());
				serviceContext.setExpandoBridgeAttributes(
					_getExpandoBridgeAttributes(
						CPAttachmentFileEntry.class.getName(),
						attachment.getCustomFields()));

				AttachmentUtil.addOrUpdateCPAttachmentFileEntry(
					cpDefinition.getGroupId(), _cpAttachmentFileEntryService,
					_cpDefinitionOptionRelService,
					_cpDefinitionOptionValueRelService, _cpOptionService,
					_dlAppLocalService, _dlFileEntryModelResourcePermission,
					_groupLocalService, _uniqueFileNameProvider, attachment,
					_classNameLocalService.getClassNameId(
						cpDefinition.getModelClassName()),
					cpDefinition.getCPDefinitionId(),
					CPAttachmentFileEntryConstants.TYPE_OTHER, serviceContext);
			}
		}

		// Images

		Attachment[] imageAttachments = product.getImages();

		if (imageAttachments != null) {
			for (Attachment attachment : imageAttachments) {
				serviceContext.setAssetTagNames(attachment.getTags());
				serviceContext.setExpandoBridgeAttributes(
					_getExpandoBridgeAttributes(
						CPAttachmentFileEntry.class.getName(),
						attachment.getCustomFields()));

				AttachmentUtil.addOrUpdateCPAttachmentFileEntry(
					cpDefinition.getGroupId(), _cpAttachmentFileEntryService,
					_cpDefinitionOptionRelService,
					_cpDefinitionOptionValueRelService, _cpOptionService,
					_dlAppLocalService, _dlFileEntryModelResourcePermission,
					_groupLocalService, _uniqueFileNameProvider, attachment,
					_classNameLocalService.getClassNameId(
						cpDefinition.getModelClassName()),
					cpDefinition.getCPDefinitionId(),
					CPAttachmentFileEntryConstants.TYPE_IMAGE, serviceContext);
			}
		}

		// Channels visibility

		_cpDefinitionService.updateCPDefinitionChannelFilter(
			cpDefinition.getCPDefinitionId(),
			GetterUtil.getBoolean(
				product.getProductChannelFilter(),
				cpDefinition.isChannelFilterEnabled()));

		ProductChannel[] productChannels = product.getProductChannels();

		if (productChannels != null) {
			_commerceChannelRelService.deleteCommerceChannelRels(
				CPDefinition.class.getName(), cpDefinition.getCPDefinitionId());

			for (ProductChannel productChannel : productChannels) {
				CommerceChannel commerceChannel = null;

				String externalReferenceCode = GetterUtil.getString(
					productChannel.getExternalReferenceCode());

				if (Validator.isNull(externalReferenceCode)) {
					commerceChannel =
						_commerceChannelService.fetchCommerceChannel(
							GetterUtil.getLong(productChannel.getChannelId()));
				}
				else if (LazyReferencingThreadLocal.isEnabled()) {
					commerceChannel =
						_commerceChannelService.getOrAddEmptyCommerceChannel(
							externalReferenceCode);
				}
				else {
					commerceChannel =
						_commerceChannelService.
							fetchCommerceChannelByExternalReferenceCode(
								externalReferenceCode,
								contextCompany.getCompanyId());
				}

				if (commerceChannel == null) {
					continue;
				}

				_commerceChannelRelService.addCommerceChannelRel(
					CPDefinition.class.getName(),
					cpDefinition.getCPDefinitionId(),
					commerceChannel.getCommerceChannelId(), serviceContext);
			}
		}

		// Account groups visibility

		ProductAccountGroup[] productAccountGroups =
			product.getProductAccountGroups();

		if (productAccountGroups != null) {
			_accountGroupRelLocalService.deleteAccountGroupRels(
				CPDefinition.class.getName(),
				new long[] {cpDefinition.getCPDefinitionId()});

			for (ProductAccountGroup productAccountGroup :
					productAccountGroups) {

				AccountGroup accountGroup = null;

				String externalReferenceCode = GetterUtil.getString(
					productAccountGroup.getExternalReferenceCode());

				if (Validator.isNull(externalReferenceCode)) {
					accountGroup = _accountGroupService.fetchAccountGroup(
						GetterUtil.getLong(
							productAccountGroup.getAccountGroupId()));
				}
				else if (LazyReferencingThreadLocal.isEnabled()) {
					accountGroup =
						_accountGroupService.getOrAddEmptyAccountGroup(
							externalReferenceCode,
							GetterUtil.getString(
								productAccountGroup.getName(),
								externalReferenceCode));
				}
				else {
					accountGroup =
						_accountGroupService.
							fetchAccountGroupByExternalReferenceCode(
								externalReferenceCode,
								contextCompany.getCompanyId());
				}

				if (accountGroup == null) {
					continue;
				}

				_accountGroupRelService.addAccountGroupRel(
					accountGroup.getAccountGroupId(),
					CPDefinition.class.getName(),
					cpDefinition.getCPDefinitionId());
			}
		}

		// Product groups

		ProductProductGroup[] productProductGroups = product.getProductGroups();

		if (productProductGroups != null) {
			for (CommercePricingClassCPDefinitionRel
					commercePricingClassCPDefinitionRel :
						_commercePricingClassCPDefinitionRelLocalService.
							getCommercePricingClassByCPDefinitionId(
								cpDefinition.getCPDefinitionId())) {

				_commercePricingClassCPDefinitionRelService.
					deleteCommercePricingClassCPDefinitionRel(
						commercePricingClassCPDefinitionRel.
							getCommercePricingClassCPDefinitionRelId());
			}

			for (ProductProductGroup productProductGroup :
					productProductGroups) {

				CommercePricingClass commercePricingClass = null;

				String externalReferenceCode = GetterUtil.getString(
					productProductGroup.getExternalReferenceCode());

				if (Validator.isNull(externalReferenceCode)) {
					commercePricingClass =
						_commercePricingClassService.fetchCommercePricingClass(
							GetterUtil.getLong(
								productProductGroup.getProductGroupId()));
				}
				else if (LazyReferencingThreadLocal.isEnabled()) {
					commercePricingClass =
						_commercePricingClassService.
							getOrAddEmptyCommercePricingClass(
								externalReferenceCode);
				}
				else {
					commercePricingClass =
						_commercePricingClassService.
							fetchCommercePricingClassByExternalReferenceCode(
								externalReferenceCode,
								contextCompany.getCompanyId());
				}

				if (commercePricingClass == null) {
					continue;
				}

				_commercePricingClassCPDefinitionRelService.
					addCommercePricingClassCPDefinitionRel(
						commercePricingClass.getCommercePricingClassId(),
						cpDefinition.getCPDefinitionId(), serviceContext);
			}
		}

		_cpDefinitionService.updateCPDefinitionAccountGroupFilter(
			cpDefinition.getCPDefinitionId(),
			GetterUtil.getBoolean(
				product.getProductAccountGroupFilter(),
				cpDefinition.isAccountGroupFilterEnabled()));

		CPType cpType = _cpTypeRegistry.getCPType(
			cpDefinition.getProductTypeName());

		if (cpType == null) {
			return cpDefinition;
		}

		// Product types

		Diagram diagram = product.getDiagram();
		MappedProduct[] mappedProducts = product.getMappedProducts();
		Pin[] pins = product.getPins();

		if ((diagram != null) || (mappedProducts != null) || (pins != null)) {
			if (CSDiagramCPTypeConstants.NAME.equals(cpType.getName())) {
				if (diagram != null) {
					DiagramUtil.addOrUpdateCSDiagramSetting(
						contextCompany.getCompanyId(),
						_cpAttachmentFileEntryService,
						cpDefinition.getCPDefinitionId(),
						_cpDefinitionOptionRelService,
						_cpDefinitionOptionValueRelService, _cpOptionService,
						_csDiagramSettingService, diagram,
						cpDefinition.getGroupId(),
						contextAcceptLanguage.getPreferredLocale(),
						_serviceContextHelper, _uniqueFileNameProvider);
				}

				if (mappedProducts != null) {
					_csDiagramEntryService.deleteCSDiagramEntries(
						cpDefinition.getCPDefinitionId());

					for (MappedProduct mappedProduct : mappedProducts) {
						MappedProductUtil.addOrUpdateCSDiagramEntry(
							contextCompany.getCompanyId(),
							cpDefinition.getCPDefinitionId(),
							_cpDefinitionService, _cpInstanceService,
							_csDiagramEntryService, cpDefinition.getGroupId(),
							contextAcceptLanguage.getPreferredLocale(),
							mappedProduct, _serviceContextHelper);
					}
				}

				if (pins != null) {
					_csDiagramPinService.deleteCSDiagramPins(
						cpDefinition.getCPDefinitionId());

					for (Pin pin : pins) {
						PinUtil.addOrUpdateCSDiagramPin(
							cpDefinition.getCPDefinitionId(),
							_csDiagramPinService, pin);
					}
				}
			}
			else {
				throw new CPDefinitionProductTypeNameException();
			}
		}

		GroupedProduct[] groupedProducts = product.getGroupedProducts();

		if (groupedProducts != null) {
			if (GroupedCPTypeConstants.NAME.equals(cpType.getName())) {
				for (GroupedProduct groupedProduct : groupedProducts) {
					GroupedProductUtil.addOrUpdateCPDefinitionGroupedEntry(
						cpDefinition, _cpDefinitionGroupedEntryService,
						_cpDefinitionService, groupedProduct,
						_serviceContextHelper.getServiceContext(
							cpDefinition.getGroupId()));
				}
			}
			else {
				throw new CPDefinitionProductTypeNameException();
			}
		}

		ProductVirtualSettings productVirtualSettings =
			product.getProductVirtualSettings();

		if (productVirtualSettings != null) {
			if (VirtualCPTypeConstants.NAME.equals(cpType.getName())) {
				ProductVirtualSettingsUtil.addOrUpdateProductVirtualSettings(
					cpDefinition, productVirtualSettings,
					_cpDefinitionVirtualSettingService,
					_cpdVirtualSettingFileEntryService, _dlAppService,
					_groupService, _journalArticleService,
					_repositoryLocalService, _uniqueFileNameProvider,
					serviceContext);
			}
			else {
				throw new CPDefinitionProductTypeNameException();
			}
		}

		return cpDefinition;
	}

	private CPDefinition _updateProduct(
			CPDefinition cpDefinition, Product product)
		throws Exception {

		boolean publish = false;

		ServiceContext serviceContext = _serviceContextHelper.getServiceContext(
			cpDefinition.getGroupId());

		int productStatus = GetterUtil.getInteger(product.getProductStatus());

		if (productStatus == WorkflowConstants.STATUS_DRAFT) {
			serviceContext.setWorkflowAction(
				WorkflowConstants.ACTION_SAVE_DRAFT);
		}
		else if (_isPublishedCPDefinitionVersionable(cpDefinition)) {
			publish = true;

			serviceContext.setWorkflowAction(
				WorkflowConstants.ACTION_SAVE_DRAFT);
		}

		String[] assetTagNames = product.getTags();

		if (assetTagNames == null) {
			assetTagNames = transformToArray(
				_assetTagService.getTags(
					cpDefinition.getModelClassName(),
					cpDefinition.getCPDefinitionId()),
				AssetTag::getName, String.class);
		}

		serviceContext.setAssetTagNames(assetTagNames);

		serviceContext.setExpandoBridgeAttributes(
			_getExpandoBridgeAttributes(
				CPDefinition.class.getName(), product.getCustomFields()));

		Category[] categories = product.getCategories();

		if (categories == null) {
			serviceContext.setAssetCategoryIds(
				_assetCategoryLocalService.getCategoryIds(
					cpDefinition.getModelClassName(),
					cpDefinition.getCPDefinitionId()));
		}
		else {
			serviceContext.setAssetCategoryIds(
				transformToLongArray(
					Arrays.asList(categories),
					category -> {
						if (Validator.isNull(
								category.getExternalReferenceCode())) {

							return category.getId();
						}

						AssetCategory assetCategory =
							_assetCategoryLocalService.
								fetchAssetCategoryByExternalReferenceCode(
									category.getExternalReferenceCode(),
									contextCompany.getGroupId());

						if ((assetCategory == null) &&
							LazyReferencingThreadLocal.isEnabled()) {

							assetCategory =
								AssetCategoryUtil.getOrAddEmptyAssetCategory(
									_assetCategoryLocalService,
									_assetCategoryService,
									_assetVocabularyService,
									category.getExternalReferenceCode(),
									contextCompany.getGroupId(),
									category.
										getVocabularyExternalReferenceCode());
						}

						return assetCategory.getCategoryId();
					}));
		}

		Map<String, String> nameMap = product.getName();

		if ((cpDefinition != null) && (nameMap == null)) {
			nameMap = LanguageUtils.getLanguageIdMap(cpDefinition.getNameMap());
		}

		Map<String, String> shortDescriptionMap = product.getShortDescription();

		if ((cpDefinition != null) && (shortDescriptionMap == null)) {
			shortDescriptionMap = LanguageUtils.getLanguageIdMap(
				cpDefinition.getShortDescriptionMap());
		}

		Map<String, String> descriptionMap = product.getDescription();

		if ((cpDefinition != null) && (descriptionMap == null)) {
			descriptionMap = LanguageUtils.getLanguageIdMap(
				cpDefinition.getDescriptionMap());
		}

		Map<String, String> urlTitleMap = product.getUrls();

		if ((cpDefinition != null) && (urlTitleMap == null)) {
			urlTitleMap = LanguageUtils.getLanguageIdMap(
				cpDefinition.getUrlTitleMap());
		}

		Map<String, String> metaTitleMap = product.getMetaTitle();

		if ((cpDefinition != null) && (metaTitleMap == null)) {
			metaTitleMap = LanguageUtils.getLanguageIdMap(
				cpDefinition.getMetaTitleMap());
		}

		Map<String, String> metaDescriptionMap = product.getMetaDescription();

		if ((cpDefinition != null) && (metaDescriptionMap == null)) {
			metaDescriptionMap = LanguageUtils.getLanguageIdMap(
				cpDefinition.getMetaDescriptionMap());
		}

		Map<String, String> metaKeywordsMap = product.getMetaKeyword();

		if ((cpDefinition != null) && (metaKeywordsMap == null)) {
			metaKeywordsMap = LanguageUtils.getLanguageIdMap(
				cpDefinition.getMetaKeywordsMap());
		}

		DateConfig displayDateConfig = new DateConfig(
			DateConfigUtil.convertDateToCalendar(
				GetterUtil.getDate(
					product.getDisplayDate(),
					DateFormatFactoryUtil.getDate(
						contextAcceptLanguage.getPreferredLocale(),
						contextUser.getTimeZone()),
					cpDefinition.getDisplayDate())));
		DateConfig expirationDateConfig = DateConfig.toExpirationDateConfig(
			GetterUtil.getDate(
				product.getExpirationDate(),
				DateFormatFactoryUtil.getDate(
					contextAcceptLanguage.getPreferredLocale(),
					contextUser.getTimeZone()),
				cpDefinition.getExpirationDate()),
			contextUser.getTimeZone());

		cpDefinition = _getCPDefinition(cpDefinition, serviceContext);

		cpDefinition = _cpDefinitionService.updateCPDefinition(
			cpDefinition.getCPDefinitionId(), cpDefinition.getCPTaxCategoryId(),
			GetterUtil.getBoolean(
				product.getProductAccountGroupFilter(),
				cpDefinition.isAccountGroupFilterEnabled()),
			GetterUtil.getBoolean(
				product.getProductChannelFilter(),
				cpDefinition.isChannelFilterEnabled()),
			cpDefinition.getDDMStructureKey(), cpDefinition.getDepth(),
			LanguageUtils.getLocalizedMap(descriptionMap),
			displayDateConfig.getDay(), displayDateConfig.getHour(),
			displayDateConfig.getMinute(), displayDateConfig.getMonth(),
			displayDateConfig.getYear(), expirationDateConfig.getDay(),
			expirationDateConfig.getHour(), expirationDateConfig.getMinute(),
			expirationDateConfig.getMonth(), expirationDateConfig.getYear(),
			cpDefinition.isFreeShipping(), cpDefinition.getHeight(),
			cpDefinition.isIgnoreSKUCombinations(),
			LanguageUtils.getLocalizedMap(metaDescriptionMap),
			LanguageUtils.getLocalizedMap(metaKeywordsMap),
			LanguageUtils.getLocalizedMap(metaTitleMap),
			LanguageUtils.getLocalizedMap(nameMap),
			GetterUtil.get(
				product.getNeverExpire(),
				cpDefinition.getExpirationDate() == null),
			true, cpDefinition.isShipSeparately(), cpDefinition.isShippable(),
			cpDefinition.getShippingExtraPrice(),
			LanguageUtils.getLocalizedMap(shortDescriptionMap),
			cpDefinition.isTaxExempt(), cpDefinition.isTelcoOrElectronics(),
			LanguageUtils.getLocalizedMap(urlTitleMap),
			cpDefinition.getWeight(), cpDefinition.getWidth(), serviceContext);

		if (!Validator.isBlank(product.getExternalReferenceCode())) {
			_cpDefinitionService.updateExternalReferenceCode(
				cpDefinition.getCPDefinitionId(),
				product.getExternalReferenceCode());
		}

		Map<String, ?> expando = product.getExpando();

		if (MapUtil.isNotEmpty(expando)) {
			ExpandoUtil.updateExpando(
				serviceContext.getCompanyId(), CPDefinition.class,
				cpDefinition.getPrimaryKey(), expando);
		}

		cpDefinition = _updateNestedResources(
			product, cpDefinition, serviceContext);

		if ((product.getActive() != null) && !product.getActive()) {
			Map<String, Serializable> workflowContext = new HashMap<>();

			_cpDefinitionService.updateStatus(
				cpDefinition.getCPDefinitionId(),
				WorkflowConstants.STATUS_INACTIVE, serviceContext,
				workflowContext);
		}
		else if (publish && (productStatus != WorkflowConstants.STATUS_DRAFT)) {
			serviceContext.setWorkflowAction(WorkflowConstants.ACTION_PUBLISH);

			cpDefinition = WorkflowHandlerRegistryUtil.startWorkflowInstance(
				cpDefinition.getCompanyId(), cpDefinition.getGroupId(),
				contextUser.getUserId(), CPDefinition.class.getName(),
				cpDefinition.getCPDefinitionId(), cpDefinition, serviceContext,
				new HashMap<>());
		}

		return cpDefinition;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ProductResourceImpl.class);

	@Reference
	private AccountGroupRelLocalService _accountGroupRelLocalService;

	@Reference
	private AccountGroupRelService _accountGroupRelService;

	@Reference
	private AccountGroupService _accountGroupService;

	@Reference
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Reference
	private AssetCategoryService _assetCategoryService;

	@Reference
	private AssetTagService _assetTagService;

	@Reference
	private AssetVocabularyService _assetVocabularyService;

	@Reference
	private CProductLocalService _cProductLocalService;

	@Reference
	private ClassNameLocalService _classNameLocalService;

	@Reference
	private CommerceAvailabilityEstimateService
		_commerceAvailabilityEstimateService;

	@Reference
	private CommerceCatalogLocalService _commerceCatalogLocalService;

	@Reference
	private CommerceCatalogService _commerceCatalogService;

	@Reference
	private CommerceChannelRelService _commerceChannelRelService;

	@Reference
	private CommerceChannelService _commerceChannelService;

	@Reference
	private CommerceCurrencyService _commerceCurrencyService;

	@Reference
	private CommercePriceEntryLocalService _commercePriceEntryLocalService;

	@Reference
	private CommercePriceEntryService _commercePriceEntryService;

	@Reference
	private CommercePriceListLocalService _commercePriceListLocalService;

	@Reference
	private CommercePricingClassCPDefinitionRelLocalService
		_commercePricingClassCPDefinitionRelLocalService;

	@Reference
	private CommercePricingClassCPDefinitionRelService
		_commercePricingClassCPDefinitionRelService;

	@Reference
	private CommercePricingClassService _commercePricingClassService;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private CPAttachmentFileEntryService _cpAttachmentFileEntryService;

	@Reference
	private CPConfigurationEntryService _cpConfigurationEntryService;

	@Reference
	private CPDefinitionGroupedEntryService _cpDefinitionGroupedEntryService;

	@Reference
	private CPDefinitionInventoryService _cpDefinitionInventoryService;

	@Reference
	private CPDefinitionLinkService _cpDefinitionLinkService;

	@Reference(
		target = "(model.class.name=com.liferay.commerce.product.model.CPDefinition)"
	)
	private ModelResourcePermission<CPDefinition>
		_cpDefinitionModelResourcePermission;

	@Reference
	private CPDefinitionOptionRelService _cpDefinitionOptionRelService;

	@Reference
	private CPDefinitionOptionValueRelService
		_cpDefinitionOptionValueRelService;

	@Reference
	private CPDefinitionService _cpDefinitionService;

	@Reference
	private CPDefinitionSpecificationOptionValueService
		_cpDefinitionSpecificationOptionValueService;

	@Reference
	private CPDefinitionVirtualSettingService
		_cpDefinitionVirtualSettingService;

	@Reference
	private CPInstanceService _cpInstanceService;

	@Reference
	private CPInstanceUnitOfMeasureService _cpInstanceUnitOfMeasureService;

	@Reference
	private CPOptionCategoryService _cpOptionCategoryService;

	@Reference
	private CPOptionService _cpOptionService;

	@Reference
	private CPSpecificationOptionService _cpSpecificationOptionService;

	@Reference
	private CPTaxCategoryService _cpTaxCategoryService;

	@Reference
	private CPTypeRegistry _cpTypeRegistry;

	@Reference
	private CPDAvailabilityEstimateService _cpdAvailabilityEstimateService;

	@Reference
	private CPDVirtualSettingFileEntryService
		_cpdVirtualSettingFileEntryService;

	@Reference
	private CSDiagramEntryService _csDiagramEntryService;

	@Reference
	private CSDiagramPinService _csDiagramPinService;

	@Reference
	private CSDiagramSettingService _csDiagramSettingService;

	@Reference
	private DLAppLocalService _dlAppLocalService;

	@Reference
	private DLAppService _dlAppService;

	@Reference(
		target = "(model.class.name=com.liferay.document.library.kernel.model.DLFileEntry)"
	)
	private ModelResourcePermission<DLFileEntry>
		_dlFileEntryModelResourcePermission;

	@Reference
	private DTOConverterRegistry _dtoConverterRegistry;

	@Reference
	private ExpandoColumnLocalService _expandoColumnLocalService;

	@Reference
	private ExpandoTableLocalService _expandoTableLocalService;

	@Reference
	private FriendlyURLEntryLocalService _friendlyURLEntryLocalService;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private GroupService _groupService;

	@Reference
	private JournalArticleService _journalArticleService;

	@Reference
	private Portal _portal;

	@Reference(
		target = "(component.name=com.liferay.headless.commerce.admin.catalog.internal.dto.v1_0.converter.ProductDTOConverter)"
	)
	private DTOConverter<CPDefinition, Product> _productDTOConverter;

	@Reference
	private RepositoryLocalService _repositoryLocalService;

	@Reference
	private ServiceContextHelper _serviceContextHelper;

	@Reference
	private UniqueFileNameProvider _uniqueFileNameProvider;

}