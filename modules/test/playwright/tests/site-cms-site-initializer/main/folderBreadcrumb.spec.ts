/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {loginTest} from '../../../fixtures/loginTest';
import {clickAndExpectToBeVisible} from '../../../utils/clickAndExpectToBeVisible';
import getRandomString from '../../../utils/getRandomString';
import {cmsPagesTest} from './fixtures/cmsPagesTest';

const test = mergeTests(
	cmsPagesTest,
	dataApiHelpersTest,
	featureFlagsTest({'LPD-112761': {enabled: true}}),
	loginTest()
);

test(
	'Edit the current folder from the breadcrumb',
	{tag: '@LPD-118574'},
	async ({apiHelpers, assetsPage, page}) => {
		const parentFolder =
			await apiHelpers.objectFolder.createObjectEntryFolder({
				parentObjectEntryFolderExternalReferenceCode: 'L_CONTENTS',
				scopeKey: 'Default',
				title: getRandomString(),
			});

		const folder = await apiHelpers.objectFolder.createObjectEntryFolder({
			parentObjectEntryFolderExternalReferenceCode:
				parentFolder.externalReferenceCode,
			scopeKey: 'Default',
			title: getRandomString(),
		});

		await assetsPage.gotoFolder(String(folder.id), folder.title);

		await clickAndExpectToBeVisible({
			autoClick: true,
			target: page.getByRole('menuitem', {name: 'Edit'}),
			trigger: page
				.locator('.cms-breadcrumb')
				.getByRole('button', {name: 'More Actions'}),
		});

		await expect(page.getByLabel('Name')).toHaveValue(folder.title);
	}
);
