/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {test} from '@playwright/test';

import {CommerceAccountAddressEligibilityPage} from '../pages/commerce/commerce-account-web/commerceAccountAddressEligibilityPage';
import {CommerceAccountGroupAccountItemSelectorPage} from '../pages/commerce/commerce-account-web/commerceAccountGroupAccountItemSelectorPage';
import {CommerceAccountItemSelectorPage} from '../pages/commerce/commerce-account-web/commerceAccountItemSelectorPage';
import {CommerceAccountManagementPage} from '../pages/commerce/commerce-account-web/commerceAccountManagementPage';
import {CommerceChannelDefaultsPage} from '../pages/commerce/commerce-account-web/commerceChannelDefaultsPage';
import {CommerceCartPage} from '../pages/commerce/commerce-cart-content-web/commerceCartPage';
import {CommerceCartSummaryPage} from '../pages/commerce/commerce-cart-content-web/commerceCartSummaryPage';
import {CommerceAdminCatalogDetailsPage} from '../pages/commerce/commerce-catalog-web/commerceAdminCatalogDetailsPage';
import {CommerceAdminCatalogsPage} from '../pages/commerce/commerce-catalog-web/commerceAdminCatalogsPage';
import {CommerceAdminChannelDetailsCategoryDisplayPagesPage} from '../pages/commerce/commerce-channel-web/commerceAdminChannelDetailsCategoryDisplayPagesPage';
import {CommerceAdminChannelDetailsCountriesPage} from '../pages/commerce/commerce-channel-web/commerceAdminChannelDetailsCountriesPage';
import {CommerceAdminChannelDetailsCurrenciesPage} from '../pages/commerce/commerce-channel-web/commerceAdminChannelDetailsCurrenciesPage';
import {CommerceAdminChannelDetailsPage} from '../pages/commerce/commerce-channel-web/commerceAdminChannelDetailsPage';
import {CommerceAdminChannelDetailsProductDisplayPagesPage} from '../pages/commerce/commerce-channel-web/commerceAdminChannelDetailsProductDisplayPagesPage';
import {CommerceAdminChannelDetailsTypePage} from '../pages/commerce/commerce-channel-web/commerceAdminChannelDetailsTypePage';
import {CommerceAdminChannelsPage} from '../pages/commerce/commerce-channel-web/commerceAdminChannelsPage';
import {CheckoutPage} from '../pages/commerce/commerce-checkout-web/checkoutPage';
import {CommerceAdminCurrenciesPage} from '../pages/commerce/commerce-currency-web/commerceAdminCurrenciesPage';
import {CommerceAdminCurrencyDetailsPage} from '../pages/commerce/commerce-currency-web/commerceAdminCurrencyDetailsPage';
import {CommerceAdminHealthCheckPage} from '../pages/commerce/commerce-health-status-web/commerceAdminHealthCheckPage';
import {CommerceAdminInventoryItemPage} from '../pages/commerce/commerce-inventory-web/commerceAdminInventoryItemPage';
import {CommerceAdminInventoryPage} from '../pages/commerce/commerce-inventory-web/commerceAdminInventoryPage';
import {CommerceLayoutsPage} from '../pages/commerce/commerce-order-content-web/commerceLayoutsPage';
import {OrderDetailsPage} from '../pages/commerce/commerce-order-content-web/orderDetailsPage';
import {OrderImportPage} from '../pages/commerce/commerce-order-content-web/orderImportPage';
import {PendingOrdersPage} from '../pages/commerce/commerce-order-content-web/pendingOrdersPage';
import {PlacedOrderPage} from '../pages/commerce/commerce-order-content-web/placedOrderPage';
import {PlacedOrdersPage} from '../pages/commerce/commerce-order-content-web/placedOrdersPage';
import {ReturnDetailsPage} from '../pages/commerce/commerce-order-content-web/returnDetailsPage';
import {ReturnsPage} from '../pages/commerce/commerce-order-content-web/returnsPage';
import {CommerceAdminOrderAttachmentsPage} from '../pages/commerce/commerce-order-web/commerceAdminOrderAttachmentsPage';
import {CommerceAdminOrderDetailsPage} from '../pages/commerce/commerce-order-web/commerceAdminOrderDetailsPage';
import {CommerceAdminOrderNotesPage} from '../pages/commerce/commerce-order-web/commerceAdminOrderNotesPage';
import {CommerceAdminOrderTypeDetailsPage} from '../pages/commerce/commerce-order-web/commerceAdminOrderTypeDetailsPage';
import {CommerceAdminOrderTypesPage} from '../pages/commerce/commerce-order-web/commerceAdminOrderTypesPage';
import {CommerceAdminOrdersPage} from '../pages/commerce/commerce-order-web/commerceAdminOrdersPage';
import {CommerceAdminReturnsPage} from '../pages/commerce/commerce-order-web/commerceAdminReturnsPage';
import {OrganizationManagementPage} from '../pages/commerce/commerce-organization-web/organizationManagementPage';
import {CommercePaymentsPage} from '../pages/commerce/commerce-payment-web/commercePaymentsPage';
import {OfflinePaymentMethodsSystemSettingPage} from '../pages/commerce/commerce-payment-web/offlinePaymentMethodsSystemSettingPage';
import {RefundReasonsSystemSettingPage} from '../pages/commerce/commerce-payment-web/refundReasonsSystemSettingPage';
import {CommerceAdminDiscountDetailsPage} from '../pages/commerce/commerce-pricing-web/commerceAdminDiscountDetailsPage';
import {CommerceAdminDiscountsPage} from '../pages/commerce/commerce-pricing-web/commerceAdminDiscountsPage';
import {CommerceAdminPriceListDetailsPage} from '../pages/commerce/commerce-pricing-web/commerceAdminPriceListDetailsPage';
import {CommerceAdminPriceListsPage} from '../pages/commerce/commerce-pricing-web/commerceAdminPriceListsPage';
import {CommerceAdminProductGroupDetailsPage} from '../pages/commerce/commerce-pricing-web/commerceAdminProductGroupDetailsPage';
import {CommerceAdminProductGroupsPage} from '../pages/commerce/commerce-pricing-web/commerceAdminProductGroupsPage';
import {CommerceAdminPromotionsPage} from '../pages/commerce/commerce-pricing-web/commerceAdminPromotionsPage';
import {SearchResultsPage} from '../pages/commerce/commerce-product-content-search-web/searchResultsPage';
import {SpecificationFacetsPage} from '../pages/commerce/commerce-product-content-search-web/specificationFacetsPage';
import {ProductComparisonPage} from '../pages/commerce/commerce-product-content-web/productComparisonPage';
import {ProductDetailsPage} from '../pages/commerce/commerce-product-content-web/productDetailsPage';
import {ProductPublisherPage} from '../pages/commerce/commerce-product-content-web/productPublisherPage';
import {AttachmentsPage} from '../pages/commerce/commerce-product-definitions-web/attachmentsPage';
import {CommerceAdminProductConfigurationEntriesPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductConfigurationEntriesPage';
import {CommerceAdminProductConfigurationEntryPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductConfigurationEntryPage';
import {CommerceAdminProductConfigurationListPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductConfigurationListPage';
import {CommerceAdminProductConfigurationListsPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductConfigurationListsPage';
import {CommerceAdminProductDetailsConfigurationPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductDetailsConfigurationPage';
import {CommerceAdminProductDetailsDiagramPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductDetailsDiagramPage';
import {CommerceAdminProductDetailsMediaPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductDetailsMediaPage';
import {CommerceAdminProductDetailsPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductDetailsPage';
import {CommerceAdminProductDetailsProductGroupsPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductDetailsProductGroupsPage';
import {CommerceAdminProductDetailsProductOptionsPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductDetailsProductOptionsPage';
import {CommerceAdminProductDetailsProductRelationsPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductDetailsProductRelationsPage';
import {CommerceAdminProductDetailsSkusPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductDetailsSkusPage';
import {CommerceAdminProductDetailsVisibilityPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductDetailsVisibilityPage';
import {CommerceAdminProductPage} from '../pages/commerce/commerce-product-definitions-web/commerceAdminProductPage';
import {ProductRelationTypesSystemSettingPage} from '../pages/commerce/commerce-product-definitions-web/productRelationTypesSystemSettingPage';
import {CommerceSpecificationsPage} from '../pages/commerce/commerce-product-options-web/commerceSpecificationsPage';
import {VirtualOrderItemContentPage} from '../pages/commerce/commerce-product-type-virtual-order-content-web/virtualOrderItemContentPage';
import {CommerceShipmentContentPage} from '../pages/commerce/commerce-shipment-content-web/commerceShipmentContentPage';
import {CommerceAdminShipmentsPage} from '../pages/commerce/commerce-shipment-web/commerceAdminShipmentsPage';
import {CommerceShippingFixedOptionRelPage} from '../pages/commerce/commerce-shipping-engine-fixed-web/commerceShippingFixedOptionRelPage';
import {TermsAndConditionDetailsPage} from '../pages/commerce/commerce-term-web/termsAndConditionDetailsPage';
import {TermsAndConditionsPage} from '../pages/commerce/commerce-term-web/termsAndConditionsPage';
import {CommerceThemeClassicCatalogPage} from '../pages/commerce/commerce-theme-classic/commerceThemeClassicCatalogPage';
import {CommerceThemeClassicOrdersPage} from '../pages/commerce/commerce-theme-classic/commerceThemeClassicOrdersPage';
import {CommerceThemeMiniumCatalogPage} from '../pages/commerce/commerce-theme-minium/commerceThemeMiniumCatalogPage';
import {CommerceThemeMiniumPage} from '../pages/commerce/commerce-theme-minium/commerceThemeMiniumPage';
import {CommerceAdminWarehouseDetailsPage} from '../pages/commerce/commerce-warehouse-web/commerceAdminWarehouseDetailsPage';
import {CommerceAdminWarehouseEligibilityPage} from '../pages/commerce/commerce-warehouse-web/commerceAdminWarehouseEligibilityPage';
import {CommerceAdminWarehousesPage} from '../pages/commerce/commerce-warehouse-web/commerceAdminWarehousesPage';
import {CommerceWishListPage} from '../pages/commerce/commerce-wish-list-web/commerceWishListPage';
import {CommerceInstanceSettingsPage} from '../pages/commerce/commerceInstanceSettingsPage';
import {CommerceMiniCartPage} from '../pages/commerce/commerceMiniCartPage';
import {CommercePricingSystemSettingsPage} from '../pages/commerce/commercePricingSystemSettingsPage';

const commercePagesTest = test.extend<{
	attachmentsPage: AttachmentsPage;
	checkoutPage: CheckoutPage;
	commerceAccountAddressEligibilityPage: CommerceAccountAddressEligibilityPage;
	commerceAccountGroupAccountItemSelectorPage: CommerceAccountGroupAccountItemSelectorPage;
	commerceAccountItemSelectorPage: CommerceAccountItemSelectorPage;
	commerceAccountManagementPage: CommerceAccountManagementPage;
	commerceAdminCatalogDetailsPage: CommerceAdminCatalogDetailsPage;
	commerceAdminCatalogsPage: CommerceAdminCatalogsPage;
	commerceAdminChannelDetailsCategoryDisplayPagesPage: CommerceAdminChannelDetailsCategoryDisplayPagesPage;
	commerceAdminChannelDetailsCountriesPage: CommerceAdminChannelDetailsCountriesPage;
	commerceAdminChannelDetailsCurrenciesPage: CommerceAdminChannelDetailsCurrenciesPage;
	commerceAdminChannelDetailsPage: CommerceAdminChannelDetailsPage;
	commerceAdminChannelDetailsProductDisplayPagesPage: CommerceAdminChannelDetailsProductDisplayPagesPage;
	commerceAdminChannelDetailsTypePage: CommerceAdminChannelDetailsTypePage;
	commerceAdminChannelsPage: CommerceAdminChannelsPage;
	commerceAdminCurrenciesPage: CommerceAdminCurrenciesPage;
	commerceAdminCurrencyDetailsPage: CommerceAdminCurrencyDetailsPage;
	commerceAdminDiscountDetailsPage: CommerceAdminDiscountDetailsPage;
	commerceAdminDiscountsPage: CommerceAdminDiscountsPage;
	commerceAdminHealthCheckPage: CommerceAdminHealthCheckPage;
	commerceAdminInventoryItemPage: CommerceAdminInventoryItemPage;
	commerceAdminInventoryPage: CommerceAdminInventoryPage;
	commerceAdminOrderAttachmentsPage: CommerceAdminOrderAttachmentsPage;
	commerceAdminOrderDetailsPage: CommerceAdminOrderDetailsPage;
	commerceAdminOrderNotesPage: CommerceAdminOrderNotesPage;
	commerceAdminOrderTypeDetailsPage: CommerceAdminOrderTypeDetailsPage;
	commerceAdminOrderTypesPage: CommerceAdminOrderTypesPage;
	commerceAdminOrdersPage: CommerceAdminOrdersPage;
	commerceAdminPriceListDetailsPage: CommerceAdminPriceListDetailsPage;
	commerceAdminPriceListsPage: CommerceAdminPriceListsPage;
	commerceAdminProductConfigurationEntriesPage: CommerceAdminProductConfigurationEntriesPage;
	commerceAdminProductConfigurationEntryPage: CommerceAdminProductConfigurationEntryPage;
	commerceAdminProductConfigurationListPage: CommerceAdminProductConfigurationListPage;
	commerceAdminProductConfigurationListsPage: CommerceAdminProductConfigurationListsPage;
	commerceAdminProductDetailsConfigurationPage: CommerceAdminProductDetailsConfigurationPage;
	commerceAdminProductDetailsDiagramPage: CommerceAdminProductDetailsDiagramPage;
	commerceAdminProductDetailsMediaPage: CommerceAdminProductDetailsMediaPage;
	commerceAdminProductDetailsPage: CommerceAdminProductDetailsPage;
	commerceAdminProductDetailsProductGroupsPage: CommerceAdminProductDetailsProductGroupsPage;
	commerceAdminProductDetailsProductOptionsPage: CommerceAdminProductDetailsProductOptionsPage;
	commerceAdminProductDetailsProductRelationsPage: CommerceAdminProductDetailsProductRelationsPage;
	commerceAdminProductDetailsSkusPage: CommerceAdminProductDetailsSkusPage;
	commerceAdminProductDetailsVisibilityPage: CommerceAdminProductDetailsVisibilityPage;
	commerceAdminProductGroupDetailsPage: CommerceAdminProductGroupDetailsPage;
	commerceAdminProductGroupsPage: CommerceAdminProductGroupsPage;
	commerceAdminProductPage: CommerceAdminProductPage;
	commerceAdminPromotionsPage: CommerceAdminPromotionsPage;
	commerceAdminReturnsPage: CommerceAdminReturnsPage;
	commerceAdminShipmentsPage: CommerceAdminShipmentsPage;
	commerceAdminWarehouseDetailsPage: CommerceAdminWarehouseDetailsPage;
	commerceAdminWarehouseEligibilityPage: CommerceAdminWarehouseEligibilityPage;
	commerceAdminWarehousesPage: CommerceAdminWarehousesPage;
	commerceCartPage: CommerceCartPage;
	commerceCartSummaryPage: CommerceCartSummaryPage;
	commerceChannelDefaultsPage: CommerceChannelDefaultsPage;
	commerceInstanceSettingsPage: CommerceInstanceSettingsPage;
	commerceLayoutsPage: CommerceLayoutsPage;
	commerceMiniCartPage: CommerceMiniCartPage;
	commercePaymentsPage: CommercePaymentsPage;
	commercePricingSystemSettingsPage: CommercePricingSystemSettingsPage;
	commerceShipmentContentPage: CommerceShipmentContentPage;
	commerceShippingFixedOptionRelPage: CommerceShippingFixedOptionRelPage;
	commerceSpecificationsPage: CommerceSpecificationsPage;
	commerceThemeClassicCatalogPage: CommerceThemeClassicCatalogPage;
	commerceThemeClassicOrdersPage: CommerceThemeClassicOrdersPage;
	commerceThemeMiniumCatalogPage: CommerceThemeMiniumCatalogPage;
	commerceThemeMiniumPage: CommerceThemeMiniumPage;
	commerceWishListPage: CommerceWishListPage;
	offlinePaymentMethodsSystemSettingPage: OfflinePaymentMethodsSystemSettingPage;
	orderDetailsPage: OrderDetailsPage;
	orderImportPage: OrderImportPage;
	organizationManagementPage: OrganizationManagementPage;
	pendingOrdersPage: PendingOrdersPage;
	placedOrderPage: PlacedOrderPage;
	placedOrdersPage: PlacedOrdersPage;
	productComparisonPage: ProductComparisonPage;
	productDetailsPage: ProductDetailsPage;
	productPublisherPage: ProductPublisherPage;
	productRelationTypesSystemSettingPage: ProductRelationTypesSystemSettingPage;
	refundReasonsSystemSettingPage: RefundReasonsSystemSettingPage;
	returnDetailsPage: ReturnDetailsPage;
	returnsPage: ReturnsPage;
	searchResultsPage: SearchResultsPage;
	specificationFacetsPage: SpecificationFacetsPage;
	termsAndConditionDetailsPage: TermsAndConditionDetailsPage;
	termsAndConditionsPage: TermsAndConditionsPage;
	virtualOrderItemContentPage: VirtualOrderItemContentPage;
}>({
	attachmentsPage: async ({page}, use) => {
		await use(new AttachmentsPage(page));
	},
	checkoutPage: async ({page}, use) => {
		await use(new CheckoutPage(page));
	},
	commerceAccountAddressEligibilityPage: async ({page}, use) => {
		await use(new CommerceAccountAddressEligibilityPage(page));
	},
	commerceAccountGroupAccountItemSelectorPage: async ({page}, use) => {
		await use(new CommerceAccountGroupAccountItemSelectorPage(page));
	},
	commerceAccountItemSelectorPage: async ({page}, use) => {
		await use(new CommerceAccountItemSelectorPage(page));
	},
	commerceAccountManagementPage: async ({page}, use) => {
		await use(new CommerceAccountManagementPage(page));
	},
	commerceAdminCatalogDetailsPage: async ({page}, use) => {
		await use(new CommerceAdminCatalogDetailsPage(page));
	},
	commerceAdminCatalogsPage: async ({page}, use) => {
		await use(new CommerceAdminCatalogsPage(page));
	},
	commerceAdminChannelDetailsCategoryDisplayPagesPage: async (
		{page},
		use
	) => {
		await use(
			new CommerceAdminChannelDetailsCategoryDisplayPagesPage(page)
		);
	},
	commerceAdminChannelDetailsCountriesPage: async ({page}, use) => {
		await use(new CommerceAdminChannelDetailsCountriesPage(page));
	},
	commerceAdminChannelDetailsCurrenciesPage: async ({page}, use) => {
		await use(new CommerceAdminChannelDetailsCurrenciesPage(page));
	},
	commerceAdminChannelDetailsPage: async ({page}, use) => {
		await use(new CommerceAdminChannelDetailsPage(page));
	},
	commerceAdminChannelDetailsProductDisplayPagesPage: async ({page}, use) => {
		await use(new CommerceAdminChannelDetailsProductDisplayPagesPage(page));
	},
	commerceAdminChannelDetailsTypePage: async ({page}, use) => {
		await use(new CommerceAdminChannelDetailsTypePage(page));
	},
	commerceAdminChannelsPage: async ({page}, use) => {
		await use(new CommerceAdminChannelsPage(page));
	},
	commerceAdminCurrenciesPage: async ({page}, use) => {
		await use(new CommerceAdminCurrenciesPage(page));
	},
	commerceAdminCurrencyDetailsPage: async ({page}, use) => {
		await use(new CommerceAdminCurrencyDetailsPage(page));
	},
	commerceAdminDiscountDetailsPage: async ({page}, use) => {
		await use(new CommerceAdminDiscountDetailsPage(page));
	},
	commerceAdminDiscountsPage: async ({page}, use) => {
		await use(new CommerceAdminDiscountsPage(page));
	},
	commerceAdminHealthCheckPage: async ({page}, use) => {
		await use(new CommerceAdminHealthCheckPage(page));
	},
	commerceAdminInventoryItemPage: async ({page}, use) => {
		await use(new CommerceAdminInventoryItemPage(page));
	},
	commerceAdminInventoryPage: async ({page}, use) => {
		await use(new CommerceAdminInventoryPage(page));
	},
	commerceAdminOrderAttachmentsPage: async ({page}, use) => {
		await use(new CommerceAdminOrderAttachmentsPage(page));
	},
	commerceAdminOrderDetailsPage: async ({page}, use) => {
		await use(new CommerceAdminOrderDetailsPage(page));
	},
	commerceAdminOrderNotesPage: async ({page}, user) => {
		await user(new CommerceAdminOrderNotesPage(page));
	},
	commerceAdminOrderTypeDetailsPage: async ({page}, use) => {
		await use(new CommerceAdminOrderTypeDetailsPage(page));
	},
	commerceAdminOrderTypesPage: async ({page}, use) => {
		await use(new CommerceAdminOrderTypesPage(page));
	},
	commerceAdminOrdersPage: async ({page}, use) => {
		await use(new CommerceAdminOrdersPage(page));
	},
	commerceAdminPriceListDetailsPage: async ({page}, use) => {
		await use(new CommerceAdminPriceListDetailsPage(page));
	},
	commerceAdminPriceListsPage: async ({page}, use) => {
		await use(new CommerceAdminPriceListsPage(page));
	},
	commerceAdminProductConfigurationEntriesPage: async ({page}, use) => {
		await use(new CommerceAdminProductConfigurationEntriesPage(page));
	},
	commerceAdminProductConfigurationEntryPage: async ({page}, use) => {
		await use(new CommerceAdminProductConfigurationEntryPage(page));
	},
	commerceAdminProductConfigurationListPage: async ({page}, use) => {
		await use(new CommerceAdminProductConfigurationListPage(page));
	},
	commerceAdminProductConfigurationListsPage: async ({page}, use) => {
		await use(new CommerceAdminProductConfigurationListsPage(page));
	},
	commerceAdminProductDetailsConfigurationPage: async ({page}, use) => {
		await use(new CommerceAdminProductDetailsConfigurationPage(page));
	},
	commerceAdminProductDetailsDiagramPage: async ({page}, use) => {
		await use(new CommerceAdminProductDetailsDiagramPage(page));
	},
	commerceAdminProductDetailsMediaPage: async ({page}, use) => {
		await use(new CommerceAdminProductDetailsMediaPage(page));
	},
	commerceAdminProductDetailsPage: async ({page}, use) => {
		await use(new CommerceAdminProductDetailsPage(page));
	},
	commerceAdminProductDetailsProductGroupsPage: async ({page}, use) => {
		await use(new CommerceAdminProductDetailsProductGroupsPage(page));
	},
	commerceAdminProductDetailsProductOptionsPage: async ({page}, use) => {
		await use(new CommerceAdminProductDetailsProductOptionsPage(page));
	},
	commerceAdminProductDetailsProductRelationsPage: async ({page}, use) => {
		await use(new CommerceAdminProductDetailsProductRelationsPage(page));
	},
	commerceAdminProductDetailsSkusPage: async ({page}, use) => {
		await use(new CommerceAdminProductDetailsSkusPage(page));
	},
	commerceAdminProductDetailsVisibilityPage: async ({page}, use) => {
		await use(new CommerceAdminProductDetailsVisibilityPage(page));
	},
	commerceAdminProductGroupDetailsPage: async ({page}, use) => {
		await use(new CommerceAdminProductGroupDetailsPage(page));
	},
	commerceAdminProductGroupsPage: async ({page}, use) => {
		await use(new CommerceAdminProductGroupsPage(page));
	},
	commerceAdminProductPage: async ({page}, use) => {
		await use(new CommerceAdminProductPage(page));
	},
	commerceAdminPromotionsPage: async ({page}, use) => {
		await use(new CommerceAdminPromotionsPage(page));
	},
	commerceAdminReturnsPage: async ({page}, use) => {
		await use(new CommerceAdminReturnsPage(page));
	},
	commerceAdminShipmentsPage: async ({page}, use) => {
		await use(new CommerceAdminShipmentsPage(page));
	},
	commerceAdminWarehouseDetailsPage: async ({page}, use) => {
		await use(new CommerceAdminWarehouseDetailsPage(page));
	},
	commerceAdminWarehouseEligibilityPage: async ({page}, use) => {
		await use(new CommerceAdminWarehouseEligibilityPage(page));
	},
	commerceAdminWarehousesPage: async ({page}, use) => {
		await use(new CommerceAdminWarehousesPage(page));
	},
	commerceCartPage: async ({page}, use) => {
		await use(new CommerceCartPage(page));
	},
	commerceCartSummaryPage: async ({page}, use) => {
		await use(new CommerceCartSummaryPage(page));
	},
	commerceChannelDefaultsPage: async ({page}, use) => {
		await use(new CommerceChannelDefaultsPage(page));
	},
	commerceInstanceSettingsPage: async ({page}, use) => {
		await use(new CommerceInstanceSettingsPage(page));
	},
	commerceLayoutsPage: async ({page}, use) => {
		await use(new CommerceLayoutsPage(page));
	},
	commerceMiniCartPage: async ({page}, use) => {
		await use(new CommerceMiniCartPage(page));
	},
	commercePaymentsPage: async ({page}, use) => {
		await use(new CommercePaymentsPage(page));
	},
	commercePricingSystemSettingsPage: async ({page}, use) => {
		await use(new CommercePricingSystemSettingsPage(page));
	},
	commerceShipmentContentPage: async ({page}, use) => {
		await use(new CommerceShipmentContentPage(page));
	},
	commerceShippingFixedOptionRelPage: async ({page}, use) => {
		await use(new CommerceShippingFixedOptionRelPage(page));
	},
	commerceSpecificationsPage: async ({page}, use) => {
		await use(new CommerceSpecificationsPage(page));
	},
	commerceThemeClassicCatalogPage: async ({page}, use) => {
		await use(new CommerceThemeClassicCatalogPage(page));
	},
	commerceThemeClassicOrdersPage: async ({page}, use) => {
		await use(new CommerceThemeClassicOrdersPage(page));
	},
	commerceThemeMiniumCatalogPage: async ({page}, use) => {
		await use(new CommerceThemeMiniumCatalogPage(page));
	},
	commerceThemeMiniumPage: async ({page}, use) => {
		await use(new CommerceThemeMiniumPage(page));
	},
	commerceWishListPage: async ({page}, use) => {
		await use(new CommerceWishListPage(page));
	},
	offlinePaymentMethodsSystemSettingPage: async ({page}, use) => {
		await use(new OfflinePaymentMethodsSystemSettingPage(page));
	},
	orderDetailsPage: async ({page}, use) => {
		await use(new OrderDetailsPage(page));
	},
	orderImportPage: async ({page}, use) => {
		await use(new OrderImportPage(page));
	},
	organizationManagementPage: async ({page}, use) => {
		await use(new OrganizationManagementPage(page));
	},
	pendingOrdersPage: async ({page}, use) => {
		await use(new PendingOrdersPage(page));
	},
	placedOrderPage: async ({page}, use) => {
		await use(new PlacedOrderPage(page));
	},
	placedOrdersPage: async ({page}, use) => {
		await use(new PlacedOrdersPage(page));
	},

	productComparisonPage: async ({page}, use) => {
		await use(new ProductComparisonPage(page));
	},

	productDetailsPage: async ({page}, use) => {
		await use(new ProductDetailsPage(page));
	},
	productPublisherPage: async ({page}, use) => {
		await use(new ProductPublisherPage(page));
	},
	productRelationTypesSystemSettingPage: async ({page}, use) => {
		await use(new ProductRelationTypesSystemSettingPage(page));
	},
	refundReasonsSystemSettingPage: async ({page}, use) => {
		await use(new RefundReasonsSystemSettingPage(page));
	},
	returnDetailsPage: async ({page}, use) => {
		await use(new ReturnDetailsPage(page));
	},
	returnsPage: async ({page}, use) => {
		await use(new ReturnsPage(page));
	},
	searchResultsPage: async ({page}, use) => {
		await use(new SearchResultsPage(page));
	},
	specificationFacetsPage: async ({page}, use) => {
		await use(new SpecificationFacetsPage(page));
	},
	termsAndConditionDetailsPage: async ({page}, use) => {
		await use(new TermsAndConditionDetailsPage(page));
	},
	termsAndConditionsPage: async ({page}, use) => {
		await use(new TermsAndConditionsPage(page));
	},
	virtualOrderItemContentPage: async ({page}, use) => {
		await use(new VirtualOrderItemContentPage(page));
	},
});

export {commercePagesTest};
