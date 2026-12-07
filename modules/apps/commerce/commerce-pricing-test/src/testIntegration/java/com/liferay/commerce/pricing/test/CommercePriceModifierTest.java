/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.pricing.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.model.CommerceMoney;
import com.liferay.commerce.currency.model.CommerceMoneyFactory;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.price.list.model.CommercePriceEntry;
import com.liferay.commerce.price.list.model.CommercePriceList;
import com.liferay.commerce.price.list.service.CommercePriceEntryLocalServiceUtil;
import com.liferay.commerce.price.list.service.CommercePriceListLocalServiceUtil;
import com.liferay.commerce.pricing.constants.CommercePriceModifierConstants;
import com.liferay.commerce.pricing.model.CommercePriceModifier;
import com.liferay.commerce.pricing.model.CommercePricingClass;
import com.liferay.commerce.pricing.modifier.CommercePriceModifierHelper;
import com.liferay.commerce.pricing.service.CommercePricingClassCPDefinitionRelLocalService;
import com.liferay.commerce.pricing.service.CommercePricingClassLocalService;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CPInstance;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.service.CommerceCatalogLocalService;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.test.util.price.list.CommercePriceListTestUtil;
import com.liferay.commerce.test.util.pricing.CommercePriceModifierRelTestUtil;
import com.liferay.commerce.test.util.pricing.CommercePriceModifierTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

import org.frutilla.FrutillaRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Riccardo Alberti
 */
