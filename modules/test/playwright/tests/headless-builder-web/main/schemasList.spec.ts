/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {loginTest} from '../../../fixtures/loginTest';
import {uiElementsPageTest} from '../../../fixtures/uiElementsTest';
import getRandomString from '../../../utils/getRandomString';
import {setFDSItemsPerPage} from '../../../utils/setFDSItemsPerPage';
import {headlessBuilderPagesTest} from './fixtures/headlessBuilderPagesTest';

const test = mergeTests(
	dataApiHelpersTest,
	headlessBuilderPagesTest({}),
	loginTest(),
	uiElementsPageTest
);

function getUTCDate(offsetDays: number) {
	const date = new Date();

	return new Date(
		date.getUTCFullYear(),
		date.getUTCMonth(),
		date.getUTCDate() + offsetDays
	);
}

test(
	'Can create schemas and list, sort, search, filter and paginate them',
	{tag: '@LPD-109945'},
	async ({
		apiHelpers,
		applicationPage,
		headlessBuilderPage,
		page,
		schemaPage,
		uiElementsPage,
	}) => {
		const application = await apiHelpers.objectEntry.postObjectEntry(
			{
				applicationStatus: 'unpublished',
				baseURL: `test-${getRandomString()}`,
				title: getRandomString(),
			},
			'headless-builder/applications'
		);

		apiHelpers.data.push({id: application.id, type: 'apiApplication'});

		await headlessBuilderPage.goto();
		await headlessBuilderPage.goToEditApplication(application.title);
		await applicationPage.goToSchemasTab();

		// Check the empty state

		await expect(page.getByText('No API Schema Found')).toBeVisible();
		await expect(applicationPage.addSchemaButton).toBeVisible();

		// Check that canceling does not create the schema

		const namePrefix = getRandomString();

		const names = [];

		for (let i = 1; i <= 11; i++) {
			names.push(`${namePrefix}${String(i).padStart(2, '0')}`);
		}

		const dialog = page.getByRole('dialog');

		await applicationPage.addSchemaButton.click();
		await applicationPage.schemaNameTextBox.fill(names[0]);
		await applicationPage.setSchemaMainObjectDefinition('APIApplication');
		await dialog.getByRole('button', {name: 'Cancel'}).click();

		await expect(dialog).toBeHidden();
		await expect(page.getByText('No API Schema Found')).toBeVisible();

		// Create a second schema in an application that already has one

		const postSchema = async (name: string) => {
			await apiHelpers.objectEntry.postObjectEntry(
				{
					description: getRandomString(),
					mainObjectDefinitionERC: 'L_API_APPLICATION',
					name,
					r_apiApplicationToAPISchemas_l_apiApplicationId:
						application.id,
				},
				'headless-builder/schemas'
			);
		};

		await postSchema(names[0]);

		await applicationPage.addSchemaButton.click();
		await applicationPage.schemaNameTextBox.fill(names[1]);
		await applicationPage.setSchemaMainObjectDefinition('APIApplication');
		await applicationPage.createButton.click();

		await expect(
			page.getByText('New API application schema was created.')
		).toBeVisible();
		await expect(dialog).toBeHidden();
		await expect(applicationPage.schemaNameTextBox).toHaveValue(names[1]);
		await expect(
			page.getByLabel('Object definition APIApplication is selected.')
		).toBeVisible();
		await expect(schemaPage.propertiesTab).toBeVisible();

		await uiElementsPage.cancelButton.click();

		await expect(applicationPage.getTableRow(names[0])).toBeVisible();
		await expect(applicationPage.getTableRow(names[1])).toBeVisible();

		for (const name of names.slice(2)) {
			await postSchema(name);
		}

		await headlessBuilderPage.goto();
		await headlessBuilderPage.goToEditApplication(application.title);
		await applicationPage.goToSchemasTab();

		// Check the columns and the actions

		for (const label of ['Description', 'Last updated', 'Name']) {
			await expect(
				page.getByRole('columnheader').getByText(label, {exact: true})
			).toBeVisible();
		}

		await applicationPage.openTableRowActions(names[0]);

		await expect(page.getByRole('menuitem', {name: 'Edit'})).toBeVisible();
		await expect(
			page.getByRole('menuitem', {name: 'Delete'})
		).toBeVisible();

		await page.keyboard.press('Escape');

		// Sort by name and by last updated

		const rows = page.locator('.fds tbody tr');

		for (const label of ['Name', 'Last updated']) {
			await page.getByRole('columnheader').getByText(label).click();

			await expect(rows.nth(0)).toContainText(names[0]);
			await expect(rows.nth(1)).toContainText(names[1]);

			await page.getByRole('columnheader').getByText(label).click();

			await expect(rows.nth(0)).toContainText(names[10]);
			await expect(rows.nth(1)).toContainText(names[9]);
		}

		// Search by name

		await applicationPage.searchTable(names[10]);

		await expect(applicationPage.getTableRow(names[10])).toBeVisible();
		await expect(applicationPage.getTableRow(names[0])).toHaveCount(0);

		await applicationPage.searchTable('');

		// Filter by last updated

		await applicationPage.filterTableByLastUpdated(
			getUTCDate(0),
			getUTCDate(1)
		);

		await expect(
			page.getByRole('button', {exact: true, name: 'Clear'})
		).toBeVisible();
		await expect(rows).toHaveCount(11);

		await page.getByRole('button', {exact: true, name: 'Clear'}).click();

		await applicationPage.filterTableByLastUpdated(
			getUTCDate(-2),
			getUTCDate(-2),
			true
		);

		await expect(rows).toHaveCount(0);

		await page.getByRole('button', {exact: true, name: 'Clear'}).click();

		// Paginate

		await setFDSItemsPerPage(page, 10);

		await expect(
			page.getByText('Showing 1 to 10 of 11 entries.')
		).toBeVisible();

		await page.getByLabel('Go to page, 2').click();

		await expect(
			page.getByText('Showing 11 to 11 of 11 entries.')
		).toBeVisible();
		await expect(rows).toHaveCount(1);
	}
);

