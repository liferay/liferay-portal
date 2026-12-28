/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page, expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {loginTest} from '../../../fixtures/loginTest';
import getRandomString from '../../../utils/getRandomString';
import {waitForAlert} from '../../../utils/waitForAlert';
import {cmsPagesTest} from './fixtures/cmsPagesTest';

const test = mergeTests(
	cmsPagesTest,
	dataApiHelpersTest,
	featureFlagsTest({
		'LPD-103654': {enabled: true},
	}),
	loginTest()
);

async function toggleSubscription(page: Page, title: string) {
	await page.getByRole('button', {exact: true, name: 'Subscribe'}).click();

	await waitForAlert(
		page,
		`Success:You have successfully subscribed to ${title}.`
	);

	await page.getByRole('button', {exact: true, name: 'Unsubscribe'}).click();

	await waitForAlert(
		page,
		`Success:You have successfully unsubscribed from ${title}.`
	);

	await expect(
		page.getByRole('button', {exact: true, name: 'Subscribe'})
	).toBeVisible();
}

test(
	'Can subscribe to and unsubscribe from a content in the actions menu',
	{tag: '@LPD-120942'},
	async ({apiHelpers, assetsPage, page}) => {
		const title = `Content ${getRandomString()}`;

		await apiHelpers.objectEntry.postObjectEntry(
			{
				objectEntryFolderExternalReferenceCode: 'L_CONTENTS',
				title,
			},
			'cms/basic-web-contents',
			'Default'
		);

		await assetsPage.gotoContents();

		await assetsPage.execItemAction({
			action: 'Subscribe',
			filter: title,
		});

		await waitForAlert(
			page,
			`Success:You have successfully subscribed to ${title}.`
		);

		await assetsPage.execItemAction({
			action: 'Unsubscribe',
			filter: title,
		});

		await waitForAlert(
			page,
			`Success:You have successfully unsubscribed from ${title}.`
		);
	}
);

test(
	'Can subscribe to and unsubscribe from a content in the info panel',
	{tag: '@LPD-120619'},
	async ({apiHelpers, assetsPage, page}) => {
		const title = `Content ${getRandomString()}`;

		await apiHelpers.objectEntry.postObjectEntry(
			{
				objectEntryFolderExternalReferenceCode: 'L_CONTENTS',
				title,
			},
			'cms/basic-web-contents',
			'Default'
		);

		await assetsPage.gotoContents();

		await assetsPage.execItemAction({
			action: 'Show Details',
			filter: title,
		});

		await toggleSubscription(page, title);
	}
);

test(
	'Can subscribe to and unsubscribe from a content in the view modal',
	{tag: '@LPD-120620'},
	async ({apiHelpers, assetsPage, page}) => {
		const title = `Content ${getRandomString()}`;

		await apiHelpers.objectEntry.postObjectEntry(
			{
				objectEntryFolderExternalReferenceCode: 'L_CONTENTS',
				title,
			},
			'cms/basic-web-contents',
			'Default'
		);

		await assetsPage.gotoContents();

		await assetsPage.execItemAction({
			action: 'View',
			filter: title,
		});

		await page
			.getByRole('dialog')
			.getByRole('button', {name: 'Show Details'})
			.click();

		await toggleSubscription(page, title);
	}
);

test(
	'The info panel shows the subscription changed in the view modal',
	{tag: '@LPD-120620'},
	async ({apiHelpers, assetsPage, page}) => {
		const title = `Content ${getRandomString()}`;

		await apiHelpers.objectEntry.postObjectEntry(
			{
				objectEntryFolderExternalReferenceCode: 'L_CONTENTS',
				title,
			},
			'cms/basic-web-contents',
			'Default'
		);

		await assetsPage.gotoContents();

		await assetsPage.execItemAction({
			action: 'Show Details',
			filter: title,
		});

		await assetsPage.execItemAction({
			action: 'View',
			filter: title,
		});

		const dialog = page.getByRole('dialog');

		await dialog.getByRole('button', {name: 'Show Details'}).click();

		await dialog
			.getByRole('button', {exact: true, name: 'Subscribe'})
			.click();

		await waitForAlert(
			page,
			`Success:You have successfully subscribed to ${title}.`
		);

		await dialog
			.getByRole('button', {exact: true, name: 'Close'})
			.first()
			.click();

		await expect(dialog).toBeHidden();

		await expect(
			page.getByRole('button', {exact: true, name: 'Unsubscribe'})
		).toBeVisible();
	}
);