@RunWith(Arquillian.class)
public class CommercePriceModifierTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_user = UserTestUtil.addUser();

		_commerceCurrency = CommerceCurrencyTestUtil.addCommerceCurrency(
			_group.getCompanyId());

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			_user.getCompanyId(), _user.getGroupId(), _user.getUserId());
	}

	@Test
	public void testAbsoluteModifierTargetPricingClass() throws Exception {
		frutillaRule.scenario(
			"A type absolute price modifier modifies the price of the items " +
				"in a pricing class"
		).given(
			"A catalog with at least two product and one price list"
		).and(
			"A pricing class containing the two products"
		).and(
			"A type absolute price modifier targeting the pricing class"
		).when(
			"The price modifier is applied to the products"
		).then(
			"The original price of the two products is modified"
		);

		CommerceCatalog commerceCatalog =
			_commerceCatalogLocalService.addCommerceCatalog(
				null, RandomTestUtil.randomString(),
				_commerceCurrency.getCode(), LocaleUtil.US.getDisplayLanguage(),
				_serviceContext);

		CommercePriceList commercePriceList =
			CommercePriceListTestUtil.addCommercePriceList(
				commerceCatalog.getGroupId(), _user, _commerceCurrency, 0.0,
				_serviceContext);

		CPInstance cpInstance1 = CPTestUtil.addCPInstance(
			commerceCatalog.getGroupId());

		CPDefinition cpDefinition1 = cpInstance1.getCPDefinition();

		CPInstance cpInstance2 = CPTestUtil.addCPInstance(
			commerceCatalog.getGroupId());

		CPDefinition cpDefinition2 = cpInstance2.getCPDefinition();

		CommercePricingClass commercePricingClass =
			_commercePricingClassLocalService.addCommercePricingClass(
				_user.getUserId(), RandomTestUtil.randomLocaleStringMap(),
				RandomTestUtil.randomLocaleStringMap(), _serviceContext);

		_commercePricingClassCPDefinitionRelLocalService.
			addCommercePricingClassCPDefinitionRel(
				commercePricingClass.getCommercePricingClassId(),
				cpDefinition1.getCPDefinitionId(), _serviceContext);

		_commercePricingClassCPDefinitionRelLocalService.
			addCommercePricingClassCPDefinitionRel(
				commercePricingClass.getCommercePricingClassId(),
				cpDefinition2.getCPDefinitionId(), _serviceContext);

		BigDecimal price1 = BigDecimal.valueOf(30);

		BigDecimal price2 = BigDecimal.valueOf(20);

		BigDecimal amount = BigDecimal.valueOf(10);

		CommercePriceEntry commercePriceEntry1 = _addCommercePriceEntry(
			"", cpDefinition1.getCProductId(), cpInstance1.getCPInstanceUuid(),
			commercePriceList.getCommercePriceListId(), price1);

		CommercePriceEntry commercePriceEntry2 = _addCommercePriceEntry(
			"", cpDefinition2.getCProductId(), cpInstance2.getCPInstanceUuid(),
			commercePriceList.getCommercePriceListId(), price2);

		CommercePriceModifier commercePriceModifier =
			CommercePriceModifierTestUtil.addCommercePriceModifier(
				commerceCatalog.getGroupId(), _user,
				commercePriceList.getCommercePriceListId(),
				CommercePriceModifierConstants.TARGET_PRODUCT_GROUPS, amount,
				CommercePriceModifierConstants.MODIFIER_TYPE_FIXED_AMOUNT, true,
				_serviceContext);

		CommercePriceModifierRelTestUtil.addCommercePriceModifierRel(
			commercePriceModifier.getCommercePriceModifierId(),
			CommercePricingClass.class.getName(),
			commercePricingClass.getCommercePricingClassId(), _serviceContext);

		CommerceMoney priceCommerceMoney1 =
			commercePriceEntry1.getPriceCommerceMoney(
				_commerceCurrency.getCommerceCurrencyId());

		BigDecimal modifiedPrice1 =
			_commercePriceModifierHelper.applyCommercePriceModifier(
				commercePriceList.getCommercePriceListId(),
				cpInstance1.getCPDefinitionId(), priceCommerceMoney1);

		CommerceMoney priceCommerceMoney2 =
			commercePriceEntry2.getPriceCommerceMoney(
				_commerceCurrency.getCommerceCurrencyId());

		BigDecimal modifiedPrice2 =
			_commercePriceModifierHelper.applyCommercePriceModifier(
				commercePriceList.getCommercePriceListId(),
				cpInstance2.getCPDefinitionId(), priceCommerceMoney2);

		CommerceMoney finalCommerceMoney1 = _commerceMoneyFactory.create(
			_commerceCurrency, price1.add(amount));
		CommerceMoney finalCommerceMoney2 = _commerceMoneyFactory.create(
			_commerceCurrency, price2.add(amount));

		BigDecimal expectedPrice1 = finalCommerceMoney1.getPrice();

		BigDecimal expectedPrice2 = finalCommerceMoney2.getPrice();

		Assert.assertEquals(
			expectedPrice1.stripTrailingZeros(),
			modifiedPrice1.stripTrailingZeros());

		Assert.assertEquals(
			expectedPrice2.stripTrailingZeros(),
			modifiedPrice2.stripTrailingZeros());
	}

	@Test
	public void testMultiplePercentageModifierTargetCategory()
		throws Exception {

		frutillaRule.scenario(
			"When multiple type percentage price modifiers are defined the " +
				"one that produces the lowest price is applied to the targets"
		).given(
			"A catalog with at least two product and one price list"
		).and(
			"A category containing the two products"
		).and(
			"Two type percentage price modifiers targeting the category"
		).when(
			"The price modifier is applied to the products in the category"
		).then(
			"The original price of the two products is modified"
		);

		CommerceCatalog commerceCatalog =
			_commerceCatalogLocalService.addCommerceCatalog(
				null, RandomTestUtil.randomString(),
				_commerceCurrency.getCode(), LocaleUtil.US.getDisplayLanguage(),
				_serviceContext);

		CommercePriceList commercePriceList =
			CommercePriceListTestUtil.addCommercePriceList(
				commerceCatalog.getGroupId(), _user, _commerceCurrency,
				_commerceCurrency.getCommerceCurrencyId(), _serviceContext);

		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			_user.getGroupId());

		AssetCategory assetCategory = AssetTestUtil.addCategory(
			_user.getGroupId(), assetVocabulary.getVocabularyId());

		long[] assetCategoryIds = {assetCategory.getCategoryId()};

		CPInstance cpInstance1 = CPTestUtil.addCPInstanceFromCatalog(
			commerceCatalog.getGroupId(), assetCategoryIds);

		CPDefinition cpDefinition1 = cpInstance1.getCPDefinition();

		CPInstance cpInstance2 = CPTestUtil.addCPInstanceFromCatalog(
			commerceCatalog.getGroupId());

		CPDefinition cpDefinition2 = cpInstance2.getCPDefinition();

		BigDecimal price1 = BigDecimal.valueOf(RandomTestUtil.randomDouble());

		BigDecimal price2 = BigDecimal.valueOf(RandomTestUtil.randomDouble());

		CommercePriceEntry commercePriceEntry1 = _addCommercePriceEntry(
			"", cpDefinition1.getCProductId(), cpInstance1.getCPInstanceUuid(),
			commercePriceList.getCommercePriceListId(), price1);

		CommercePriceEntry commercePriceEntry2 = _addCommercePriceEntry(
			"", cpDefinition2.getCProductId(), cpInstance2.getCPInstanceUuid(),
			commercePriceList.getCommercePriceListId(), price2);

		BigDecimal amount1 = BigDecimal.valueOf(-10);

		BigDecimal amount2 = BigDecimal.valueOf(-1);

		CommercePriceModifier commercePriceModifier1 =
			CommercePriceModifierTestUtil.addCommercePriceModifier(
				commerceCatalog.getGroupId(), _user,
				commercePriceList.getCommercePriceListId(),
				CommercePriceModifierConstants.TARGET_CATEGORIES, amount1,
				CommercePriceModifierConstants.MODIFIER_TYPE_PERCENTAGE, true,
				_serviceContext);

		CommercePriceModifierRelTestUtil.addCommercePriceModifierRel(
			commercePriceModifier1.getCommercePriceModifierId(),
			AssetCategory.class.getName(), assetCategory.getCategoryId(),
			_serviceContext);

		CommercePriceModifier commercePriceModifier2 =
			CommercePriceModifierTestUtil.addCommercePriceModifier(
				commerceCatalog.getGroupId(), _user,
				commercePriceList.getCommercePriceListId(),
				CommercePriceModifierConstants.TARGET_CATEGORIES, amount2,
				CommercePriceModifierConstants.MODIFIER_TYPE_PERCENTAGE, true,
				_serviceContext);

		CommercePriceModifierRelTestUtil.addCommercePriceModifierRel(
			commercePriceModifier2.getCommercePriceModifierId(),
			AssetCategory.class.getName(), assetCategory.getCategoryId(),
			_serviceContext);

		CommerceMoney priceCommerceMoney1 =
			commercePriceEntry1.getPriceCommerceMoney(
				_commerceCurrency.getCommerceCurrencyId());

		CommerceMoney priceCommerceMoney2 =
			commercePriceEntry2.getPriceCommerceMoney(
				_commerceCurrency.getCommerceCurrencyId());

		BigDecimal modifiedPrice1 =
			_commercePriceModifierHelper.applyCommercePriceModifier(
				commercePriceList.getCommercePriceListId(),
				cpInstance1.getCPDefinitionId(), priceCommerceMoney1);

		BigDecimal modifiedPrice2 =
			_commercePriceModifierHelper.applyCommercePriceModifier(
				commercePriceList.getCommercePriceListId(),
				cpInstance2.getCPDefinitionId(), priceCommerceMoney2);

		RoundingMode roundingMode = RoundingMode.valueOf(
			_commerceCurrency.getRoundingMode());

		MathContext mathContext1 = new MathContext(
			modifiedPrice1.precision(), roundingMode);

		BigDecimal finalPrice1 = price1.multiply(
			BigDecimal.valueOf(0.9), mathContext1);

		CommerceMoney finalCommerceMoney1 = _commerceMoneyFactory.create(
			_commerceCurrency, finalPrice1);

		BigDecimal expectedPrice1 = finalCommerceMoney1.getPrice();

		BigDecimal expectedPrice2 = priceCommerceMoney2.getPrice();

		Assert.assertEquals(
			expectedPrice1.stripTrailingZeros(),
			modifiedPrice1.stripTrailingZeros());

		Assert.assertEquals(
			expectedPrice2.stripTrailingZeros(),
			modifiedPrice2.stripTrailingZeros());
	}

	@Test
	public void testOverridePriceTargetCatalog() throws Exception {
		frutillaRule.scenario(
			"An override type price modifier overrides the price of a product"
		).given(
			"A catalog with at least one product and one price list"
		).and(
			"An override type price modifier targeting the product"
		).when(
			"The price modifier is applied to the catalog"
		).then(
			"The original price is overridden by the modifier"
		);

		CommerceCatalog commerceCatalog =
			_commerceCatalogLocalService.addCommerceCatalog(
				null, RandomTestUtil.randomString(),
				_commerceCurrency.getCode(), LocaleUtil.US.getDisplayLanguage(),
				_serviceContext);

		CommercePriceList commercePriceList =
			CommercePriceListTestUtil.addCommercePriceList(
				commerceCatalog.getGroupId(), _user, _commerceCurrency, 0.0,
				_serviceContext);

		CPInstance cpInstance = CPTestUtil.addCPInstance(
			commerceCatalog.getGroupId());

		CPDefinition cpDefinition = cpInstance.getCPDefinition();

		BigDecimal price = BigDecimal.valueOf(
			RandomTestUtil.randomDouble()
		).setScale(
			2, RoundingMode.valueOf(_commerceCurrency.getRoundingMode())
		);

		CommercePriceEntry commercePriceEntry = _addCommercePriceEntry(
			"", cpDefinition.getCProductId(), cpInstance.getCPInstanceUuid(),
			commercePriceList.getCommercePriceListId(), price);

		BigDecimal amount = BigDecimal.valueOf(-10);

		CommercePriceModifier commercePriceModifier =
			CommercePriceModifierTestUtil.addCommercePriceModifier(
				commerceCatalog.getGroupId(), _user,
				commercePriceList.getCommercePriceListId(),
				CommercePriceModifierConstants.TARGET_CATALOG, amount,
				CommercePriceModifierConstants.MODIFIER_TYPE_PERCENTAGE, true,
				_serviceContext);

		CommercePriceModifierRelTestUtil.addCommercePriceModifierRel(
			commercePriceModifier.getCommercePriceModifierId(),
			CPDefinition.class.getName(), cpDefinition.getCPDefinitionId(),
			_serviceContext);

		BigDecimal finalPrice =
			_commercePriceModifierHelper.applyCommercePriceModifier(
				commercePriceList.getCommercePriceListId(),
				cpInstance.getCPDefinitionId(),
				commercePriceEntry.getPriceCommerceMoney(
					_commerceCurrency.getCommerceCurrencyId()));

		MathContext mathContext = new MathContext(
			finalPrice.precision(),
			RoundingMode.valueOf(_commerceCurrency.getRoundingMode()));

		BigDecimal expectedPrice = price.subtract(
			price.multiply(
				amount.abs()
			).divide(
				BigDecimal.valueOf(100), mathContext
			)
		).setScale(
			2, RoundingMode.valueOf(_commerceCurrency.getRoundingMode())
		);

		Assert.assertEquals(
			expectedPrice.stripTrailingZeros(),
			finalPrice.stripTrailingZeros());
	}

	@Test
	public void testOverridePriceTargetProduct() throws Exception {
		frutillaRule.scenario(
			"A type override price modifier overrides the price of a product"
		).given(
			"A catalog with at least one product and one price list"
		).and(
			"A type override price modifier targeting the product"
		).when(
			"The price modifier is applied to the product"
		).then(
			"The original price is overridden by the modifier"
		);

		CommerceCatalog commerceCatalog =
			_commerceCatalogLocalService.addCommerceCatalog(
				null, RandomTestUtil.randomString(),
				_commerceCurrency.getCode(), LocaleUtil.US.getDisplayLanguage(),
				_serviceContext);

		CommercePriceList commercePriceList =
			CommercePriceListTestUtil.addCommercePriceList(
				commerceCatalog.getGroupId(), _user, _commerceCurrency, 0.0,
				_serviceContext);

		CPInstance cpInstance = CPTestUtil.addCPInstance(
			commerceCatalog.getGroupId());

		CPDefinition cpDefinition = cpInstance.getCPDefinition();

		BigDecimal price = BigDecimal.valueOf(RandomTestUtil.randomDouble());

		BigDecimal amount = BigDecimal.valueOf(RandomTestUtil.randomDouble());

		CommercePriceEntry commercePriceEntry = _addCommercePriceEntry(
			"", cpDefinition.getCProductId(), cpInstance.getCPInstanceUuid(),
			commercePriceList.getCommercePriceListId(), price);

		CommercePriceModifier commercePriceModifier =
			CommercePriceModifierTestUtil.addCommercePriceModifier(
				commerceCatalog.getGroupId(), _user,
				commercePriceList.getCommercePriceListId(),
				CommercePriceModifierConstants.TARGET_PRODUCTS, amount,
				CommercePriceModifierConstants.MODIFIER_TYPE_REPLACE, true,
				_serviceContext);

		CommercePriceModifierRelTestUtil.addCommercePriceModifierRel(
			commercePriceModifier.getCommercePriceModifierId(),
			CPDefinition.class.getName(), cpDefinition.getCPDefinitionId(),
			_serviceContext);

		BigDecimal finalPrice =
			_commercePriceModifierHelper.applyCommercePriceModifier(
				commercePriceList.getCommercePriceListId(),
				cpInstance.getCPDefinitionId(),
				commercePriceEntry.getPriceCommerceMoney(
					_commerceCurrency.getCommerceCurrencyId()));

		RoundingMode roundingMode = RoundingMode.valueOf(
			_commerceCurrency.getRoundingMode());

		MathContext mathContext = new MathContext(
			finalPrice.precision(), roundingMode);

		BigDecimal expectedPrice = amount.round(mathContext);

		Assert.assertEquals(
			expectedPrice.stripTrailingZeros(),
			finalPrice.stripTrailingZeros());
	}

	@Rule
	public FrutillaRule frutillaRule = new FrutillaRule();

	private CommercePriceEntry _addCommercePriceEntry(
			String externalReferenceCode, long cpProductId,
			String cpInstanceUuid, long commercePriceListId, BigDecimal price)
		throws Exception {

		CommercePriceList commercePriceList =
			CommercePriceListLocalServiceUtil.getCommercePriceList(
				commercePriceListId);

		return CommercePriceEntryLocalServiceUtil.addCommercePriceEntry(
			externalReferenceCode, cpProductId, cpInstanceUuid,
			commercePriceListId, price, false, BigDecimal.ZERO, null,
			ServiceContextTestUtil.getServiceContext(
				commercePriceList.getGroupId()));
	}

	@Inject
	private CommerceCatalogLocalService _commerceCatalogLocalService;

	private CommerceCurrency _commerceCurrency;

	@Inject
	private CommerceMoneyFactory _commerceMoneyFactory;

	@Inject
	private CommercePriceModifierHelper _commercePriceModifierHelper;

	@Inject
	private CommercePricingClassCPDefinitionRelLocalService
		_commercePricingClassCPDefinitionRelLocalService;

	@Inject
	private CommercePricingClassLocalService _commercePricingClassLocalService;

	private Group _group;
	private ServiceContext _serviceContext;
	private User _user;

}