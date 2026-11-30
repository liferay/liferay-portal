/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {headlessDiscoveryPagesTest} from '../../../fixtures/headlessDiscoveryWebPagesTest';
import {loginTest} from '../../../fixtures/loginTest';
import {uiElementsPageTest} from '../../../fixtures/uiElementsTest';
import getRandomString from '../../../utils/getRandomString';
import {headlessBuilderPagesTest} from './fixtures/headlessBuilderPagesTest';

export const test = mergeTests(
	dataApiHelpersTest,
	headlessBuilderPagesTest({}),
	headlessDiscoveryPagesTest,
	loginTest(),
	uiElementsPageTest
);

test.describe('Headless Builder - API Application', () => {
	let application: any;

	test.beforeEach(async ({apiHelpers, headlessBuilderPage}) => {
		application = await apiHelpers.objectEntry.postObjectEntry(
			{
				apiApplicationToAPISchemas: [
					{
						description: 'API Application Schema',
						externalReferenceCode: 'api-application-schema',
						mainObjectDefinitionERC: 'L_API_APPLICATION',
						name: 'API Application Schema',
					},
				],
				applicationStatus: 'unpublished',
				baseURL: 'basic-application',
				description: 'Test API Application',
				externalReferenceCode: 'basic-application',
				title: 'Basic application',
			},
			'headless-builder/applications'
		);

		apiHelpers.data.push({id: application.id, type: 'apiApplication'});

		await headlessBuilderPage.openApplicationAndEdit(application.title);
	});

	test(
		'Can save and publish the edited title of an API application',
		{tag: '@LPD-109945'},
		async ({
			apiHelpers,
			applicationPage,
			headlessBuilderPage,
			page,
			uiElementsPage,
		}) => {
			await expect(applicationPage.applicationTitleTextBox).toHaveValue(
				application.title
			);
			await expect(applicationPage.applicationURLTextBox).toHaveValue(
				application.baseURL
			);
			await expect(
				applicationPage.applicationDescriptionTextBox
			).toHaveValue(application.description);

			// Save a new title without publishing

			const savedTitle = `${application.title} ${getRandomString()}`;

			await applicationPage.applicationTitleTextBox.fill(savedTitle);
			await uiElementsPage.saveButton.click();

			await expect(
				page.getByText('API application changes were saved.')
			).toBeVisible();

			await headlessBuilderPage.goto();

			await expect(
				headlessBuilderPage.getApplicationRow(savedTitle)
			).toContainText('Unpublished');

			await headlessBuilderPage.openApplicationAndEdit(savedTitle);

			await applicationPage.applicationTitleTextBox.fill(
				`${application.title} 1`
			);
			await applicationPage.publishButton.click();

			await expect(
				page.getByText('API application was published')
			).toBeVisible();
			await expect(
				page.getByText('API application was published')
			).not.toBeVisible();

			const updatedApp =
				await apiHelpers.objectEntry.getObjectEntryByExternalReferenceCode(
					{
						applicationName: 'headless-builder/applications',
						externalReferenceCode:
							application.externalReferenceCode,
					}
				);

			expect(updatedApp.applicationStatus.key).toEqual('published');
			expect(updatedApp.title).toEqual(`${application.title} 1`);
		}
	);

	test(
		'Can see the available buttons, cancel and republish an API application with a new title',
		{tag: '@LPD-109945'},
		async ({
			applicationPage,
			headlessBuilderPage,
			page,
			uiElementsPage,
		}) => {
			await expect(uiElementsPage.cancelButton).toBeVisible();
			await expect(uiElementsPage.saveButton).toBeVisible();
			await expect(applicationPage.publishButton).toBeVisible();

			// Cancel without changes

			await uiElementsPage.cancelButton.click();

			await expect(
				headlessBuilderPage.getApplicationRow(application.title)
			).toBeVisible();

			await headlessBuilderPage.openApplicationAndEdit(application.title);
			await applicationPage.publishButton.click();

			await expect(
				page.getByText('API application was published')
			).toBeVisible();
			await expect(
				page.getByText('API application was published')
			).not.toBeVisible();

			await expect(uiElementsPage.cancelButton).toBeEnabled();

			await expect(applicationPage.publishButton).toBeEnabled();

			// Republish with a new title

			const newTitle = `${application.title} ${getRandomString()}`;

			await applicationPage.applicationTitleTextBox.fill(newTitle);
			await applicationPage.publishButton.click();

			await expect(
				page.getByText('API application was published')
			).toBeVisible();

			await headlessBuilderPage.goto();

			await expect(
				page.getByRole('link', {name: newTitle})
			).toBeVisible();
		}
	);

	test(
		'Can cancel the changes of an API application',
		{tag: '@LPD-109945'},
		async ({
			applicationPage,
			headlessBuilderPage,
			page,
			uiElementsPage,
		}) => {
			await expect(applicationPage.applicationTitleTextBox).toHaveValue(
				application.title
			);

			const canceledTitle = `${application.title} ${getRandomString()}`;

			await applicationPage.applicationTitleTextBox.fill(canceledTitle);
			await uiElementsPage.cancelButton.click();

			await expect(
				page
					.getByRole('dialog')
					.getByText(
						'Are you sure you want to continue without saving?'
					)
			).toBeVisible();

			await applicationPage.continueWithoutSavingButton.click();

			await expect(
				page.getByRole('link', {exact: true, name: application.title})
			).toBeVisible();
			await expect(
				headlessBuilderPage.getApplicationRow(canceledTitle)
			).toHaveCount(0);
		}
	);
});

