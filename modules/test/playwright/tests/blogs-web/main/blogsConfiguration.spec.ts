/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import getRandomString from '../../../utils/getRandomString';
import {blogsPagesTest} from './fixtures/blogsPagesTest';

const test = mergeTests(blogsPagesTest, isolatedSiteTest, loginTest());

test(
	'Ensure the configuration heading is shown as text',
	{
		tag: '@LPD-119243',
	},
	async ({blogsPage, page, site}) => {
		const randomString = getRandomString();

		const navigation = `<b>${randomString}</b>`;

		await test.step('Open the configuration with the navigation value', async () => {
			await blogsPage.goToConfiguration(site.friendlyUrlPath);

			await page
				.getByRole('menuitem', {exact: true, name: 'Email From'})
				.click();

			await expect(page).toHaveURL(/_navigation=email-from/);

			const url = new URL(page.url());

			for (const key of [...url.searchParams.keys()]) {
				if (key.endsWith('_navigation')) {
					url.searchParams.set(key, navigation);
				}
			}

			await page.goto(url.toString());
		});

		await test.step('Ensure the configuration heading is shown as text', async () => {
			await expect(
				page.locator('h2', {hasText: randomString})
			).toHaveText(navigation);

			await expect(
				page.locator('b', {hasText: randomString})
			).toHaveCount(0);
		});
	}
);
