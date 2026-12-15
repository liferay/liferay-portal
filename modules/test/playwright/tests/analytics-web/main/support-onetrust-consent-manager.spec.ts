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
import navigateSPA from '../../../utils/navigateSPA';
import {
	changeOneTrustConsent,
	isAnalyticsRunning,
	mockOneTrust,
} from './utils/consent';
import {setUpTrackedSite, trackPageViewedEvents} from './utils/trackedSite';

const test = mergeTests(
	apiHelpersTest,
	dataApiHelpersTest,
	isolatedChannelTest,
	isolatedSiteTest,
	loginAnalyticsCloudTest(),
	loginTest()
);

const GROUPS_PERFORMANCE = ['C0001', 'C0002'];

const GROUPS_STRICTLY_NECESSARY = ['C0001'];

test.describe(
	'OneTrust Consent Manager',
	{
		tag: '@LPD-119040',
	},
	() => {
		test('Performance consent tracks normal and SPA navigation', async ({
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

			await mockOneTrust(page, GROUPS_PERFORMANCE);

			const countPageViewed = trackPageViewedEvents(page);

			// Normal navigation

			await page.goto(paths[0]);

			await expect.poll(() => countPageViewed('MyPage1')).toBe(1);

			// SPA navigation

			await navigateSPA(page, paths[1]);
			await navigateSPA(page, paths[2]);

			await expect.poll(() => countPageViewed('MyPage2')).toBe(1);
			await expect.poll(() => countPageViewed('MyPage3')).toBe(1);

			await page.waitForTimeout(3000);

			expect(countPageViewed('MyPage2')).toBe(1);
			expect(countPageViewed('MyPage3')).toBe(1);
		});

		test('No performance consent tracks nothing', async ({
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

			await mockOneTrust(page, GROUPS_STRICTLY_NECESSARY);

			await page.goto(paths[0]);

			await navigateSPA(page, paths[1]);

			await expect(
				page.locator('script[src*="analytics-js"]')
			).toHaveCount(0);

			expect(await isAnalyticsRunning(page)).toBeFalsy();
		});

		test('Revoked consent stops tracking', async ({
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

			await mockOneTrust(page, GROUPS_PERFORMANCE);

			await page.goto(paths[0]);

			await expect.poll(() => isAnalyticsRunning(page)).toBeTruthy();

			// Revoke the consent

			await changeOneTrustConsent(page, GROUPS_STRICTLY_NECESSARY);

			await expect.poll(() => isAnalyticsRunning(page)).toBeFalsy();

			// Navigate by SPA

			await navigateSPA(page, paths[1]);

			expect(await isAnalyticsRunning(page)).toBeFalsy();
		});

		test('Consent changes load the SDK once', async ({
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

			await mockOneTrust(page, GROUPS_PERFORMANCE);

			const countPageViewed = trackPageViewedEvents(page);

			await page.goto(paths[0]);

			await expect.poll(() => countPageViewed('MyPage1')).toBe(1);

			// Confirm the consent twice

			await changeOneTrustConsent(page, GROUPS_PERFORMANCE);
			await changeOneTrustConsent(page, GROUPS_PERFORMANCE);

			await page.waitForTimeout(3000);

			await expect(
				page.locator('script[src*="analytics-js"]')
			).toHaveCount(1);
			expect(countPageViewed('MyPage1')).toBe(1);

			// Navigate by SPA

			await navigateSPA(page, paths[1]);
			await navigateSPA(page, paths[2]);

			await expect.poll(() => countPageViewed('MyPage3')).toBe(1);

			expect(
				await page.evaluate(
					() => (window as any).__oneTrustCallbacks.length
				)
			).toBe(1);
		});
	}
);
