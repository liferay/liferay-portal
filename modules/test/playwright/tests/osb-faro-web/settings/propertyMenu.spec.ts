/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {isolatedChannelTest} from '../../../fixtures/isolatedChannelTest';
import {loginAnalyticsCloudTest} from '../../../fixtures/loginAnalyticsCloudTest';
import {loginTest} from '../../../fixtures/loginTest';
import {clickAndExpectToBeVisible} from '../../../utils/clickAndExpectToBeVisible';
import getRandomString from '../../../utils/getRandomString';
import {performAnalyticsCloudLoginViaApi} from '../../../utils/performLogin';
import {waitForAlert} from '../../../utils/waitForAlert';
import {faroConfig} from '../main/faro.config';
import {switchChannel} from '../main/utils/channel';
import {
	ACPage,
	navigateToACPropertyViaURL,
	navigateToACSettingsViaURL,
} from '../main/utils/navigation';
import {searchByTerm, viewNameOnTableList} from '../main/utils/utils';

const test = mergeTests(
	apiHelpersTest,
	isolatedChannelTest,
	loginAnalyticsCloudTest(),
	loginTest()
);

test(
	'Property menu reflects the last selected property across relogin and its deletion',
	{tag: ['@LPD-123050', '@LRAC-8972', '@LRAC-8974']},
	async ({apiHelpers, page, project}) => {
		const propertyName = `Test Property ${getRandomString()}`;

		const property = await apiHelpers.jsonWebServicesOSBFaro.createChannel(
			propertyName,
			project.groupId
		);

		try {
			await page.goto(
				`${faroConfig.environment.baseUrl}/workspace/${project.groupId}`
			);

			// Switch to the new property via the sidebar menu

			await switchChannel({channelName: propertyName, page});

			// Sign out and back in, assert the last selected property persists

			await clickAndExpectToBeVisible({
				autoClick: true,
				target: page.getByRole('menuitem', {name: 'Sign Out'}),
				trigger: page.getByRole('button', {name: 'Test Test'}),
			});

			await performAnalyticsCloudLoginViaApi(page);

			await page.goto(
				`${faroConfig.environment.baseUrl}/workspace/${project.groupId}`
			);

			await expect(
				page.getByRole('combobox', {name: 'Property'})
			).toContainText(propertyName);

			// Delete the property and assert the sidebar menu no longer lists it

			await apiHelpers.jsonWebServicesOSBFaro.deleteChannel(
				`[${property.id}]`,
				project.groupId
			);

			await page.goto(
				`${faroConfig.environment.baseUrl}/workspace/${project.groupId}`
			);

			await clickAndExpectToBeVisible({
				target: page.getByPlaceholder('Search'),
				trigger: page.getByRole('combobox', {name: 'Property'}),
			});

			await expect(
				page.getByRole('option', {name: propertyName})
			).not.toBeVisible();
		}
		finally {
			await apiHelpers.jsonWebServicesOSBFaro.deleteChannel(
				`[${property.id}]`,
				project.groupId
			);
		}
	}
);

test(
	'Property menu search shows no rows for a non-existent name',
	{tag: '@LRAC-9230'},
	async ({page, project}) => {
		await page.goto(
			`${faroConfig.environment.baseUrl}/workspace/${project.groupId}`
		);

		await clickAndExpectToBeVisible({
			target: page.getByPlaceholder('Search'),
			trigger: page.getByRole('combobox', {name: 'Property'}),
		});

		await page.getByPlaceholder('Search').fill('Non Existent Property');

		await expect(page.getByRole('option')).toHaveCount(0);
	}
);

test(
	'Rename a property and see the new name in the list and the property menu',
	{tag: '@LPD-123050'},
	async ({analyticsChannel: channel, page, project}) => {
		const newName = `Renamed Property ${getRandomString()}`;

		await navigateToACPropertyViaURL({
			channelID: channel.id,
			page,
			projectID: project.groupId,
		});

		await page.getByRole('button', {exact: true, name: 'Edit'}).click();

		const nameInput = page.locator('input[name="name"]');

		await nameInput.fill(newName);

		await nameInput.press('Enter');

		await expect(
			page.getByRole('button', {exact: true, name: newName})
		).toBeVisible();

		await navigateToACSettingsViaURL({
			acPage: ACPage.propertiesPage,
			page,
			projectID: project.groupId,
		});

		await searchByTerm({page, searchTerm: newName});

		await viewNameOnTableList({itemNames: newName, page});

		await page.goto(
			`${faroConfig.environment.baseUrl}/workspace/${project.groupId}`
		);

		await clickAndExpectToBeVisible({
			target: page.getByPlaceholder('Search'),
			trigger: page.getByRole('combobox', {name: 'Property'}),
		});

		await page.getByPlaceholder('Search').fill(newName);

		await expect(page.getByRole('option', {name: newName})).toBeVisible();
	}
);

test(
	'Switch property permissions between all users and selected users',
	{tag: '@LPD-123050'},
	async ({analyticsChannel: channel, page, project}) => {
		await navigateToACPropertyViaURL({
			channelID: channel.id,
			page,
			projectID: project.groupId,
		});

		await expect(page.getByLabel('All Users')).toBeChecked();

		await expect(page.getByText('All Aboard!')).toBeVisible();

		await page.getByLabel('Select Users').click();

		const dialog = page.getByRole('dialog');

		await expect(dialog.getByText('Permissions Change')).toBeVisible();

		await dialog.getByRole('button', {name: 'Okay'}).click();

		await expect(page.getByText('No Users Have Been Added')).toBeVisible();

		await page.reload();

		await expect(page.getByLabel('Select Users')).toBeChecked();

		await page.getByLabel('All Users').click();

		await expect(page.getByText('All Aboard!')).toBeVisible();

		await page.reload();

		await expect(page.getByLabel('All Users')).toBeChecked();
	}
);

test(
	'Add and remove users on a property',
	{tag: '@LPD-123050'},
	async ({analyticsChannel: channel, apiHelpers, page, project}) => {
		await apiHelpers.jsonWebServicesOSBFaro.updateChannelPermission(
			channel.id,
			project.groupId,
			1
		);

		await navigateToACPropertyViaURL({
			channelID: channel.id,
			page,
			projectID: project.groupId,
		});

		await page.getByRole('button', {name: 'Add User'}).click();

		const dialog = page.getByRole('dialog');

		const availableUserRow = dialog.getByRole('row').nth(1);

		const [userEmail] = (await availableUserRow.innerText()).match(
			/\S+@\S+/
		);

		await availableUserRow.getByRole('checkbox').check();

		await dialog.getByRole('button', {name: 'Submit'}).click();

		await waitForAlert(
			page,
			`Success:${userEmail} has been added as a user to ${channel.name}.`
		);

		const userRow = page.getByRole('row').filter({hasText: userEmail});

		await expect(userRow).toBeVisible();

		await userRow.getByRole('checkbox').check();

		await page.getByRole('button', {name: 'Remove'}).click();

		await dialog.getByRole('button', {name: 'Remove'}).click();

		await waitForAlert(
			page,
			`Success:${userEmail} has been removed from ${channel.name}.`
		);

		await expect(userRow).toBeHidden();
	}
);
