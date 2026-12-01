/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {loginTest} from '../../../fixtures/loginTest';
import {pagesAdminPagesTest} from '../../../fixtures/pagesAdminPagesTest';
import getRandomString from '../../../utils/getRandomString';

const test = mergeTests(
	dataApiHelpersTest,
	featureFlagsTest({
		'LPS-174417': {enabled: true},
	}),
	loginTest(),
	pagesAdminPagesTest
);

test(
	'Adding a Site page with the friendly URL of a Site Template page warns about the conflict',
	{tag: ['@LPD-118499', '@LPS-174417']},
	async ({apiHelpers, page, pagesAdminPage}) => {

		// Create a Site from a Site Template and wait for its pages

		const layoutSetPrototype =
			await apiHelpers.jsonWebServicesLayoutSetPrototype.addLayoutSetPrototypes(
				{name: 'SiteTemplate-' + getRandomString()}
			);

		apiHelpers.data.push({
			id: layoutSetPrototype.layoutSetPrototypeId,
			type: 'layoutSetPrototype',
		});

		const layoutSetPrototypeGroup =
			await apiHelpers.jsonWebServicesGroup.getGroupByKey(
				layoutSetPrototype.companyId,
				layoutSetPrototype.layoutSetPrototypeId
			);

		const mergedPageName = 'page-' + getRandomString();

		await apiHelpers.jsonWebServicesLayout.addLayout({
			groupId: layoutSetPrototypeGroup.groupId,
			privateLayout: 'true',
			title: mergedPageName,
		});

		const site = await apiHelpers.headlessAdminSite.postSite({
			name: 'Site-' + getRandomString(),
			templateKey: layoutSetPrototype.layoutSetPrototypeId,
			templateType: 'site-template',
		});

		await expect
			.poll(
				async () => {
					const sitePages =
						await apiHelpers.headlessAdminSite.getPages(
							site.externalReferenceCode,
							'flatten=true&pageSize=100&privateLayout=false'
						);

					return sitePages.items?.some(
						(item) => item.name_i18n['en-US'] === mergedPageName
					);
				},
				{timeout: 30000}
			)
			.toBeTruthy();

		// Add a Site Template page that is not synced to the Site

		const pageName = 'page-' + getRandomString();

		await apiHelpers.jsonWebServicesLayout.addLayout({
			groupId: layoutSetPrototypeGroup.groupId,
			privateLayout: 'true',
			title: pageName,
		});

		// Add a Site page with the same friendly URL and accept the warning

		let confirmMessage = '';

		page.once('dialog', async (dialog) => {
			confirmMessage = dialog.message();

			await dialog.accept();
		});

		await pagesAdminPage.goto(site.friendlyUrlPath);
		await pagesAdminPage.clickNewButtonAndWaitForBlankTemplate();
		await pagesAdminPage.addPage({name: pageName});

		expect(confirmMessage).toBe(
			'The friendly URL of the page you are trying to save conflicts with a friendly URL of a page in the site template, from which this site was created. Are you sure you want to configure the page with this friendly URL?'
		);

		// The Pages admin flags the conflicting page

		await pagesAdminPage.goto(site.friendlyUrlPath);

		await expect(
			page.getByRole('link', {
				exact: true,
				name: `${pageName}. There is a page with the same friendly URL in the site template.`,
			})
		).toBeVisible();
	}
);
