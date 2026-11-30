/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	ObjectDefinition,
	ObjectDefinitionAPI,
} from '@liferay/object-admin-rest-client-js/v1_0';
import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {headlessDiscoveryPagesTest} from '../../../fixtures/headlessDiscoveryWebPagesTest';
import {loginTest} from '../../../fixtures/loginTest';
import {uiElementsPageTest} from '../../../fixtures/uiElementsTest';
import getRandomString from '../../../utils/getRandomString';
import {headlessBuilderPagesTest} from './fixtures/headlessBuilderPagesTest';

export const test = mergeTests(
	apiHelpersTest,
	dataApiHelpersTest,
	loginTest(),
	headlessBuilderPagesTest({}),
	headlessDiscoveryPagesTest,
	uiElementsPageTest
);

const applicationData = {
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
};

test('Can associate, change and disassociate the schema of an endpoint', async ({
	apiHelpers,
	applicationPage,
	headlessBuilderPage,
	page,
}) => {
	const apiApplication = await apiHelpers.objectEntry.postObjectEntry(
		{
			...applicationData,
			apiApplicationToAPIEndpoints: [
				{
					description: 'Test API Endpoint',
					externalReferenceCode: 'basic-endpoint',
					httpMethod: 'get',
					name: 'Basic API Endpoint',
					path: '/endpoint/',
					r_responseAPISchemaToAPIEndpoints_l_apiSchemaERC:
						'api-application-schema',
					retrieveType: 'collection',
					scope: 'company',
				},
			],
			apiApplicationToAPISchemas: [
				...applicationData.apiApplicationToAPISchemas,
				{
					description: 'API Application Second Schema',
					externalReferenceCode: 'api-application-second-schema',
					mainObjectDefinitionERC: 'L_API_APPLICATION',
					name: 'API Application Second Schema',
				},
			],
		},
		'headless-builder/applications'
	);

	apiHelpers.data.push({id: apiApplication.id, type: 'apiApplication'});

	await headlessBuilderPage.goto();
	await headlessBuilderPage.goToEditApplication(applicationData.title);
	await applicationPage.goToEndpointsTab();
	await applicationPage.goToEditEndpoint('/endpoint/');
	await applicationPage.goToEndpointConfigurationTab();

	// Change the response schema

	await applicationPage.selectEndpointResponseSchema(
		'API Application Second Schema'
	);
	await applicationPage.publishButton.click();

	await expect(
		page.getByText('API endpoint changes were saved.')
	).toBeVisible();
	await expect(page.getByLabel('Response Body Schema')).toContainText(
		'API Application Second Schema'
	);

	// Disassociate the response schema

	await page.getByLabel('Response Body Schema').click();
	await expect(
		page.getByRole('menuitem', {name: 'Not Selected'})
	).toBeVisible();

	await page.getByRole('menuitem', {name: 'Not Selected'}).click();

	await applicationPage.publishButton.click();

	await page.waitForTimeout(1500);

	await applicationPage.goToDetailsTab();
	await applicationPage.goToEndpointsTab();
	await applicationPage.goToEditEndpoint('/endpoint/');
	await applicationPage.goToEndpointConfigurationTab();

	const responseBodySchemaContent = await page
		.getByLabel('Response Body Schema')
		.textContent();

	await expect(responseBodySchemaContent).toEqual('Select a Schema');
});

test(
	'Can see available path parameter properties of a singleElement endpoint',
	{tag: '@LPD-109945'},
	async ({apiHelpers, applicationPage, headlessBuilderPage, page}) => {
		const objectDefinition =
			(await apiHelpers.objectAdmin.postRandomObjectDefinition({
				objectFolderExternalReferenceCode: 'default',
				status: {code: 0},
			})) as ObjectDefinition;

		apiHelpers.data.push({
			id: objectDefinition.id,
			type: 'objectDefinition',
		});

		await headlessBuilderPage.goto();

		const apiApplicationTitle = getRandomString();

		await headlessBuilderPage.createApplication(apiApplicationTitle);

		const {
			items: [apiApplication],
		} = await apiHelpers.objectEntry.getObjectDefinitionObjectEntries(
			'headless-builder/applications',
			new URLSearchParams({filter: `title eq '${apiApplicationTitle}'`})
		);

		apiHelpers.data.push({id: apiApplication.id, type: 'apiApplication'});

		await applicationPage.goToSchemasTab();
		await applicationPage.addSchemaButton.click();
		await applicationPage.schemaNameTextBox.fill('API Application schema');
		await applicationPage.setSchemaMainObjectDefinition('objectDefinition');
		await applicationPage.createButton.click();

		await applicationPage.createSingleElementEndpoint(
			'Company',
			'gettest',
			'entryid'
		);
		await applicationPage.goToEndpointConfigurationTab();
		await applicationPage.selectEndpointResponseSchema(
			'API Application schema'
		);

		await page.getByRole('button', {name: 'Select an Option'}).click();
		await expect(
			page.getByRole('menuitem', {name: 'External Reference Code'})
		).toBeVisible();
		await expect(page.getByRole('menuitem', {name: 'ID'})).toBeVisible();
	}
);

