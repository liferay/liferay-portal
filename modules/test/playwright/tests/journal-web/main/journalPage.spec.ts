/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import {createCategories} from '../../../helpers/CreateCategories';
import getRandomString from '../../../utils/getRandomString';
import getBasicWebContentStructureId from '../../../utils/structured-content/getBasicWebContentStructureId';
import {journalPagesTest} from './fixtures/journalPagesTest';
import getDataStructureDefinition from './utils/getDataStructureDefinition';

export const test = mergeTests(
	apiHelpersTest,
	isolatedSiteTest,
	journalPagesTest,
	loginTest()
);

test(
	'List view displays folders and articles correctly',
	{
		tag: '@LPD-53481',
	},
	async ({apiHelpers, journalPage, page, site}) => {
		const basicWebContentStructureId =
			await getBasicWebContentStructureId(apiHelpers);

		await apiHelpers.jsonWebServicesJournal.addWebContent({
			ddmStructureId: basicWebContentStructureId,
			groupId: site.id,
			titleMap: {en_US: 'First Web content'},
		});

		await apiHelpers.jsonWebServicesJournal.addFolder({
			groupId: site.id,
		});

		await journalPage.goto(site.friendlyUrlPath);

		await journalPage.changeView('list');

		await expect(
			page
				.locator(
					'[id="_com_liferay_journal_web_portlet_JournalPortlet_articlesSearchContainer"]'
				)
				.getByText('Web Content', {exact: true})
		).toBeVisible();

		await expect(page.getByText('Folders')).toBeVisible();
	}
);

test(
	'Table view displays folders and articles correctly',
	{
		tag: '@LPD-42429',
	},
	async ({apiHelpers, journalPage, page, site}) => {
		const basicWebContentStructureId =
			await getBasicWebContentStructureId(apiHelpers);

		await apiHelpers.jsonWebServicesJournal.addWebContent({
			ddmStructureId: basicWebContentStructureId,
			groupId: site.id,
			titleMap: {en_US: 'First Web content'},
		});

		await apiHelpers.jsonWebServicesJournal.addFolder({
			groupId: site.id,
		});

		await journalPage.goto(site.friendlyUrlPath);

		await journalPage.changeView('table');

		await expect(
			page.getByRole('columnheader', {name: 'Title'})
		).toBeVisible();

		await expect(
			page.getByRole('columnheader', {name: 'Description'})
		).toBeVisible();

		await expect(
			page.getByRole('columnheader', {name: 'Author'})
		).toBeVisible();

		await expect(
			page.getByRole('cell', {exact: true, name: 'Web Content'})
		).toBeVisible();

		await expect(
			page.getByRole('cell', {exact: true, name: 'Folders'})
		).toBeVisible();

		await expect(
			page.getByRole('columnheader', {name: 'Status'})
		).toBeVisible();

		await expect(
			page.getByRole('columnheader', {name: 'Type'})
		).toBeVisible();

		await expect(
			page.getByRole('columnheader', {name: 'Modified Date'})
		).toBeVisible();

		await expect(
			page.getByRole('columnheader', {name: 'Display Date'})
		).toBeVisible();

		await expect(
			page.getByRole('columnheader', {name: 'Create Date'})
		).toBeVisible();
	}
);

test(
	'After clicking on Clear (filter by structure) you can see all the web contents',
	{
		tag: '@LPS-191026',
	},
	async ({apiHelpers, journalEditArticlePage, journalPage, page, site}) => {
		const basicWebContentStructureId =
			await getBasicWebContentStructureId(apiHelpers);

		await apiHelpers.jsonWebServicesJournal.addWebContent({
			ddmStructureId: basicWebContentStructureId,
			groupId: site.id,
			titleMap: {en_US: 'First Web content'},
		});

		const structureName = 'Structure Test';

		const dataDefinition = getDataStructureDefinition({
			defaultLanguageId: 'en_US',
			fields: [{name: 'Text', repeatable: false}],
			name: structureName,
		});

		await apiHelpers.dataEngine.createStructure(site.id, dataDefinition);

		await journalEditArticlePage.goto({
			siteUrl: site.friendlyUrlPath,
			structureName,
		});

		await journalEditArticlePage.createArticleForStructure({
			structureName,
			title: 'Second Web Content',
		});

		await journalPage.goto(site.friendlyUrlPath);

		await expect(
			page.getByRole('link', {name: 'First Web content'})
		).toBeVisible();

		await expect(
			page.getByRole('link', {name: 'Second Web content'})
		).toBeVisible();

		await page.getByLabel('Filter', {exact: true}).click();

		await page.getByRole('menuitem', {name: 'Structures'}).click();

		const structuresFrame = await page.frameLocator(
			'iframe[title="Structures"]'
		);

		await structuresFrame
			.getByLabel('Reverse Order Direction: Currently Descending')
			.waitFor();

		await structuresFrame
			.getByRole('cell', {name: 'Basic Web Content'})
			.click();

		await expect(
			page.getByRole('link', {name: 'Second Web content'})
		).toBeHidden();

		await page
			.getByLabel('Clear 1 Result for Structures: Basic Web Content')
			.click();

		await expect(
			page.getByRole('link', {name: 'Second Web content'})
		).toBeVisible();
	}
);

