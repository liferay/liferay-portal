/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page, expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {loginAnalyticsCloudTest} from '../../../fixtures/loginAnalyticsCloudTest';
import {loginTest} from '../../../fixtures/loginTest';
import {ApiHelpers} from '../../../helpers/ApiHelpers';
import {faroConfig} from '../main/faro.config';
import {getChannelByName} from '../main/utils/channel';
import {getDefaultProject} from '../main/utils/project';
import {viewPaginationResults} from '../main/utils/utils';

const test = mergeTests(apiHelpersTest, loginAnalyticsCloudTest(), loginTest());

const accountLinks = (page: Page) =>
	page.getByRole('table').getByRole('row').getByRole('link');

async function openAccountsList({
	apiHelpers,
	page,
}: {
	apiHelpers: ApiHelpers;
	page: Page;
}) {
	const project = await getDefaultProject(apiHelpers);

	const channel = await getChannelByName({
		apiHelpers,
		channelName: 'Beryl Commerce',
		groupId: project.groupId,
	});

	await page.goto(
		`${faroConfig.environment.baseUrl}/workspace/${project.groupId}/${channel.id}/contacts/accounts`
	);

	await page.getByRole('button', {name: 'Remove Filter'}).click();

	await viewPaginationResults({
		page,
		paginationResults: 'Showing 1 to 20 of',
	});
}

async function openFirstAccount(page: Page) {
	const accountLink = accountLinks(page).first();

	const accountName = await accountLink.textContent();

	await accountLink.click();

	await expect(
		page.getByRole('heading', {level: 1, name: accountName})
	).toBeVisible();

	return accountName;
}

test(
	'Accounts list shows the synced DXP accounts and supports search, sort and pagination',
	{tag: '@LPD-123055'},
	async ({apiHelpers, page}) => {
		await openAccountsList({apiHelpers, page});

		await test.step('Sort by account name', async () => {
			const sortButton = page
				.getByRole('columnheader', {name: 'Account'})
				.getByRole('button');

			const expectSorted = async (descending: boolean) => {
				await expect(async () => {
					const names = await accountLinks(page).allTextContents();

					const sortedNames = [...names].sort((name1, name2) =>
						name1.localeCompare(name2, 'en', {sensitivity: 'base'})
					);

					if (descending) {
						sortedNames.reverse();
					}

					expect(names).toEqual(sortedNames);
				}).toPass({timeout: 15000});
			};

			await sortButton.click();

			await expectSorted(false);

			await sortButton.click();

			await expectSorted(true);
		});

		await test.step('Go to the next page', async () => {
			await page
				.getByRole('button', {name: 'Go to the next page, 2'})
				.click();

			await viewPaginationResults({
				page,
				paginationResults: 'Showing 21 to 40 of',
			});
		});

		await test.step('Search for an account', async () => {
			const accountName = await accountLinks(page).first().textContent();

			const searchBox = page.getByRole('searchbox', {name: 'Search'});

			await searchBox.fill(accountName);

			await searchBox.press('Enter');

			await expect(accountLinks(page)).toHaveText([accountName]);
		});
	}
);

test(
	'Account overview shows its summary cards',
	{tag: '@LPD-123055'},
	async ({apiHelpers, page}) => {
		await openAccountsList({apiHelpers, page});

		await openFirstAccount(page);

		for (const cardTitle of [
			'Total Individuals',
			'Identity Breakdown',
			'Engagement Status',
			'Inactive Users',
		]) {
			await expect(
				page.getByText(new RegExp(`^${cardTitle}$`, 'i'))
			).toBeVisible();
		}
	}
);

test(
	'Account profile shows the synced account attributes',
	{tag: '@LPD-123055'},
	async ({apiHelpers, page}) => {
		await openAccountsList({apiHelpers, page});

		const accountName = await openFirstAccount(page);

		await page.getByRole('link', {exact: true, name: 'Profile'}).click();

		await expect(page.getByText('Account Details')).toBeVisible();

		for (const field of ['Account Type', 'Annual Revenue', 'Industry']) {
			await expect(page.getByText(field, {exact: true})).toBeVisible();
		}

		await page.getByRole('button', {name: 'View All'}).click();

		const dialog = page.getByRole('dialog');

		await expect(
			dialog.getByText(`${accountName}'s Attributes`)
		).toBeVisible();

		await expect(dialog.getByRole('row').nth(1)).toBeVisible();
	}
);
