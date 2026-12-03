/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../../fixtures/apiHelpersTest';
import {commercePagesTest} from '../../../../fixtures/commercePagesTest';
import {dataApiHelpersTest} from '../../../../fixtures/dataApiHelpersTest';
import {isolatedSiteTest} from '../../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../../fixtures/loginTest';
import {pageViewModePagesTest} from '../../../../fixtures/pageViewModePagesTest';
import {getRandomInt} from '../../../../utils/getRandomInt';
import getRandomString from '../../../../utils/getRandomString';
import {waitForAlert} from '../../../../utils/waitForAlert';

export const test = mergeTests(
	apiHelpersTest,
	commercePagesTest,
	dataApiHelpersTest,
	isolatedSiteTest,
	loginTest(),
	pageViewModePagesTest
);

const PAYMENT_METHOD_KEY = 'liferay-sample-commerce-payment-integration';

const PORTLET_ID =
	'com_liferay_commerce_checkout_web_internal_portlet_CommerceCheckoutPortlet';

test(
	'Checkout step client extension renders the client ID of its payment method',
	{tag: '@LPD-118256'},
	async ({
		apiHelpers,
		commerceAdminChannelDetailsPage,
		commerceAdminChannelsPage,
		page,
		site,
		widgetPagePage,
	}) => {
		test.setTimeout(180000);

		// Add the channel, the product and the account

		const channel =
			await apiHelpers.headlessCommerceAdminChannel.postChannel({
				siteGroupId: site.id,
			});

		const catalog =
			await apiHelpers.headlessCommerceAdminCatalog.postCatalog({
				name: getRandomString(),
			});

		const product =
			await apiHelpers.headlessCommerceAdminCatalog.postProduct({
				catalogId: catalog.id,
				name: {en_US: getRandomString()},
				skus: [
					{
						cost: 0,
						price: 10,
						published: true,
						purchasable: true,
						sku: 'Sku' + getRandomInt(),
					},
				],
			});

		const productSkus = await apiHelpers.headlessCommerceAdminCatalog
			.getProduct(product.productId)
			.then((product) => {
				return product.skus;
			});

		const account = await apiHelpers.headlessAdminUser.postAccount({
			name: getRandomString(),
			type: 'business',
		});

		// Add the checkout page

		const layout = await apiHelpers.jsonWebServicesLayout.addLayout({
			groupId: site.id,
			title: getRandomString(),
		});

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyURL}`);

		await widgetPagePage.addPortlet('Checkout');

		// Add a checkout step client extension bound to the payment method

		const checkoutStepName = getRandomString();

		const clientExtension =
			await apiHelpers.jsonWebServicesClientExtension.addClientExtension({
				name: getRandomString(),
				type: 'commerceCheckoutStep',
				typeSettings: [
					'active=true',
					'baseURL=http://localhost:58081',
					`checkoutStepLabel=${getRandomString()}`,
					`checkoutStepName=${checkoutStepName}`,
					'checkoutStepOrder=25',
					'continueAfterPayment=false',
					'oAuth2ApplicationExternalReferenceCode=liferay-sample-commerce-checkout-step-oaua',
					'order=false',
					`paymentMethodKey=${PAYMENT_METHOD_KEY}`,
					'sennaDisabled=false',
					'showControls=true',
					'visible=true',
				].join('\n'),
			});

		// Configure the payment method on the channel

		const clientId = `${getRandomString()}"${getRandomString()}`;

		await commerceAdminChannelsPage.goto();

		await (
			await commerceAdminChannelsPage.channelsTableRowLink(channel.name)
		).click();

		await commerceAdminChannelDetailsPage.activateChannelConfiguration(
			'Liferay Sample Commerce Payment Integration',
			'Payment Methods'
		);

		await (
			await commerceAdminChannelDetailsPage.generalCommerceAdminChannelTableLink(
				'Liferay Sample Commerce Payment Integration'
			)
		).click();

		await (
			await commerceAdminChannelDetailsPage.sidePanelFrameNavLink(
				'Configuration',
				'Payment Methods'
			)
		).click();

		await (
			await commerceAdminChannelDetailsPage.sidePanelFrameInput(
				'Type Settings',
				'Payment Methods'
			)
		).fill(`clientId=${clientId}\nmode=sandbox`);

		await (
			await commerceAdminChannelDetailsPage.frameSaveButton(
				false,
				'Payment Methods'
			)
		).click();

		await waitForAlert(
			await commerceAdminChannelDetailsPage.sidePanelFrame(
				'Payment Methods'
			)
		);

		// Open the checkout step

		const cart = await apiHelpers.headlessCommerceDeliveryCart.postCart(
			{
				accountId: account.id,
				cartItems: [
					{
						quantity: 1,
						skuId: productSkus[0].id,
					},
				],
				currencyCode: 'USD',
				paymentMethod: PAYMENT_METHOD_KEY,
			},
			channel.id
		);

		await page.goto(
			`/web${site.friendlyUrlPath}${layout.friendlyURL}?p_p_id=${PORTLET_ID}&_${PORTLET_ID}_checkoutStepName=${checkoutStepName}&_${PORTLET_ID}_commerceOrderUuid=${cart['orderUUID']}`
		);

		await expect(page.locator('#payment-client-id')).toHaveAttribute(
			'value',
			`sb_${clientId}`
		);

		// Delete the checkout step client extension

		await apiHelpers.jsonWebServicesClientExtension.deleteClientExtension(
			clientExtension.clientExtensionEntryId
		);
	}
);
