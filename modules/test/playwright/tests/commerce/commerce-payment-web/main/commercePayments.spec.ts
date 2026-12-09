/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../../fixtures/apiHelpersTest';
import {commercePagesTest} from '../../../../fixtures/commercePagesTest';
import {dataApiHelpersTest} from '../../../../fixtures/dataApiHelpersTest';
import {isolatedSiteTest} from '../../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../../fixtures/loginTest';
import {getRandomInt} from '../../../../utils/getRandomInt';
import {normalizeRestPath} from '../../../../utils/normalizeRestPath';
import {waitForAlert} from '../../../../utils/waitForAlert';

export const test = mergeTests(
	apiHelpersTest,
	commercePagesTest,
	dataApiHelpersTest,
	isolatedSiteTest,
	loginTest()
);

test('LPD-5742 Can view payments list admin page', async ({
	apiHelpers,
	commercePaymentsPage,
	page,
}) => {
	const account = await apiHelpers.headlessAdminUser.postAccount({
		name: 'Payment account',
		type: 'person',
	});

	await apiHelpers.headlessAdminUser.assignUserToAccountByEmailAddress(
		account.id,
		['test@liferay.com']
	);

	const site = await apiHelpers.headlessAdminSite.postSite({
		name: 'Payment Site',
	});

	const channel = await apiHelpers.headlessCommerceAdminChannel.postChannel({
		siteGroupId: site.id,
	});

	const catalog = await apiHelpers.headlessCommerceAdminCatalog.postCatalog({
		name: 'Payment Catalog',
	});

	const product = await apiHelpers.headlessCommerceAdminCatalog.postProduct({
		catalogId: catalog.id,
		name: {en_US: 'Product'},
	});

	const sku = product.skus[0];

	const cart = await apiHelpers.headlessCommerceDeliveryCart.postCart(
		{
			accountId: account.id,
			cartItems: [
				{
					options: '[]',
					quantity: 1,
					replacedSkuId: 0,
					skuId: sku.id,
				},
			],
		},
		channel.id
	);

	const payment =
		await apiHelpers.headlessCommerceAdminPaymentApiHelper.postPayment({
			amount: 10,
			relatedItemId: cart.id,
		});

	await apiHelpers.headlessCommerceAdminPaymentApiHelper.patchPayment(
		{
			paymentStatus: 0,
			relatedItemId: payment.relatedItemId,
		},
		payment.id
	);

	await commercePaymentsPage.goto();

	await commercePaymentsPage.searchInput.fill(String(payment.id));
	await commercePaymentsPage.searchInput.press('Enter');

	await expect(page.getByText(String(payment.id)).first()).toBeVisible();

	await commercePaymentsPage.makeRefund(payment.id);

	await expect(commercePaymentsPage.deliveryTitle).toBeVisible();

	await commercePaymentsPage.reasonInput.selectOption('product-defect');
	await commercePaymentsPage.amountInput.fill('5');
	await commercePaymentsPage.saveButton.click();

	await expect(
		page.getByText('Success:Your request completed successfully.')
	).toBeVisible();

	const refundId = (
		await commercePaymentsPage.headerDetailsTitle.textContent()
	).trim();

	apiHelpers.data.push({id: refundId, type: 'payment'});

	await commercePaymentsPage.amountInput.fill('0');
	await commercePaymentsPage.saveButton.click();

	await expect(
		page.getByText('Error:Please enter a valid amount.')
	).toBeVisible();

	await commercePaymentsPage.addCommentButton.click();

	const comment = 'Test comment';

	await commercePaymentsPage.commentInput.fill(comment);

	await commercePaymentsPage.commentSubmitButton.click();

	await expect(page.getByText(comment, {exact: true})).toBeVisible();
	await expect(page.getByText('#' + payment.id, {exact: true})).toBeVisible();
	await expect(page.getByText('#' + cart.id, {exact: true})).toBeVisible();

	await commercePaymentsPage.ercModalOpenerButton.click();

	if (await commercePaymentsPage.ercInput.isVisible()) {
		const erc = 'test-ERC';

		await commercePaymentsPage.ercInput.fill(erc);
		await commercePaymentsPage.ercSubmitButton.click();

		await expect(page.getByText(erc, {exact: true})).toBeVisible();
	}
	else {
		await page.reload();
	}

	await commercePaymentsPage.backLink.click();

	await expect(page.getByText(refundId).first()).toBeVisible();
	await expect(page.getByText('Refund', {exact: true})).toBeVisible();
});

test('LPD-32520 Can view in instance settings refund reasons', async ({
	commerceInstanceSettingsPage,
	commercePaymentsPage,
}) => {
	await commerceInstanceSettingsPage.goToInstanceSetting(
		'Payment',
		'Refund Reasons'
	);

	await expect(
		commercePaymentsPage.instanceSettingsRefundReasonsLink('return')
	).toBeVisible();
	await expect(
		commercePaymentsPage.instanceSettingsRefundReasonsLink(
			'damaged-in-transit'
		)
	).toBeVisible();
	await expect(
		commercePaymentsPage.instanceSettingsRefundReasonsLink('product-defect')
	).toBeVisible();
});

