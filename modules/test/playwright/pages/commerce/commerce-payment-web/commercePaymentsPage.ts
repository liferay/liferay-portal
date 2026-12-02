/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page} from '@playwright/test';

import {GlobalMenuPage} from '../../product-navigation-applications-menu/GlobalMenuPage';

export class CommercePaymentsPage {
	readonly addCommentButton: Locator;
	readonly amountInput: Locator;
	readonly globalMenuPage: GlobalMenuPage;
	readonly backLink: Locator;
	readonly commentInput: Locator;
	readonly commentSubmitButton: Locator;
	readonly deliveryTitle: Locator;
	readonly ercInput: Locator;
	readonly ercModalOpenerButton: Locator;
	readonly ercSubmitButton: Locator;
	readonly headerDetailsTitle: Locator;
	readonly instanceSettingsRefundReasonsLink: (reasonName: string) => Locator;
	readonly makeRefundButton: Locator;
	readonly page: Page;
	readonly paymentMakeRefundButton: (paymentId: number) => Locator;
	readonly paymentViewButton: (paymentId: number) => Locator;
	readonly reasonInput: Locator;
	readonly relatedItemIdText: (relatedItemId: number) => Locator;
	readonly saveButton: Locator;
	readonly searchInput: Locator;
	readonly submitButton: Locator;

	constructor(page: Page) {
		this.addCommentButton = page.getByRole('link', {
			exact: true,
			name: 'Add',
		});
		this.amountInput = page.getByLabel('Amount');
		this.globalMenuPage = new GlobalMenuPage(page);
		this.backLink = page.locator('span[title="Back"]');
		this.commentInput = page
			.frameLocator('iframe[title="Comment"]')
			.getByLabel('Note', {exact: true});
		this.commentSubmitButton = page
			.locator('.modal-item-last')
			.getByRole('button', {exact: true, name: 'Submit'});
		this.deliveryTitle = page.getByText('Delivery', {exact: true});
		this.ercInput = page
			.frameLocator('iframe[title="Edit External Reference Code"]')
			.getByLabel('External Reference Code');
		this.ercModalOpenerButton = page.locator('#erc-edit-modal-opener');
		this.ercSubmitButton = page
			.frameLocator('iframe[title="Edit External Reference Code"]')
			.getByRole('button', {exact: true, name: 'Submit'});
		this.headerDetailsTitle = page.getByTestId('headerDetailsTitle');
		this.instanceSettingsRefundReasonsLink = (nameReason: string) =>
			page.getByRole('link', {exact: true, name: nameReason});
		this.makeRefundButton = page.getByLabel('Make a Refund', {exact: true});
		this.paymentMakeRefundButton = (paymentId: number) =>
			page
				.getByRole('row')
				.filter({
					has: page.getByRole('link', {
						exact: true,
						name: String(paymentId),
					}),
				})
				.getByLabel('Make a Refund', {exact: true});
		this.paymentViewButton = (paymentId: number) =>
			page
				.getByRole('row')
				.filter({
					has: page.getByRole('link', {
						exact: true,
						name: String(paymentId),
					}),
				})
				.getByLabel('View', {exact: true});
		this.reasonInput = page.getByLabel('Reason');
		this.relatedItemIdText = (relatedItemId: number) =>
			page.getByText('#' + relatedItemId, {exact: true});
		this.saveButton = page.getByRole('link', {exact: true, name: 'Save'});
		this.searchInput = page
			.getByTestId('managementToolbar')
			.getByRole('searchbox', {name: 'Search'});
	}

	async goto() {
		await this.globalMenuPage.goToCommerce('Payments');
	}
}
