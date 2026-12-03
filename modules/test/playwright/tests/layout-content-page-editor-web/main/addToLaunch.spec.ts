/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {launchPagesTest} from '../../../fixtures/launchPagesTest';
import {loginTest} from '../../../fixtures/loginTest';
import {pageEditorPagesTest} from '../../../fixtures/pageEditorPagesTest';
import {clickAndExpectToBeVisible} from '../../../utils/clickAndExpectToBeVisible';
import getRandomString from '../../../utils/getRandomString';
import getPageDefinition from './utils/getPageDefinition';

const test = mergeTests(
	apiHelpersTest,
	featureFlagsTest({
		'LPD-72278': {enabled: true},
	}),
	isolatedSiteTest,
	launchPagesTest,
	loginTest(),
	pageEditorPagesTest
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
	'Adds a content page to a launch from the page editor',
	{tag: ['@LPD-117064']},
	async ({
		apiHelpers,
		launchItemSelectorPage,
		launchSetIds,
		page,
		pageEditorPage,
		site,
	}) => {
		const launchName = getRandomString();

		const launchSet = await apiHelpers.launch.createLaunchSet(launchName);

		launchSetIds.push(launchSet.id);

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition(),
			siteId: site.id,
			title: getRandomString(),
		});

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		await clickAndExpectToBeVisible({
			autoClick: true,
			target: page.getByRole('menuitem', {name: 'Add to Launch'}),
			trigger: page.getByRole('button', {
				exact: true,
				name: 'More Actions',
			}),
		});

		await launchItemSelectorPage.search(launchName);

		await launchItemSelectorPage.addToLaunch(launchName);

		expect(
			await apiHelpers.launch.getLaunchEntries(launchSet.id)
		).toHaveLength(1);
	}
);