test('Can see path parameter property with map details', async ({
	apiHelpers,
	applicationPage,
	headlessBuilderPage,
	page,
}) => {
	const objectDefinition =
		(await apiHelpers.objectAdmin.postRandomObjectDefinition({
			objectFolderExternalReferenceCode: 'default',
			status: {code: 0},
		})) as ObjectDefinition;

	apiHelpers.data.push({id: objectDefinition.id, type: 'objectDefinition'});

	await headlessBuilderPage.goto();

	const apiApplicationTitle = getRandomString();

	await headlessBuilderPage.createApplication(apiApplicationTitle);

	const {
		items: [apiApplication],
	} = await apiHelpers.objectEntry.getObjectDefinitionObjectEntries(
		'headless-builder/applications',
		new URLSearchParams({filter: `title eq '${apiApplicationTitle}'`})
	);

	apiHelpers.data.push({id: apiApplication.id, type: 'apiApplication'});

	await applicationPage.goToSchemasTab();
	await applicationPage.addSchemaButton.click();
	await applicationPage.schemaNameTextBox.fill('API Application schema');
	await applicationPage.setSchemaMainObjectDefinition('objectDefinition');
	await applicationPage.createButton.click();

	await applicationPage.createSingleElementEndpoint(
		'Company',
		'gettest',
		'entryid'
	);
	await applicationPage.goToEndpointConfigurationTab();
	await applicationPage.selectEndpointResponseSchema(
		'API Application schema'
	);

	await expect(
		page.getByRole('button', {name: 'Select an Option'})
	).toBeVisible();
	await expect(
		page.getByPlaceholder('Add a description here.')
	).toBeVisible();
	await expect(
		page.getByText(
			'This property from the schema will be mapped to path Parameter: {entryid}.'
		)
	).toBeVisible();
});

test('Can see schema unique fields as path parameter properties', async ({
	apiHelpers,
	applicationPage,
	headlessBuilderPage,
	page,
}) => {
	const apiApplication = await apiHelpers.objectEntry.postObjectEntry(
		{
			...applicationData,
			apiApplicationToAPIEndpoints: [
				{
					description: 'Test API Endpoint',
					externalReferenceCode: 'basic-endpoint',
					httpMethod: 'get',
					name: 'Basic API Endpoint',
					path: '/endpoint/{pathParam}',
					r_responseAPISchemaToAPIEndpoints_l_apiSchemaERC:
						'api-application-schema',
					retrieveType: 'singleElement',
					scope: 'company',
				},
			],
		},
		'headless-builder/applications'
	);

	apiHelpers.data.push({id: apiApplication.id, type: 'apiApplication'});

	await headlessBuilderPage.goto();
	await headlessBuilderPage.goToEditApplication(applicationData.title);
	await applicationPage.goToEndpointsTab();
	await applicationPage.goToEditEndpoint('/endpoint/{pathParam}');
	await applicationPage.goToEndpointConfigurationTab();

	await page.getByRole('button', {name: 'Select an Option'}).click();
	await expect(page.getByRole('menuitem', {name: 'Base URL'})).toBeVisible();
	await expect(
		page.getByRole('menuitem', {name: 'External Reference Code'})
	).toBeVisible();
	await expect(page.getByRole('menuitem', {name: 'ID'})).toBeVisible();
	await expect(page.getByRole('menuitem', {name: 'Title'})).toBeVisible();
});