test(
	'Can delete a schema',
	{tag: '@LPD-109945'},
	async ({apiHelpers, applicationPage, headlessBuilderPage, page}) => {
		const name = getRandomString();

		const application = await apiHelpers.objectEntry.postObjectEntry(
			{
				apiApplicationToAPISchemas: [
					{
						externalReferenceCode: getRandomString(),
						mainObjectDefinitionERC: 'L_API_APPLICATION',
						name,
					},
				],
				applicationStatus: 'published',
				baseURL: `test-${getRandomString()}`,
				title: getRandomString(),
			},
			'headless-builder/applications'
		);

		apiHelpers.data.push({id: application.id, type: 'apiApplication'});

		await headlessBuilderPage.goto();
		await headlessBuilderPage.goToEditApplication(application.title);
		await applicationPage.goToSchemasTab();
		await applicationPage.openTableRowActions(name);
		await page.getByRole('menuitem', {name: 'Delete'}).click();

		const dialog = page.getByRole('dialog');

		await expect(
			dialog.getByText(
				'This action cannot be undone and will erase all schema information.'
			)
		).toBeVisible();
		await expect(
			dialog.getByText('Linked endpoints may change their behaviour.')
		).toBeVisible();

		// Cancel the deletion

		await dialog.getByRole('button', {name: 'Cancel'}).click();

		await expect(dialog).toBeHidden();
		await expect(applicationPage.getTableRow(name)).toBeVisible();

		// Delete the schema

		await applicationPage.openTableRowActions(name);
		await page.getByRole('menuitem', {name: 'Delete'}).click();
		await dialog.getByRole('button', {name: 'Delete'}).click();

		await expect(
			page.getByText('The schema was deleted successfully.')
		).toBeVisible();
		await expect(applicationPage.getTableRow(name)).toHaveCount(0);
	}
);
