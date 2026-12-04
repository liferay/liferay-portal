/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {mergeTests} from '@playwright/test';

import {changeTrackingPagesTest} from '../../../../fixtures/changeTrackingPagesTest';
import {isolatedThemedLayoutTest} from '../../../../fixtures/isolatedThemedLayoutTest';

const test = mergeTests(
	changeTrackingPagesTest,
	isolatedThemedLayoutTest({themeId: 'speedwell_WAR_speedwelltheme'})
);

test(
	'Speedwell theme renders the Publications bar above the Control Menu',
	{tag: '@LPD-118845'},
	async ({changeTrackingPage, ctCollection, layout, page, site}) => {
		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyURL}`);

		await changeTrackingPage.workOnPublication(ctCollection);

		await changeTrackingPage.assertChangeTrackingIndicatorAboveControlMenu();
	}
);