test(
	'Can get unpublished status in response after unpublish',
	{tag: ['@LPD-106934', '@LPD-109945']},
	async ({
		apiHelpers,
		applicationPage,
		headlessBuilderPage,
		page,
		uiElementsPage,
	}) => {
		const application = await apiHelpers.objectEntry.postObjectEntry(
			{
				applicationStatus: 'published',
				baseURL: `test-${getRandomString()}`,
				title: getRandomString(),
			},
			'headless-builder/applications'
		);

		apiHelpers.data.push({id: application.id, type: 'apiApplication'});

		await headlessBuilderPage.goto();
		await headlessBuilderPage.openApplicationActions(application.title);

		await page
			.getByRole('menuitem', {name: 'Change Publication Status'})
			.click();
		await page
			.getByRole('button', {exact: true, name: 'Unpublish'})
			.click();

		await expect(async () => {
			const updatedApplication =
				await apiHelpers.objectEntry.getObjectEntryByExternalReferenceCode(
					{
						applicationName: 'headless-builder/applications',
						externalReferenceCode:
							application.externalReferenceCode,
					}
				);

			expect(updatedApplication.applicationStatus.key).toBe(
				'unpublished'
			);
		}).toPass({timeout: 15000});

		// Check the buttons of the unpublished application

		await headlessBuilderPage.openApplicationAndEdit(application.title);

		await expect(uiElementsPage.cancelButton).toBeVisible();
		await expect(uiElementsPage.saveButton).toBeVisible();
		await expect(applicationPage.publishButton).toBeVisible();

		// Publish again through the publication status action

		await headlessBuilderPage.goto();
		await headlessBuilderPage.openApplicationActions(application.title);

		await page
			.getByRole('menuitem', {name: 'Change Publication Status'})
			.click();

		await expect(async () => {
			const updatedApplication =
				await apiHelpers.objectEntry.getObjectEntryByExternalReferenceCode(
					{
						applicationName: 'headless-builder/applications',
						externalReferenceCode:
							application.externalReferenceCode,
					}
				);

			expect(updatedApplication.applicationStatus.key).toBe('published');
		}).toPass({timeout: 15000});
	}
);
