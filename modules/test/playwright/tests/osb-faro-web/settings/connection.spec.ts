/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {loginAnalyticsCloudTest} from '../../../fixtures/loginAnalyticsCloudTest';
import {loginTest} from '../../../fixtures/loginTest';
import {
	connectToAnalyticsCloud,
	disconnectFromAnalyticsCloud,
	goToAnalyticsCloudInstanceSettings,
} from '../../analytics-settings-web/main/utils/analytics-settings';
import {createChannel} from '../main/utils/channel';
import {createDataSource} from '../main/utils/data-source';
import {ACPage, navigateToACSettingsViaURL} from '../main/utils/navigation';
import {getDefaultProject} from '../main/utils/project';
import {
	selectPaginationItemsPerPage,
	selectPaginationPageNumber,
	viewNameNotPresentOnTableList,
	viewNameOnTableList,
	viewPaginationResults,
} from '../main/utils/utils';

export const test = mergeTests(
	apiHelpersTest,
	dataApiHelpersTest,
	featureFlagsTest({
		'LPS-178052': {enabled: true},
	}),
	loginAnalyticsCloudTest(),
	loginTest()
);

test(
	'Can paginate the list of properties.',

	{
		tag: '@LRAC-12019',
	},
	async ({apiHelpers, page}) => {
		const propertiesList = [
			'AC Property Pagination 1',
			'AC Property Pagination 2',
			'AC Property Pagination 3',
			'AC Property Pagination 4',
			'AC Property Pagination 5',
			'AC Property Pagination 6',
			'AC Property Pagination 7',
			'AC Property Pagination 8',
		];

		for (const channelName of propertiesList) {
			await createChannel({
				apiHelpers,
				channelName,
			});
		}

		const project = await getDefaultProject(apiHelpers);

		await test.step('go to AC Properties Page', async () => {
			await navigateToACSettingsViaURL({
				acPage: ACPage.propertiesPage,
				page,
				projectID: project.groupId,
			});
		});

		await test.step('Check that 4 properties appear on the first page', async () => {
			await selectPaginationItemsPerPage({
				itemsPerPage: '4',
				page,
			});
		});

		await test.step('Check that 4 properties appear on the first page', async () => {
			const firstPropertiesList = [
				'AC Property Pagination 8',
				'AC Property Pagination 7',
				'AC Property Pagination 6',
				'AC Property Pagination 5',
			];

			await viewNameOnTableList({
				itemNames: firstPropertiesList,
				page,
			});

			const secondPropertiesList = [
				'AC Property Pagination 4',
				'AC Property Pagination 3',
				'AC Property Pagination 2',
				'AC Property Pagination 1',
			];

			await viewNameNotPresentOnTableList({
				itemNames: secondPropertiesList,
				page,
			});

			await viewPaginationResults({
				page,
				paginationResults: 'Showing 1 to 4 of',
			});

			await selectPaginationPageNumber({
				page,
				paginationPageNumber: '2',
			});

			await viewNameOnTableList({
				itemNames: secondPropertiesList,
				page,
			});

			await viewNameNotPresentOnTableList({
				itemNames: firstPropertiesList,
				page,
			});
		});

		await test.step('Check that 8 properties appear on the first page', async () => {
			await selectPaginationItemsPerPage({
				itemsPerPage: '8',
				page,
			});
		});

		await test.step('Check that 4 properties appear on the first page', async () => {
			await viewNameOnTableList({
				itemNames: propertiesList,
				page,
			});

			await viewPaginationResults({
				page,
				paginationResults: 'Showing 1 to 8 of',
			});
		});
	}
);

test(
	'Connect a DXP data source from the UI with a generated token',
	{tag: '@LPD-123049'},
	async ({apiHelpers, page}) => {
		const {token} = await createDataSource(page);

		await expect(
			page.getByRole('heading', {name: 'Connect Your Liferay DXP'})
		).toBeVisible();

		const dxpPage = await page.context().newPage();

		try {
			await test.step('Paste the token in DXP', async () => {
				await goToAnalyticsCloudInstanceSettings(dxpPage);

				await disconnectFromAnalyticsCloud(dxpPage);

				await connectToAnalyticsCloud(dxpPage, {token});

				await expect(
					dxpPage.getByRole('heading', {name: 'Property Assignment'})
				).toBeVisible();
			});

			await test.step('Check the connection in Analytics Cloud', async () => {
				await page.getByRole('button', {name: 'Continue'}).click();

				await expect(page.getByText('Step 2 of 3')).toBeVisible();

				await expect(
					page.getByRole('heading', {name: 'Review Synced Data'})
				).toBeVisible();
			});
		}
		finally {
			await apiHelpers.analyticsSettingsRest.deleteDataSource();

			await dxpPage.close();
		}
	}
);
