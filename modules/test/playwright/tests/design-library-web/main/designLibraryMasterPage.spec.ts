/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {loginTest} from '../../../fixtures/loginTest';
import {pageEditorPagesTest} from '../../../fixtures/pageEditorPagesTest';
import getRandomString from '../../../utils/getRandomString';
import {waitForAlert} from '../../../utils/waitForAlert';
import getFragmentDefinition from '../../layout-content-page-editor-web/main/utils/getFragmentDefinition';
import getPageDefinition from '../../layout-content-page-editor-web/main/utils/getPageDefinition';
import {designLibrariesPageTest} from './fixtures/designLibrariesPageTest';

const test = mergeTests(
	dataApiHelpersTest,
	designLibrariesPageTest,
	featureFlagsTest({
		'LPD-57283': {enabled: true},
		'LPD-81022': {enabled: true},
		'LPS-178052': {enabled: true},
	}),
	loginTest(),
	pageEditorPagesTest
);

async function selectMasterCard(blankCard: Locator, masterPageCard: Locator) {
	await expect(blankCard.locator('.card-type-asset-icon')).toHaveCSS(
		'color',
		'rgb(0, 110, 255)'
	);
	await expect(masterPageCard.locator('.card-type-asset-icon')).toHaveCSS(
		'color',
		'rgb(0, 110, 255)'
	);

	await masterPageCard.click();
}

test(
	'Can select a library master when adding a display page template or a content page template',
	{tag: ['@LPD-109440', '@LPD-109441', '@LPD-109442', '@LPD-109443']},
	async ({apiHelpers, designLibrariesPage, page, pageEditorPage}) => {

		// Add a design library with a master page

		const designLibrary =
			await apiHelpers.headlessAssetLibrary.createDesignLibrary();

		const masterPageName = getRandomString();

		await apiHelpers.jsonWebServicesLayoutPageTemplateEntry.addLayoutPageTemplateEntry(
			{
				groupId: String(designLibrary.siteId),
				name: masterPageName,
				type: 'master-layout',
			}
		);

		// Add a display page template with the master page

		await designLibrariesPage.goToDesignLibrary(designLibrary.name);

		await designLibrariesPage.clickAddAssetMenuItem(
			'New Display Page Template'
		);

		const blankCard = page.getByRole('button', {
			exact: true,
			name: 'Blank',
		});
		const masterPageCard = page.getByRole('button', {
			exact: true,
			name: masterPageName,
		});

		await selectMasterCard(blankCard, masterPageCard);

		const displayPageTemplateName = getRandomString();

		await page
			.getByLabel('Name', {exact: true})
			.fill(displayPageTemplateName);

		await page
			.getByLabel('Content Type')
			.selectOption({label: 'Web Content Article'});

		await page
			.getByLabel('Subtype')
			.selectOption({label: 'Basic Web Content'});

		await page.getByRole('button', {exact: true, name: 'Save'}).click();

		// Check the editor uses the master page

		await pageEditorPage.goToSidebarTab('Page Design Options');

		await expect(masterPageCard).toHaveClass(/tab-card--active/);

		// Publish it and check that it is in the design library

		await pageEditorPage.publishPage();

		await expect(
			designLibrariesPage.resourcesTable.getByRole('row', {
				name: displayPageTemplateName,
			})
		).toBeVisible();

		// Add a content page template in a new set with the master page

		await designLibrariesPage.clickAddAssetSubmenuItem(
			'Page Templates',
			'New Content Page Template'
		);

		await selectMasterCard(blankCard, masterPageCard);

		const addPageTemplateModal = page.getByRole('dialog', {
			name: 'Add Page Template',
		});

		const layoutPageTemplateEntryName1 = getRandomString();

		await addPageTemplateModal
			.getByLabel('Page Template Name')
			.fill(layoutPageTemplateEntryName1);

		const layoutPageTemplateCollectionName = getRandomString();

		await addPageTemplateModal
			.getByLabel('Page Template Set Name')
			.fill(layoutPageTemplateCollectionName);

		await addPageTemplateModal
			.getByRole('button', {exact: true, name: 'Save'})
			.click();

		// Check the editor uses the master page

		await pageEditorPage.goToSidebarTab('Page Design Options');

		await expect(masterPageCard).toHaveClass(/tab-card--active/);

		// Publish it and check that it is in the new set

		await pageEditorPage.publishPage();

		await expect(page).toHaveTitle(
			`Page Templates - ${designLibrary.name} - Liferay`
		);

		await expect(
			page.getByRole('heading', {name: layoutPageTemplateCollectionName})
		).toBeVisible();

		await expect(
			page
				.locator('.card-type-asset')
				.filter({hasText: layoutPageTemplateEntryName1})
		).toBeVisible();

		// Add another content page template from the set with the master page

		await page
			.getByRole('link', {exact: true, name: 'Content Page Template'})
			.click();

		await selectMasterCard(blankCard, masterPageCard);

		const layoutPageTemplateEntryName2 = getRandomString();

		await page
			.getByPlaceholder('Name', {exact: true})
			.fill(layoutPageTemplateEntryName2);

		await page.getByRole('button', {exact: true, name: 'Save'}).click();

		// Check the editor uses the master page

		await pageEditorPage.goToSidebarTab('Page Design Options');

		await expect(masterPageCard).toHaveClass(/tab-card--active/);

		// Publish it and check that it is in the same set

		await pageEditorPage.publishPage();

		await expect(
			page.getByRole('heading', {name: layoutPageTemplateCollectionName})
		).toBeVisible();

		await expect(
			page
				.locator('.card-type-asset')
				.filter({hasText: layoutPageTemplateEntryName2})
		).toBeVisible();
	}
);