test(
	'Can create, list and open a site scoped endpoint',
	{tag: '@LPD-109945'},
	async ({apiHelpers, applicationPage, headlessBuilderPage, page}) => {
		const objectDefinitionAPIClient =
			await apiHelpers.buildRestClient(ObjectDefinitionAPI);

		const {body: studentSiteDefinition} =
			await objectDefinitionAPIClient.postObjectDefinition({
				active: true,
				externalReferenceCode: 'site-student-definition',
				label: {
					en_US: 'Student',
				},
				name: 'Student',
				objectFields: [
					{
						DBType: 'String',
						businessType: 'Text',
						externalReferenceCode: 'student-name-field',
						indexed: true,
						indexedAsKeyword: false,
						indexedLanguageId: 'en_US',
						label: {
							en_US: 'Student name',
						},
						listTypeDefinitionId: 0,
						name: 'studentName',
						required: true,
						state: false,
						system: false,
						type: 'String',
					},
				],
				pluralLabel: {
					en_US: 'Students',
				},
				portlet: true,
				restContextPath: '/o/c/students',
				scope: 'site',
				status: {
					code: 0,
				},
			});

		const studentApplication = await apiHelpers.objectEntry.postObjectEntry(
			{
				apiApplicationToAPISchemas: [
					{
						apiSchemaToAPIProperties: [
							{
								description: 'Name of the student',
								externalReferenceCode: 'student-name-property',
								name: 'studentName',
								objectFieldERC: 'student-name-field',
							},
						],
						description: 'Test site-schema',
						externalReferenceCode: 'testSchema',
						mainObjectDefinitionERC: 'site-student-definition',
						name: 'testSchema',
					},
				],
				applicationStatus: 'unpublished',
				baseURL: 'my-app',
				description: 'Retrive the data from the different students.',
				externalReferenceCode: 'my-application',
				title: 'My-app',
			},
			'headless-builder/applications'
		);

		apiHelpers.data.push({
			id: studentSiteDefinition.id,
			type: 'objectDefinition',
		});

		apiHelpers.data.push({
			id: studentApplication.id,
			type: 'apiApplication',
		});

		await headlessBuilderPage.goto();
		await headlessBuilderPage.goToEditApplication(studentApplication.title);
		await applicationPage.createSingleElementEndpoint(
			'Site',
			'gettest',
			'{entryerc}'
		);

		await expect(page.getByLabel('Scope Site is selected.')).toBeVisible();

		await applicationPage.goToEndpointConfigurationTab();
		await page.getByLabel('Response Body Schema').click();
		await page
			.getByRole('menuitem', {
				name: studentApplication.apiApplicationToAPISchemas[0].name,
			})
			.click();
		await page.getByRole('button', {name: 'Select an Option'}).click();
		await page
			.getByRole('menuitem', {name: 'External Reference Code'})
			.click();
		await applicationPage.publishButton.click();

		await headlessBuilderPage.goto();
		await headlessBuilderPage.goToEditApplication(studentApplication.title);
		await applicationPage.goToEndpointsTab();
		await applicationPage.goToEditEndpoint('/gettest/{entryerc}/');

		await expect(
			page.locator('.api-builder-navigation-breadcrumb')
		).toContainText('GET /gettest/{entryerc}');
	}
);

