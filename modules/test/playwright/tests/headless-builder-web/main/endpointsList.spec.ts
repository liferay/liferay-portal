/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {loginTest} from '../../../fixtures/loginTest';
import getRandomString from '../../../utils/getRandomString';
import {setFDSItemsPerPage} from '../../../utils/setFDSItemsPerPage';
import {headlessBuilderPagesTest} from './fixtures/headlessBuilderPagesTest';

const test = mergeTests(
	dataApiHelpersTest,
	headlessBuilderPagesTest({}),
	loginTest()
);

function getUTCDate(offsetDays: number) {
	const date = new Date();

	return new Date(
		date.getUTCFullYear(),
		date.getUTCMonth(),
		date.getUTCDate() + offsetDays
	);
}

test(
	'Can list endpoints, sort, search, filter and paginate them',
	{tag: '@LPD-109945'},
	async ({apiHelpers, applicationPage, headlessBuilderPage, page}) => {
		const application = await apiHelpers.objectEntry.postObjectEntry(
			{
				applicationStatus: 'unpublished',
				baseURL: `test-${getRandomString()}`,
				title: getRandomString(),
			},
			'headless-builder/applications'
		);

		apiHelpers.data.push({id: application.id, type: 'apiApplication'});

		const paths = [];

		for (let i = 1; i <= 11; i++) {
			const path = `/myendpoint${String(i).padStart(2, '0')}`;

			await apiHelpers.objectEntry.postObjectEntry(
				{
					description: getRandomString(),
					httpMethod: 'get',
					name: path.substring(1),
					path,
					r_apiApplicationToAPIEndpoints_l_apiApplicationId:
						application.id,
					retrieveType: 'collection',
					scope: 'company',
				},
				'headless-builder/endpoints'
			);

			paths.push(`${path}/`);
		}

		await page
			.context()
			.grantPermissions(['clipboard-read', 'clipboard-write']);

		await headlessBuilderPage.goto();
		await headlessBuilderPage.goToEditApplication(application.title);
		await applicationPage.goToEndpointsTab();

		// Check the columns and the actions

		for (const label of ['Description', 'Last updated', 'Method', 'Path']) {
			await expect(
				page.getByRole('columnheader').getByText(label, {exact: true})
			).toBeVisible();
		}

		await applicationPage.openTableRowActions(paths[0]);

		await expect(page.getByRole('menuitem', {name: 'Edit'})).toBeVisible();
		await expect(
			page.getByRole('menuitem', {name: 'Delete'})
		).toBeVisible();

		// Copy the URL

		await page.getByRole('menuitem', {name: 'Copy URL'}).click();

		await expect(page.getByText('Copied to clipboard.')).toBeVisible();

		expect(await page.evaluate(() => navigator.clipboard.readText())).toBe(
			`${new URL(page.url()).origin}/o/c/${application.baseURL}/myendpoint01`
		);

		// Sort by last updated

		await page.getByRole('columnheader').getByText('Last updated').click();

		const rows = page.locator('.fds tbody tr');

		await expect(rows.nth(0)).toContainText(paths[0]);
		await expect(rows.nth(1)).toContainText(paths[1]);

		await page.getByRole('columnheader').getByText('Last updated').click();

		await expect(rows.nth(0)).toContainText(paths[10]);
		await expect(rows.nth(1)).toContainText(paths[9]);

		// Search by name

		await applicationPage.searchTable('myendpoint11');

		await expect(applicationPage.getTableRow(paths[10])).toBeVisible();
		await expect(applicationPage.getTableRow(paths[0])).toHaveCount(0);

		await applicationPage.searchTable('');

		// Filter by last updated

		await applicationPage.filterTableByLastUpdated(
			getUTCDate(0),
			getUTCDate(1)
		);

		await expect(
			page.getByRole('button', {exact: true, name: 'Clear'})
		).toBeVisible();
		await expect(rows).toHaveCount(11);

		await page.getByRole('button', {exact: true, name: 'Clear'}).click();

		await applicationPage.filterTableByLastUpdated(
			getUTCDate(-2),
			getUTCDate(-2),
			true
		);

		await expect(rows).toHaveCount(0);

		await page.getByRole('button', {exact: true, name: 'Clear'}).click();

		// Paginate

		await setFDSItemsPerPage(page, 10);

		await expect(
			page.getByText('Showing 1 to 10 of 11 entries.')
		).toBeVisible();

		await page.getByLabel('Go to page, 2').click();

		await expect(
			page.getByText('Showing 11 to 11 of 11 entries.')
		).toBeVisible();
		await expect(rows).toHaveCount(1);
	}
);

test(
	'Can delete an endpoint',
	{tag: '@LPD-109945'},
	async ({apiHelpers, applicationPage, headlessBuilderPage, page}) => {
		const application = await apiHelpers.objectEntry.postObjectEntry(
			{
				apiApplicationToAPIEndpoints: [
					{
						externalReferenceCode: getRandomString(),
						httpMethod: 'get',
						name: 'testendpoint',
						path: '/testendpoint',
						retrieveType: 'collection',
						scope: 'company',
					},
				],
				applicationStatus: 'published',
				baseURL: `test-${getRandomString()}`,
				title: getRandomString(),
			},
			'headless-builder/applications'
		);

		apiHelpers.data.push({id: application.id, type: 'apiApplication'});

		await headlessBuilderPage.goto();
		await headlessBuilderPage.goToEditApplication(application.title);
		await applicationPage.goToEndpointsTab();
		await applicationPage.openTableRowActions('/testendpoint/');
		await page.getByRole('menuitem', {name: 'Delete'}).click();

		const dialog = page.getByRole('dialog');

		await expect(
			dialog.getByText(
				'This action cannot be undone and will delete all the endpoint information.'
			)
		).toBeVisible();
		await expect(
			dialog.getByText(
				'Applications or systems consuming this endpoint might stop working.'
			)
		).toBeVisible();

		// Cancel the deletion

		await dialog.getByRole('button', {name: 'Cancel'}).click();

		await expect(dialog).toBeHidden();
		await expect(
			applicationPage.getTableRow('/testendpoint/')
		).toBeVisible();

		// Delete the endpoint

		await applicationPage.openTableRowActions('/testendpoint/');
		await page.getByRole('menuitem', {name: 'Delete'}).click();
		await dialog.getByRole('button', {name: 'Delete'}).click();

		await expect(
			page.getByText('The endpoint was deleted successfully.')
		).toBeVisible();
		await expect(applicationPage.getTableRow('/testendpoint/')).toHaveCount(
			0
		);
	}
);
