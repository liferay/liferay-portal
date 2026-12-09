/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../../fixtures/dataApiHelpersTest';
import {loginTest} from '../../../../fixtures/loginTest';
import {getRandomInt} from '../../../../utils/getRandomInt';
import {commerceAccountItemSelectorPagesTest} from './fixtures/commerceAccountItemSelectorPagesTest';

export const test = mergeTests(
	commerceAccountItemSelectorPagesTest,
	dataApiHelpersTest,
	loginTest()
);

test(
	'Account group names are shown as text in the account group selector',
	{tag: ['@LPD-119697']},
	async ({apiHelpers, commerceAccountGroupItemSelectorPage, page}) => {
		const keywords = 'AccountGroup' + getRandomInt();

		const name = `${keywords} <img src=x onerror="alert('xss')">`;

		await test.step('Add an account group with markup in its name', async () => {
			const accountGroup =
				await apiHelpers.headlessAdminUser.postAccountGroup({name});

			apiHelpers.data.push({
				id: accountGroup.id,
				type: 'accountGroup',
			});
		});

		await test.step('Open the selector and check the name is shown as text', async () => {
			page.on('dialog', async (dialog) => {
				if (dialog.type() === 'alert') {
					throw new Error('XSS');
				}
			});

			await expect(async () => {
				await commerceAccountGroupItemSelectorPage.goto(keywords);

				await expect(
					commerceAccountGroupItemSelectorPage.accountGroupCell(name)
				).toBeVisible({timeout: 1000});
			}).toPass();

			await expect(page.locator('img[src="x"]')).toHaveCount(0);
		});
	}
);
