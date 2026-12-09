/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page} from '@playwright/test';

import {clickAndExpectToBeVisible} from '../../../utils/clickAndExpectToBeVisible';
import {GlobalMenuPage} from '../../product-navigation-applications-menu/GlobalMenuPage';

export class CommercePaymentsPage {
	readonly actionsButton: (paymentId: number) => Locator;
	readonly addCommentButton: Locator;
	readonly amountInput: Locator;
	readonly globalMenuPage: GlobalMenuPage;
	readonly backLink: Locator;
	readonly commentInput: Locator;
	readonly commentSubmitButton: Locator;
	readonly deliveryTitle: Locator;
	readonly elementById: (id: string) => Locator;
	readonly ercInput: Locator;
	readonly ercModalOpenerButton: Locator;
	readonly ercSubmitButton: Locator;
	readonly headerDetailsTitle: Locator;
	readonly instanceSettingsRefundReasonsLink: (reasonName: string) => Locator;
	readonly makeRefundMenuItem: Locator;
	readonly page: Page;
	readonly reasonInput: Locator;
	readonly relatedItemIdText: (relatedItemId: number) => Locator;
	readonly saveButton: Locator;
	readonly searchInput: Locator;
	readonly submitButton: Locator;
	readonly text: (text: string, exact?: boolean) => Locator;
	readonly viewMenuItem: Locator;

	constructor(page: Page) {
		this.actionsButton = (paymentId: number) =>
			page
				.getByRole('row')
				.filter({
					has: page.getByRole('link', {
						exact: true,
						name: String(paymentId),
					}),
				})
				.getByRole('button', {name: 'Actions'});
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
		this.elementById = (id: string) => page.locator(`[id="${id}"]`);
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
		this.makeRefundMenuItem = page.getByRole('menuitem', {
			exact: true,
			name: 'Make a Refund',
		});
		this.reasonInput = page.getByLabel('Reason');
		this.relatedItemIdText = (relatedItemId: number) =>
			page.getByText('#' + relatedItemId, {exact: true});
		this.saveButton = page.getByRole('link', {exact: true, name: 'Save'});
		this.searchInput = page
			.getByTestId('managementToolbar')
			.getByRole('searchbox', {name: 'Search'});
		this.text = (text: string, exact: boolean = true) =>
			page.getByText(text, {exact});
		this.viewMenuItem = page.getByRole('menuitem', {
			exact: true,
			name: 'View',
		});
	}

	async goto() {
		await this.globalMenuPage.goToCommerce('Payments');
	}

	async makeRefund(paymentId: number) {
		await clickAndExpectToBeVisible({
			autoClick: true,
			target: this.makeRefundMenuItem,
			trigger: this.actionsButton(paymentId),
		});
	}

	async viewPayment(paymentId: number) {
		await clickAndExpectToBeVisible({
			autoClick: true,
			target: this.viewMenuItem,
			trigger: this.actionsButton(paymentId),
		});
	}
}
