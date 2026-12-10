/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page} from '@playwright/test';

import {waitForPageToBeLoaded} from '../../../utils/waitForPageToBeLoaded';
import {CommerceAdminChannelDetailsPage} from '../commerce-channel-web/commerceAdminChannelDetailsPage';
import {CommerceAdminChannelsPage} from '../commerce-channel-web/commerceAdminChannelsPage';

export class CommerceShippingFixedOptionRelPage {
	readonly commerceAdminChannelDetailsPage: CommerceAdminChannelDetailsPage;
	readonly commerceAdminChannelsPage: CommerceAdminChannelsPage;
	readonly inputSuffix: (text: string) => Locator;
	readonly page: Page;

	constructor(page: Page) {
		this.commerceAdminChannelDetailsPage =
			new CommerceAdminChannelDetailsPage(page);
		this.commerceAdminChannelsPage = new CommerceAdminChannelsPage(page);
		this.inputSuffix = (text: string) =>
			page.locator('.input-group-text', {hasText: text});
		this.page = page;
	}

	async getAddURL(
		channelName: string,
		shippingOptionName: string
	): Promise<string> {
		const tableName = 'Shipping Methods';

		await this.commerceAdminChannelsPage.goto();

		await (
			await this.commerceAdminChannelsPage.channelsTableRowLink(
				channelName
			)
		).click();
		await (
			await this.commerceAdminChannelDetailsPage.generalCommerceAdminChannelTableLink(
				'Variable Rate'
			)
		).click();
		await (
			await this.commerceAdminChannelDetailsPage.shippingOptionsTab(
				tableName
			)
		).click();
		await (
			await this.commerceAdminChannelDetailsPage.shippingOptionsTableLink(
				shippingOptionName,
				tableName
			)
		).click();
		await (
			await this.commerceAdminChannelDetailsPage.detailsButton(tableName)
		).click();
		await (
			await this.commerceAdminChannelDetailsPage.shippingOptionSettingsTab(
				tableName
			)
		).click();

		const shippingOptionFrame =
			await this.commerceAdminChannelDetailsPage.sidePanelNestedFrame(
				tableName
			);

		await shippingOptionFrame
			.getByText('Add Shipping Option Setting')
			.click();

		return shippingOptionFrame.locator('iframe').getAttribute('src');
	}

	async goto(url: string) {
		await this.page.goto(url);

		await waitForPageToBeLoaded(this.page);
	}
}
