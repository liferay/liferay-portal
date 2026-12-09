/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page, Response, expect, mergeTests} from '@playwright/test';

import {commercePagesTest} from '../../../../fixtures/commercePagesTest';
import {dataApiHelpersTest} from '../../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../../fixtures/featureFlagsTest';
import {isolatedSiteTest} from '../../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../../fixtures/loginTest';
import {getRandomInt} from '../../../../utils/getRandomInt';
import getRandomString from '../../../../utils/getRandomString';
import getPageDefinition from '../../../layout-content-page-editor-web/main/utils/getPageDefinition';
import getWidgetDefinition from '../../../layout-content-page-editor-web/main/utils/getWidgetDefinition';
import {
	classicCommerceSetUp,
	commerceReturnSetUp,
	miniumSetUp,
	selectCurrentAccount,
} from '../../utils/commerce';

export const test = mergeTests(
	commercePagesTest,
	dataApiHelpersTest,
	featureFlagsTest({
		'LPS-178052': {enabled: true},
	}),
	isolatedSiteTest,
	loginTest()
);

async function expectFormatPatternAsText(
	marker: string,
	page: Page,
	response: Response
) {
	const elementsCount = await page.evaluate(
		([html, marker]) =>
			Array.from(
				new DOMParser()
					.parseFromString(html, 'text/html')
					.querySelectorAll('b')
			).filter((element) => element.textContent === marker).length,
		[await response.text(), marker]
	);

	expect(elementsCount).toBe(0);
}

test(
	'Show the currency format pattern as text on storefront prices',
	{tag: '@LPD-119996'},
	async ({apiHelpers, page, site}) => {
		const marker = getRandomString();

		const symbol = `<b>${marker}</b>`;

		const currencyCode = 'SEK';

		await apiHelpers.headlessCommerceAdminCatalog.postCurrency({
			code: currencyCode,
			formatPattern: {en_US: `'${symbol}' ###,##0.00`},
		});

		const {channel, product} =
			await test.step('Add a product with a promotion and a discount', async () => {
				const channel =
					await apiHelpers.headlessCommerceAdminChannel.postChannel({
						currencyCode,
						siteGroupId: site.id,
					});

				const catalog =
					await apiHelpers.headlessCommerceAdminCatalog.postCatalog({
						currencyCode,
					});

				const product =
					await apiHelpers.headlessCommerceAdminCatalog.postProduct({
						catalogId: catalog.id,
						skus: [
							{
								cost: 0,
								price: 100,
								published: true,
								purchasable: true,
								sku: 'SKU' + getRandomInt(),
							},
						],
					});

				const promotion =
					await apiHelpers.headlessCommerceAdminPricing.postPriceList(
						{
							catalogId: catalog.id,
							currencyCode,
							name: getRandomString(),
							type: 'promotion',
						}
					);

				await apiHelpers.headlessCommerceAdminPricing.postPriceListChannel(
					promotion.id,
					channel.id
				);

				await apiHelpers.headlessCommerceAdminPricing.postPriceEntry({
					price: 90,
					priceListId: promotion.id,
					skuId: product.skus[0].id,
				});

				await apiHelpers.headlessCommerceAdminPricing.postDiscount({
					discountProducts: [{productId: product.productId}],
					percentageLevel1: 10,
					usePercentage: true,
				});

				return {channel, product};
			});

		const cartLayout =
			await test.step('Add the storefront pages', async () => {
				const productDetailsLayout =
					await apiHelpers.jsonWebServicesLayout.addLayout({
						groupId: site.id,
						title: getRandomString(),
						typeSettings:
							'layout-template-id=1_column\ncolumn-1=com_liferay_commerce_product_content_web_internal_portlet_CPContentPortlet\n',
					});

				await apiHelpers.headlessCommerceAdminChannel.postDefaultProductDisplayPage(
					channel.id,
					{pageUuid: productDetailsLayout.uuid}
				);

				const cartLayout =
					await apiHelpers.headlessDelivery.createSitePage({
						pageDefinition: getPageDefinition([
							getWidgetDefinition({
								id: getRandomString(),
								widgetConfig: {
									displayStyle:
										'ddmTemplate_COMMERCE-ORDER-ITEM-TOTAL-BASIC-FTL',
								},
								widgetName:
									'com_liferay_commerce_cart_content_web_internal_portlet_CommerceCartContentTotalPortlet',
							}),
						]),
						siteId: site.id,
						title: getRandomString(),
					});

				return cartLayout;
			});

		await test.step('Show the format pattern as text on the product details page', async () => {
			const response = await page.goto(
				`/web${site.friendlyUrlPath}/p/${product.urls['en_US']}`
			);

			const html = await response.text();

			expect(html).toContain(`&lt;b&gt;${marker}&lt;/b&gt; 100.00`);
			expect(html).toContain(`&lt;b&gt;${marker}&lt;/b&gt; 90.00`);
			expect(html).toContain(`&lt;b&gt;${marker}&lt;/b&gt; 81.00`);

			await expectFormatPatternAsText(marker, page, response);
		});

		const account = await test.step('Select an account', async () => {
			const account = await apiHelpers.headlessAdminUser.postAccount({
				name: getRandomString(),
				type: 'person',
			});

			await apiHelpers.headlessAdminUser.assignUserToAccountByEmailAddress(
				account.id,
				['test@liferay.com']
			);

			await selectCurrentAccount(account.id, apiHelpers, site.id);

			return account;
		});

		await test.step('Show the format pattern as text on the cart total', async () => {
			await apiHelpers.headlessCommerceDeliveryCart.postCart(
				{
					accountId: account.id,
					cartItems: [
						{
							options: '[]',
							quantity: 1,
							replacedSkuId: 0,
							skuId: product.skus[0].id,
						},
					],
					currencyCode,
				},
				channel.id
			);

			const response = await page.goto(
				`/web${site.friendlyUrlPath}${cartLayout.friendlyUrlPath}`
			);

			await expect(page.getByText(`Total ${symbol} 81.00`)).toBeVisible();

			await expectFormatPatternAsText(marker, page, response);
		});
	}
);

