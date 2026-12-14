/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.catalog.resource.v1_0.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountGroup;
import com.liferay.account.service.AccountGroupLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.service.CommerceCurrencyLocalService;
import com.liferay.commerce.pricing.model.CommercePricingClass;
import com.liferay.commerce.pricing.service.CommercePricingClassLocalService;
import com.liferay.commerce.product.configuration.CProductVersionConfiguration;
import com.liferay.commerce.product.constants.CPConstants;
import com.liferay.commerce.product.model.CPAttachmentFileEntry;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CPInstance;
import com.liferay.commerce.product.model.CPOption;
import com.liferay.commerce.product.model.CPOptionCategory;
import com.liferay.commerce.product.model.CPSpecificationOption;
import com.liferay.commerce.product.model.CProduct;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.service.CPAttachmentFileEntryLocalService;
import com.liferay.commerce.product.service.CPDefinitionLocalService;
import com.liferay.commerce.product.service.CommerceCatalogLocalServiceUtil;
import com.liferay.commerce.product.test.util.CPDefinitionTestUtil;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.product.type.grouped.constants.GroupedCPTypeConstants;
import com.liferay.commerce.product.type.simple.constants.SimpleCPTypeConstants;
import com.liferay.commerce.product.type.virtual.constants.VirtualCPTypeConstants;
import com.liferay.commerce.shop.by.diagram.constants.CSDiagramCPTypeConstants;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.exportimport.test.util.LazyReferencingTestUtil;
import com.liferay.friendly.url.model.FriendlyURLEntry;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.headless.batch.engine.client.http.HttpInvoker;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.Attachment;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.Category;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.Creator;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.Diagram;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.GroupedProduct;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.Product;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.ProductAccountGroup;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.ProductChannel;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.ProductConfiguration;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.ProductOption;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.ProductOptionValue;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.ProductProductGroup;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.ProductShippingConfiguration;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.ProductSpecification;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.ProductTaxConfiguration;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.ProductVirtualSettings;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.ProductVirtualSettingsFileEntry;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.Sku;
import com.liferay.headless.commerce.admin.catalog.client.pagination.Page;
import com.liferay.headless.commerce.admin.catalog.client.pagination.Pagination;
import com.liferay.headless.commerce.admin.catalog.client.problem.Problem;
import com.liferay.headless.commerce.admin.catalog.client.resource.v1_0.ProductResource;
import com.liferay.headless.commerce.core.util.LanguageUtils;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectField;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.lang.CentralizedThreadLocal;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.SystemEvent;
import com.liferay.portal.kernel.model.SystemEventConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.FileVersion;
import com.liferay.portal.kernel.search.IndexStatusManagerThreadLocal;
import com.liferay.portal.kernel.search.Indexer;
import com.liferay.portal.kernel.search.IndexerRegistryUtil;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.SystemEventLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.HTTPTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Application;
import jakarta.ws.rs.core.MediaType;

import java.math.BigDecimal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Zoltán Takács
 * @author Crescenzo Rega
 */
