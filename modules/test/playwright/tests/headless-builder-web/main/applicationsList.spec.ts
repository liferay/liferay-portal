/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {loginTest} from '../../../fixtures/loginTest';
import {formatDateForUI} from '../../../utils/applyFDSDateTimeRangeFilter';
import {applyFDSSelectionFilter} from '../../../utils/applyFDSSelectionFilter';
import getRandomString from '../../../utils/getRandomString';
import {setFDSItemsPerPage} from '../../../utils/setFDSItemsPerPage';
import {headlessBuilderPagesTest} from './fixtures/headlessBuilderPagesTest';

const test = mergeTests(
	dataApiHelpersTest,
	headlessBuilderPagesTest({}),
	loginTest()
);

test(
	'can list API applications, sort them and filter them by status',
	{tag: ['@LPD-106934', '@LPD-109945']},
	async ({apiHelpers, headlessBuilderPage, page}) => {
		const applications = [];

		for (const applicationStatus of [
			'published',
			'unpublished',
			'unpublished',
		]) {
			const application = await apiHelpers.objectEntry.postObjectEntry(
				{
					applicationStatus,
					baseURL: `test-${getRandomString()}`,
					title: getRandomString(),
				},
				'headless-builder/applications'
			);

			apiHelpers.data.push({id: application.id, type: 'apiApplication'});

			applications.push(application);
		}

		const failedResponses: string[] = [];

		page.on('response', (response) => {
			if (response.status() >= 400 && response.url().includes('/o/')) {
				failedResponses.push(`${response.status()} ${response.url()}`);
			}
		});

		await headlessBuilderPage.goto();

		await setFDSItemsPerPage(page, 50);

		const [publishedApplication, ...unpublishedApplications] = applications;

		await expect(
			headlessBuilderPage.getApplicationRow(publishedApplication.title)
		).toContainText('Published');

		for (const unpublishedApplication of unpublishedApplications) {
			await expect(
				headlessBuilderPage.getApplicationRow(
					unpublishedApplication.title
				)
			).toContainText('Unpublished');
		}

		const statusColumnHeader = page
			.getByRole('columnheader')
			.getByText('Status');

		for (const publishedFirst of [true, false]) {
			await statusColumnHeader.click();

			await expect(async () => {
				const rowTexts = await page
					.locator('.fds tbody tr')
					.allInnerTexts();

				const getRowIndex = (title: string) =>
					rowTexts.findIndex((rowText) => rowText.includes(title));

				const publishedRowIndex = getRowIndex(
					publishedApplication.title
				);

				expect(publishedRowIndex).toBeGreaterThan(-1);

				for (const unpublishedApplication of unpublishedApplications) {
					const unpublishedRowIndex = getRowIndex(
						unpublishedApplication.title
					);

					expect(unpublishedRowIndex).toBeGreaterThan(-1);

					if (publishedFirst) {
						expect(publishedRowIndex).toBeLessThan(
							unpublishedRowIndex
						);
					}
					else {
						expect(publishedRowIndex).toBeGreaterThan(
							unpublishedRowIndex
						);
					}
				}
			}).toPass({timeout: 15000});
		}

		// Sort by title and by last updated

		const getTitlesInRowOrder = async () => {
			const rowTexts = await page
				.locator('.fds tbody tr')
				.allInnerTexts();

			return applications
				.map(({title}) => ({
					rowIndex: rowTexts.findIndex((rowText) =>
						rowText.includes(title)
					),
					title,
				}))
				.sort((a, b) => a.rowIndex - b.rowIndex)
				.map(({title}) => title);
		};

		const titles = applications.map(({title}) => title);

		for (const [label, ascendingTitles] of [
			[
				'Title',
				[...titles].sort((a, b) =>
					a.slice(0, 8).localeCompare(b.slice(0, 8))
				),
			],
			['Last updated', titles],
		] as const) {
			for (const expectedTitles of [
				ascendingTitles,
				[...ascendingTitles].reverse(),
			]) {
				await page.getByRole('columnheader').getByText(label).click();

				await expect(async () => {
					expect(await getTitlesInRowOrder()).toEqual(expectedTitles);
				}).toPass({timeout: 15000});
			}
		}

		// Search by title

		const searchInput = page
			.locator('.fds')
			.getByRole('searchbox', {name: 'Search'});

		await searchInput.fill(publishedApplication.title);
		await page.keyboard.press('Enter');

		await expect(
			headlessBuilderPage.getApplicationRow(publishedApplication.title)
		).toBeVisible();

		for (const unpublishedApplication of unpublishedApplications) {
			await expect(
				headlessBuilderPage.getApplicationRow(
					unpublishedApplication.title
				)
			).toHaveCount(0);
		}

		await searchInput.fill(getRandomString());
		await page.keyboard.press('Enter');

		await expect(page.getByText('No Results Found')).toBeVisible();

		await searchInput.fill('');
		await page.keyboard.press('Enter');

		// Filter by status

		await applyFDSSelectionFilter(page, {
			filter: 'Status',
			multiple: false,
			value: 'Published',
		});

		await expect(
			headlessBuilderPage.getApplicationRow(publishedApplication.title)
		).toBeVisible();

		for (const unpublishedApplication of unpublishedApplications) {
			await expect(
				headlessBuilderPage.getApplicationRow(
					unpublishedApplication.title
				)
			).toHaveCount(0);
		}

		await page.getByRole('button', {exact: true, name: 'Clear'}).click();

		await applyFDSSelectionFilter(page, {
			chained: true,
			exclude: true,
			filter: 'Status',
			multiple: false,
			value: 'Published',
		});

		for (const unpublishedApplication of unpublishedApplications) {
			await expect(
				headlessBuilderPage.getApplicationRow(
					unpublishedApplication.title
				)
			).toContainText('Unpublished');
		}

		await expect(
			headlessBuilderPage.getApplicationRow(publishedApplication.title)
		).toHaveCount(0);

		// Filter by last updated

		const lastUpdatedDate = formatDateForUI(new Date(2023, 5, 30));

		await page.getByRole('button', {exact: true, name: 'Filter'}).click();
		await page.getByRole('button', {exact: true, name: 'Back'}).click();
		await page.getByRole('menuitem', {name: 'Last updated'}).click();
		await page.getByRole('textbox', {name: 'From'}).fill(lastUpdatedDate);
		await page.getByRole('textbox', {name: 'To'}).fill(lastUpdatedDate);
		await page.getByRole('button', {name: 'Add Filter'}).click();

		await expect(page.getByText('No Results Found')).toBeVisible();

		expect(failedResponses).toEqual([]);
	}
);