test(
	'Can validate, cancel and create an endpoint in the creation modal',
	{tag: ['@LPD-106934', '@LPD-109945']},
	async ({apiHelpers, applicationPage, headlessBuilderPage, page}) => {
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
		await headlessBuilderPage.goToEditApplication(application.title);
		await applicationPage.goToEndpointsTab();

		// Check the empty state

		await expect(page.getByText('No API Endpoint Found')).toBeVisible();

		await applicationPage.addEndpointButton.click();

		// Check the fields of the creation modal

		const dialog = page.getByRole('dialog');

		for (const label of ['Description', 'Path', 'Scope']) {
			await expect(
				dialog.locator('label', {hasText: label})
			).toBeVisible();
		}

		await expect(dialog.locator('#hostTextPreview')).toHaveText(
			`${new URL(page.url()).origin}/o/c/${application.baseURL}`
		);
		await expect(applicationPage.endpointPathTextBox).toBeVisible();

		// Check the required fields

		await applicationPage.createButton.click();

		await expect(dialog.getByText('Please select a scope.')).toBeVisible();
		await expect(dialog.getByText('Please enter a path.')).toBeVisible();

		// Check that canceling does not create the endpoint

		await applicationPage.endpointPathTextBox.fill('canceledendpoint');
		await dialog.getByRole('button', {name: 'Cancel'}).click();

		await expect(dialog).toBeHidden();
		await expect(page.getByText('No API Endpoint Found')).toBeVisible();

		// Check that a single element endpoint requires a path parameter

		await applicationPage.addEndpointButton.click();
		await applicationPage.setEndpointMethod('GET');
		await applicationPage.setEndpointType('Single Element');
		await applicationPage.setEndpointScope('Company');
		await applicationPage.endpointPathTextBox.fill('gettest');

		await expect(applicationPage.pathParameterTextBox).toBeVisible();

		await applicationPage.createButton.click();

		await expect(
			dialog.getByText('Please enter a parameter.')
		).toBeVisible();

		await dialog.getByRole('button', {name: 'Cancel'}).click();

		await expect(page.getByText('No API Endpoint Found')).toBeVisible();

		await applicationPage.addEndpointButton.click();
		await applicationPage.setEndpointMethod('GET');

		// Check the type and scope options

		await page.getByLabel('Select Type').click();

		await expect(
			page.getByRole('menuitem', {name: 'Single Element'})
		).toBeVisible();

		await page.getByRole('menuitem', {name: 'Collection'}).click();

		await expect(applicationPage.pathParameterTextBox).toBeHidden();

		await page.getByLabel('Select Scope').click();

		await expect(page.getByRole('menuitem', {name: 'Site'})).toBeVisible();

		await page.getByRole('menuitem', {name: 'Company'}).click();
		await applicationPage.endpointPathTextBox.fill('/testendpoint');
		await applicationPage.endpointDescriptionTextBox.fill(
			'Description default'
		);
		await applicationPage.createButton.click();

		await expect(
			page.getByText('New API application endpoint was created.')
		).toBeVisible();
		await expect(page.getByRole('dialog')).toBeHidden();

		// Check the created endpoint

		await expect(applicationPage.httpMethodButton).toContainText('GET');
		await expect(
			page.getByLabel('Scope Company is selected.')
		).toBeVisible();
		await expect(applicationPage.endpointPathTextBox).toHaveValue(
			/^testendpoint\/?$/
		);
		await expect(applicationPage.endpointDescriptionTextBox).toHaveValue(
			'Description default'
		);

		await headlessBuilderPage.goto();
		await headlessBuilderPage.goToEditApplication(application.title);
		await applicationPage.goToEndpointsTab();

		await expect(
			applicationPage.getTableRow('/testendpoint/')
		).toBeVisible();
	}
);

test(
	'Can update the path and description of an endpoint',
	{tag: '@LPD-109945'},
	async ({apiHelpers, applicationPage, headlessBuilderPage, page}) => {
		const description = getRandomString();
		const schemaExternalReferenceCode = getRandomString();

		const application = await apiHelpers.objectEntry.postObjectEntry(
			{
				apiApplicationToAPISchemas: [
					{
						externalReferenceCode: schemaExternalReferenceCode,
						mainObjectDefinitionERC: 'L_API_APPLICATION',
						name: getRandomString(),
					},
				],
				applicationStatus: 'published',
				baseURL: `test-${getRandomString()}`,
				title: getRandomString(),
			},
			'headless-builder/applications'
		);

		apiHelpers.data.push({id: application.id, type: 'apiApplication'});

		await apiHelpers.objectEntry.postObjectEntry(
			{
				description,
				externalReferenceCode: getRandomString(),
				httpMethod: 'get',
				name: getRandomString(),
				path: '/gettest/{id}',
				pathParameter: 'id',
				r_apiApplicationToAPIEndpoints_l_apiApplicationId:
					application.id,
				r_responseAPISchemaToAPIEndpoints_l_apiSchemaERC:
					schemaExternalReferenceCode,
				retrieveType: 'singleElement',
				scope: 'company',
			},
			'headless-builder/endpoints'
		);

		await headlessBuilderPage.goto();
		await headlessBuilderPage.goToEditApplication(application.title);
		await applicationPage.goToEndpointsTab();
		await applicationPage.goToEditEndpoint('/gettest/{id}/');

		await expect(applicationPage.endpointDescriptionTextBox).toHaveValue(
			description
		);

		// Update the path and the description

		const updatedDescription = getRandomString();

		await applicationPage.endpointDescriptionTextBox.fill(
			updatedDescription
		);
		await applicationPage.endpointPathTextBox.fill('updatedendpoint');
		await applicationPage.publishButton.click();

		await expect(
			page.getByText('API endpoint changes were saved.')
		).toBeVisible();

		await headlessBuilderPage.goto();
		await headlessBuilderPage.goToEditApplication(application.title);
		await applicationPage.goToEndpointsTab();
		await applicationPage.goToEditEndpoint('/updatedendpoint/{id}/');

		await expect(applicationPage.endpointDescriptionTextBox).toHaveValue(
			updatedDescription
		);
		await expect(applicationPage.endpointPathTextBox).toHaveValue(
			/^updatedendpoint\/?$/
		);
	}
);

