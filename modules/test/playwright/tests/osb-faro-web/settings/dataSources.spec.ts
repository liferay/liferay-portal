/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {loginAnalyticsCloudTest} from '../../../fixtures/loginAnalyticsCloudTest';
import {loginTest} from '../../../fixtures/loginTest';
import {clickAndExpectToBeHidden} from '../../../utils/clickAndExpectToBeHidden';
import {clickAndExpectToBeVisible} from '../../../utils/clickAndExpectToBeVisible';
import getRandomString from '../../../utils/getRandomString';
import {waitForAlert} from '../../../utils/waitForAlert';
import {faroConfig} from '../main/faro.config';
import {
	createConnectorDataSource,
	disconnectDataSourceFromAC,
	findDataSource,
	navigateToACDataSourceViaURL,
} from '../main/utils/data-source';
import {ACPage, navigateToACSettingsViaURL} from '../main/utils/navigation';
import {getDefaultProject} from '../main/utils/project';
import {searchByTerm} from '../main/utils/utils';

const test = mergeTests(apiHelpersTest, loginAnalyticsCloudTest(), loginTest());

test(
	'Newly connected DXP data source is listed and searchable in AC settings',
	{tag: ['@LRAC-8107', '@LRAC-8821']},
	async ({apiHelpers, page}) => {
		const project = await getDefaultProject(apiHelpers);

		const connectionToken =
			await apiHelpers.jsonWebServicesOSBFaro.fetchDataSourceConnectionToken(
				project.groupId
			);

		await apiHelpers.analyticsSettingsRest.postDataSource(connectionToken);

		try {
			await navigateToACSettingsViaURL({
				acPage: ACPage.dataSourcePage,
				page,
				projectID: project.groupId,
			});

			await clickAndExpectToBeVisible({
				autoClick: true,
				target: page.getByRole('menuitem', {name: 'Date Added'}),
				trigger: page.getByRole('button', {name: 'Order'}),
			});

			await page.waitForURL(/field=createDate/);

			const connectedRow = page
				.locator('table tbody tr')
				.filter({hasNotText: 'DISCONNECTED'})
				.filter({hasText: 'CONNECTED'})
				.filter({hasText: 'Liferay Portal'});

			const dataSourceName =
				(await connectedRow
					.first()
					.locator('td')
					.first()
					.textContent()) || '';

			expect(dataSourceName.trim()).not.toBe('');

			await searchByTerm({page, searchTerm: dataSourceName});

			await expect(
				page.getByRole('cell', {exact: true, name: dataSourceName})
			).toBeVisible();

			await searchByTerm({
				page,
				searchTerm: 'nonexistent' + getRandomString(),
			});

			await expect(page.getByText('No results were found')).toBeVisible();
		}
		finally {
			await apiHelpers.analyticsSettingsRest.deleteDataSource();
		}
	}
);

test(
	'A property created before any DXP connection becomes the target of the connected data source',
	{tag: '@LRAC-9103'},
	async ({apiHelpers, page}) => {
		const project = await getDefaultProject(apiHelpers);

		const channel = await apiHelpers.jsonWebServicesOSBFaro.createChannel(
			'No DS Property ' + getRandomString(),
			project.groupId
		);

		try {
			await navigateToACSettingsViaURL({
				acPage: ACPage.propertiesPage,
				page,
				projectID: project.groupId,
			});

			await expect(
				page.getByRole('cell', {name: channel.name})
			).toBeVisible();

			const connectionToken =
				await apiHelpers.jsonWebServicesOSBFaro.fetchDataSourceConnectionToken(
					project.groupId
				);

			await apiHelpers.analyticsSettingsRest.postDataSource(
				connectionToken
			);

			await navigateToACSettingsViaURL({
				acPage: ACPage.dataSourcePage,
				page,
				projectID: project.groupId,
			});

			// The newly connected data source must appear in CONNECTED status
			// alongside any historical disconnected rows from previous runs.

			await expect(
				page
					.locator('table tbody tr')
					.filter({hasNotText: 'DISCONNECTED'})
					.filter({hasText: 'CONNECTED'})
			).not.toHaveCount(0);
		}
		finally {
			await apiHelpers.analyticsSettingsRest.deleteDataSource();

			await apiHelpers.jsonWebServicesOSBFaro.deleteChannel(
				`[${channel.id}]`,
				project.groupId
			);
		}
	}
);

test(
	'A DXP instance can reconnect to Analytics Cloud after disconnecting an existing data source',
	{tag: '@LRAC-11475'},
	async ({apiHelpers, page}) => {
		const project = await getDefaultProject(apiHelpers);

		const connectionToken =
			await apiHelpers.jsonWebServicesOSBFaro.fetchDataSourceConnectionToken(
				project.groupId
			);

		try {

			// Connect, disconnect and reconnect reusing the same data source

			await apiHelpers.analyticsSettingsRest.postDataSource(
				connectionToken
			);

			await apiHelpers.analyticsSettingsRest.deleteDataSource();

			await apiHelpers.analyticsSettingsRest.postDataSource(
				connectionToken
			);

			await navigateToACSettingsViaURL({
				acPage: ACPage.dataSourcePage,
				page,
				projectID: project.groupId,
			});

			await expect(
				page
					.locator('table tbody tr')
					.filter({hasNotText: 'DISCONNECTED'})
					.filter({hasText: 'CONNECTED'})
			).not.toHaveCount(0);
		}
		finally {
			await apiHelpers.analyticsSettingsRest.deleteDataSource();
		}
	}
);

