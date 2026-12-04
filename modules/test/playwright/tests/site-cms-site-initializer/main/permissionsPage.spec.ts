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
