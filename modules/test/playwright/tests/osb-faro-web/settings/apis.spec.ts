/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {isolatedChannelTest} from '../../../fixtures/isolatedChannelTest';
import {loginAnalyticsCloudTest} from '../../../fixtures/loginAnalyticsCloudTest';
import {loginTest} from '../../../fixtures/loginTest';
import {JSONWebServicesOSBFaroApiHelper} from '../../../helpers/json-web-services/JSONWebServicesOSBFaroApiHelper';
import {waitForAlert} from '../../../utils/waitForAlert';
import {faroConfig} from '../main/faro.config';
import {ACPage, navigateToACSettingsViaURL} from '../main/utils/navigation';

export const test = mergeTests(
	apiHelpersTest,
	isolatedChannelTest,
	loginAnalyticsCloudTest(),
	loginTest()
);

test('Generate a new token after expired', async ({
	apiHelpers,
	page,
	project,
}) => {
	const jSONWebServicesOSBFaroApiHelper = new JSONWebServicesOSBFaroApiHelper(
		apiHelpers
	);

	const revokeActiveApiTokens = async () => {
		const apiTokens = await jSONWebServicesOSBFaroApiHelper.getApiTokens(
			project.groupId
		);

		for (const {expirationDate, token} of apiTokens) {
			const expirationTime =
				Number(expirationDate) || Date.parse(expirationDate);

			if (expirationTime > Date.now()) {
				await jSONWebServicesOSBFaroApiHelper.revokeApiToken(
					project.groupId,
					token
				);
			}
		}
	};

	await revokeActiveApiTokens();

	try {
		await test.step('Generate a new access token with instant expiration', async () => {
			const data = await jSONWebServicesOSBFaroApiHelper.fetchApiToken(
				project.groupId,
				1
			);

			const tokenId = data.token.slice(-4);

			await page.waitForTimeout(1000);

			await navigateToACSettingsViaURL({
				acPage: ACPage.apisTokensPage,
				page,
				projectID: project.groupId,
			});

			await test.step('Check if the token was expired', async () => {
				const rowToken = page.getByTestId(`row-token-${tokenId}`);

				expect(await rowToken.textContent()).toBe(
					`Token Ending In${tokenId}Expired`
				);
			});

			await test.step('Check if it is possible to create a new token', async () => {
				const generateNewTokenButton = page.getByText('Generate Token');

				await expect(generateNewTokenButton).toBeVisible();

				await generateNewTokenButton.click();

				await expect(
					page.getByText('New token was generated.')
				).toBeVisible();
			});
		});
	}
	finally {
		await revokeActiveApiTokens();
	}
});

test(
	'Revoke an access token and see it leave the token list',
	{tag: '@LPD-123054'},
	async ({apiHelpers, page, project}) => {
		const {token} = await apiHelpers.jsonWebServicesOSBFaro.fetchApiToken(
			project.groupId,
			3600
		);

		let revoked = false;

		try {
			await navigateToACSettingsViaURL({
				acPage: ACPage.apisTokensPage,
				page,
				projectID: project.groupId,
			});

			const tokenRow = page.getByRole('row').filter({
				has: page.getByTestId(`row-token-${token.slice(-4)}`),
			});

			await tokenRow.getByRole('button', {name: 'Revoke'}).click();

			const dialog = page.getByRole('dialog');

			await expect(
				dialog.getByText('Are you sure you want to revoke this token?')
			).toBeVisible();

			await dialog.getByRole('button', {name: 'Continue'}).click();

			await waitForAlert(page, 'Success:Token Successfully Revoked');

			revoked = true;

			await expect(tokenRow).toBeHidden();
		}
		finally {
			if (!revoked) {
				await apiHelpers.post(
					`${faroConfig.environment.baseUrl}/o/faro/main/${project.groupId}/oauth2/tokens/${token}/revoke`,
					{headers: await apiHelpers.getJSONWebServicesHeaders()}
				);
			}
		}
	}
);
