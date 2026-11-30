/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {headlessDiscoveryPagesTest} from '../../../fixtures/headlessDiscoveryWebPagesTest';
import {loginTest} from '../../../fixtures/loginTest';
import {headlessBuilderPagesTest} from './fixtures/headlessBuilderPagesTest';
import {headlessBuilderTest} from './fixtures/headlessBuilderTest';

export const test = mergeTests(
	dataApiHelpersTest,
	headlessBuilderTest(),
	headlessBuilderPagesTest(),
	headlessDiscoveryPagesTest,
	loginTest()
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
	applicationStatus: 'published',
	baseURL: 'basic-application',
	description: 'Test API Application',
	externalReferenceCode: 'basic-application',
	title: 'Basic application',
};

const singleElementIdEndpointData = {
	description: 'Test Single Element API Endpoint',
	externalReferenceCode: 'basic-singleElement-endpoint',
	httpMethod: 'get',
	name: 'Basic Single Element API Endpoint',
	path: '/single-element-endpoint/{id}',
	pathParameter: 'id',
	r_apiApplicationToAPIEndpoints_l_apiApplicationERC: 'basic-application',
	r_responseAPISchemaToAPIEndpoints_l_apiSchemaERC: 'api-application-schema',
	retrieveType: 'singleElement',
	scope: 'company',
};

test(
	'Can see company and site scoped collection endpoints with filter and sort parameters',
	{tag: '@LPD-109945'},
	async ({apiExplorerPage, apiHelpers}) => {
		const collectionEndpointApplication =
			await apiHelpers.objectEntry.postObjectEntry(
				{
					...applicationData,
					apiApplicationToAPIEndpoints: [
						{
							description: 'Test collection API Endpoint',
							externalReferenceCode: 'basic-collection-endpoint',
							httpMethod: 'get',
							name: 'Basic collection API Endpoint',
							path: '/collection-endpoint',
							retrieveType: 'collection',
							scope: 'company',
						},
						{
							description: 'Test site collection API Endpoint',
							externalReferenceCode:
								'basic-site-collection-endpoint',
							httpMethod: 'get',
							name: 'Basic site collection API Endpoint',
							path: '/site-collection-endpoint',
							retrieveType: 'collection',
							scope: 'site',
						},
					],
				},
				'headless-builder/applications'
			);

		apiHelpers.data.push({
			id: collectionEndpointApplication.id,
			type: 'apiApplication',
		});

		await apiExplorerPage.goToApplication(`c/${applicationData.baseURL}`);

		await expect(
			apiExplorerPage.getEndpointLocator(
				'/scopes/{scopeKey}/site-collection-endpoint'
			)
		).toBeVisible();

		await apiExplorerPage.expectEndpointWithParameters(
			'/collection-endpoint',
			['filter', 'sort']
		);
	}
);

test('Can see get endpoint path with erc parameter', async ({
	apiExplorerPage,
	apiHelpers,
}) => {
	const singleElementEndpointApplication =
		await apiHelpers.objectEntry.postObjectEntry(
			{
				...applicationData,
				apiApplicationToAPIEndpoints: [
					{
						description: 'Test Single Element API Endpoint',
						externalReferenceCode: 'basic-singleElement-endpoint',
						httpMethod: 'get',
						name: 'Basic Single Element API Endpoint',
						path: '/single-element-endpoint/{erc}',
						pathParameter: 'externalReferenceCode',
						r_responseAPISchemaToAPIEndpoints_l_apiSchemaERC:
							'api-application-schema',
						retrieveType: 'singleElement',
						scope: 'company',
					},
				],
			},
			'headless-builder/applications'
		);

	apiHelpers.data.push({
		id: singleElementEndpointApplication.id,
		type: 'apiApplication',
	});

	await apiExplorerPage.goToApplication(`c/${applicationData.baseURL}`);

	await apiExplorerPage.expectEndpointWithParameters(
		'/single-element-endpoint/{erc}',
		['erc']
	);

	await apiExplorerPage.getEndpointLocator('/single-element-endpoint/{erc}', {
		hasText: '{erc}',
	});
});

test(
	'Can see get endpoint path with id parameter after adding a schema to a published application',
	{tag: '@LPD-109945'},
	async ({apiExplorerPage, apiHelpers, page}) => {
		const application = await apiHelpers.objectEntry.postObjectEntry(
			applicationData,
			'headless-builder/applications'
		);

		apiHelpers.data.push({id: application.id, type: 'apiApplication'});

		await apiHelpers.objectEntry.postObjectEntry(
			singleElementIdEndpointData,
			'headless-builder/endpoints'
		);

		// Add a schema and an endpoint that returns it

		await apiHelpers.objectEntry.postObjectEntry(
			{
				description: 'Added API Application Schema',
				externalReferenceCode: 'added-api-application-schema',
				mainObjectDefinitionERC: 'L_API_APPLICATION',
				name: 'Added API Application Schema',
				r_apiApplicationToAPISchemas_l_apiApplicationId: application.id,
			},
			'headless-builder/schemas'
		);

		const collectionEndpointPath = '/added-schema-endpoint';

		await apiHelpers.objectEntry.postObjectEntry(
			{
				description: 'Test Added Schema API Endpoint',
				externalReferenceCode: 'added-schema-endpoint',
				httpMethod: 'get',
				name: 'Added Schema API Endpoint',
				path: collectionEndpointPath,
				r_apiApplicationToAPIEndpoints_l_apiApplicationERC:
					'basic-application',
				r_responseAPISchemaToAPIEndpoints_l_apiSchemaERC:
					'added-api-application-schema',
				retrieveType: 'collection',
				scope: 'company',
			},
			'headless-builder/endpoints'
		);

		await apiExplorerPage.goToApplication(`c/${applicationData.baseURL}`);

		await expect(
			apiExplorerPage.getEndpointLocator(collectionEndpointPath)
		).toBeVisible();
		await expect(
			page.getByText('Failed to load API definition')
		).toBeHidden();

		await apiExplorerPage.expectEndpointWithParameters(
			singleElementIdEndpointData.path,
			['id']
		);

		await expect(
			apiExplorerPage.getEndpointLocator(
				singleElementIdEndpointData.path,
				{
					hasText: '{id}',
				}
			)
		).toBeVisible();
	}
);

test('Cannot see filter and sort parameters for singleElement endpoints', async ({
	apiExplorerPage,
	apiHelpers,
}) => {
	const application = await apiHelpers.objectEntry.postObjectEntry(
		applicationData,
		'headless-builder/applications'
	);

	apiHelpers.data.push({id: application.id, type: 'apiApplication'});

	await apiHelpers.objectEntry.postObjectEntry(
		singleElementIdEndpointData,
		'headless-builder/endpoints'
	);

	await apiExplorerPage.goToApplication(`c/${applicationData.baseURL}`);

	await apiExplorerPage.expectEndpointWithoutParameters(
		singleElementIdEndpointData.path,
		['filter', 'sort']
	);
});