test(
	'Can make a refund on a payment not related to an order',
	{tag: '@LPD-118670'},
	async ({apiHelpers, commercePaymentsPage, page}) => {
		const objectDefinition =
			await apiHelpers.objectAdmin.postRandomObjectDefinition({
				status: {code: 0},
			});

		apiHelpers.data.push({
			id: objectDefinition.id,
			type: 'objectDefinition',
		});

		const objectEntry = await apiHelpers.objectEntry.postObjectEntry(
			{},
			normalizeRestPath(objectDefinition.restContextPath)
		);

		const payment =
			await apiHelpers.headlessCommerceAdminPaymentApiHelper.postPayment({
				amount: 10,
				relatedItemId: objectEntry.id,
				relatedItemName: `com.liferay.object.model.ObjectDefinition#${objectDefinition.id}`,
			});

		await apiHelpers.headlessCommerceAdminPaymentApiHelper.patchPayment(
			{
				paymentStatus: 0,
				relatedItemId: payment.relatedItemId,
			},
			payment.id
		);

		await commercePaymentsPage.goto();

		await commercePaymentsPage.searchInput.fill(String(payment.id));
		await commercePaymentsPage.searchInput.press('Enter');

		await commercePaymentsPage.makeRefund(payment.id);

		await expect(
			commercePaymentsPage.relatedItemIdText(objectEntry.id)
		).toBeVisible();
		await expect(commercePaymentsPage.deliveryTitle).toBeHidden();

		await commercePaymentsPage.reasonInput.selectOption('product-defect');
		await commercePaymentsPage.amountInput.fill('5');
		await commercePaymentsPage.saveButton.click();

		await waitForAlert(page);

		const refundId = (
			await commercePaymentsPage.headerDetailsTitle.textContent()
		).trim();

		apiHelpers.data.push({id: refundId, type: 'payment'});

		await commercePaymentsPage.backLink.click();

		await commercePaymentsPage.searchInput.fill(refundId);
		await commercePaymentsPage.searchInput.press('Enter');

		await commercePaymentsPage.viewPayment(Number(refundId));

		await expect(commercePaymentsPage.headerDetailsTitle).toHaveText(
			refundId
		);
		await expect(
			commercePaymentsPage.relatedItemIdText(objectEntry.id)
		).toBeVisible();
		await expect(commercePaymentsPage.deliveryTitle).toBeHidden();
	}
);

test(
	'Shows the currency code and format as text on the refund page',
	{tag: '@LPD-119705'},
	async ({apiHelpers, commercePaymentsPage, site}) => {
		const randomInt = getRandomInt();

		const codeElementId = 'code' + randomInt;
		const formatElementId = 'format' + randomInt;
		const currencyCode = `<b id="${codeElementId}">C</b>`;
		const formatPrefix = `<b id="${formatElementId}">F</b>`;

		const cart = await test.step('Add an order', async () => {
			const account = await apiHelpers.headlessAdminUser.postAccount({
				name: 'Payment account',
				type: 'person',
			});

			await apiHelpers.headlessAdminUser.assignUserToAccountByEmailAddress(
				account.id,
				['test@liferay.com']
			);

			const channel =
				await apiHelpers.headlessCommerceAdminChannel.postChannel({
					siteGroupId: site.id,
				});

			const catalog =
				await apiHelpers.headlessCommerceAdminCatalog.postCatalog({
					name: 'Payment Catalog',
				});

			const product =
				await apiHelpers.headlessCommerceAdminCatalog.postProduct({
					catalogId: catalog.id,
					name: {en_US: 'Product'},
				});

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
				},
				channel.id
			);
		});

		const payment =
			await test.step('Add a payment in a currency whose code and format hold markup', async () => {
				await apiHelpers.headlessCommerceAdminCatalog.postCurrency({
					code: currencyCode,
					externalReferenceCode: 'currency' + randomInt,
					formatPattern: {en_US: `'${formatPrefix}' ###,##0.00`},
				});

				const payment =
					await apiHelpers.headlessCommerceAdminPaymentApiHelper.postPayment(
						{
							amount: 10,
							currencyCode,
							relatedItemId: cart.id,
						}
					);

				await apiHelpers.headlessCommerceAdminPaymentApiHelper.patchPayment(
					{
						paymentStatus: 0,
						relatedItemId: payment.relatedItemId,
					},
					payment.id
				);

				return payment;
			});

		await test.step('Open the refund page', async () => {
			await commercePaymentsPage.goto();

			await commercePaymentsPage.searchInput.fill(String(payment.id));
			await commercePaymentsPage.searchInput.press('Enter');

			await commercePaymentsPage.makeRefund(payment.id);

			await expect(commercePaymentsPage.deliveryTitle).toBeVisible();
		});

		await test.step('Check the markup is shown as text', async () => {
			await expect(commercePaymentsPage.text(currencyCode)).toBeVisible();
			await expect(
				commercePaymentsPage
					.text(`${formatPrefix} 10.00`, false)
					.first()
			).toBeVisible();
			await expect(
				commercePaymentsPage.elementById(codeElementId)
			).toHaveCount(0);
			await expect(
				commercePaymentsPage.elementById(formatElementId)
			).toHaveCount(0);
		});
	}
);
