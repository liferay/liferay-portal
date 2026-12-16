/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import {pageEditorPagesTest} from '../../../fixtures/pageEditorPagesTest';
import getRandomString from '../../../utils/getRandomString';
import {performLoginViaApi} from '../../../utils/performLogin';
import getFragmentDefinition from './utils/getFragmentDefinition';
import getPageDefinition from './utils/getPageDefinition';

const test = mergeTests(
	dataApiHelpersTest,
	featureFlagsTest({
		'LPD-85746': {enabled: true},
		'LPD-86903': {enabled: true},
		'LPS-178052': {enabled: true},
	}),
	isolatedSiteTest,
	loginTest(),
	pageEditorPagesTest
);

test(
	'Experiences targeting an audience are shown to its visitors',
	{tag: '@LPD-117838'},
	async ({apiHelpers, browser, page, pageEditorPage, site}) => {

		// Create an audience matching the browser language

		const audienceName = 'Audience ' + getRandomString();

		await apiHelpers.jsonWebServicesAudiencesEntry.addAudiencesEntry({
			name: audienceName,
			rules: [{attribute: 'language', operator: 'eq', value: 'en-US'}],
		});

		// Create a page with a Heading fragment and go to edit mode

		const headingId = getRandomString();

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				getFragmentDefinition({
					id: headingId,
					key: 'BASIC_COMPONENT-heading',
				}),
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		// Create an experience targeting the audience and prioritize it

		await pageEditorPage.createExperience('E1');

		await pageEditorPage.editExperienceSegment('E1', audienceName);

		await pageEditorPage.prioritizeExperience('E1');

		// Edit the heading text in the experience and publish the page

		await pageEditorPage.editTextEditable(
			headingId,
			'element-text',
			'E1 Text'
		);

		await pageEditorPage.publishPage();

		// The visitor matches the audience and sees the experience

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`);

		await page.reload();

		await expect(page.getByText('E1 Text')).toBeVisible();

		await expect(page.getByText('Heading Example')).not.toBeVisible();

		// A visitor matching no audience sees the default experience

		const nonMatchingContext = await browser.newContext({locale: 'es-ES'});

		const nonMatchingPage = await nonMatchingContext.newPage();

		await performLoginViaApi({page: nonMatchingPage, screenName: 'test'});

		await nonMatchingPage.goto(
			`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`
		);

		await nonMatchingPage.reload();

		await expect(
			nonMatchingPage.getByText('Heading Example')
		).toBeVisible();

		await expect(nonMatchingPage.getByText('E1 Text')).not.toBeVisible();

		await nonMatchingContext.close();

		// Delete the page so the audience is no longer used

		await apiHelpers.jsonWebServicesLayout.deleteLayout(layout.id);
	}
);

test(
	'Experiences follow the name and external reference code of their audience',
	{tag: '@LPD-117838'},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Create an audience matching every visitor

		const audiencesEntry =
			await apiHelpers.jsonWebServicesAudiencesEntry.addAudiencesEntry({
				name: 'Audience ' + getRandomString(),
			});

		// Create a page with a Heading fragment and go to edit mode

		const headingId = getRandomString();

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				getFragmentDefinition({
					id: headingId,
					key: 'BASIC_COMPONENT-heading',
				}),
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		// Create a prioritized experience targeting the audience, edit the
		// heading text in it and publish the page

		await pageEditorPage.createExperience('E1');

		await pageEditorPage.editExperienceSegment('E1', audiencesEntry.name);

		await pageEditorPage.prioritizeExperience('E1');

		await pageEditorPage.editTextEditable(
			headingId,
			'element-text',
			'E1 Text'
		);

		await pageEditorPage.publishPage();

		// Rename the audience and change its external reference code

		const audienceName = 'Audience ' + getRandomString();

		await apiHelpers.jsonWebServicesAudiencesEntry.updateAudiencesEntry({
			audiencesEntry: {
				...audiencesEntry,
				externalReferenceCode: getRandomString(),
				name: audienceName,
			},
		});

		// The experience shows the new audience name

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		await pageEditorPage.openExperienceSelector();

		await expect(
			page.locator('.dropdown-menu__experience', {hasText: 'E1'})
		).toContainText(audienceName);

		await pageEditorPage.closeExperienceSelector();

		// The visitor still matches the audience and sees the experience

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`);

		await page.reload();

		await expect(page.getByText('E1 Text')).toBeVisible();

		await expect(page.getByText('Heading Example')).not.toBeVisible();

		// Delete the page so the audience is no longer used

		await apiHelpers.jsonWebServicesLayout.deleteLayout(layout.id);
	}
);
