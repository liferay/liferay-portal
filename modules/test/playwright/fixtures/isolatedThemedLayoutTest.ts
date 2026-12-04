/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {mergeTests} from '@playwright/test';

import {ApiHelpers} from '../helpers/ApiHelpers';
import getRandomString from '../utils/getRandomString';
import {isolatedSiteTest} from './isolatedSiteTest';

export interface IsolatedThemedLayoutOptions {
	themeId: string;
}

const test = mergeTests(isolatedSiteTest);

function isolatedThemedLayoutTest({themeId}: IsolatedThemedLayoutOptions) {
	return test.extend<{layout: Layout}>({
		layout: [
			async ({backendPage, site}, use) => {
				const apiHelpers = new ApiHelpers(backendPage);

				await apiHelpers.jsonWebServicesLayoutSet.updateLookAndFeel({
					groupId: String(site.id),
					themeId,
				});

				const layout = await apiHelpers.jsonWebServicesLayout.addLayout(
					{
						groupId: String(site.id),
						title: getRandomString(),
					}
				);

				await use(layout);
			},
			{auto: true},
		],
	});
}

export {isolatedThemedLayoutTest};
