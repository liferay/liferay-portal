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
