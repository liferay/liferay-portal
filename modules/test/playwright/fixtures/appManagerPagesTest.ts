/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {test} from '@playwright/test';

import {AppManagerPage} from '../pages/marketplace-app-manager-web/AppManagerPage';
import {BundleBlacklistPage} from '../pages/marketplace-app-manager-web/BundleBlacklistPage';

const appManagerPagesTest = test.extend<{
	appManagerPage: AppManagerPage;
	bundleBlacklistPage: BundleBlacklistPage;
}>({
	appManagerPage: async ({page}, use) => {
		await use(new AppManagerPage(page));
	},
	bundleBlacklistPage: async ({page}, use) => {
		await use(new BundleBlacklistPage(page));
	},
});

export {appManagerPagesTest};
