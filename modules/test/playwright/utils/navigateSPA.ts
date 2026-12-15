/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page} from '@playwright/test';

export default async function navigateSPA(page: Page, path: string) {
	await page.evaluate(
		(path) =>
			new Promise<void>((resolve) => {
				Liferay.once('endNavigate', () => resolve());

				(Liferay as any).SPA.app.navigate(path);
			}),
		path
	);
}
