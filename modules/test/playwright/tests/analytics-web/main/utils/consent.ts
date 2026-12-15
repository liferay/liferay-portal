/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page} from '@playwright/test';

export async function changeOneTrustConsent(page: Page, groups: string[]) {
	await page.evaluate((groups) => {
		const oneTrustWindow = window as any;

		oneTrustWindow.OptanonActiveGroups = `,${groups.join(',')},`;

		for (const callback of oneTrustWindow.__oneTrustCallbacks) {
			callback();
		}
	}, groups);
}

export async function isAnalyticsRunning(page: Page) {
	return page.evaluate(() => {
		const analytics = (window as any).Analytics;

		return !!analytics && !analytics._disposed;
	});
}

export async function mockOneTrust(page: Page, groups: string[]) {
	await page.addInitScript((groups) => {
		const oneTrustWindow = window as any;

		oneTrustWindow.__oneTrustCallbacks = [];
		oneTrustWindow.OneTrust = {
			OnConsentChanged: (callback: () => void) => {
				oneTrustWindow.__oneTrustCallbacks.push(callback);
			},
		};
		oneTrustWindow.OptanonActiveGroups = `,${groups.join(',')},`;
	}, groups);
}

export async function setLiferayPerformanceConsent(
	page: Page,
	accepted: boolean
) {
	await page.evaluate((accepted) => {
		document.cookie = `CONSENT_TYPE_PERFORMANCE=${accepted}; path=/`;

		Liferay.fire('cookieBannerSetCookie');
	}, accepted);
}
