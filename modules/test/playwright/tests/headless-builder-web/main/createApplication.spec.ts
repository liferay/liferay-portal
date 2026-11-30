/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {loginTest} from '../../../fixtures/loginTest';
import getRandomString from '../../../utils/getRandomString';
import {headlessBuilderPagesTest} from './fixtures/headlessBuilderPagesTest';

const test = mergeTests(
	dataApiHelpersTest,
	headlessBuilderPagesTest({}),
	loginTest()
);

test(
	'Can validate the creation form, reject an existing base URL or title and create an API application',
	{tag: ['@LPD-106934', '@LPD-109945']},
	async ({apiHelpers, headlessBuilderPage, page}) => {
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
		await headlessBuilderPage.addNewApplicationButton.click();

		// Check the default values

		await expect(headlessBuilderPage.newApplicationTitleBox).toBeVisible();
		await expect(headlessBuilderPage.newApplicationURLBox).toHaveAttribute(
			'placeholder',
			'Automated URL'
		);
		await expect(
			headlessBuilderPage.newApplicationDescriptionBox
		).toBeVisible();
		await expect(page.getByText('The URL can be modified.')).toBeVisible();
		await expect(page.locator('#hostTextPreview')).toContainText(
			new URL(page.url()).origin
		);

		// Check the required fields

		await headlessBuilderPage.createApplicationButton.click();

		await expect(
			page.getByText('Please enter an API title to continue.')
		).toBeVisible();
		await expect(
			page.getByText('Please enter a title so we can create an URL.')
		).toBeVisible();

		// Check the URL generated from the title

		await headlessBuilderPage.newApplicationTitleBox.fill('M*y Title 123');

		await expect(headlessBuilderPage.newApplicationURLBox).toHaveValue(
			'my-title-123'
		);

		// Check that a custom URL is kept when the title changes

		await headlessBuilderPage.newApplicationURLBox.fill('My url test');
		await headlessBuilderPage.newApplicationTitleBox.fill(
			'My second title'
		);

		await expect(headlessBuilderPage.newApplicationURLBox).toHaveValue(
			'my-url-test'
		);

		// Check the URL validation

		await headlessBuilderPage.newApplicationURLBox.fill('');
		await headlessBuilderPage.createApplicationButton.click();

		await expect(page.getByText('Please enter a valid URL.')).toBeVisible();

		await headlessBuilderPage.newApplicationTitleBox.fill(
			getRandomString()
		);
		await headlessBuilderPage.newApplicationURLBox.fill(
			application.baseURL
		);
		await headlessBuilderPage.createApplicationButton.click();

		await expect(
			page.getByText(
				'The Base URL is already in use. Please enter a unique Base URL.'
			)
		).toBeVisible();

		const applicationsWithBaseURL =
			await apiHelpers.objectEntry.getObjectDefinitionObjectEntries(
				'headless-builder/applications',
				new URLSearchParams({
					filter: `baseURL eq '${application.baseURL}'`,
				})
			);

		expect(applicationsWithBaseURL.totalCount).toBe(1);

		await headlessBuilderPage.newApplicationTitleBox.fill(
			application.title
		);
		await headlessBuilderPage.newApplicationURLBox.fill(
			`test-${getRandomString()}`
		);
		await headlessBuilderPage.createApplicationButton.click();

		await expect(
			page.getByText(
				'The Title is already in use. Please enter a unique Title.'
			)
		).toBeVisible();

		const applicationsWithTitle =
			await apiHelpers.objectEntry.getObjectDefinitionObjectEntries(
				'headless-builder/applications',
				new URLSearchParams({
					filter: `title eq '${application.title}'`,
				})
			);

		expect(applicationsWithTitle.totalCount).toBe(1);

		// Create an API application with valid values

		const baseURL = `test-${getRandomString()}`;
		const description = getRandomString();
		const title = getRandomString();

		await headlessBuilderPage.newApplicationTitleBox.fill(title);
		await headlessBuilderPage.newApplicationURLBox.fill(baseURL);
		await headlessBuilderPage.newApplicationDescriptionBox.fill(
			description
		);
		await headlessBuilderPage.submitNewApplication();

		const {
			items: [createdApplication],
		} = await apiHelpers.objectEntry.getObjectDefinitionObjectEntries(
			'headless-builder/applications',
			new URLSearchParams({filter: `title eq '${title}'`})
		);

		apiHelpers.data.push({
			id: createdApplication.id,
			type: 'apiApplication',
		});

		await headlessBuilderPage.goto();

		const applicationRow = headlessBuilderPage.getApplicationRow(title);

		await expect(applicationRow).toContainText(`/${baseURL}/`);
		await expect(applicationRow).toContainText(description);
		await expect(applicationRow).toContainText('Unpublished');
	}
);