test(
	'Can save a filter and a sort and reset the sort in the endpoint configuration',
	{tag: ['@LPD-109889', '@LPD-109945']},
	async ({apiHelpers, applicationPage, headlessBuilderPage, page}) => {
		const endpointExternalReferenceCode = getRandomString();

		const apiApplication = await apiHelpers.objectEntry.postObjectEntry(
			{
				...applicationData,
				apiApplicationToAPIEndpoints: [
					{
						externalReferenceCode: endpointExternalReferenceCode,
						httpMethod: 'get',
						name: getRandomString(),
						path: '/endpoint/',
						r_responseAPISchemaToAPIEndpoints_l_apiSchemaERC:
							'api-application-schema',
						retrieveType: 'collection',
						scope: 'company',
					},
				],
				baseURL: `test-${getRandomString()}`,
				externalReferenceCode: getRandomString(),
				title: getRandomString(),
			},
			'headless-builder/applications'
		);

		apiHelpers.data.push({id: apiApplication.id, type: 'apiApplication'});

		await headlessBuilderPage.openApplicationAndEdit(apiApplication.title);
		await applicationPage.goToEndpointsTab();
		await applicationPage.goToEditEndpoint('/endpoint/');
		await applicationPage.goToEndpointConfigurationTab();

		await page
			.getByLabel('Add a filter using OData.')
			.fill("title eq 'abc'");
		await page.getByLabel('Add a sort using OData.').fill('title:desc');

		await applicationPage.publishButton.click();

		await expect(async () => {
			expect(
				await apiHelpers.objectEntry.getObjectEntryByExternalReferenceCode(
					{
						applicationName: 'headless-builder/endpoints',
						externalReferenceCode: endpointExternalReferenceCode,
						nestedField:
							'apiEndpointToAPIFilters,apiEndpointToAPISorts',
					}
				)
			).toMatchObject({
				apiEndpointToAPIFilters: [{oDataFilter: "title eq 'abc'"}],
				apiEndpointToAPISorts: [{oDataSort: 'title:desc'}],
			});
		}).toPass({timeout: 15000});

		// Reset the sort

		await headlessBuilderPage.openApplicationAndEdit(apiApplication.title);
		await applicationPage.goToEndpointsTab();
		await applicationPage.goToEditEndpoint('/endpoint/');
		await applicationPage.goToEndpointConfigurationTab();

		await expect(page.getByLabel('Add a sort using OData.')).toHaveValue(
			'title:desc'
		);

		await page.getByLabel('Add a sort using OData.').fill('');
		await applicationPage.publishButton.click();

		await expect(page.getByText('The sort was deleted.')).toBeVisible();

		const endpoint =
			await apiHelpers.objectEntry.getObjectEntryByExternalReferenceCode({
				applicationName: 'headless-builder/endpoints',
				externalReferenceCode: endpointExternalReferenceCode,
				nestedField: 'apiEndpointToAPIFilters,apiEndpointToAPISorts',
			});

		expect(endpoint.apiEndpointToAPISorts ?? []).toEqual([]);
		expect(endpoint).toMatchObject({
			apiEndpointToAPIFilters: [{oDataFilter: "title eq 'abc'"}],
		});
	}
);