test(
	'Cancelling the Liferay DXP data source creation leaves the workspace without a data source',
	{tag: '@LRAC-8836'},
	async ({apiHelpers, page}) => {
		const project = await apiHelpers.jsonWebServicesOSBFaro.createProject(
			'My Project ' + getRandomString()
		);

		// A freshly created workspace can briefly redirect a settings deep link
		// to the workspace list, and it opens with the onboarding dialog on top

		const goToDataSources = async () => {
			await expect(async () => {
				await navigateToACSettingsViaURL({
					acPage: ACPage.dataSourcePage,
					page,
					projectID: project.groupId,
				});

				if (
					await page
						.getByRole('heading', {name: 'Your Workspaces'})
						.isVisible()
				) {
					await page.getByRole('link', {name: project.name}).click();

					await navigateToACSettingsViaURL({
						acPage: ACPage.dataSourcePage,
						page,
						projectID: project.groupId,
					});
				}

				await expect(
					page.getByRole('heading', {name: 'Data Sources'})
				).toBeVisible({timeout: 5000});
			}).toPass();

			await clickAndExpectToBeHidden({
				target: page.getByText('Welcome to Liferay Data Platform'),
				trigger: page
					.getByRole('dialog')
					.getByRole('button', {name: 'Close'}),
			});
		};

		try {
			await goToDataSources();

			// Start adding a Liferay DXP data source, then cancel

			await page.getByRole('button', {name: 'Add Data Source'}).click();

			await page.getByRole('menuitem', {name: 'Liferay DXP'}).click();

			await page.getByRole('button', {name: 'Cancel'}).click();

			// Cancelling returns to the workspace list; go back to the data
			// sources page to confirm no data source was created

			await goToDataSources();

			await expect(
				page.getByText('No Data Sources Are Connected')
			).toBeVisible();

			await expect(
				page.getByText('Add a data source to get started.')
			).toBeVisible();
		}
		finally {
			await apiHelpers.jsonWebServicesOSBFaro.deleteProject(
				Number(project.groupId)
			);
		}
	}
);

for (const {name, path, type} of [
	{name: 'HubSpot', path: 'hubspot_webhooks', type: 'hubspot'},
	{name: 'Demandbase', path: 'demandbase_accounts', type: 'demandbase'},
] as const) {
	test(
		`Create a ${name} connector and see its token and endpoint`,
		{tag: '@LPD-123049'},
		async ({apiHelpers, page}) => {
			const project = await getDefaultProject(apiHelpers);

			await navigateToACDataSourceViaURL({
				page,
				path: `${type.toUpperCase()}/onboarding`,
				projectID: project.groupId,
			});

			await expect(
				page.getByRole('heading', {name: `Connect ${name}`})
			).toBeVisible();

			await expect(page.getByText('Step 1 of 2')).toBeVisible();

			await expect(page.getByRole('textbox').first()).toHaveValue(
				new RegExp(`/api/${path}$`)
			);

			await expect(page.getByRole('textbox').nth(1)).not.toHaveValue(
				/^(Loading)?$/
			);

			await expect(
				page.getByRole('button', {name: 'Continue'})
			).toBeEnabled();

			await page.getByRole('button', {name: 'Cancel'}).click();

			await expect(
				page.getByRole('heading', {name: 'Data Sources'})
			).toBeVisible();
		}
	);
}

test(
	'Generate a new connector token and see the previous one stop working',
	{tag: '@LPD-123049'},
	async ({apiHelpers, page}) => {
		const project = await getDefaultProject(apiHelpers);

		const {dataSource, token: previousToken} =
			await createConnectorDataSource({
				apiHelpers,
				groupId: project.groupId,
				name: 'HubSpot',
				type: 'hubspot',
			});

		try {
			await navigateToACDataSourceViaURL({
				page,
				path: dataSource.id,
				projectID: project.groupId,
			});

			const tokenInput = page.getByRole('textbox').nth(1);

			await expect(tokenInput).toHaveValue(previousToken);

			await disconnectDataSourceFromAC(page);

			await page.getByRole('button', {name: 'Generate Token'}).click();

			await expect(tokenInput).not.toHaveValue(previousToken);

			const newToken = await tokenInput.inputValue();

			const postWebhook = (token: string) =>
				page.request.post(
					`${faroConfig.environment.baseUrl}/api/hubspot_webhooks`,
					{
						data: [],
						headers: {Authorization: `Bearer ${token}`},
					}
				);

			const [previousTokenResponse, newTokenResponse] = await Promise.all(
				[postWebhook(previousToken), postWebhook(newToken)]
			);

			expect(previousTokenResponse.status()).toBe(401);
			expect(newTokenResponse.status()).toBe(200);
		}
		finally {
			await apiHelpers.jsonWebServicesOSBFaro.deleteDataSource(
				dataSource.id,
				project.groupId
			);
		}
	}
);

