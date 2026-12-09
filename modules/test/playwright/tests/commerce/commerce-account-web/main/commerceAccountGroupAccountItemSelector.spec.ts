/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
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
	'Show account names as text in the account group account selector',
	{tag: ['@LPD-119696']},
	async ({apiHelpers, commerceAccountGroupAccountItemSelectorPage, page}) => {
		const imageId = 'image' + getRandomString();

		const name = `<img src=x id=${imageId} onerror=alert(document.domain)>`;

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

		page.on('dialog', async (dialog) => {
			await dialog.dismiss();

			throw new Error('Unexpected dialog: ' + dialog.message());
		});

		await commerceAccountGroupAccountItemSelectorPage.goto();

		await expect(
			commerceAccountGroupAccountItemSelectorPage.nameCells.filter({
				hasText: name,
			})
		).toHaveText(name);
		await expect(
			commerceAccountGroupAccountItemSelectorPage.image(imageId)
		).toHaveCount(0);
	}
);