test(
	'can delete an API application',
	{tag: '@LPD-109945'},
	async ({apiHelpers, headlessBuilderPage, page}) => {
		const application = await apiHelpers.objectEntry.postObjectEntry(
			{
				applicationStatus: 'unpublished',
				baseURL: `test-${getRandomString()}`,
				title: getRandomString(),
			},
			'headless-builder/applications'
		);

		await headlessBuilderPage.goto();
		await headlessBuilderPage.openApplicationActions(application.title);
		await page.getByRole('menuitem', {name: 'Delete'}).click();

		const dialog = page.getByRole('dialog');

		await expect(
			dialog.getByText(
				'This action cannot be undone and will delete all the related schemas and endpoints within this API.'
			)
		).toBeVisible();

		// Check that a wrong title does not allow the deletion

		const deleteButton = dialog.getByRole('button', {name: 'Delete'});

		await dialog.getByRole('textbox').fill(getRandomString());

		await expect(
			dialog.getByText('Please type the API title mentioned above.')
		).toBeVisible();
		await expect(deleteButton).toBeDisabled();

		// Delete the API application

		await dialog.getByRole('textbox').fill(application.title);
		await deleteButton.click();

		await expect(
			page.getByText('API application was deleted.')
		).toBeVisible();
		await expect(
			headlessBuilderPage.getApplicationRow(application.title)
		).toHaveCount(0);

		const applications =
			await apiHelpers.objectEntry.getObjectDefinitionObjectEntries(
				'headless-builder/applications',
				new URLSearchParams({
					filter: `title eq '${application.title}'`,
				})
			);

		expect(applications.totalCount).toBe(0);
	}
);
