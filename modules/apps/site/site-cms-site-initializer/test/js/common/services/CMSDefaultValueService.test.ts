/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import CMSDefaultValueService from '../../../../src/main/resources/META-INF/resources/js/common/services/CMSDefaultValueService';
import {mockFetch} from '../../__mocks__/frontend-js-web';

const DEFAULT_VALUES = [{name: 'title', type: 'Text', value: {en_US: 'Title'}}];

function fetchCall(index: number): [string, RequestInit] {
	const calls = mockFetch.mock.calls as unknown as [string, RequestInit][];

	return calls[index];
}

function mockJSONResponse(data: unknown) {
	return {
		json: async () => data,
		ok: true,
		status: 200,
	} as Response;
}

describe('CMSDefaultValueService', () => {
	afterEach(() => {
		mockFetch.mockReset();
	});

	it('adds the default values of a folder without them in its space', async () => {
		mockFetch.mockResolvedValueOnce(mockJSONResponse({id: 1}));

		await CMSDefaultValueService.addOrUpdateObjectEntry({
			classExternalReferenceCode: 'folderERC',
			className: 'com.liferay.object.model.ObjectEntryFolder',
			defaultValues: DEFAULT_VALUES,
			externalReferenceCode: null,
			groupId: 20121,
		});

		const [url, options] = fetchCall(0);

		expect(url).toBe('/o/cms/default-values/scopes/20121');
		expect(options.method).toBe('POST');
		expect(JSON.parse(options.body as string)).toEqual({
			classExternalReferenceCode: 'folderERC',
			className: 'com.liferay.object.model.ObjectEntryFolder',
			defaultValues: JSON.stringify(DEFAULT_VALUES),
		});
	});

	it('updates the default values of a folder by their external reference code', async () => {
		mockFetch.mockResolvedValueOnce(mockJSONResponse({id: 1}));

		await CMSDefaultValueService.addOrUpdateObjectEntry({
			classExternalReferenceCode: 'folderERC',
			className: 'com.liferay.object.model.ObjectEntryFolder',
			defaultValues: DEFAULT_VALUES,
			externalReferenceCode: 'defaultValuesERC',
			groupId: 20121,
		});

		const [url, options] = fetchCall(0);

		expect(url).toBe(
			'/o/cms/default-values/scopes/20121/by-external-reference-code/defaultValuesERC'
		);
		expect(options.method).toBe('PATCH');
		expect(JSON.parse(options.body as string)).toEqual({
			defaultValues: JSON.stringify(DEFAULT_VALUES),
		});
	});
});
