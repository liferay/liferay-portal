/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {clickAndExpectToBeVisible} from '../../../utils/clickAndExpectToBeVisible';
import {samplePageTest} from '../../frontend-taglib/main/fixtures/samplePageTest';
import {TabName} from '../../frontend-taglib/main/pages/SamplePage';

export const test = mergeTests(
	featureFlagsTest({
		'LPS-178052': {enabled: true},
	}),
	samplePageTest
);

test(
	'Check dropdown menu has show',
	{tag: '@LPD-64072'},
	async ({page, samplePage}) => {
		await test.step('Select Logo Selector link', async () => {
			await samplePage.selectTab(TabName.ICON_MENU);
		});

		const buttonMenuTrigger = page.getByRole('button', {
			name: 'Sample Add',
		});

		await buttonMenuTrigger.waitFor({state: 'visible'});

		await buttonMenuTrigger.click();

		const locator = page.locator('div.open.show.lfr-icon-menu-open');

		await page.addLocatorHandler(locator, async () => {
			await expect(locator).toBeVisible();

			await expect(
				page.locator('.dropdown.lfr-icon-menu.open')
			).toBeVisible();
		});
	}
);

test(
	'Overlay is removed from DOM after menu is closed',
	{
		tag: '@LPD-53924',
	},
	async ({page, samplePage}) => {
		const overlay = page.locator('.overlay');

		await test.step('Select Icon Menu tab', async () => {
			await samplePage.selectTab(TabName.ICON_MENU);
		});

		await test.step('Set viewport for mobile resolution', async () => {
			await page.setViewportSize({height: 720, width: 360});
		});

		await test.step('Open and close menu', async () => {
			await clickAndExpectToBeVisible({
				target: overlay,
				timeout: 2000,
				trigger: page.getByRole('button', {name: 'Sample Add'}),
			});

			// Click a corner of the mask because the menu can cover its center

			await page
				.locator('.yui3-widget-mask')
				.click({position: {x: 5, y: 5}});
		});

		await test.step('Check overlay has been removed from DOM', async () => {
			await expect(overlay).toHaveCount(0);
		});
	}
);