test(
	'Can use a library master on a site page and fall back when the library is disconnected',
	{tag: '@LPD-108827'},
	async ({apiHelpers, designLibrariesPage, page, pageEditorPage}) => {

		// Add a design library with a master page, and connect a site

		const designLibrary =
			await apiHelpers.headlessAssetLibrary.createDesignLibrary();

		const masterPageName = getRandomString();

		await apiHelpers.jsonWebServicesLayoutPageTemplateEntry.addLayoutPageTemplateEntry(
			{
				groupId: String(designLibrary.siteId),
				name: masterPageName,
				type: 'master-layout',
			}
		);

		const site = await apiHelpers.headlessAdminSite.postSite({
			name: getRandomString(),
		});

		await apiHelpers.headlessAssetLibrary.connectSite(
			designLibrary.externalReferenceCode,
			site.externalReferenceCode
		);

		// Add a heading to the master page and publish it

		await designLibrariesPage.goToDesignLibrary(designLibrary.name);

		await page
			.getByRole('link', {exact: true, name: masterPageName})
			.click();

		await pageEditorPage.addFragment('Basic Components', 'Heading');

		await pageEditorPage.publishPage();

		// Select the library master for a site page

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				getFragmentDefinition({
					id: getRandomString(),
					key: 'BASIC_COMPONENT-paragraph',
				}),
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		await pageEditorPage.goToSidebarTab('Page Design Options');

		const masterPageCard = page.getByRole('button', {name: masterPageName});

		await masterPageCard.click();

		await expect(masterPageCard).toHaveClass(/tab-card--active/);

		const heading = page.getByText('Heading Example', {exact: true});

		await expect(heading).toBeVisible();

		// Publish the page and check the master on the live page

		await pageEditorPage.publishPage();

		const layoutURL = `/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`;

		await page.goto(layoutURL);

		await expect(heading).toBeVisible();

		// Disconnect the library and check the page falls back to no master

		await apiHelpers.headlessAssetLibrary.disconnectSite(
			designLibrary.externalReferenceCode,
			site.externalReferenceCode
		);

		await page.goto(layoutURL);

		await expect(heading).toBeHidden();
		await expect(page.locator('.component-paragraph')).toBeVisible();
	}
);