test(
	'Assign and unassign properties on a data source',
	{tag: '@LPD-123049'},
	async ({apiHelpers, page}) => {
		const project = await getDefaultProject(apiHelpers);

		const [channel, {dataSource}] = await Promise.all([
			apiHelpers.jsonWebServicesOSBFaro.createChannel(
				'Property ' + getRandomString(),
				project.groupId
			),
			createConnectorDataSource({
				apiHelpers,
				groupId: project.groupId,
				name: 'HubSpot',
				type: 'hubspot',
			}),
		]);

		try {
			await navigateToACDataSourceViaURL({
				page,
				path: dataSource.id,
				projectID: project.groupId,
			});

			await page.getByLabel('Select Properties').check();

			await page.getByRole('button', {name: 'Select Property'}).click();

			const dialog = page.getByRole('dialog');

			await dialog
				.getByRole('row')
				.filter({hasText: channel.name})
				.getByRole('checkbox')
				.check();

			await dialog
				.getByRole('button', {exact: true, name: 'Select'})
				.click();

			const propertySwitch = page
				.getByRole('row')
				.filter({hasText: channel.name})
				.getByRole('switch');

			await expect(propertySwitch).toBeChecked();

			await propertySwitch.click();

			await page
				.getByRole('dialog')
				.getByRole('button', {name: 'Stop Syncing'})
				.click();

			await waitForAlert(
				page,
				'Success:Properties settings have been saved.'
			);

			await expect(propertySwitch).not.toBeChecked();
		}
		finally {
			await apiHelpers.jsonWebServicesOSBFaro.deleteChannel(
				`[${channel.id}]`,
				project.groupId
			);

			await apiHelpers.jsonWebServicesOSBFaro.deleteDataSource(
				dataSource.id,
				project.groupId
			);
		}
	}
);

test(
	'Change the synced data options and see them saved',
	{tag: '@LPD-123049'},
	async ({apiHelpers, page}) => {
		const project = await getDefaultProject(apiHelpers);

		const dataSource =
			await apiHelpers.jsonWebServicesOSBFaro.createSalesforceDataSource({
				enableAllAccounts: false,
				groupId: project.groupId,
				name: 'Salesforce ' + getRandomString(),
			});

		try {
			await navigateToACDataSourceViaURL({
				page,
				path: dataSource.id,
				projectID: project.groupId,
			});

			const accountsCheckbox = page.getByLabel('Accounts', {exact: true});

			await expect(accountsCheckbox).not.toBeChecked();

			await accountsCheckbox.check();

			await expect(
				page.getByText('This configuration is not saved yet.')
			).toBeVisible();

			await page.getByRole('button', {exact: true, name: 'Save'}).click();

			await waitForAlert(
				page,
				'Success:Synced data settings have been saved.'
			);

			await page.reload();

			await expect(accountsCheckbox).toBeChecked();
		}
		finally {
			await apiHelpers.jsonWebServicesOSBFaro.deleteDataSource(
				dataSource.id,
				project.groupId
			);
		}
	}
);

test(
	'Delete a data source by confirming its name and see it leave the list',
	{tag: '@LPD-123049'},
	async ({apiHelpers, page}) => {
		const project = await getDefaultProject(apiHelpers);

		const dataSource =
			await apiHelpers.jsonWebServicesOSBFaro.createSalesforceDataSource({
				enableAllAccounts: false,
				groupId: project.groupId,
				name: 'Salesforce ' + getRandomString(),
			});

		let deleted = false;

		try {
			await navigateToACDataSourceViaURL({
				page,
				path: `${dataSource.id}/delete`,
				projectID: project.groupId,
			});

			await expect(
				page.getByText(`Confirm Removal of "${dataSource.name}"`)
			).toBeVisible();

			await page
				.getByLabel(`Copy the following: Remove ${dataSource.name}`)
				.fill(`Remove ${dataSource.name}`);

			await page
				.getByRole('button', {name: 'Delete Data Source'})
				.click();

			await page
				.getByRole('dialog')
				.getByRole('button', {name: 'Delete Data Source'})
				.click();

			deleted = true;

			await expect(
				page.getByRole('heading', {name: 'Data Sources'})
			).toBeVisible();

			const dataSourceLink = await findDataSource({
				dataSourceName: dataSource.name,
				page,
			});

			await expect(
				page
					.getByRole('row')
					.filter({hasText: dataSource.name})
					.getByText('Deletion in Progress')
			).toBeVisible();

			await expect(dataSourceLink).toBeHidden();
		}
		finally {
			if (!deleted) {
				await apiHelpers.jsonWebServicesOSBFaro.deleteDataSource(
					dataSource.id,
					project.groupId
				);
			}
		}
	}
);
