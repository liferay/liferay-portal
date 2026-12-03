/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {loginTest} from '../../../fixtures/loginTest';
import getRandomString from '../../../utils/getRandomString';
import {performUserSwitch, userData} from '../../../utils/performLogin';
import {layoutSetPrototypePageTest} from './fixtures/layoutSetPrototypePageTest';

const test = mergeTests(
	dataApiHelpersTest,
	layoutSetPrototypePageTest,
	loginTest()
);

test(
	'Site Templates can be added, edited, activated, deactivated and deleted',
	{tag: ['@LPD-118499', '@LPS-84497', '@LPS-87081']},
	async ({apiHelpers, layoutSetPrototypePage, page}) => {
		test.slow();

		const bulkSiteTemplateNames = [
			'SiteTemplate-' + getRandomString(),
			'SiteTemplate-' + getRandomString(),
		];
		const siteTemplateName = 'SiteTemplate-' + getRandomString();

		const activeCell = (name: string, active: 'No' | 'Yes') =>
			page
				.getByRole('row')
				.filter({hasText: name})
				.getByRole('cell', {exact: true, name: active});

		let siteExternalReferenceCode = '';

		const deleteSite = async () => {
			if (!siteExternalReferenceCode) {
				return;
			}

			apiHelpers.data.splice(
				apiHelpers.data.findIndex(
					(item) =>
						item.id === siteExternalReferenceCode &&
						item.type === 'site'
				),
				1
			);

			await apiHelpers.headlessAdminSite.deleteSite(
				siteExternalReferenceCode
			);

			siteExternalReferenceCode = '';
		};

		try {

			// Add a Site Template

			const description = getRandomString();

			await layoutSetPrototypePage.goto();
			await layoutSetPrototypePage.addSiteTemplate(
				siteTemplateName,
				description
			);

			let layoutSetPrototypeId = '';

			await expect(async () => {
				const layoutSetPrototypes =
					await apiHelpers.jsonWebServicesLayoutSetPrototype.getLayoutSetPrototypes();

				layoutSetPrototypeId =
					layoutSetPrototypes.find(
						(layoutSetPrototype) =>
							layoutSetPrototype.nameCurrentValue ===
							siteTemplateName
					)?.layoutSetPrototypeId ?? '';

				expect(layoutSetPrototypeId).toBeTruthy();
			}).toPass({timeout: 30000});

			await layoutSetPrototypePage.goto();

			await expect(activeCell(siteTemplateName, 'Yes')).toBeVisible();
			await expect(
				page.locator('tr', {hasText: siteTemplateName})
			).toContainText(description);

			// Edit its name and description

			const editedDescription = getRandomString();
			const editedName = siteTemplateName + '-Edit';

			await layoutSetPrototypePage.editSiteTemplateSettings(
				layoutSetPrototypeId,
				{description: editedDescription, name: editedName}
			);
			await layoutSetPrototypePage.goto();

			await expect(
				page.locator('tr', {hasText: editedName})
			).toContainText(editedDescription);

			// Deactivate and activate it from the list

			await layoutSetPrototypePage.deactivateSiteTemplate(editedName);

			await expect(activeCell(editedName, 'No')).toBeVisible();

			await layoutSetPrototypePage.activateSiteTemplate(editedName);

			await expect(activeCell(editedName, 'Yes')).toBeVisible();

			// Deactivate and activate it from its settings

			await layoutSetPrototypePage.editSiteTemplateSettings(
				layoutSetPrototypeId,
				{active: false}
			);
			await layoutSetPrototypePage.goto();

			await expect(activeCell(editedName, 'No')).toBeVisible();

			await layoutSetPrototypePage.editSiteTemplateSettings(
				layoutSetPrototypeId,
				{active: true}
			);
			await layoutSetPrototypePage.goto();

			await expect(activeCell(editedName, 'Yes')).toBeVisible();

			// Only Site administrators can edit the pages of a linked Site

			const site = await apiHelpers.headlessAdminSite.postSite({
				name: 'Site-' + getRandomString(),
				templateKey: layoutSetPrototypeId,
				templateType: 'site-template',
			});

			siteExternalReferenceCode = site.externalReferenceCode;

			const editButton = page
				.locator('.control-menu-nav-item')
				.getByTitle('Edit', {exact: true});

			await expect(async () => {
				await page.goto(`/web${site.friendlyUrlPath}`);

				await expect(editButton).toBeVisible({timeout: 2000});
			}).toPass({timeout: 30000});

			const user = await apiHelpers.headlessAdminUser.postUserAccount();

			userData[user.alternateName] = {
				name: user.givenName,
				password: 'test',
				surname: user.familyName,
			};

			await apiHelpers.jsonWebServicesUser.addGroupUsers(
				String(site.id),
				[String(user.id)]
			);

			await performUserSwitch(page, user.alternateName);

			await page.goto(`/web${site.friendlyUrlPath}`);

			await expect(page).toHaveTitle(new RegExp(site.name));
			await expect(editButton).toBeHidden();

			await performUserSwitch(page, 'test');

			// A Site Template used by a Site cannot be deleted

			await layoutSetPrototypePage.goto();
			await layoutSetPrototypePage.deleteSiteTemplate(editedName);

			await expect(
				page.getByText(
					'You cannot delete site templates that are used by a site.'
				)
			).toBeVisible();

			// Delete it from the list once no Site uses it

			await deleteSite();

			await layoutSetPrototypePage.goto();
			await layoutSetPrototypePage.deleteSiteTemplate(editedName);

			await expect(
				page.locator('tr', {hasText: editedName})
			).toBeHidden();

			// Delete Site Templates in bulk

			for (const name of bulkSiteTemplateNames) {
				await apiHelpers.jsonWebServicesLayoutSetPrototype.addLayoutSetPrototypes(
					{name}
				);
			}

			await layoutSetPrototypePage.goto();
			await layoutSetPrototypePage.deleteSiteTemplatesInBulk(
				bulkSiteTemplateNames
			);

			for (const name of bulkSiteTemplateNames) {
				await expect(page.locator('tr', {hasText: name})).toBeHidden();
			}
		}
		finally {
			await deleteSite();

			const layoutSetPrototypes =
				await apiHelpers.jsonWebServicesLayoutSetPrototype.getLayoutSetPrototypes();

			for (const layoutSetPrototype of layoutSetPrototypes) {
				if (
					layoutSetPrototype.nameCurrentValue.startsWith(
						siteTemplateName
					) ||
					bulkSiteTemplateNames.includes(
						layoutSetPrototype.nameCurrentValue
					)
				) {
					await apiHelpers.jsonWebServicesLayoutSetPrototype.deleteLayoutSetPrototypes(
						layoutSetPrototype.layoutSetPrototypeId
					);
				}
			}
		}
	}
);