test(
	'Can add, edit, mark as default, rename, and open the permissions of a library master',
	{tag: ['@LPD-108814', '@LPD-108817']},
	async ({apiHelpers, designLibrariesPage, page, pageEditorPage}) => {

		// Add a master page from the New menu

		const designLibrary =
			await apiHelpers.headlessAssetLibrary.createDesignLibrary();

		await designLibrariesPage.goToDesignLibrary(designLibrary.name);

		await designLibrariesPage.clickNewMenuItem('New Master Page');

		const masterPageName = getRandomString();

		const modal = page.getByRole('dialog');

		await modal.getByLabel('Name').fill(masterPageName);

		await modal.getByRole('button', {exact: true, name: 'Save'}).click();

		// Edit the master page and go back to the design library

		await pageEditorPage.addFragment('Basic Components', 'Heading');

		await pageEditorPage.publishPage();

		await page.waitForURL(/view_resources_design_library/);

		await designLibrariesPage.clickRowActionsMenuItem(
			masterPageName,
			'Edit'
		);

		await page
			.locator('.control-menu-nav-item')
			.getByTitle(`Go to ${designLibrary.name}`)
			.click();

		const masterPageLink = page.getByRole('link', {
			exact: true,
			name: masterPageName,
		});

		await expect(masterPageLink).toBeVisible();

		// Mark the master page as default, then unmark it

		await designLibrariesPage.clickRowActionsMenuItem(
			masterPageName,
			'Mark as Default'
		);

		await waitForAlert(page);

		await designLibrariesPage.clickRowActionsMenuItem(
			masterPageName,
			'Unmark as Default'
		);

		await waitForAlert(page);

		// Rename the master page

		await designLibrariesPage.clickRowActionsMenuItem(
			masterPageName,
			'Rename'
		);

		const newMasterPageName = getRandomString();

		await modal.getByLabel('Name').fill(newMasterPageName);

		await modal.getByRole('button', {exact: true, name: 'Save'}).click();

		await expect(masterPageLink).toBeHidden();

		await expect(
			page.getByRole('link', {exact: true, name: newMasterPageName})
		).toBeVisible();

		// Open the permissions of the master page

		await designLibrariesPage.clickRowActionsMenuItem(
			newMasterPageName,
			'Permissions'
		);

		await expect(
			page
				.frameLocator('iframe[title="Permissions"]')
				.locator('#guest_ACTION_VIEW')
		).toBeVisible();
	}
);

test(
	'Can delete a library master only when no page template uses it',
	{tag: ['@LPD-108816', '@LPD-108817', '@LPD-119210']},
	async ({apiHelpers, designLibrariesPage, page}) => {
		const designLibrary =
			await apiHelpers.headlessAssetLibrary.createDesignLibrary();

		const masterPageName = getRandomString();

		const masterPageLink = page.getByRole('link', {
			exact: true,
			name: masterPageName,
		});

		let layoutPageTemplateEntryId: string;

		await test.step('Add a master page and a page template that uses it', async () => {
			const masterPage =
				await apiHelpers.jsonWebServicesLayoutPageTemplateEntry.addLayoutPageTemplateEntry(
					{
						groupId: String(designLibrary.siteId),
						name: masterPageName,
						type: 'master-layout',
					}
				);

			const layoutPageTemplateCollection =
				await apiHelpers.jsonWebServicesLayoutPageTemplateCollection.addLayoutPageTemplateCollection(
					{
						groupId: String(designLibrary.siteId),
						name: getRandomString(),
					}
				);

			const layoutPageTemplateEntry =
				await apiHelpers.jsonWebServicesLayoutPageTemplateEntry.addLayoutPageTemplateEntry(
					{
						groupId: String(designLibrary.siteId),
						layoutPageTemplateCollectionId:
							layoutPageTemplateCollection.layoutPageTemplateCollectionId,
						masterLayoutPlid: String(masterPage.plid),
						name: getRandomString(),
					}
				);

			layoutPageTemplateEntryId = String(
				layoutPageTemplateEntry.layoutPageTemplateEntryId
			);
		});

		await test.step('Check the master page in use cannot be deleted', async () => {
			await designLibrariesPage.goToDesignLibrary(designLibrary.name);

			await designLibrariesPage.clickRowActionsMenuItem(
				masterPageName,
				'Delete'
			);

			await page
				.getByRole('alert')
				.filter({hasText: `Delete design asset "${masterPageName}"?`})
				.getByRole('button', {name: 'Delete'})
				.click();

			await waitForAlert(
				page,
				'Error:You cannot delete master pages that are used by a page, a page template, or a display page template.',
				{type: 'danger'}
			);

			await expect(masterPageLink).toBeVisible();
		});

		await test.step('Delete the page template and then the master page', async () => {
			await apiHelpers.jsonWebServicesLayoutPageTemplateEntry.deleteLayoutPageTemplateEntry(
				{layoutPageTemplateEntryId}
			);

			await page.reload();

			await designLibrariesPage.delete(masterPageName);

			await expect(masterPageLink).toBeHidden();
		});
	}
);