@RunWith(Arquillian.class)
public class ProductResourceTest extends BaseProductResourceTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		User user = UserTestUtil.addUser(testCompany);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(testCompany.getGroupId());

		_accountGroup = _accountGroupLocalService.addAccountGroup(
			StringPool.BLANK, user.getUserId(), null,
			RandomTestUtil.randomString(), serviceContext);

		_accountGroup.setDefaultAccountGroup(false);
		_accountGroup.setType(AccountConstants.ACCOUNT_GROUP_TYPE_STATIC);

		_accountGroup = _accountGroupLocalService.updateAccountGroup(
			_accountGroup);

		_commerceCatalog = CommerceCatalogLocalServiceUtil.addCommerceCatalog(
			RandomTestUtil.randomString(), 0, RandomTestUtil.randomString(),
			"USD", LocaleUtil.toLanguageId(LocaleUtil.US), false,
			serviceContext);

		CommerceCurrency commerceCurrency =
			_commerceCurrencyLocalService.addCommerceCurrency(
				RandomTestUtil.randomString(), user.getUserId(),
				RandomTestUtil.randomString(),
				RandomTestUtil.randomLocaleStringMap(),
				RandomTestUtil.randomString(), BigDecimal.ONE,
				RandomTestUtil.randomLocaleStringMap(), 2, 2, "HALF_EVEN",
				false, RandomTestUtil.nextDouble(), true);

		_commerceChannel = CommerceTestUtil.addCommerceChannel(
			testGroup.getGroupId(), commerceCurrency.getCode());

		_commercePricingClass =
			_commercePricingClassLocalService.addCommercePricingClass(
				user.getUserId(), RandomTestUtil.randomLocaleStringMap(), null,
				serviceContext);
		_cpOptionCategory = CPTestUtil.addCPOptionCategory(
			testGroup.getGroupId());
		_cpSpecificationOption = CPTestUtil.addCPSpecificationOption(
			testGroup.getGroupId(), true);
	}

	@After
	@Override
	public void tearDown() throws Exception {
		super.tearDown();

		List<CPDefinition> cpDefinitions =
			_cpDefinitionLocalService.getCPDefinitions(
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		for (CPDefinition cpDefinition : cpDefinitions) {
			_cpDefinitionLocalService.deleteCPDefinition(cpDefinition);
		}
	}

	@Override
	@Test
	public void testBatchEngineDeleteImportTask() throws Exception {
		_testBatchEngineDeleteImportTaskByExternalReferenceCode();
	}

	@Ignore
	@Override
	@Test
	public void testDeleteProduct() throws Exception {
	}

	@Ignore
	@Override
	@Test
	public void testDeleteProductBatch() throws Exception {
	}

	@Override
	@Test
	public void testDeleteProductByExternalReferenceCode() throws Exception {
		super.testDeleteProductByExternalReferenceCode();

		_testDeleteProductByExternalReferenceCodeWithSystemEvent();
	}

	@Ignore
	@Override
	@Test
	public void testDeleteProductByExternalReferenceCodeByVersion()
		throws Exception {
	}

	@Ignore
	@Override
	@Test
	public void testDeleteProductByVersion() throws Exception {
	}

	@Ignore
	@Override
	@Test
	public void testGetProduct() throws Exception {
	}

	@Override
	@Test
	public void testGetProductByExternalReferenceCode() throws Exception {
		super.testGetProductByExternalReferenceCode();

		_testGetProductByExternalReferenceCodeWithNestedProductOptionValues();
	}

	@Ignore
	@Override
	@Test
	public void testGetProductByExternalReferenceCodeByVersion()
		throws Exception {
	}

	@Ignore
	@Override
	@Test
	public void testGetProductByVersion() throws Exception {
	}

	@Override
	@Test
	public void testGetProductsPage() throws Exception {
		_testGetProductsPage();
		_testGetProductsPageWithChannelFilter();
		_testGetProductsPageWithFilter();
		_testGetProductsPageWithSearch();
		_testGetProductsPageWithStaleDocument();
	}

	@Ignore
	@Override
	@Test
	public void testGetProductsPageWithFilterStringEquals() throws Exception {
	}

	@Ignore
	@Override
	@Test
	public void testGetProductsPageWithSortDateTime() throws Exception {
	}

	@Ignore
	@Override
	@Test
	public void testGetProductsPageWithSortInteger() throws Exception {
	}

	@Ignore
	@Override
	@Test
	public void testGetProductsPageWithSortString() throws Exception {
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLDeleteProduct() throws Exception {
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLDeleteProductByVersion() throws Exception {
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetProduct() throws Exception {
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetProductByExternalReferenceCodeByVersion()
		throws Exception {

		super.testGraphQLGetProductByExternalReferenceCodeByVersion();
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetProductByVersion() throws Exception {
		super.testGraphQLGetProductByVersion();
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetProductsPage() throws Exception {
	}

	@Override
	@Test
	public void testPatchProduct() throws Exception {
		Product postProduct = _testPatchProduct_addProduct();

		Product randomPatchProduct = randomProduct();

		productResource.patchProduct(
			postProduct.getProductId(), randomPatchProduct);

		Product getProduct = productResource.getProduct(
			postProduct.getProductId());

		Product expectedPatchProduct = postProduct.clone();

		BaseProductResourceTestCase.BeanTestUtil.copyProperties(
			randomPatchProduct, expectedPatchProduct);

		assertEquals(expectedPatchProduct, getProduct);

		assertValid(getProduct);

		randomPatchProduct = randomProduct();

		productResource.patchProductByExternalReferenceCode(
			getProduct.getExternalReferenceCode(), randomPatchProduct);

		getProduct = productResource.getProduct(postProduct.getProductId());

		BaseProductResourceTestCase.BeanTestUtil.copyProperties(
			randomPatchProduct, expectedPatchProduct);

		assertEquals(expectedPatchProduct, getProduct);

		assertValid(getProduct);

		randomPatchProduct = randomProduct();

		randomPatchProduct.setExpirationDate(
			randomPatchProduct.getDisplayDate());
		randomPatchProduct.setNeverExpire(false);

		postProduct = testPostProduct_addProduct(randomPatchProduct);

		randomPatchProduct.setExpirationDate((Date)null);
		randomPatchProduct.setDisplayDate((Date)null);

		productResource.patchProduct(
			postProduct.getProductId(), randomPatchProduct);

		getProduct = productResource.getProduct(postProduct.getProductId());

		Assert.assertNotNull(getProduct.getDisplayDate());
		Assert.assertEquals(
			getProduct.getDisplayDate(), postProduct.getDisplayDate());
		Assert.assertNotNull(getProduct.getExpirationDate());
		Assert.assertEquals(
			getProduct.getExpirationDate(), postProduct.getExpirationDate());

		_testPatchProductWithInvalidCommerceCatalog();
		_testPatchProductWithNegativeValue("cost");
		_testPatchProductWithNegativeValue("depth");
		_testPatchProductWithNegativeValue("height");
		_testPatchProductWithNegativeValue("price");
		_testPatchProductWithNegativeValue("promo price");
		_testPatchProductWithNegativeValue("weight");
		_testPatchProductWithNegativeValue("width");
		_testPatchProductWithObjectField();
		_testPatchProductWithProductVersioning();
	}

	@Override
	@Test
	public void testPatchProductByExternalReferenceCode() throws Exception {
		super.testPatchProductByExternalReferenceCode();

		_testPatchProductByExternalReferenceCodeBatch();
		_testPatchProductByExternalReferenceCodeWithOptionExternalReferenceCode();
	}

	@Override
	@Test
	public void testPostProduct() throws Exception {
		super.testPostProduct();

		Product randomProduct = randomProduct();

		randomProduct.setCatalogExternalReferenceCode(
			_commerceCatalog.getExternalReferenceCode());
		randomProduct.setCatalogId((Long)null);

		Product postProduct = testPostProduct_addProduct(randomProduct);

		Product getProduct = productResource.getProduct(
			postProduct.getProductId());

		Product expectedPostProduct = postProduct.clone();

		BaseProductResourceTestCase.BeanTestUtil.copyProperties(
			postProduct, expectedPostProduct);

		assertEquals(expectedPostProduct, getProduct);

		assertValid(getProduct);

		_testPostProductAttachmentWithLazyReferencingEnabled();
		_testPostProductProductShippingConfigurationFromProductConfiguration();
		_testPostProductProductTaxConfigurationFromProductConfiguration();
		_testPostProductVirtual();
		_testPostProductVirtualWithLazyReferencingEnabled();
		_testPostProductWithCategoriesWhenLazyReferencingEnabled();
		_testPostProductWithCreator();
		_testPostProductWithDiagramImageExternalReferenceCode();
		_testPostProductWithGroupedProducts();
		_testPostProductWithImagesByURL();
		_testPostProductWithImagesWhenProductStatusIsDraft();
		_testPostProductWithLazyReferencedEntryProduct();
		_testPostProductWithLazyReferencingDisabled();
		_testPostProductWithLazyReferencingEnabled();
		_testPostProductWithProductAccountGroupExternalReferenceCode();
		_testPostProductWithProductChannelExternalReferenceCode();
		_testPostProductWithProductGroupExternalReferenceCode();
		_testPostProductWithTermsOfUseJournalArticleExternalReferenceCode();
		_testPostProductWithTermsOfUseJournalArticleGroupExternalReferenceCode();
		_testPostProductWithWorkflowSingleApprover();
	}

	@Override
	@Test
	public void testPutProductByExternalReferenceCode() throws Exception {
		_testPutProductByExternalReferenceCodeBatch();
		_testPutProductByExternalReferenceCodeWithFutureDisplayDate();
		_testPutProductByExternalReferenceCodeWithGroupedProducts();
		_testPutProductByExternalReferenceCodeWithInvalidCommerceCatalog();

		_testPutProductByExternalReferenceCodeWithURLsWhenImportInProcess();
	}

	@Ignore
	@Override
	@Test
	public void testVulcanCRUDItemDelegateGetItem() throws Exception {
	}

	public static class TestApplication extends Application {

		public int getCount() {
			return _count.get();
		}

		@GET
		@Path("/image.png")
		@Produces(MediaType.APPLICATION_OCTET_STREAM)
		public byte[] getImage() {
			_count.incrementAndGet();

			return RandomTestUtil.randomBytes();
		}

		@Override
		public Set<Object> getSingletons() {
			return Collections.singleton(this);
		}

		private final AtomicInteger _count = new AtomicInteger();

	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {
			"active", "catalogId", "description", "externalReferenceCode",
			"name", "productType", "shortDescription"
		};
	}

	@Override
	protected String[] getIgnoredEntityFieldNames() {
		return new String[] {"name", "productType"};
	}

	@Override
	protected Product randomProduct() throws Exception {
		return new Product() {
			{
				active = true;
				catalogId = _commerceCatalog.getCommerceCatalogId();
				description = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				name = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
				productType = SimpleCPTypeConstants.NAME;
				shortDescription = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
			}
		};
	}

	@Override
	protected Product testDeleteProduct_addProduct() throws Exception {
		return productResource.postProduct(randomProduct());
	}

	@Override
	protected Product testDeleteProductByExternalReferenceCode_addProduct()
		throws Exception {

		return productResource.postProduct(randomProduct());
	}

	@Override
	protected Product testGetProduct_addProduct() throws Exception {
		return productResource.postProduct(randomProduct());
	}

	@Override
	protected Product testGetProductByExternalReferenceCode_addProduct()
		throws Exception {

		return productResource.postProduct(randomProduct());
	}

	@Override
	protected Product testGetProductsPage_addProduct(Product product)
		throws Exception {

		return productResource.postProduct(product);
	}

	@Override
	protected Product testGraphQLProduct_addProduct() throws Exception {
		return productResource.postProduct(randomProduct());
	}

	@Override
	protected Product testPatchProductByExternalReferenceCode_addProduct()
		throws Exception {

		return productResource.postProduct(randomProduct());
	}

	@Override
	protected Product testPostProduct_addProduct(Product product)
		throws Exception {

		return productResource.postProduct(product);
	}

	@Override
	protected Product testPostProductByExternalReferenceCodeClone_addProduct(
			Product product)
		throws Exception {

		return productResource.postProduct(product);
	}

	@Override
	protected Product testPostProductClone_addProduct(Product product)
		throws Exception {

		return productResource.postProduct(product);
	}

	private CommerceCatalog _addCommerceCatalog() throws Exception {
		CommerceCatalog commerceCatalog =
			CommerceCatalogLocalServiceUtil.addCommerceCatalog(
				RandomTestUtil.randomString(), 0, RandomTestUtil.randomString(),
				"USD", LocaleUtil.toLanguageId(LocaleUtil.US), false,
				ServiceContextTestUtil.getServiceContext(
					testCompany.getGroupId()));

		_commerceCatalogs.add(commerceCatalog);

		return commerceCatalog;
	}

	private void _assertProblemException(
			String expectedStatus, Product product,
			UnsafeConsumer<Product, Exception> unsafeConsumer)
		throws Exception {

		Problem.ProblemException problemException = Assert.assertThrows(
			Problem.ProblemException.class,
			() -> unsafeConsumer.accept(product));

		Problem problem = problemException.getProblem();

		Assert.assertEquals(expectedStatus, problem.getStatus());
	}

	private ProductResource _getProductResource(String nestedFields)
		throws Exception {

		User adminUser = UserTestUtil.getAdminUser(testCompany.getCompanyId());

		return ProductResource.builder(
		).authentication(
			adminUser.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD
		).locale(
			LocaleUtil.getDefault()
		).parameters(
			"nestedFields", nestedFields
		).build();
	}

	private ProductVirtualSettings _postProductWithTermsOfUse(
			String groupExternalReferenceCode, JournalArticle journalArticle)
		throws Exception {

		ProductResource productResource = _getProductResource(
			"productVirtualSettings");

		Product product = productResource.postProduct(
			new Product() {
				{
					active = true;
					catalogId = _commerceCatalog.getCommerceCatalogId();
					externalReferenceCode = StringUtil.toLowerCase(
						RandomTestUtil.randomString());
					name = LanguageUtils.getLanguageIdMap(
						RandomTestUtil.randomLocaleStringMap());
					productType = VirtualCPTypeConstants.NAME;
					productVirtualSettings = new ProductVirtualSettings() {
						{
							duration = RandomTestUtil.randomLong();
							maxUsages = RandomTestUtil.randomInt();
							termsOfUseJournalArticleExternalReferenceCode =
								journalArticle.getExternalReferenceCode();
							termsOfUseJournalArticleGroupExternalReferenceCode =
								groupExternalReferenceCode;
							termsOfUseRequired = true;
							url = "http://www.example.com/download";
						}
					};
				}
			});

		return product.getProductVirtualSettings();
	}

	private Product _randomProductWithChannel(CommerceChannel commerceChannel)
		throws Exception {

		Product product = randomProduct();

		product.setProductChannelFilter(true);
		product.setProductChannels(
			new ProductChannel[] {
				new ProductChannel() {
					{
						externalReferenceCode =
							commerceChannel.getExternalReferenceCode();
					}
				}
			});

		return product;
	}

	private Product _randomProductWithEmptyCatalog() throws Exception {
		Product product = randomProduct();

		product.setCatalogCurrencyCode(
			_commerceCatalog.getCommerceCurrencyCode());
		product.setCatalogExternalReferenceCode(
			StringUtil.toLowerCase(RandomTestUtil.randomString()));
		product.setCatalogId((Long)null);

		return product;
	}

	private Product _randomProductWithProductConfiguration() {
		return new Product() {
			{
				active = true;
				catalogId = _commerceCatalog.getCommerceCatalogId();
				description = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				name = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
				productConfiguration = new ProductConfiguration() {
					{
						externalReferenceCode = RandomTestUtil.randomString();
						id = RandomTestUtil.randomLong();
						productShippingConfiguration =
							new ProductShippingConfiguration() {
								{
									depth = BigDecimal.valueOf(10D);
									freeShipping = true;
									height = BigDecimal.valueOf(10D);
									shippable = false;
									shippingExtraPrice = BigDecimal.valueOf(
										10D);
									shippingSeparately = true;
									weight = BigDecimal.valueOf(10D);
									width = BigDecimal.valueOf(10D);
								}
							};
						productTaxConfiguration =
							new ProductTaxConfiguration() {
								{
									id = 12345L;
									taxable = false;
								}
							};
					}
				};
				productType = SimpleCPTypeConstants.NAME;
				shortDescription = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
			}
		};
	}

	private Product _randomProductWithProductSpecification(
			String specificationValue)
		throws Exception {

		return new Product() {
			{
				active = true;
				catalogId = _commerceCatalog.getCommerceCatalogId();
				description = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				name = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
				productSpecifications = new ProductSpecification[] {
					new ProductSpecification() {
						{
							externalReferenceCode =
								RandomTestUtil.randomString();
							label = LanguageUtils.getLanguageIdMap(
								RandomTestUtil.randomLocaleStringMap());
							optionCategoryExternalReferenceCode =
								_cpOptionCategory.getExternalReferenceCode();
							priority = RandomTestUtil.randomDouble();
							specificationKey = _cpSpecificationOption.getKey();
							value = LanguageUtils.getLanguageIdMap(
								HashMapBuilder.put(
									LocaleUtil.getDefault(), specificationValue
								).build());
						}
					}
				};
				productType = SimpleCPTypeConstants.NAME;
				shortDescription = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
			}
		};
	}

	private Product _randomProductWithSku() throws Exception {
		return new Product() {
			{
				active = true;
				catalogId = _commerceCatalog.getCommerceCatalogId();
				description = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				name = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
				productType = SimpleCPTypeConstants.NAME;
				shortDescription = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
				skus = new Sku[] {
					new Sku() {
						{
							cost = BigDecimal.valueOf(
								RandomTestUtil.randomDouble());
							depth = RandomTestUtil.randomDouble();
							discontinued = false;
							discontinuedDate = RandomTestUtil.nextDate();
							displayDate = RandomTestUtil.nextDate();
							expirationDate = RandomTestUtil.nextDate();
							externalReferenceCode = StringUtil.toLowerCase(
								RandomTestUtil.randomString());
							gtin = "test";
							height = RandomTestUtil.randomDouble();
							inventoryLevel = RandomTestUtil.randomInt();
							manufacturerPartNumber = StringUtil.toLowerCase(
								RandomTestUtil.randomString());
							neverExpire = true;
							price = BigDecimal.valueOf(
								RandomTestUtil.randomDouble());
							promoPrice = BigDecimal.valueOf(
								RandomTestUtil.randomDouble());
							published = true;
							purchasable = true;
							sku = StringUtil.toLowerCase(
								RandomTestUtil.randomString());
							unspsc = StringUtil.toLowerCase(
								RandomTestUtil.randomString());
							weight = RandomTestUtil.randomDouble();
							width = RandomTestUtil.randomDouble();
						}
					}
				};
			}
		};
	}

	private ServiceRegistration<Application> _registerTestApplication(
		TestApplication testApplication) {

		Bundle bundle = FrameworkUtil.getBundle(ProductResourceTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		return bundleContext.registerService(
			Application.class, testApplication,
			HashMapDictionaryBuilder.<String, Object>put(
				"liferay.access.control.disable", true
			).put(
				"liferay.auth.verifier", false
			).put(
				"liferay.oauth2", false
			).put(
				"osgi.jaxrs.application.base", "/test-product"
			).put(
				"osgi.jaxrs.name",
				"Liferay.Headless.Commerce.Admin.Catalog.Product.Test"
			).build());
	}

	private SafeCloseable _setPortletImportInProcessWithSafeCloseable(
		boolean portletImportInProcess) {

		CentralizedThreadLocal<Boolean> centralizedThreadLocal =
			ReflectionTestUtil.getFieldValue(
				ExportImportThreadLocal.class, "_portletImportInProcess");

		Boolean originalPortletImportInProcess = centralizedThreadLocal.get();

		centralizedThreadLocal.set(portletImportInProcess);

		Supplier<Boolean> originalSupplier =
			ReflectionTestUtil.getAndSetFieldValue(
				centralizedThreadLocal, "_supplier",
				() -> portletImportInProcess);

		return () -> {
			centralizedThreadLocal.set(originalPortletImportInProcess);

			ReflectionTestUtil.setFieldValue(
				centralizedThreadLocal, "_supplier", originalSupplier);
		};
	}

	private void _testBatchEngineDeleteImportTaskByExternalReferenceCode()
		throws Exception {

		Product product = productResource.postProduct(randomProduct());

		HttpInvoker.HttpResponse httpResponse =
			importTaskResource.deleteImportTaskHttpResponse(
				"com.liferay.headless.commerce.admin.catalog.dto.v1_0.Product",
				null, null, null, null, null,
				JSONUtil.putAll(
					JSONUtil.put(
						"externalReferenceCode",
						product.getExternalReferenceCode())));

		Assert.assertEquals(200, httpResponse.getStatusCode());

		waitForFinish(
			"COMPLETED",
			JSONFactoryUtil.createJSONObject(httpResponse.getContent()));

		assertHttpResponseStatusCode(
			404,
			productResource.getProductByExternalReferenceCodeHttpResponse(
				product.getExternalReferenceCode()));
	}

	private void _testDeleteProductByExternalReferenceCodeWithSystemEvent()
		throws Exception {

		Product product = testDeleteProductByExternalReferenceCode_addProduct();

		productResource.deleteProductByExternalReferenceCode(
			product.getExternalReferenceCode());

		List<SystemEvent> systemEvents =
			_systemEventLocalService.getSystemEvents(
				0, _classNameLocalService.getClassNameId(CProduct.class),
				product.getProductId(), SystemEventConstants.TYPE_DELETE);

		SystemEvent systemEvent = systemEvents.get(0);

		Assert.assertEquals(
			product.getExternalReferenceCode(),
			systemEvent.getClassExternalReferenceCode());

		Assert.assertEquals(systemEvents.toString(), 1, systemEvents.size());
	}

	private void _testGetProductByExternalReferenceCodeWithNestedProductOptionValues()
		throws Exception {

		Product randomProduct = _randomProductWithSku();

		_cpOption = CPTestUtil.addCPOption(testGroup.getGroupId(), true);
		String productOptionValueKey = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		randomProduct.setProductOptions(
			new ProductOption[] {
				new ProductOption() {
					{
						fieldType = CPConstants.PRODUCT_OPTION_SELECT_KEY;
						key = StringUtil.toLowerCase(
							RandomTestUtil.randomString());
						name = LanguageUtils.getLanguageIdMap(
							RandomTestUtil.randomLocaleStringMap());
						optionExternalReferenceCode =
							_cpOption.getExternalReferenceCode();
						optionId = _cpOption.getCPOptionId();
						productOptionValues = new ProductOptionValue[] {
							new ProductOptionValue() {
								{
									key = productOptionValueKey;
									name = LanguageUtils.getLanguageIdMap(
										RandomTestUtil.randomLocaleStringMap());
									priority = RandomTestUtil.randomDouble();
								}
							}
						};
					}
				}
			});

		ProductResource productResource = _getProductResource(
			"productOptions,productOptions.productOptionValues");

		Product postProduct = productResource.postProduct(randomProduct);

		Product product = productResource.getProductByExternalReferenceCode(
			postProduct.getExternalReferenceCode());

		ProductOption[] productOptions = product.getProductOptions();

		ProductOptionValue[] productOptionValues =
			productOptions[0].getProductOptionValues();

		Assert.assertEquals(
			productOptionValueKey, productOptionValues[0].getKey());

		Assert.assertEquals(
			Arrays.toString(productOptionValues), 1,
			productOptionValues.length);

		Assert.assertEquals(
			Arrays.toString(productOptions), 1, productOptions.length);
	}

	private void _testGetProductsPage() throws Exception {
		Page<Product> page = productResource.getProductsPage(
			null, null, Pagination.of(1, 10), null);

		long totalCount = page.getTotalCount();

		Product product1 = testGetProductsPage_addProduct(randomProduct());
		Product product2 = testGetProductsPage_addProduct(randomProduct());

		page = productResource.getProductsPage(
			null, null, Pagination.of(1, 10), null);

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(product1, (List<Product>)page.getItems());
		assertContains(product2, (List<Product>)page.getItems());
		assertValid(page, testGetProductsPage_getExpectedActions());

		productResource.deleteProduct(product1.getProductId());
		productResource.deleteProduct(product2.getProductId());
	}

	private void _testGetProductsPageWithChannelFilter() throws Exception {
		CommerceChannel commerceChannel = CommerceTestUtil.addCommerceChannel(
			testGroup.getGroupId(), _commerceChannel.getCommerceCurrencyCode());

		_commerceChannels.add(commerceChannel);

		Product product1 = testGetProductsPage_addProduct(
			_randomProductWithChannel(_commerceChannel));
		Product product2 = testGetProductsPage_addProduct(
			_randomProductWithChannel(commerceChannel));

		Page<Product> page = productResource.getProductsPage(
			null,
			String.format(
				"(channelId/any(x:(x eq %s)))",
				_commerceChannel.getCommerceChannelId()),
			Pagination.of(1, 10), null);

		assertEquals(
			Collections.singletonList(product1),
			(List<Product>)page.getItems());

		productResource.deleteProduct(product1.getProductId());
		productResource.deleteProduct(product2.getProductId());
	}

	private void _testGetProductsPageWithFilter() throws Exception {
		Page<Product> page = productResource.getProductsPage(
			null, null, Pagination.of(1, 10), null);

		long totalCount = page.getTotalCount();

		Product product1 = testGetProductsPage_addProduct(
			_randomProductWithSku());
		Product product2 = testGetProductsPage_addProduct(
			_randomProductWithProductSpecification("test specification"));

		page = productResource.getProductsPage(
			null, null, Pagination.of(1, 10), null);

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(product1, (List<Product>)page.getItems());
		assertContains(product2, (List<Product>)page.getItems());
		assertValid(page, testGetProductsPage_getExpectedActions());

		page = productResource.getProductsPage(
			null,
			String.format(
				"(catalogId eq %s)", _commerceCatalog.getCommerceCatalogId()),
			Pagination.of(1, 10), null);

		Assert.assertEquals(2, page.getTotalCount());

		assertContains(product1, (List<Product>)page.getItems());
		assertContains(product2, (List<Product>)page.getItems());

		CPDefinition cpDefinition =
			_cpDefinitionLocalService.fetchCPDefinitionByCProductId(
				product1.getProductId(), false);

		AssetCategory assetCategory = CPTestUtil.addCategoryToCPDefinitions(
			testGroup.getGroupId(), cpDefinition.getCPDefinitionId());

		cpDefinition = _cpDefinitionLocalService.fetchCPDefinitionByCProductId(
			product1.getProductId(), false);

		Indexer<CPDefinition> indexer = IndexerRegistryUtil.nullSafeGetIndexer(
			CPDefinition.class);

		indexer.reindex(
			CPDefinition.class.getName(), cpDefinition.getCPDefinitionId());

		page = productResource.getProductsPage(
			null,
			String.format(
				"(categoryIds/any(x:(x eq '%s')))",
				assetCategory.getCategoryId()),
			Pagination.of(1, 10), null);

		Assert.assertEquals(1, page.getTotalCount());

		assertContains(product1, (List<Product>)page.getItems());

		page = productResource.getProductsPage(
			null, "(gtins/any(x:contains(x, 'test')))", Pagination.of(1, 10),
			null);

		Assert.assertEquals(totalCount + 1, page.getTotalCount());

		assertContains(product1, (List<Product>)page.getItems());
		assertValid(page, testGetProductsPage_getExpectedActions());

		page = productResource.getProductsPage(
			null, String.format("(productId eq %s)", product1.getProductId()),
			Pagination.of(1, 10), null);

		Assert.assertEquals(totalCount + 1, page.getTotalCount());

		assertContains(product1, (List<Product>)page.getItems());
		assertValid(page, testGetProductsPage_getExpectedActions());

		page = productResource.getProductsPage(
			null,
			String.format("(productType eq '%s')", SimpleCPTypeConstants.NAME),
			Pagination.of(1, 10), null);

		assertContains(product1, (List<Product>)page.getItems());

		page = productResource.getProductsPage(
			null,
			String.format(
				"(productType eq '%s')", RandomTestUtil.randomString()),
			Pagination.of(1, 10), null);

		Assert.assertEquals(0, page.getTotalCount());

		page = productResource.getProductsPage(
			null, "(specificationValues/any(x:contains(x, 'test')))",
			Pagination.of(1, 10), null);

		Assert.assertEquals(totalCount + 1, page.getTotalCount());

		assertContains(product2, (List<Product>)page.getItems());
		assertValid(page, testGetProductsPage_getExpectedActions());

		page = productResource.getProductsPage(
			null, "(specificationValues/any(x:contains(x, 'specification')))",
			Pagination.of(1, 10), null);

		Assert.assertEquals(totalCount + 1, page.getTotalCount());

		assertContains(product2, (List<Product>)page.getItems());
		assertValid(page, testGetProductsPage_getExpectedActions());

		page = productResource.getProductsPage(
			null,
			"(specificationValues/any(x:contains(x, 'test specification')))",
			Pagination.of(1, 10), null);

		Assert.assertEquals(totalCount + 1, page.getTotalCount());

		assertContains(product2, (List<Product>)page.getItems());
		assertValid(page, testGetProductsPage_getExpectedActions());

		productResource.deleteProduct(product1.getProductId());
		productResource.deleteProduct(product2.getProductId());
	}

	private void _testGetProductsPageWithSearch() throws Exception {
		String string1 = RandomTestUtil.randomString();
		String string2 = RandomTestUtil.randomString();

		Product product1 = testGetProductsPage_addProduct(
			_randomProductWithProductSpecification(
				StringBundler.concat(string1, StringPool.SPACE, string2)));

		Page<Product> page = productResource.getProductsPage(
			String.valueOf(product1.getProductId()), null, Pagination.of(1, 10),
			null);

		Assert.assertEquals(1, page.getTotalCount());

		page = productResource.getProductsPage(
			string1, null, Pagination.of(1, 10), null);

		Assert.assertEquals(1, page.getTotalCount());
		assertContains(product1, (List<Product>)page.getItems());

		page = productResource.getProductsPage(
			string2, null, Pagination.of(1, 10), null);

		Assert.assertEquals(1, page.getTotalCount());

		assertContains(product1, (List<Product>)page.getItems());

		page = productResource.getProductsPage(
			StringBundler.concat(string1, StringPool.SPACE, string2), null,
			Pagination.of(1, 10), null);

		Assert.assertEquals(1, page.getTotalCount());

		assertContains(product1, (List<Product>)page.getItems());

		String string3 = RandomTestUtil.randomString();

		Product product2 = testGetProductsPage_addProduct(
			_randomProductWithProductSpecification(string3));

		page = productResource.getProductsPage(
			StringBundler.concat(
				string2, StringPool.COMMA, StringPool.SPACE, string3),
			null, Pagination.of(1, 10), null);

		Assert.assertEquals(2, page.getTotalCount());

		assertContains(product1, (List<Product>)page.getItems());
		assertContains(product2, (List<Product>)page.getItems());

		productResource.deleteProduct(product1.getProductId());
		productResource.deleteProduct(product2.getProductId());
	}

	private void _testGetProductsPageWithStaleDocument() throws Exception {
		Product product = testGetProductsPage_addProduct(randomProduct());

		CPDefinition cpDefinition =
			_cpDefinitionLocalService.fetchCPDefinitionByCProductId(
				product.getProductId(), false);

		boolean indexReadOnly = IndexStatusManagerThreadLocal.isIndexReadOnly();

		IndexStatusManagerThreadLocal.setIndexReadOnly(true);

		try {
			_cpDefinitionLocalService.deleteCPDefinition(cpDefinition);
		}
		finally {
			IndexStatusManagerThreadLocal.setIndexReadOnly(indexReadOnly);
		}

		Page<Product> page = productResource.getProductsPage(
			null,
			"externalReferenceCode eq '" + product.getExternalReferenceCode() +
				"'",
			Pagination.of(1, 10), null);

		Assert.assertEquals(1, page.getTotalCount());

		Collection<Product> products = page.getItems();

		Assert.assertEquals(products.toString(), 0, products.size());

		Indexer<CPDefinition> indexer = IndexerRegistryUtil.nullSafeGetIndexer(
			CPDefinition.class);

		indexer.delete(cpDefinition);
	}

	private Product _testPatchProduct_addProduct() throws Exception {
		return productResource.postProduct(randomProduct());
	}

	private void _testPatchProductByExternalReferenceCodeBatch()
		throws Exception {

		Product product = productResource.postProduct(randomProduct());

		String name = RandomTestUtil.randomString();

		HttpInvoker.HttpResponse httpResponse =
			importTaskResource.putImportTaskHttpResponse(
				"com.liferay.headless.commerce.admin.catalog.dto.v1_0.Product",
				null, null, null, null, "PARTIAL_UPDATE",
				JSONUtil.putAll(
					JSONUtil.put(
						"externalReferenceCode",
						product.getExternalReferenceCode()
					).put(
						"name", JSONUtil.put("en_US", name)
					)));

		Assert.assertEquals(200, httpResponse.getStatusCode());

		waitForFinish(
			"COMPLETED",
			JSONFactoryUtil.createJSONObject(httpResponse.getContent()));

		Product patchedProduct =
			productResource.getProductByExternalReferenceCode(
				product.getExternalReferenceCode());

		Assert.assertEquals(
			name,
			patchedProduct.getName(
			).get(
				"en_US"
			));

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinitionByClassName(
				testCompany.getCompanyId(), CPDefinition.class.getName());

		ObjectField objectField = ObjectFieldUtil.addCustomObjectField(
			new TextObjectFieldBuilder(
			).userId(
				TestPropsValues.getUserId()
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).build());

		String value = RandomTestUtil.randomString();

		httpResponse = importTaskResource.putImportTaskHttpResponse(
			"com.liferay.headless.commerce.admin.catalog.dto.v1_0.Product",
			null, null, null, null, "PARTIAL_UPDATE",
			JSONUtil.putAll(
				JSONUtil.put(
					"externalReferenceCode", product.getExternalReferenceCode()
				).put(
					objectField.getName(), value
				)));

		Assert.assertEquals(200, httpResponse.getStatusCode());

		waitForFinish(
			"COMPLETED",
			JSONFactoryUtil.createJSONObject(httpResponse.getContent()));

		JSONObject jsonObject = HTTPTestUtil.invokeToJSONObject(
			null,
			"headless-commerce-admin-catalog/v1.0/products/" +
				product.getProductId(),
			Http.Method.GET);

		Assert.assertEquals(value, jsonObject.getString(objectField.getName()));
	}

	private void _testPatchProductByExternalReferenceCodeWithOptionExternalReferenceCode()
		throws Exception {

		Product randomProduct = randomProduct();

		CPOption cpOption = CPTestUtil.addCPOption(
			testGroup.getGroupId(), true);

		ProductOption productOption1 = new ProductOption() {
			{
				fieldType = CPConstants.PRODUCT_OPTION_SELECT_KEY;
				key = cpOption.getKey();
				name = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
				optionExternalReferenceCode =
					cpOption.getExternalReferenceCode();
				optionId = 0L;
			}
		};

		randomProduct.setProductOptions(new ProductOption[] {productOption1});

		ProductResource productResource = _getProductResource("productOptions");

		Product postProduct = productResource.postProduct(randomProduct);

		productOption1.setOptionId((Long)null);

		productResource.patchProductByExternalReferenceCode(
			postProduct.getExternalReferenceCode(),
			new Product() {
				{
					productOptions = new ProductOption[] {productOption1};
				}
			});

		Product product = productResource.getProductByExternalReferenceCode(
			postProduct.getExternalReferenceCode());

		ProductOption[] productOptions = product.getProductOptions();

		ProductOption productOption2 = productOptions[0];

		Assert.assertEquals(
			Long.valueOf(cpOption.getCPOptionId()),
			productOption2.getOptionId());

		Assert.assertEquals(
			Arrays.toString(productOptions), 1, productOptions.length);
	}

	private void _testPatchProductWithInvalidCommerceCatalog()
		throws Exception {

		CommerceCatalog commerceCatalog = _addCommerceCatalog();
		Product product = productResource.postProduct(randomProduct());

		_assertProblemException(
			"BAD_REQUEST",
			new Product() {
				{
					setCatalogExternalReferenceCode(
						commerceCatalog.getExternalReferenceCode());
				}
			},
			patchProduct -> productResource.patchProduct(
				product.getProductId(), patchProduct));
		_assertProblemException(
			"BAD_REQUEST",
			new Product() {
				{
					setCatalogId(commerceCatalog.getCommerceCatalogId());
				}
			},
			patchProduct -> productResource.patchProduct(
				product.getProductId(), patchProduct));
		_assertProblemException(
			"NOT_FOUND",
			new Product() {
				{
					setCatalogExternalReferenceCode(
						RandomTestUtil.randomString());
				}
			},
			patchProduct -> productResource.patchProduct(
				product.getProductId(), patchProduct));

		Product getProduct = productResource.getProduct(product.getProductId());

		Assert.assertEquals(
			_commerceCatalog.getCommerceCatalogId(),
			GetterUtil.getLong(getProduct.getCatalogId()));
	}

	private void _testPatchProductWithNegativeValue(String fieldName)
		throws Exception {

		try {
			Product randomProduct = _randomProductWithSku();

			Product postProduct = productResource.postProduct(randomProduct);

			Sku sku = randomProduct.getSkus()[0];

			if (Objects.equals(fieldName, "cost")) {
				sku.setCost(BigDecimal.valueOf(-10.0));
			}
			else if (Objects.equals(fieldName, "depth")) {
				sku.setDepth(-10.0);
			}
			else if (Objects.equals(fieldName, "height")) {
				sku.setHeight(-10.0);
			}
			else if (Objects.equals(fieldName, "price")) {
				sku.setPrice(BigDecimal.valueOf(-10.0));
			}
			else if (Objects.equals(fieldName, "promo price")) {
				sku.setPromoPrice(BigDecimal.valueOf(-10.0));
			}
			else if (Objects.equals(fieldName, "weight")) {
				sku.setWeight(-10.0);
			}
			else if (Objects.equals(fieldName, "width")) {
				sku.setWidth(-10.0);
			}

			productResource.patchProduct(
				postProduct.getProductId(), randomProduct);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				"Sku " + fieldName + " is invalid", problem.getTitle());
		}
	}

	private void _testPatchProductWithObjectField() throws Exception {
		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinitionByClassName(
				testCompany.getCompanyId(), CPDefinition.class.getName());

		ObjectField objectField = ObjectFieldUtil.addCustomObjectField(
			new TextObjectFieldBuilder(
			).userId(
				TestPropsValues.getUserId()
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).build());

		Product product = productResource.postProduct(randomProduct());

		String value = RandomTestUtil.randomString();

		String endpoint =
			"headless-commerce-admin-catalog/v1.0/products/" +
				product.getProductId();

		JSONObject jsonObject = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				objectField.getName(), value
			).toString(),
			endpoint, Http.Method.PATCH);

		Assert.assertEquals(value, jsonObject.getString(objectField.getName()));

		jsonObject = HTTPTestUtil.invokeToJSONObject(
			null, endpoint, Http.Method.GET);

		Assert.assertEquals(value, jsonObject.getString(objectField.getName()));
	}

	private void _testPatchProductWithProductVersioning() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						testCompany.getCompanyId(),
						CProductVersionConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).build())) {

			Product postProduct = productResource.postProduct(randomProduct());

			productResource.patchProduct(
				postProduct.getProductId(), randomProduct());

			CPDefinition cpDefinition =
				_cpDefinitionLocalService.getCPDefinition(postProduct.getId());

			CProduct cProduct = cpDefinition.getCProduct();

			long publishedCPDefinitionId =
				cProduct.getPublishedCPDefinitionId();

			Assert.assertNotEquals(
				(long)postProduct.getId(), publishedCPDefinitionId);

			_workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
				TestPropsValues.getUserId(), testCompany.getCompanyId(),
				_commerceCatalog.getGroupId(), CPDefinition.class.getName(), 0,
				0, "Single Approver@1");

			try {
				productResource.patchProduct(
					postProduct.getProductId(), randomProduct());

				cProduct = cpDefinition.getCProduct();

				Assert.assertEquals(
					publishedCPDefinitionId,
					cProduct.getPublishedCPDefinitionId());

				Assert.assertEquals(
					1,
					CPDefinitionTestUtil.getCProductCPDefinitionsCount(
						postProduct.getProductId(),
						WorkflowConstants.STATUS_PENDING));
			}
			finally {
				_workflowDefinitionLinkLocalService.
					updateWorkflowDefinitionLink(
						TestPropsValues.getUserId(), testCompany.getCompanyId(),
						_commerceCatalog.getGroupId(),
						CPDefinition.class.getName(), 0, 0, StringPool.BLANK);
			}
		}
	}

	private void _testPostProductAttachmentWithLazyReferencingEnabled()
		throws Exception {

		Product randomProduct = randomProduct();

		String attachmentExternalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		randomProduct.setAttachments(
			new Attachment[] {
				new Attachment() {
					{
						attachment = Base64.encode(
							FileUtil.getBytes(
								ProductResourceTest.class,
								"dependencies/image.jpg"));
						externalReferenceCode = attachmentExternalReferenceCode;
						title = LanguageUtils.getLanguageIdMap(
							RandomTestUtil.randomLocaleStringMap());
					}
				}
			});

		try (SafeCloseable safeCloseable =
				LazyReferencingTestUtil.setLazyReferencingWithSafeCloseable(
					true)) {

			productResource.postProduct(randomProduct);
		}

		CPAttachmentFileEntry cpAttachmentFileEntry =
			_cpAttachmentFileEntryLocalService.
				getCPAttachmentFileEntryByExternalReferenceCode(
					attachmentExternalReferenceCode,
					testCompany.getCompanyId());

		Assert.assertNull(cpAttachmentFileEntry.getExpirationDate());
	}

	private void _testPostProductProductShippingConfigurationFromProductConfiguration()
		throws Exception {

		Product postProduct = productResource.postProduct(
			_randomProductWithProductConfiguration());

		CPDefinition cpDefinition = _cpDefinitionLocalService.getCPDefinition(
			postProduct.getId());

		Assert.assertEquals(10D, cpDefinition.getDepth(), 0.0);
		Assert.assertTrue(cpDefinition.isFreeShipping());
		Assert.assertEquals(10D, cpDefinition.getHeight(), 0.0);
		Assert.assertFalse(cpDefinition.isShippable());
		Assert.assertEquals(10D, cpDefinition.getShippingExtraPrice(), 0.0);
		Assert.assertTrue(cpDefinition.isShipSeparately());
		Assert.assertEquals(10D, cpDefinition.getWeight(), 0.0);
		Assert.assertEquals(10D, cpDefinition.getWidth(), 0.0);
	}

	private void _testPostProductProductTaxConfigurationFromProductConfiguration()
		throws Exception {

		Product postProduct = productResource.postProduct(
			_randomProductWithProductConfiguration());

		CPDefinition cpDefinition = _cpDefinitionLocalService.getCPDefinition(
			postProduct.getId());

		Assert.assertEquals(12345, cpDefinition.getCPTaxCategoryId());
		Assert.assertTrue(cpDefinition.isTaxExempt());
	}

	private void _testPostProductVirtual() throws Exception {
		ProductResource productResource = _getProductResource(
			"productVirtualSettings");

		Product randomVirtualProduct = productResource.postProduct(
			new Product() {
				{
					active = true;
					catalogId = _commerceCatalog.getCommerceCatalogId();
					description = LanguageUtils.getLanguageIdMap(
						RandomTestUtil.randomLocaleStringMap());
					externalReferenceCode = StringUtil.toLowerCase(
						RandomTestUtil.randomString());
					name = LanguageUtils.getLanguageIdMap(
						RandomTestUtil.randomLocaleStringMap());
					productType = VirtualCPTypeConstants.NAME;
					productVirtualSettings = new ProductVirtualSettings() {
						{
							attachment = Base64.encode(
								FileUtil.getBytes(
									ProductResourceTest.class,
									"dependencies/image.jpg"));
							duration = RandomTestUtil.randomLong();
							maxUsages = RandomTestUtil.randomInt();
						}
					};
					shortDescription = LanguageUtils.getLanguageIdMap(
						RandomTestUtil.randomLocaleStringMap());
				}
			});

		ProductVirtualSettings productVirtualSettings =
			randomVirtualProduct.getProductVirtualSettings();

		ProductVirtualSettingsFileEntry[] productVirtualSettingsFileEntries =
			productVirtualSettings.getProductVirtualSettingsFileEntries();

		Assert.assertTrue(productVirtualSettingsFileEntries.length == 1);

		ProductVirtualSettingsFileEntry productVirtualSettingsFileEntry =
			productVirtualSettingsFileEntries[0];

		Assert.assertNotNull(productVirtualSettingsFileEntry.getSrc());
	}

	private void _testPostProductVirtualWithLazyReferencingEnabled()
		throws Exception {

		Product postProduct = null;

		Product randomProduct = randomProduct();

		randomProduct.setProductType(VirtualCPTypeConstants.NAME);
		randomProduct.setProductVirtualSettings(
			new ProductVirtualSettings() {
				{
					attachment = Base64.encode(
						FileUtil.getBytes(
							ProductResourceTest.class,
							"dependencies/image.jpg"));
					productVirtualSettingsFileEntries =
						new ProductVirtualSettingsFileEntry[] {
							new ProductVirtualSettingsFileEntry() {
								{
									attachment = Base64.encode(
										FileUtil.getBytes(
											ProductResourceTest.class,
											"dependencies/image.jpg"));
									version = RandomTestUtil.randomString();
								}
							}
						};
				}
			});

		ProductResource productResource = _getProductResource(
			"productVirtualSettings");

		try (SafeCloseable safeCloseable =
				LazyReferencingTestUtil.setLazyReferencingWithSafeCloseable(
					true)) {

			postProduct = productResource.postProduct(randomProduct);
		}

		ProductVirtualSettings productVirtualSettings =
			postProduct.getProductVirtualSettings();

		ProductVirtualSettingsFileEntry[] productVirtualSettingsFileEntries =
			productVirtualSettings.getProductVirtualSettingsFileEntries();

		Assert.assertEquals(
			Arrays.toString(productVirtualSettingsFileEntries), 1,
			productVirtualSettingsFileEntries.length);
	}

	private void _testPostProductWithCategoriesWhenLazyReferencingEnabled()
		throws Exception {

		Product randomProduct = randomProduct();

		Category category = new Category() {
			{
				externalReferenceCode = RandomTestUtil.randomString();
				id = RandomTestUtil.randomLong();
				vocabularyExternalReferenceCode = RandomTestUtil.randomString();
			}
		};

		randomProduct.setCategories(new Category[] {category});

		try (SafeCloseable safeCloseable =
				LazyReferencingTestUtil.setLazyReferencingWithSafeCloseable(
					true)) {

			productResource.postProduct(randomProduct);
		}

		AssetCategory assetCategory =
			_assetCategoryLocalService.getAssetCategoryByExternalReferenceCode(
				category.getExternalReferenceCode(), testCompany.getGroupId());
		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.
				getAssetVocabularyByExternalReferenceCode(
					category.getVocabularyExternalReferenceCode(),
					testCompany.getGroupId());

		Assert.assertEquals(
			assetVocabulary.getVocabularyId(), assetCategory.getVocabularyId());
	}

	private void _testPostProductWithCreator() throws Exception {
		String password = RandomTestUtil.randomString();
		User user = UserTestUtil.addOmniadminUser();

		_userLocalService.updatePassword(
			user.getUserId(), password, password, false, true);

		ProductResource productResource = ProductResource.builder(
		).authentication(
			user.getEmailAddress(), password
		).locale(
			LocaleUtil.getDefault()
		).parameters(
			"nestedFields", "creator"
		).build();

		Product postProduct = productResource.postProduct(randomProduct());

		Creator creator = postProduct.getCreator();

		Assert.assertEquals(
			user.getExternalReferenceCode(),
			creator.getExternalReferenceCode());
	}

	private void _testPostProductWithDiagramImageExternalReferenceCode()
		throws Exception {

		ProductResource productResource = _getProductResource("diagram,images");

		String attachmentExternalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		Product randomProduct = _randomProductWithSku();

		randomProduct.setDiagram(
			new Diagram() {
				{
					color = StringUtil.toLowerCase(
						RandomTestUtil.randomString());
					imageExternalReferenceCode =
						attachmentExternalReferenceCode;
					radius = RandomTestUtil.randomDouble();
					type = _DIAGRAM_TYPE_DEFAULT;
				}
			});
		randomProduct.setImages(
			new Attachment[] {
				new Attachment() {
					{
						attachment = Base64.encode(
							FileUtil.getBytes(
								ProductResourceTest.class,
								"dependencies/image.jpg"));
						externalReferenceCode = attachmentExternalReferenceCode;
						neverExpire = true;
						title = LanguageUtils.getLanguageIdMap(
							RandomTestUtil.randomLocaleStringMap());
					}
				}
			});
		randomProduct.setProductType(CSDiagramCPTypeConstants.NAME);

		Product postProduct = productResource.postProduct(randomProduct);

		Diagram diagram = postProduct.getDiagram();

		Attachment attachment = postProduct.getImages()[0];

		Assert.assertEquals(
			attachmentExternalReferenceCode,
			diagram.getImageExternalReferenceCode());
		Assert.assertEquals(attachment.getId(), diagram.getImageId());
		Assert.assertEquals(_DIAGRAM_TYPE_DEFAULT, diagram.getType());
	}

	private void _testPostProductWithGroupedProducts() throws Exception {
		Product randomProduct = randomProduct();

		Product entryProduct = productResource.postProduct(randomProduct());

		GroupedProduct groupedProduct = new GroupedProduct() {
			{
				entryProductExternalReferenceCode =
					entryProduct.getExternalReferenceCode();
				priority = RandomTestUtil.randomDouble();
				quantity = RandomTestUtil.randomInt();
			}
		};

		randomProduct.setGroupedProducts(new GroupedProduct[] {groupedProduct});

		randomProduct.setProductType(GroupedCPTypeConstants.NAME);

		ProductResource productResource = _getProductResource(
			"groupedProducts");

		Product postProduct = productResource.postProduct(randomProduct);

		GroupedProduct[] postGroupedProducts = postProduct.getGroupedProducts();

		GroupedProduct postGroupedProduct = postGroupedProducts[0];

		Assert.assertEquals(
			entryProduct.getExternalReferenceCode(),
			postGroupedProduct.getEntryProductExternalReferenceCode());
		Assert.assertEquals(
			groupedProduct.getPriority(), postGroupedProduct.getPriority());
		Assert.assertEquals(
			groupedProduct.getQuantity(), postGroupedProduct.getQuantity());

		Product product = productResource.getProduct(
			entryProduct.getProductId());

		Assert.assertNull(product.getGroupedProducts());

		Product simpleProduct = randomProduct();

		simpleProduct.setGroupedProducts(new GroupedProduct[] {groupedProduct});

		try {
			productResource.postProduct(simpleProduct);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
		}
	}

	private void _testPostProductWithImagesByURL() throws Exception {
		String attachmentExternalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		Product randomProduct = randomProduct();

		randomProduct.setImages(
			new Attachment[] {
				new Attachment() {
					{
						externalReferenceCode = attachmentExternalReferenceCode;
						src = StringBundler.concat(
							"http://localhost:",
							PortalUtil.getPortalServerPort(false),
							"/o/test-product/image.png");
						title = LanguageUtils.getLanguageIdMap(
							RandomTestUtil.randomLocaleStringMap());
					}
				}
			});

		TestApplication testApplication = new TestApplication();

		ServiceRegistration<Application> serviceRegistration =
			_registerTestApplication(testApplication);

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						testCompany.getCompanyId(),
						"com.liferay.portal.security.configuration." +
							"URLFetchSecurityCompanyConfiguration",
						HashMapDictionaryBuilder.<String, Object>put(
							"urlLocalNetworkAccessEnabled", true
						).build())) {

			productResource.postProduct(randomProduct);

			Assert.assertEquals(1, testApplication.getCount());
		}
		finally {
			serviceRegistration.unregister();
		}

		CPAttachmentFileEntry cpAttachmentFileEntry =
			_cpAttachmentFileEntryLocalService.
				getCPAttachmentFileEntryByExternalReferenceCode(
					attachmentExternalReferenceCode,
					testCompany.getCompanyId());

		Assert.assertNotNull(cpAttachmentFileEntry.fetchFileEntry());
	}

	private void _testPostProductWithImagesWhenProductStatusIsDraft()
		throws Exception {

		String attachmentExternalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		Product randomProduct = randomProduct();

		randomProduct.setImages(
			new Attachment[] {
				new Attachment() {
					{
						attachment = Base64.encode(
							FileUtil.getBytes(
								ProductResourceTest.class,
								"dependencies/image.jpg"));
						externalReferenceCode = attachmentExternalReferenceCode;
						neverExpire = true;
						title = LanguageUtils.getLanguageIdMap(
							RandomTestUtil.randomLocaleStringMap());
					}
				}
			});
		randomProduct.setProductStatus(WorkflowConstants.STATUS_DRAFT);

		Product postProduct = productResource.postProduct(randomProduct);

		CPDefinition cpDefinition = _cpDefinitionLocalService.getCPDefinition(
			postProduct.getId());

		Assert.assertEquals(
			WorkflowConstants.STATUS_DRAFT, cpDefinition.getStatus());

		CPAttachmentFileEntry cpAttachmentFileEntry =
			_cpAttachmentFileEntryLocalService.
				getCPAttachmentFileEntryByExternalReferenceCode(
					attachmentExternalReferenceCode,
					testCompany.getCompanyId());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED,
			cpAttachmentFileEntry.getStatus());

		FileEntry fileEntry = cpAttachmentFileEntry.fetchFileEntry();

		FileVersion fileVersion = fileEntry.getFileVersion();

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, fileVersion.getStatus());
	}

	private void _testPostProductWithLazyReferencedEntryProduct()
		throws Exception {

		Product randomProduct = randomProduct();

		GroupedProduct groupedProduct = new GroupedProduct() {
			{
				entryProductExternalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				quantity = RandomTestUtil.randomInt();
			}
		};

		randomProduct.setGroupedProducts(new GroupedProduct[] {groupedProduct});

		randomProduct.setProductType(GroupedCPTypeConstants.NAME);

		try (SafeCloseable safeCloseable =
				LazyReferencingTestUtil.setLazyReferencingWithSafeCloseable(
					true)) {

			productResource.postProduct(randomProduct);
		}

		CPDefinition cpDefinition =
			_cpDefinitionLocalService.
				getCPDefinitionByCProductExternalReferenceCode(
					groupedProduct.getEntryProductExternalReferenceCode(),
					testCompany.getCompanyId());

		Assert.assertEquals(
			WorkflowConstants.STATUS_EMPTY, cpDefinition.getStatus());
	}

	private void _testPostProductWithLazyReferencingDisabled()
		throws Exception {

		try {
			productResource.postProduct(_randomProductWithEmptyCatalog());

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("NOT_FOUND", problem.getStatus());
		}
	}

	private void _testPostProductWithLazyReferencingEnabled() throws Exception {
		Product product = _randomProductWithEmptyCatalog();

		Product postProduct = null;

		try (SafeCloseable safeCloseable =
				LazyReferencingTestUtil.setLazyReferencingWithSafeCloseable(
					true)) {

			postProduct = productResource.postProduct(product);
		}

		CommerceCatalog commerceCatalog =
			CommerceCatalogLocalServiceUtil.
				getCommerceCatalogByExternalReferenceCode(
					product.getCatalogExternalReferenceCode(),
					testCompany.getCompanyId());

		Assert.assertEquals(
			WorkflowConstants.STATUS_EMPTY, commerceCatalog.getStatus());
		Assert.assertEquals(
			(Long)commerceCatalog.getCommerceCatalogId(),
			postProduct.getCatalogId());
		Assert.assertEquals(
			product.getCatalogCurrencyCode(),
			commerceCatalog.getCommerceCurrencyCode());
	}

	private void _testPostProductWithProductAccountGroupExternalReferenceCode()
		throws Exception {

		ProductResource productResource = _getProductResource(
			"productAccountGroups");

		Product randomProduct = _randomProductWithSku();

		randomProduct.setProductAccountGroupFilter(true);
		randomProduct.setProductAccountGroups(
			new ProductAccountGroup[] {
				new ProductAccountGroup() {
					{
						externalReferenceCode =
							_accountGroup.getExternalReferenceCode();
					}
				}
			});

		Product postProduct = productResource.postProduct(randomProduct);

		ProductAccountGroup productAccountGroup =
			postProduct.getProductAccountGroups()[0];

		Assert.assertEquals(
			_accountGroup.getAccountGroupId(),
			GetterUtil.getLong(productAccountGroup.getAccountGroupId()));
		Assert.assertEquals(
			_accountGroup.getExternalReferenceCode(),
			productAccountGroup.getExternalReferenceCode());
	}

	private void _testPostProductWithProductChannelExternalReferenceCode()
		throws Exception {

		ProductResource productResource = _getProductResource(
			"productChannels");

		Product randomProduct = _randomProductWithSku();

		randomProduct.setProductChannels(
			new ProductChannel[] {
				new ProductChannel() {
					{
						externalReferenceCode =
							_commerceChannel.getExternalReferenceCode();
					}
				}
			});

		Product postProduct = productResource.postProduct(randomProduct);

		ProductChannel productChannel = postProduct.getProductChannels()[0];

		Assert.assertEquals(
			_commerceChannel.getCommerceChannelId(),
			GetterUtil.getLong(productChannel.getChannelId()));
		Assert.assertEquals(
			_commerceChannel.getExternalReferenceCode(),
			productChannel.getExternalReferenceCode());
	}

	private void _testPostProductWithProductGroupExternalReferenceCode()
		throws Exception {

		ProductResource productResource = _getProductResource("productGroups");

		Product randomProduct = _randomProductWithSku();

		randomProduct.setProductGroups(
			new ProductProductGroup[] {
				new ProductProductGroup() {
					{
						externalReferenceCode =
							_commercePricingClass.getExternalReferenceCode();
					}
				}
			});

		Product postProduct = productResource.postProduct(randomProduct);

		ProductProductGroup productProductGroup =
			postProduct.getProductGroups()[0];

		Assert.assertEquals(
			_commercePricingClass.getExternalReferenceCode(),
			productProductGroup.getExternalReferenceCode());
		Assert.assertEquals(
			_commercePricingClass.getCommercePricingClassId(),
			GetterUtil.getLong(productProductGroup.getProductGroupId()));
	}

	private void _testPostProductWithTermsOfUseJournalArticleExternalReferenceCode()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_commerceCatalog.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		ProductVirtualSettings productVirtualSettings =
			_postProductWithTermsOfUse(null, journalArticle);

		Assert.assertEquals(
			(Long)journalArticle.getResourcePrimKey(),
			productVirtualSettings.getTermsOfUseJournalArticleId());
		Assert.assertEquals(
			journalArticle.getExternalReferenceCode(),
			productVirtualSettings.
				getTermsOfUseJournalArticleExternalReferenceCode());
	}

	private void _testPostProductWithTermsOfUseJournalArticleGroupExternalReferenceCode()
		throws Exception {

		_group = GroupTestUtil.addGroup();

		_group.setExternalReferenceCode(RandomTestUtil.randomString());

		_group = _groupLocalService.updateGroup(_group);

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		JournalArticle catalogJournalArticle = JournalTestUtil.addArticle(
			_commerceCatalog.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		catalogJournalArticle.setExternalReferenceCode(
			journalArticle.getExternalReferenceCode());

		catalogJournalArticle =
			_journalArticleLocalService.updateJournalArticle(
				catalogJournalArticle);

		ProductVirtualSettings productVirtualSettings =
			_postProductWithTermsOfUse(
				_group.getExternalReferenceCode(), journalArticle);

		Assert.assertEquals(
			(Long)journalArticle.getResourcePrimKey(),
			productVirtualSettings.getTermsOfUseJournalArticleId());
		Assert.assertEquals(
			_group.getExternalReferenceCode(),
			productVirtualSettings.
				getTermsOfUseJournalArticleGroupExternalReferenceCode());
		Assert.assertNotEquals(
			(Long)catalogJournalArticle.getResourcePrimKey(),
			productVirtualSettings.getTermsOfUseJournalArticleId());
	}

	private void _testPostProductWithWorkflowSingleApprover() throws Exception {
		_workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
			TestPropsValues.getUserId(), testCompany.getCompanyId(),
			testCompany.getGroupId(), CPDefinition.class.getName(), 0, 0,
			"Single Approver@1");

		Product postProduct = productResource.postProduct(
			_randomProductWithSku());

		CPDefinition cpDefinition = _cpDefinitionLocalService.getCPDefinition(
			postProduct.getId());

		List<CPInstance> cpInstances = cpDefinition.getCPInstances();

		CPInstance cpInstance = cpInstances.get(0);

		Assert.assertEquals(
			cpInstance.getStatus(), WorkflowConstants.STATUS_APPROVED);
	}

	private void _testPutProductByExternalReferenceCodeBatch()
		throws Exception {

		Product product1 = productResource.postProduct(randomProduct());

		String name = RandomTestUtil.randomString();

		JSONObject jsonObject = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.putAll(
				JSONUtil.put(
					"externalReferenceCode", product1.getExternalReferenceCode()
				).put(
					"name", JSONUtil.put("en_US", name)
				)
			).toString(),
			StringBundler.concat(
				"headless-batch-engine/v1.0/import-task",
				"/com.liferay.headless.commerce.admin.catalog.dto.v1_0.Product",
				"?createStrategy=UPSERT&importStrategy=ON_ERROR_FAIL",
				"&updateStrategy=PARTIAL_UPDATE"),
			Http.Method.POST);

		waitForFinish("COMPLETED", jsonObject);

		Product product2 = productResource.getProductByExternalReferenceCode(
			product1.getExternalReferenceCode());

		Assert.assertEquals(
			name,
			product2.getName(
			).get(
				"en_US"
			));
		Assert.assertEquals(product1.getProductId(), product2.getProductId());
	}

	private void _testPutProductByExternalReferenceCodeWithFutureDisplayDate()
		throws Exception {

		Product randomProduct = _randomProductWithSku();

		Calendar calendar = Calendar.getInstance();

		calendar.add(Calendar.YEAR, 1);

		randomProduct.setDisplayDate(calendar.getTime());

		Product postProduct = productResource.postProduct(randomProduct);

		Product putProduct = postProduct.clone();

		putProduct.setName(
			Collections.singletonMap(
				"en_US", "_testPostProductWithFutureDisplayDate"));

		putProduct = productResource.putProductByExternalReferenceCode(
			postProduct.getExternalReferenceCode(), putProduct);

		Product getProduct = productResource.getProduct(
			putProduct.getProductId());

		Assert.assertEquals(
			String.valueOf(postProduct), postProduct.getId(),
			putProduct.getId());
		Assert.assertEquals(
			String.valueOf(putProduct), putProduct.getId(), getProduct.getId());
		Assert.assertEquals(
			String.valueOf(putProduct), putProduct.getName(),
			getProduct.getName());
	}

	private void _testPutProductByExternalReferenceCodeWithGroupedProducts()
		throws Exception {

		Product randomProduct = randomProduct();

		Product entryProduct = productResource.postProduct(randomProduct());

		GroupedProduct groupedProduct = new GroupedProduct() {
			{
				entryProductExternalReferenceCode =
					entryProduct.getExternalReferenceCode();
				quantity = RandomTestUtil.randomInt();
			}
		};

		randomProduct.setGroupedProducts(new GroupedProduct[] {groupedProduct});

		randomProduct.setProductType(GroupedCPTypeConstants.NAME);

		ProductResource productResource = _getProductResource(
			"groupedProducts");

		productResource.putProductByExternalReferenceCode(
			randomProduct.getExternalReferenceCode(), randomProduct);

		groupedProduct.setQuantity(
			GetterUtil.getInteger(groupedProduct.getQuantity()) + 1);

		Product putProduct = productResource.putProductByExternalReferenceCode(
			randomProduct.getExternalReferenceCode(), randomProduct);

		GroupedProduct[] putGroupedProducts = putProduct.getGroupedProducts();

		GroupedProduct putGroupedProduct = putGroupedProducts[0];

		Assert.assertEquals(
			groupedProduct.getQuantity(), putGroupedProduct.getQuantity());

		Assert.assertEquals(
			Arrays.toString(putGroupedProducts), 1, putGroupedProducts.length);
	}

	private void _testPutProductByExternalReferenceCodeWithInvalidCommerceCatalog()
		throws Exception {

		CommerceCatalog commerceCatalog = _addCommerceCatalog();
		Product product = productResource.postProduct(randomProduct());

		product.setCatalogExternalReferenceCode(
			commerceCatalog.getExternalReferenceCode());

		_assertProblemException(
			"BAD_REQUEST", product,
			putProduct -> productResource.putProductByExternalReferenceCode(
				putProduct.getExternalReferenceCode(), putProduct));

		Product getProduct = productResource.getProductByExternalReferenceCode(
			product.getExternalReferenceCode());

		Assert.assertEquals(
			_commerceCatalog.getCommerceCatalogId(),
			GetterUtil.getLong(getProduct.getCatalogId()));
	}

	private void _testPutProductByExternalReferenceCodeWithURLsWhenImportInProcess()
		throws Exception {

		Product putProduct = null;

		String languageId = LocaleUtil.toLanguageId(LocaleUtil.US);
		String urlTitle = StringUtil.toLowerCase(RandomTestUtil.randomString());

		Product product = new Product() {
			{
				active = true;
				catalogId = _commerceCatalog.getCommerceCatalogId();
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				name = HashMapBuilder.put(
					languageId, RandomTestUtil.randomString()
				).build();
				productType = SimpleCPTypeConstants.NAME;
				urls = HashMapBuilder.put(
					languageId, urlTitle
				).build();
			}
		};

		try (SafeCloseable safeCloseable =
				_setPortletImportInProcessWithSafeCloseable(true)) {

			putProduct = productResource.putProductByExternalReferenceCode(
				product.getExternalReferenceCode(), product);

			product.setUrls(
				HashMapBuilder.put(
					languageId,
					StringUtil.toLowerCase(RandomTestUtil.randomString())
				).build());

			productResource.putProductByExternalReferenceCode(
				product.getExternalReferenceCode(), product);

			product.setUrls(
				HashMapBuilder.put(
					languageId, urlTitle
				).build());

			productResource.putProductByExternalReferenceCode(
				product.getExternalReferenceCode(), product);
		}

		FriendlyURLEntry friendlyURLEntry =
			_friendlyURLEntryLocalService.getMainFriendlyURLEntry(
				_classNameLocalService.getClassNameId(CProduct.class),
				putProduct.getProductId());

		Assert.assertEquals(urlTitle, friendlyURLEntry.getUrlTitle());
	}

	private static final String _DIAGRAM_TYPE_DEFAULT = "diagram.type.default";

	@DeleteAfterTestRun
	private AccountGroup _accountGroup;

	@Inject
	private AccountGroupLocalService _accountGroupLocalService;

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@DeleteAfterTestRun
	private CommerceCatalog _commerceCatalog;

	@DeleteAfterTestRun
	private List<CommerceCatalog> _commerceCatalogs = new ArrayList<>();

	@DeleteAfterTestRun
	private CommerceChannel _commerceChannel;

	@DeleteAfterTestRun
	private List<CommerceChannel> _commerceChannels = new ArrayList<>();

	@Inject
	private CommerceCurrencyLocalService _commerceCurrencyLocalService;

	@DeleteAfterTestRun
	private CommercePricingClass _commercePricingClass;

	@Inject
	private CommercePricingClassLocalService _commercePricingClassLocalService;

	@Inject
	private CPAttachmentFileEntryLocalService
		_cpAttachmentFileEntryLocalService;

	@Inject
	private CPDefinitionLocalService _cpDefinitionLocalService;

	@DeleteAfterTestRun
	private CPOption _cpOption;

	@DeleteAfterTestRun
	private CPOptionCategory _cpOptionCategory;

	@DeleteAfterTestRun
	private CPSpecificationOption _cpSpecificationOption;

	@Inject
	private FriendlyURLEntryLocalService _friendlyURLEntryLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private SystemEventLocalService _systemEventLocalService;

	@Inject
	private UserLocalService _userLocalService;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

}