test(
	'Can subscribe to and unsubscribe from a folder',
	{tag: '@LPD-117491'},
	async ({apiHelpers, assetsPage, page}) => {
		const parentFolderTitle = getRandomString();

		const parentFolder =
			await apiHelpers.objectFolder.createObjectEntryFolder({
				parentObjectEntryFolderExternalReferenceCode: 'L_FILES',
				scopeKey: 'Default',
				title: parentFolderTitle,
			});

		await apiHelpers.objectFolder.createObjectEntryFolder({
			parentObjectEntryFolderExternalReferenceCode: 'L_FILES',
			scopeKey: 'Default',
			title: `${parentFolderTitle} Copy`,
		});

		const childFolderTitle = getRandomString();

		await apiHelpers.objectFolder.createObjectEntryFolder({
			parentObjectEntryFolderExternalReferenceCode:
				parentFolder.externalReferenceCode,
			scopeKey: 'Default',
			title: childFolderTitle,
		});

		await test.step('Subscribe to the parent folder from its actions menu', async () => {
			await assetsPage.gotoFiles();

			await assetsPage.execCardItemAction({
				action: 'Subscribe',
				filter: parentFolderTitle,
			});

			await waitForAlert(
				page,
				`Success:You have successfully subscribed to ${parentFolderTitle}.`
			);

			await assetsPage
				.getCardItem(parentFolderTitle)
				.getByLabel(`${parentFolderTitle} Actions`)
				.click();

			await expect(
				page.getByRole('menuitem', {exact: true, name: 'Unsubscribe'})
			).toBeEnabled();

			await expect(
				page.getByRole('menuitem', {exact: true, name: 'Subscribe'})
			).toBeHidden();

			await page.keyboard.press('Escape');
		});

		await test.step('The child folder shows the subscription inherited from the parent folder', async () => {
			await assetsPage.gotoFolder(
				String(parentFolder.id),
				parentFolderTitle
			);

			await assetsPage.changeVisualizationMode('Table');

			await page
				.getByRole('button', {name: `${childFolderTitle} Actions`})
				.click();

			const inheritedSubscriptionText = `This folder is subscribed through the ${parentFolderTitle} folder. Manage the subscription from there.`;

			const inheritedSubscriptionAlert = page
				.getByRole('alert')
				.filter({hasText: inheritedSubscriptionText});

			await expect(inheritedSubscriptionAlert).toBeVisible();

			await expect(
				inheritedSubscriptionAlert.getByRole('link', {
					exact: true,
					name: parentFolderTitle,
				})
			).toBeVisible();

			await expect(
				page.getByRole('menuitem', {exact: true, name: 'Unsubscribe'})
			).toBeDisabled();

			await page
				.getByRole('menuitem', {exact: true, name: 'Show Details'})
				.click();

			await expect(
				page.getByRole('button', {exact: true, name: 'Unsubscribe'})
			).toBeDisabled();

			await page
				.getByRole('button', {
					exact: true,
					name: 'Help',
				})
				.click();

			const inheritedSubscriptionPopover = page
				.getByText(inheritedSubscriptionText)
				.filter({visible: true});

			await expect(inheritedSubscriptionPopover).toBeVisible();

			await inheritedSubscriptionPopover
				.getByRole('link', {exact: true, name: parentFolderTitle})
				.click();
		});

		await test.step('The link searches the parent folder in its listing, selects it and opens its info panel', async () => {
			await expect(page.getByText('1 Result Found for:')).toBeVisible();

			await expect(
				page.getByRole('button', {name: 'Clear Search'})
			).toBeVisible();

			await expect(
				page.getByRole('heading', {name: parentFolderTitle})
			).toBeVisible();

			await expect(
				page.getByText('All Selected (1 of 1 Items)')
			).toBeVisible();
		});

		await test.step('Unsubscribe from the parent folder in the info panel', async () => {
			await page
				.getByRole('button', {exact: true, name: 'Unsubscribe'})
				.click();

			await waitForAlert(
				page,
				`Success:You have successfully unsubscribed from ${parentFolderTitle}.`
			);

			await expect(
				page.getByRole('button', {exact: true, name: 'Subscribe'})
			).toBeEnabled();
		});
	}
);
