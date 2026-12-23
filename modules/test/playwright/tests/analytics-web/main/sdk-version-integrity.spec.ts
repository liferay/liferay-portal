/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {isolatedChannelTest} from '../../../fixtures/isolatedChannelTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginAnalyticsCloudTest} from '../../../fixtures/loginAnalyticsCloudTest';
import {loginTest} from '../../../fixtures/loginTest';
import {ApiHelpers} from '../../../helpers/ApiHelpers';
import {isAnalyticsRunning} from './utils/consent';
import {setUpTrackedSite} from './utils/trackedSite';

const test = mergeTests(
	apiHelpersTest,
	dataApiHelpersTest,
	isolatedChannelTest,
	isolatedSiteTest,
	loginAnalyticsCloudTest(),
	loginTest()
);

const INTEGRITY =
	'sha384-FBofodPUsUo8ZjutDB4l4IK7TSblFzGN59xDxaB+hGrLJr3OnVBFxe/nAPl9uChi';

const SDK_VERSION = '1.5.0';

async function setSDKVersion(apiHelpers: ApiHelpers, sdkVersion: string) {
	await apiHelpers.put('/o/analytics-settings-rest/v1.0/sdk-configuration', {
		data: {selectedSDKVersion: sdkVersion},
		failOnStatusCode: true,
	});
}

test.describe(
	'Analytics SDK version with integrity',
	{
		tag: '@LPD-119045',
	},
	() => {
		test.afterEach(async ({apiHelpers}) => {
			await setSDKVersion(apiHelpers, 'latest');
		});

		test('A selected version loads with integrity', async ({
			analyticsChannel,
			apiHelpers,
			page,
			project,
			site,
		}) => {
			const paths = await setUpTrackedSite({
				analyticsChannel,
				apiHelpers,
				project,
				site,
			});

			await setSDKVersion(apiHelpers, SDK_VERSION);

			await page.goto(paths[0]);

			await expect.poll(() => isAnalyticsRunning(page)).toBeTruthy();

			const sdkScript = page.locator('script[src*="analytics-js"]');

			await expect(sdkScript).toHaveAttribute(
				'src',
				new RegExp(`/${SDK_VERSION}/analytics-all-min\\.js$`)
			);
			await expect(sdkScript).toHaveAttribute('crossorigin', 'anonymous');
			await expect(sdkScript).toHaveAttribute('integrity', INTEGRITY);
		});

		test('A changed SDK file is blocked', async ({
			analyticsChannel,
			apiHelpers,
			page,
			project,
			site,
		}) => {
			const paths = await setUpTrackedSite({
				analyticsChannel,
				apiHelpers,
				project,
				site,
			});

			await setSDKVersion(apiHelpers, SDK_VERSION);

			await page.route(
				`**/${SDK_VERSION}/analytics-all-min.js`,
				(route) =>
					route.fulfill({
						body: 'window.Analytics = {};',
						contentType: 'text/javascript',
						headers: {'Access-Control-Allow-Origin': '*'},
					})
			);

			const integrityError = page.waitForEvent('console', (message) =>
				message.text().includes('with computed SHA-384 integrity')
			);

			await page.goto(paths[0]);

			await integrityError;

			expect(
				await page.evaluate(() => (window as any).Analytics)
			).toBeUndefined();
		});
	}
);
