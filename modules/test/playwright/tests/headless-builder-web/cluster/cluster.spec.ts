/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {dataRemoteApiHelpersTest} from '../../../fixtures/dataRemoteApiHelpersTest';
import {loginTest} from '../../../fixtures/loginTest';
import {remotePageTest} from '../../../fixtures/remotePageTest';
import getRandomString from '../../../utils/getRandomString';

const secondNodePort = '9080';

const test = mergeTests(
	dataApiHelpersTest,
	dataRemoteApiHelpersTest(remotePageTest(secondNodePort), secondNodePort),
	loginTest()
);

test(
	'Can publish an API application in all cluster nodes',
	{tag: '@LPD-109945'},
	async ({apiHelpers, remoteApiHelpers}) => {
		for (const [sourceAPIHelpers, targetAPIHelpers] of [
			[apiHelpers, remoteApiHelpers],
			[remoteApiHelpers, apiHelpers],
		]) {
			const baseURL = `test-${getRandomString()}`;
			const schemaExternalReferenceCode = getRandomString();

			const application =
				await sourceAPIHelpers.objectEntry.postObjectEntry(
					{
						apiApplicationToAPISchemas: [
							{
								externalReferenceCode:
									schemaExternalReferenceCode,
								mainObjectDefinitionERC: 'L_API_APPLICATION',
								name: getRandomString(),
							},
						],
						applicationStatus: 'published',
						baseURL,
						title: getRandomString(),
					},
					'headless-builder/applications'
				);

			apiHelpers.data.push({id: application.id, type: 'apiApplication'});

			await sourceAPIHelpers.objectEntry.postObjectEntry(
				{
					externalReferenceCode: getRandomString(),
					httpMethod: 'get',
					name: getRandomString(),
					path: '/testendpoint',
					r_apiApplicationToAPIEndpoints_l_apiApplicationId:
						application.id,
					r_responseAPISchemaToAPIEndpoints_l_apiSchemaERC:
						schemaExternalReferenceCode,
					retrieveType: 'collection',
					scope: 'company',
				},
				'headless-builder/endpoints'
			);

			await expect(async () => {
				const response =
					await targetAPIHelpers.apiBuilder.getEndpointPage(
						`c/${baseURL}/testendpoint`
					);

				expect(response.status()).toBe(200);
				expect((await response.json()).totalCount).toBeGreaterThan(0);
			}).toPass({timeout: 30000});
		}
	}
);