test(
	'Validate Modified Date format in Table View',
	{
		tag: '@LPD-48258',
	},
	async ({apiHelpers, journalPage, page, site}) => {
		const basicWebContentStructureId =
			await getBasicWebContentStructureId(apiHelpers);

		await apiHelpers.jsonWebServicesJournal.addWebContent({
			ddmStructureId: basicWebContentStructureId,
			groupId: site.id,
			titleMap: {en_US: 'First Web content'},
		});

		await journalPage.goto(site.friendlyUrlPath);

		expect(
			page.getByRole('row', {name: /\d+ .* ago by .*/i})
		).toBeVisible();
	}
);

test(
	'Current item checkbox is disabled in Related Assets',
	{
		tag: '@LPD-54293',
	},
	async ({apiHelpers, journalEditArticlePage, journalPage, page, site}) => {
		const basicWebContentStructureId =
			await getBasicWebContentStructureId(apiHelpers);

		const webContentTitles = [
			'First Web Content',
			'Second Web Content',
			'Third Web Content',
		];

		for (const title of webContentTitles) {
			await apiHelpers.jsonWebServicesJournal.addWebContent({
				ddmStructureId: basicWebContentStructureId,
				groupId: site.id,
				titleMap: {en_US: title},
			});
		}

		await journalPage.goto(site.friendlyUrlPath);

		await page.getByRole('link', {name: 'First Web Content'}).click();

		const modal = page.locator('.modal-dialog');

		await expect(async () => {
			await journalEditArticlePage.openRelatedAsset();

			await expect(
				modal.getByLabel('Select Second Web Content')
			).toBeVisible({timeout: 3000});
		}).toPass();

		await expect(modal.getByLabel('Select First Web Content')).toBeHidden();

		await expect(
			modal.locator('.cell-select-item input:not([disabled])')
		).toHaveCount(2);
	}
);

test(
	'Check Search Works in View History Page',
	{
		tag: '@LPD-54659',
	},
	async ({apiHelpers, journalPage, page, site}) => {
		const basicWebContentStructureId =
			await getBasicWebContentStructureId(apiHelpers);

		const webContent =
			await apiHelpers.jsonWebServicesJournal.addWebContent({
				ddmStructureId: basicWebContentStructureId,
				groupId: site.id,
				titleMap: {en_US: 'test'},
			});

		await apiHelpers.jsonWebServicesJournal.editWebContent(
			{title: 'Basic Web Content'},
			site.id,
			webContent
		);

		await journalPage.goto(site.friendlyUrlPath);

		await page.getByRole('button', {name: 'Actions'}).click();
		await page.getByRole('menuitem', {name: 'View History'}).click();

		await page.getByRole('button', {name: 'Versions'}).waitFor();

		await journalPage.changeView('Table');

		const resultRows = page.locator('tbody tr[data-selectable="true"]');

		await resultRows.first().waitFor({state: 'visible'});

		const searchInput = page.locator('input[type="search"]');
		await searchInput.waitFor({state: 'visible'});
		await searchInput.fill('Basic');
		await searchInput.press('Enter');

		await page
			.locator('div')
			.filter({hasText: /^Clear$/})
			.waitFor();

		await resultRows.first().waitFor({state: 'visible'});
		const count = await resultRows.count();
		expect(count).toBe(1);
	}
);

