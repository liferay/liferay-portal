/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {launchPagesTest} from '../../../fixtures/launchPagesTest';
import {loginTest} from '../../../fixtures/loginTest';
import createUserWithPermissions from '../../../utils/createUserWithPermissions';
import getRandomString from '../../../utils/getRandomString';
import {performUserSwitchViaApi} from '../../../utils/performLogin';

const test = mergeTests(
	apiHelpersTest,
	featureFlagsTest({
		'LPD-72278': {enabled: true},
	}),
	launchPagesTest,
	loginTest()
).extend<{launchSetIds: number[]}>({
	launchSetIds: async ({apiHelpers}, use) => {
		const launchSetIds: number[] = [];

		await use(launchSetIds);

		for (const launchSetId of launchSetIds) {
			await apiHelpers.launch.deleteLaunchSet(launchSetId);
		}
	},
});

test(
	'Hides the New Launch button without permission to add launches',
	{tag: ['@LPD-122282']},
	async ({apiHelpers, launchSetIds, launchesPage, page}) => {

		// Add a launch

		const launchName = getRandomString();

		const launchSet = await apiHelpers.launch.createLaunchSet(launchName);

		launchSetIds.push(launchSet.id);

		// Check as an administrator

		await launchesPage.goto();

		await expect(launchesPage.newLaunchButton).toBeVisible();

		// Check as a user who can only view launches

		const companyId = await page.evaluate(() =>
			Liferay.ThemeDisplay.getCompanyId()
		);
		const {className} = await apiHelpers.get(
			`${apiHelpers.baseUrl}object-admin/v1.0/object-definitions/by-external-reference-code/L_LAUNCH_SET`
		);

		const user = await createUserWithPermissions({
			apiHelpers,
			rolePermissions: [
				{
					actionIds: ['VIEW_CONTROL_PANEL'],
					primaryKey: companyId,
					resourceName: '90',
					scope: 1,
				},
				{
					actionIds: ['ACCESS_IN_CONTROL_PANEL', 'VIEW'],
					primaryKey: companyId,
					resourceName:
						'com_liferay_launch_web_portlet_LaunchPortlet',
					scope: 1,
				},
				{
					actionIds: ['VIEW'],
					primaryKey: companyId,
					resourceName: className,
					scope: 1,
				},
			],
		});

		await performUserSwitchViaApi(page, user.alternateName);

		await launchesPage.goto();

		await expect(
			page.getByRole('row').filter({hasText: launchName})
		).toBeVisible();
		await expect(launchesPage.newLaunchButton).toBeHidden();
	}
);
