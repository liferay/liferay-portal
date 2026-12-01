/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page, expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {loginTest} from '../../../fixtures/loginTest';
import getRandomString from '../../../utils/getRandomString';

const test = mergeTests(
	dataApiHelpersTest,
	featureFlagsTest({
		'LPD-45276': {enabled: true},
	}),
	loginTest()
);

async function clickCenter(page: Page, locator: Locator) {
	const box = await locator.boundingBox();

	await page.mouse.click(box.x + box.width / 2, box.y + box.height / 2);
}

test(
	'Icons inside Clarity editable links are rendered and clickable',
	{tag: '@LPD-65752'},
	async ({apiHelpers, baseURL, browser}) => {
		const site = await apiHelpers.headlessAdminSite.postSite({
			name: getRandomString(),
			templateKey: 'com.liferay.site.initializer.teaser.showcase',
			templateType: 'site-initializer',
		});

		const guestContext = await browser.newContext({baseURL});

		try {
			const guestPage = await guestContext.newPage();

			await test.step('Search button shows a teal search icon that links to the search page', async () => {
				await guestPage.goto(`/web${site.friendlyUrlPath}`);

				const searchIcon = guestPage.locator('.lexicon-icon-search');

				await expect(searchIcon.locator('use')).toHaveAttribute(
					'xlink:href',
					/icons\.svg#search$/
				);
				await expect(searchIcon).toHaveCSS(
					'color',
					'rgb(24, 116, 116)'
				);

				await clickCenter(guestPage, searchIcon);

				await expect(guestPage).toHaveURL(/\/search$/);
			});

			await test.step('Button with link text also shows its share icon', async () => {
				await guestPage.goto(`/web${site.friendlyUrlPath}/products`);

				const shareIcon = guestPage
					.locator('.component-button', {
						hasText: 'Explore Product List',
					})
					.locator('.lexicon-icon-share');

				await expect(shareIcon.locator('use')).toHaveAttribute(
					'xlink:href',
					/icons\.svg#share$/
				);

				await shareIcon.scrollIntoViewIfNeeded();

				await clickCenter(guestPage, shareIcon);

				await expect(guestPage).toHaveURL(/\/product-list$/);
			});
		}
		finally {
			await guestContext.close();
		}
	}
);