test(
	'Validate PrimaryKey for Folder in Related Assets',
	{
		tag: '@LPD-55314',
	},
	async ({apiHelpers, journalEditArticlePage, journalPage, page, site}) => {
		const basicWebContentStructureId =
			await getBasicWebContentStructureId(apiHelpers);

		const folder = await apiHelpers.jsonWebServicesJournal.addFolder({
			groupId: site.id,
		});

		await apiHelpers.jsonWebServicesJournal.addWebContent({
			ddmStructureId: basicWebContentStructureId,
			folderId: folder.folderId,
			groupId: site.id,
			titleMap: {en_US: 'Related Web Content'},
		});

		await apiHelpers.jsonWebServicesJournal.addWebContent({
			ddmStructureId: basicWebContentStructureId,
			groupId: site.id,
			titleMap: {en_US: 'Basic Web content'},
		});

		await journalPage.goto(site.friendlyUrlPath);

		await page.getByRole('link', {name: 'Basic Web content'}).click();

		const itemCheckbox = page
			.locator('.modal-dialog')
			.getByLabel('Select Related Web Content');

		await expect(async () => {
			await journalEditArticlePage.openRelatedAsset();

			await expect(itemCheckbox).toBeVisible({timeout: 3000});
		}).toPass();

		// The selector item's checkbox holds the related asset's primary key.

		const primaryKey = await itemCheckbox.getAttribute('value');

		expect(/[[{]/.test(primaryKey || '')).toBeFalsy();
	}
);

test(
	'Folders come first when having multiple pages and filtering by Approved',
	{
		tag: '@LPD-55865',
	},
	async ({apiHelpers, journalPage, page, site}) => {
		const basicWebContentStructureId =
			await getBasicWebContentStructureId(apiHelpers);

		for (let i = 1; i <= 6; i++) {
			await apiHelpers.jsonWebServicesJournal.addFolder({
				groupId: site.id,
				name: `Folder ${i}`,
			});
		}

		for (let i = 1; i <= 6; i++) {
			await apiHelpers.jsonWebServicesJournal.addWebContent({
				ddmStructureId: basicWebContentStructureId,
				groupId: site.id,
				titleMap: {en_US: `Web Content ${i}`},
			});
		}

		for (let i = 7; i <= 12; i++) {
			await apiHelpers.jsonWebServicesJournal.addFolder({
				groupId: site.id,
				name: `Folder ${i}`,
			});
		}

		for (let i = 7; i <= 12; i++) {
			await apiHelpers.jsonWebServicesJournal.addWebContent({
				ddmStructureId: basicWebContentStructureId,
				groupId: site.id,
				titleMap: {en_US: `Web Content ${i}`},
			});
		}

		await journalPage.goto(site.friendlyUrlPath);

		await page.getByLabel('Filter', {exact: true}).click();

		await page.getByRole('menuitem', {name: 'Approved'}).click();

		await page.getByLabel('Filter', {exact: true}).click();

		const webContentFilter = page.getByRole('menuitem', {
			name: 'Web Content',
		});

		if ((await webContentFilter.getAttribute('aria-selected')) !== 'true') {
			await webContentFilter.click();
		}

		await page.keyboard.press('Escape');

		const foldersList = await page
			.getByRole('link')
			.filter({hasText: 'Folder'})
			.all();
		expect(foldersList.length).toBe(12);
	}
);

test(
	'Permissions dialog is launched with the roles list visible',
	{
		tag: '@LPD-63441',
	},
	async ({apiHelpers, journalPage, page, site}) => {
		const basicWebContentStructureId =
			await getBasicWebContentStructureId(apiHelpers);

		for (let i = 1; i <= 2; i++) {
			await apiHelpers.jsonWebServicesJournal.addWebContent({
				ddmStructureId: basicWebContentStructureId,
				groupId: site.id,
				titleMap: {en_US: `Web Content ${i}`},
			});
		}

		await journalPage.goto(site.friendlyUrlPath);

		const checkboxes = page.locator(
			'input[type="checkbox"][name="_com_liferay_journal_web_portlet_JournalPortlet_rowIdsJournalArticle"]'
		);

		const count = await checkboxes.count();

		for (let i = 0; i < count; i++) {
			await checkboxes.nth(i).check();
		}

		await page.getByTitle('Actions', {exact: true}).click();

		const permissionsButton = page.locator(
			'button[data-action="changePermissions"]',
			{hasText: 'Permissions'}
		);

		await permissionsButton.click();

		const permissionsFrame = page.frameLocator(
			'iframe[title*="Permissions"]'
		);

		const guestTd = permissionsFrame.locator('td.lfr-role-column', {
			hasText: 'Guest',
		});

		await guestTd.waitFor({state: 'attached', timeout: 10000});

		await expect(guestTd).toBeVisible();
	}
);

test(
	'Web Content Category Filter shows public categories only',
	{
		tag: '@LPP-60943',
	},
	async ({apiHelpers, journalPage, page, site}) => {
		const basicWebContentStructureId =
			await getBasicWebContentStructureId(apiHelpers);

		for (let i = 1; i <= 2; i++) {
			await apiHelpers.jsonWebServicesJournal.addWebContent({
				ddmStructureId: basicWebContentStructureId,
				groupId: site.id,
				titleMap: {en_US: `Web Content ${i}`},
			});
		}

		const vocabularyName = 'Private Vocabulary 1';
		const internalCategoryName = 'Internal Category 1';

		await createCategories({
			apiHelpers,
			categoryNames: [{name: internalCategoryName}],
			siteId: site.id,
			vocabularyName,
			vocabularyVisibility: true,
		});

		await journalPage.goto(site.friendlyUrlPath);

		await page.getByLabel('Filter', {exact: true}).click();

		await page.getByRole('menuitem', {name: 'Categories'}).click();

		const categoriesFrame = page.frameLocator(
			'iframe[title*="Filter by Categories"]'
		);

		await expect(
			categoriesFrame.locator('text=' + vocabularyName)
		).toHaveCount(0);
	}
);

test('Sorting must be disabled when the Recent filter is applied', async ({
	apiHelpers,
	journalPage,
	page,
	site,
}) => {
	const title = getRandomString();

	const basicWebContentStructureId =
		await getBasicWebContentStructureId(apiHelpers);

	await apiHelpers.jsonWebServicesJournal.addWebContent({
		ddmStructureId: basicWebContentStructureId,
		groupId: site.id,
		titleMap: {en_US: `${title}`},
	});

	await journalPage.goto(site.friendlyUrlPath);

	await page.getByLabel('Filter', {exact: true}).click();

	await page.getByRole('menuitem', {name: 'Recent'}).click();

	await expect(page.getByLabel('Order')).not.toBeVisible();
});

test('Correct order must be applied when searching', async ({
	apiHelpers,
	journalPage,
	site,
}) => {
	const title1 = 'EMEA Guild';
	const title2 = 'APAC Guild';

	const basicWebContentStructureId =
		await getBasicWebContentStructureId(apiHelpers);

	await apiHelpers.jsonWebServicesJournal.addWebContent({
		ddmStructureId: basicWebContentStructureId,
		groupId: site.id,
		titleMap: {en_US: `${title1}`},
	});

	await apiHelpers.jsonWebServicesJournal.addWebContent({
		ddmStructureId: basicWebContentStructureId,
		groupId: site.id,
		titleMap: {en_US: `${title2}`},
	});

	await journalPage.goto(site.friendlyUrlPath);

	await journalPage.setOrderBy('Title');

	await journalPage.assertJournalArticlePosition(1, title1);
	await journalPage.assertJournalArticlePosition(2, title2);

	await journalPage.setOrderBy('Create Date');

	await journalPage.assertJournalArticlePosition(1, title2);
	await journalPage.assertJournalArticlePosition(2, title1);
});

test(
	'Ensure the related asset type is shown as text',
	{
		tag: '@LPD-119552',
	},
	async ({apiHelpers, journalPage, page, site}) => {
		const randomString = getRandomString();

		const structureName = `<b>${randomString}</b>`;

		await test.step('Add a web content related to a web content of a structure with markup in its name', async () => {
			const structure = await apiHelpers.dataEngine.createStructure(
				site.id,
				getDataStructureDefinition({
					defaultLanguageId: 'en_US',
					fields: [{fieldType: 'text', name: 'Text'}],
					name: structureName,
				})
			);

			const relatedStructuredContent =
				await apiHelpers.headlessDelivery.postStructuredContent({
					contentStructureId: Number(structure.id),
					datePublished: null,
					siteId: site.id,
					title: 'Related Web Content',
				});

			await apiHelpers.headlessDelivery.postStructuredContent({
				contentStructureId:
					await getBasicWebContentStructureId(apiHelpers),
				datePublished: null,
				relatedContents: [
					{
						contentType: 'StructuredContent',
						id: relatedStructuredContent.id,
						title: 'Related Web Content',
					},
				],
				siteId: site.id,
				title: 'Basic Web Content',
			});
		});

		await test.step('Ensure the related asset type is shown as text', async () => {
			await journalPage.goto(site.friendlyUrlPath);

			await page.getByRole('link', {name: 'Basic Web Content'}).click();

			await expect(
				page.locator('.list-group-subtitle', {hasText: randomString})
			).toHaveText(structureName);

			await expect(
				page.locator('b', {hasText: randomString})
			).toHaveCount(0);
		});
	}
);
