/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {usersAndOrganizationsPagesTest} from '../../../fixtures/usersAndOrganizationsPagesTest';
import {liferayConfig} from '../../../liferay.config';

const test = mergeTests(usersAndOrganizationsPagesTest);

test(
	'User name fields reload from the portal when the language changes',
	{tag: '@LPD-119288'},
	async ({page, userRegistrationPage}) => {
		await test.step('Reload the fields from the portal', async () => {
			await userRegistrationPage.goto();

			const requestPromise = page.waitForRequest((request) =>
				request.url().includes('languageId=es_ES')
			);

			await userRegistrationPage.languageSelect.selectOption('es_ES');

			const request = await requestPromise;

			expect(new URL(request.url()).origin).toBe(
				new URL(liferayConfig.environment.baseUrl).origin
			);
		});

		await test.step('Reload the fields from the portal with an external current URL', async () => {
			const externalURL = 'https://www.example.com';

			await page.route(`${externalURL}/**`, (route) => route.abort());

			await userRegistrationPage.goto(
				`${externalURL}/?p_p_id=com_liferay_login_web_portlet_CreateAccountPortlet`
			);

			const requestPromise = page.waitForRequest((request) =>
				request.url().includes('languageId=es_ES')
			);

			await userRegistrationPage.languageSelect.selectOption('es_ES');

			const request = await requestPromise;

			expect(new URL(request.url()).origin).toBe(
				new URL(liferayConfig.environment.baseUrl).origin
			);
		});
	}
);
