/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {commercePagesTest} from '../../../../fixtures/commercePagesTest';
import {dataApiHelpersTest} from '../../../../fixtures/dataApiHelpersTest';
import {loginTest} from '../../../../fixtures/loginTest';
import getRandomString from '../../../../utils/getRandomString';

export const test = mergeTests(
	commercePagesTest,
	dataApiHelpersTest,
	loginTest()
);

test(
	'Account selector shows account names as text',
	{tag: '@LPD-119698'},
	async ({apiHelpers, commerceAccountItemSelectorPage}) => {
		const name = `<b>${getRandomString()}</b>`;

		await test.step('Add an account the current user belongs to', async () => {
			const account = await apiHelpers.headlessAdminUser.postAccount({
				name,
				type: 'business',
			});

			const userAccount =
					(await apiHelpers.headlessAdminUser.getMyUserAccount()) as unknown as TUserAccount;

			await apiHelpers.headlessAdminUser.assignUserToAccountByEmailAddress(
				account.id,
				[userAccount.emailAddress]
			);
		});

		await test.step('Check the account name in the selector', async () => {
			await commerceAccountItemSelectorPage.goto();

			await expect(
				commerceAccountItemSelectorPage.nameCell(name)
			).toBeVisible();
		});
	}
);