test(
	'Show the currency format pattern as text on the price range facet',
	{tag: '@LPD-119996'},
	async ({apiHelpers, page}) => {
		const marker = getRandomString();

		const symbol = `<b>${marker}</b>`;

		const currencyCode = 'NOK';

		await apiHelpers.headlessCommerceAdminCatalog.postCurrency({
			code: currencyCode,
			formatPattern: {en_US: `'${symbol}' ###,##0.00`},
		});

		const {channel, site} = await miniumSetUp(apiHelpers);

		await apiHelpers.headlessCommerceAdminChannel.putChannel(channel.id, {
			currencyCode,
			name: channel.name,
			siteGroupId: site.id,
		});

		let response: Response;

		await expect(async () => {
			response = await page.goto(`/web${site.friendlyUrlPath}/catalog`);

			await expect(
				page.getByText(`${symbol} 0.00 - ${symbol} 49.99`)
			).toBeVisible({timeout: 1000});
		}).toPass({timeout: 30000});

		await expectFormatPatternAsText(marker, page, response);
	}
);

test(
	'Show the currency format pattern as text on the return pages',
	{tag: '@LPD-119996'},
	async ({
		apiHelpers,
		commerceAdminReturnsPage,
		page,
		returnDetailsPage,
		returnsPage,
	}) => {
		const marker = getRandomString();

		const symbol = `<b>${marker}</b>`;

		const currencyCode = 'DKK';

		await apiHelpers.headlessCommerceAdminCatalog.postCurrency({
			code: currencyCode,
			formatPattern: {en_US: `'${symbol}' ###,##0.00`},
		});

		const {commerceReturn, site} = await commerceReturnSetUp(
			apiHelpers,
			undefined,
			undefined,
			undefined,
			undefined,
			undefined,
			currencyCode
		);

		await test.step('Show the format pattern as text on the storefront return', async () => {
			const layout = await apiHelpers.headlessDelivery.createSitePage({
				pageDefinition: getPageDefinition([
					getWidgetDefinition({
						id: getRandomString(),
						widgetName:
							'com_liferay_commerce_order_content_web_internal_portlet_CommerceReturnContentPortlet',
					}),
				]),
				siteId: site.id,
				title: getRandomString(),
			});

			await page.goto(
				`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`
			);

			await (
				await returnsPage.tableRowLink({
					colIndex: 0,
					rowValue: commerceReturn.id,
				})
			).click();

			await expect(
				returnDetailsPage.page.getByText(symbol).first()
			).toBeVisible();

			const response = await page.goto(page.url());

			await expectFormatPatternAsText(marker, page, response);
		});

		await test.step('Show the format pattern as text on the admin return', async () => {
			await commerceAdminReturnsPage.goto();

			await (
				await commerceAdminReturnsPage.tableRowLink({
					colIndex: 1,
					rowValue: commerceReturn.id,
				})
			).click();

			await expect(page.getByText(symbol).first()).toBeVisible();

			const response = await page.goto(page.url());

			await expectFormatPatternAsText(marker, page, response);
		});
	}
);

test(
	'Show the currency format pattern as text on the order summary',
	{tag: '@LPD-119996'},
	async ({apiHelpers, page}) => {
		const marker = getRandomString();

		const symbol = `<b>${marker}</b>`;

		const currencyCode = 'CHF';

		await apiHelpers.headlessCommerceAdminCatalog.postCurrency({
			code: currencyCode,
			formatPattern: {en_US: `'${symbol}' ###,##0.00`},
		});

		const {channel, site} = await classicCommerceSetUp(apiHelpers);

		const cart = await test.step('Add a cart', async () => {
			const account = await apiHelpers.headlessAdminUser.postAccount({
				name: getRandomString(),
				type: 'business',
			});

			await apiHelpers.headlessAdminUser.assignUserToAccountByEmailAddress(
				account.id,
				['test@liferay.com']
			);

			const products =
				await apiHelpers.headlessCommerceAdminCatalog.getProducts(
					new URLSearchParams({filter: `name eq 'U-Joint'`})
				);

			const product =
				await apiHelpers.headlessCommerceAdminCatalog.getProduct(
					products.items[0].productId
				);

			return apiHelpers.headlessCommerceDeliveryCart.postCart(
				{
					accountId: account.id,
					cartItems: [
						{
							options: '[]',
							quantity: 1,
							replacedSkuId: 0,
							skuId: product.skus[0].id,
						},
					],
					currencyCode,
				},
				channel.id
			);
		});

		await test.step('Show the format pattern as text after a cart update', async () => {
			await page.goto(`/web${site.friendlyUrlPath}/order/${cart.id}`);

			await apiHelpers.headlessCommerceDeliveryCart.patchCart(
				{
					accountId: cart.accountId,
					cartItems: [
						{
							options: '[]',
							quantity: 2,
							replacedSkuId: 0,
							skuId: cart.cartItems[0].skuId,
						},
					],
				},
				cart.id
			);

			const updatedCart =
				await apiHelpers.headlessCommerceDeliveryCart.getCart(cart.id);

			const totalFormatted = updatedCart.summary.totalFormatted;

			expect(totalFormatted).toContain(symbol);

			await page.evaluate(
				(order) => Liferay.fire('cart-updated', {order}),
				updatedCart
			);

			await expect(page.getByText(totalFormatted).first()).toBeVisible();
		});
	}
);
