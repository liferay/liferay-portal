/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

/* eslint-disable no-console */

import type {FullConfig, Reporter} from '@playwright/test/reporter';

export default class BrowsersReporter implements Reporter {
	onBegin(config: FullConfig) {
		const browsers = new Set<string>();

		for (const project of config.projects) {
			const {browserName, channel, defaultBrowserType} = project.use;

			browsers.add(
				channel || browserName || defaultBrowserType || 'chromium'
			);
		}

		console.log(Array.from(browsers).join(' '));
	}
}
