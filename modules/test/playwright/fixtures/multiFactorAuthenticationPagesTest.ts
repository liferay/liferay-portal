/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {test} from '@playwright/test';

import {EmailOneTimePasswordConfigurationPage} from '../pages/multi-factor-authentication/EmailOneTimePasswordConfigurationPage';
import {MultiFactorAuthenticationConfigurationPage} from '../pages/multi-factor-authentication/MultiFactorAuthenticationConfigurationPage';
import {TimeBasedOneTimePasswordConfigurationPage} from '../pages/multi-factor-authentication/TimeBasedOneTimePasswordConfigurationPage';

const multiFactorAuthenticationPagesTest = test.extend<{
	emailOneTimePasswordConfigurationPage: EmailOneTimePasswordConfigurationPage;
	multiFactorAuthenticationConfigurationPage: MultiFactorAuthenticationConfigurationPage;
	timeBasedOneTimePasswordConfigurationPage: TimeBasedOneTimePasswordConfigurationPage;
}>({
	emailOneTimePasswordConfigurationPage: async ({page}, use) => {
		await use(new EmailOneTimePasswordConfigurationPage(page));
	},
	multiFactorAuthenticationConfigurationPage: async ({page}, use) => {
		await use(new MultiFactorAuthenticationConfigurationPage(page));
	},
	timeBasedOneTimePasswordConfigurationPage: async ({page}, use) => {
		await use(new TimeBasedOneTimePasswordConfigurationPage(page));
	},
});

export {multiFactorAuthenticationPagesTest};
