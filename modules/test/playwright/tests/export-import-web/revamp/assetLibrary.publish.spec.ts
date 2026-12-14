/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';
import {createReadStream} from 'fs';
import path from 'path';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {loginTest} from '../../../fixtures/loginTest';
import getRandomString from '../../../utils/getRandomString';
import {PORTLET_URLS} from '../../../utils/portletUrls';
import {disableStaging} from '../../depot-web/main/fixtures/stagedDepotSiteTest';
import {exportImportPagesTest} from './fixtures/exportImportPagesTest';

export const test = mergeTests(
	dataApiHelpersTest,
	exportImportPagesTest,
	featureFlagsTest({
		'LPD-96689': {enabled: true},
	}),
	loginTest()
);

test(
	'Can publish an asset library from the revamped Staging application',
	{tag: '@LPD-116380'},
	async ({apiHelpers, exportImportPage, page}) => {
		const assetLibrary =
			await apiHelpers.headlessAssetLibrary.createAssetLibrary();

		await apiHelpers.headlessDelivery.postAssetLibraryDocument(
			assetLibrary.id,
			createReadStream(path.join(__dirname, 'dependencies/Document.jpg')),
			{fileName: `${getRandomString()}.jpg`}
		);

		const assetLibraryFriendlyURL = `/asset-library-${assetLibrary.id}`;

		try {
			await apiHelpers.jsonWebServicesStaging.enableLocalStaging({
				groupId: assetLibrary.siteId,
			});

			await page.goto(
				`/group${assetLibraryFriendlyURL}-staging/~/control_panel/manage?p_p_id=com_liferay_staging_processes_web_portlet_StagingProcessesPortlet`
			);

			await expect(
				page.getByRole('link', {exact: true, name: 'Scheduled'})
			).toBeVisible();
			await expect(
				page
					.locator('.cell-status')
					.getByText('Successful', {exact: true})
			).toBeVisible();

			await exportImportPage.clickNew();

			const name = `Publication-${getRandomString()}`;

			await exportImportPage.nameInput.fill(name);

			await page.getByRole('button', {name: 'Publish to Live'}).click();

			await expect(exportImportPage.taskStatusLabel(name)).toBeVisible();
		}
		finally {
			await disableStaging(page, assetLibraryFriendlyURL);
		}
	}
);

test(
	'Can publish an asset library to live through the new publish page',
	{tag: '@LPD-117354'},
	async ({apiHelpers, exportImportPage, page}) => {
		const assetLibrary =
			await apiHelpers.headlessAssetLibrary.createAssetLibrary();

		await apiHelpers.headlessDelivery.postAssetLibraryDocument(
			assetLibrary.id,
			createReadStream(path.join(__dirname, 'dependencies/Document.jpg')),
			{fileName: `${getRandomString()}.jpg`}
		);

		const assetLibraryFriendlyURL = `/asset-library-${assetLibrary.id}`;

		try {
			await apiHelpers.jsonWebServicesStaging.enableLocalStaging({
				groupId: assetLibrary.siteId,
			});

			await page.goto(
				`/group${assetLibraryFriendlyURL}-staging${PORTLET_URLS.staging}`
			);

			await expect(
				page
					.locator('.cell-status')
					.getByText('Successful', {exact: true})
			).toBeVisible();

			await page.goto(
				`/group${assetLibraryFriendlyURL}-staging${PORTLET_URLS.documentLibrary}`
			);

			const publishToLiveMenuItem = page.getByRole('menuitem', {
				name: 'Publish to Live',
			});
			const stagingIndicatorButton = page.getByRole('button', {
				name: 'Staging',
			});

			await test.step('Open the new publish page without a modal', async () => {
				await stagingIndicatorButton.click();
				await publishToLiveMenuItem.click();

				await expect(page).toHaveURL(/view_new_publish/);
				await expect(page.getByRole('dialog')).toBeHidden();
				await expect(exportImportPage.nameInput).toBeVisible();
			});

			await test.step('Cancel returns to the documents page', async () => {
				await page.getByRole('link', {name: 'Cancel'}).click();

				await expect(page).not.toHaveURL(/view_new_publish/);
				await expect(page).toHaveURL(/DLAdminPortlet/);
			});

			await test.step('Publish lands on the processes list', async () => {
				await stagingIndicatorButton.click();
				await publishToLiveMenuItem.click();

				const name = `Publication-${getRandomString()}`;

				await exportImportPage.nameInput.fill(name);

				await page
					.getByRole('button', {name: 'Publish to Live'})
					.click();

				await expect(page).toHaveURL(/tabs1=processes/);
				await expect(
					exportImportPage.taskStatusLabel(name)
				).toBeVisible();
			});
		}
		finally {
			await disableStaging(page, assetLibraryFriendlyURL);
		}
	}
);
