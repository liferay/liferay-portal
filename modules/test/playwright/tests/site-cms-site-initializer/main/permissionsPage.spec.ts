/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {loginTest} from '../../../fixtures/loginTest';
import getRandomString from '../../../utils/getRandomString';

const test = mergeTests(
	dataApiHelpersTest,
	featureFlagsTest({
		'LPD-114063': {enabled: true},
	}),
	loginTest()
);

test(
	'Keeps unsaved changes in a folder defaults section across sections',
	{tag: '@LPD-116793'},
	async ({apiHelpers, page}) => {
		const checkbox = page.getByLabel(
			'Give Update permission to users with the Power User role.',
			{exact: true}
		);
		const sidebar = page.locator('.cms-sidebar-nav');

		await test.step('Add a contents folder to a space', async () => {
			const space = await apiHelpers.headlessAssetLibrary.createSpace();

			const folder =
				await apiHelpers.objectFolder.createObjectEntryFolder({
					parentObjectEntryFolderExternalReferenceCode: 'L_CONTENTS',
					scopeKey: space.name,
					title: getRandomString(),
				});

			await page.goto(
				`/web/cms/permissions?className=com.liferay.object.model.ObjectEntryFolder&classPK=${folder.id}`
			);

			await expect(
				page.getByRole('heading', {name: 'This Folder'})
			).toBeVisible();
		});

		await test.step('Change a role in the Contents section', async () => {
			await sidebar.getByText('Contents', {exact: true}).click();

			await checkbox.check();

			await expect(checkbox).toBeChecked();
		});

		await test.step('Go to subfolder and back should keep changed state', async () => {
			await sidebar.getByText('Subfolders', {exact: true}).click();

			await expect(
				page.getByRole('heading', {name: 'Subfolders'})
			).toBeVisible();

			await sidebar.getByText('Contents', {exact: true}).click();

			await expect(checkbox).toBeChecked();
		});
	}
);

test(
	'Saves the folder permissions and its defaults',
	{tag: '@LPD-116794'},
	async ({apiHelpers, page}) => {
		const checkbox = page.getByLabel(
			'Give Update permission to users with the Power User role.',
			{exact: true}
		);
		const saveButton = page.getByRole('button', {name: 'Save'});
		const sidebar = page.locator('.cms-sidebar-nav');

		const folder = await test.step<{
			externalReferenceCode: string;
			id: number;
		}>('Add a contents folder to a space', async () => {
			const space = await apiHelpers.headlessAssetLibrary.createSpace();

			const objectEntryFolder =
				await apiHelpers.objectFolder.createObjectEntryFolder({
					parentObjectEntryFolderExternalReferenceCode: 'L_CONTENTS',
					scopeKey: space.name,
					title: getRandomString(),
				});

			await page.goto(
				`/web/cms/permissions?className=com.liferay.object.model.ObjectEntryFolder&classPK=${objectEntryFolder.id}`
			);

			await expect(
				page.getByRole('heading', {name: 'This Folder'})
			).toBeVisible();
			await expect(saveButton).toBeDisabled();

			return objectEntryFolder;
		});

		await test.step('Change a role in the folder and in the Contents section', async () => {
			await checkbox.check();

			await sidebar.getByText('Contents', {exact: true}).click();

			await checkbox.check();
		});

		await test.step('Save', async () => {
			await saveButton.click();

			await expect(
				page.getByText(
					'Permissions were saved. New items created inside will use the updated defaults.'
				)
			).toBeVisible();
			await expect(saveButton).toBeDisabled();
		});

		await test.step('Check both changes through the API', async () => {
			const folderPermissions =
				await apiHelpers.objectFolder.getObjectEntryFolderPermissions(
					folder.id
				);

			expect(
				folderPermissions.find(
					({roleName}) => roleName === 'Power User'
				).actionIds
			).toContain('UPDATE');

			const defaultPermissions =
				await apiHelpers.objectFolder.getObjectEntryFolderDefaultPermissions(
					folder.externalReferenceCode
				);

			expect(defaultPermissions.L_CONTENTS['Power User']).toContain(
				'UPDATE'
			);
		});
	}
);
