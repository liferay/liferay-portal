/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import fetchMock from 'jest-fetch-mock';

import LaunchEntryService from '../../src/main/resources/META-INF/resources/js/services/LaunchEntryService';

const CLASS_NAME = 'com.liferay.journal.model.JournalArticle';

describe('LaunchEntryService', () => {
	describe('getLaunchIdsForAsset', () => {
		it('returns the launches that already contain the asset', async () => {
			fetchMock.mockResponseOnce(
				JSON.stringify({
					items: [
						{r_launchSetToLaunchEntries_l_launchSetId: 7},
						{r_launchSetToLaunchEntries_l_launchSetId: 8},
					],
				})
			);

			const result = await LaunchEntryService.getLaunchIdsForAsset({
				className: CLASS_NAME,
				classPK: 1001,
			});

			expect(result).toEqual({data: [7, 8], error: null});
			expect(
				decodeURIComponent(fetchMock.mock.calls[0][0] as string)
			).toBe(
				`/o/launch-entries?filter=className eq '${CLASS_NAME}' and classPK eq 1001&pageSize=-1`
			);
		});

		it('returns the error when the launch entries cannot be listed', async () => {
			fetchMock.mockResponseOnce('', {status: 500});

			const result = await LaunchEntryService.getLaunchIdsForAsset({
				className: CLASS_NAME,
				classPK: 1001,
			});

			expect(result).toEqual({
				data: null,
				error: 'unable-to-list-launch-entries',
			});
		});
	});

	describe('getLaunchEntries', () => {
		it('returns the entries of the asset in the launch', async () => {
			fetchMock.mockResponseOnce(JSON.stringify({items: [{id: 1}]}));

			const result = await LaunchEntryService.getLaunchEntries({
				className: CLASS_NAME,
				classPK: 1001,
				launchSetId: 42,
			});

			expect(result).toEqual({data: [{id: 1}], error: null});
			expect(
				decodeURIComponent(fetchMock.mock.calls[0][0] as string)
			).toBe(
				`/o/launch-entries?filter=className eq '${CLASS_NAME}' and classPK eq 1001 and r_launchSetToLaunchEntries_l_launchSetId eq '42'`
			);
		});

		it('returns no entries when the response has no items', async () => {
			fetchMock.mockResponseOnce(JSON.stringify({}));

			const result = await LaunchEntryService.getLaunchEntries({
				className: CLASS_NAME,
				classPK: 1001,
				launchSetId: 42,
			});

			expect(result).toEqual({data: [], error: null});
		});
	});

	describe('postLaunchEntry', () => {
		it('returns the default message when the entry cannot be added', async () => {
			fetchMock.mockResponseOnce(JSON.stringify({}), {status: 500});

			const result = await LaunchEntryService.postLaunchEntry({
				baseVersionKey: '1.0',
				className: CLASS_NAME,
				classPK: 1001,
				launchSetId: 42,
			});

			expect(result).toEqual({
				data: null,
				error: 'unable-to-add-the-item-to-a-launch',
			});
		});
	});

	describe('resolveLaunchEntry', () => {
		function resolveLaunchEntry() {
			return LaunchEntryService.resolveLaunchEntry({
				className: CLASS_NAME,
				portletNamespace: '_portlet_',
				resourceURL: 'http://localhost/resolve_launch_entry',
				selectedItemData: {articleId: 'ABC'},
			});
		}

		it('returns the class primary key and the base version of the item', async () => {
			fetchMock.mockResponseOnce(
				JSON.stringify({baseVersionKey: '1.0', classPK: 1001})
			);

			expect(await resolveLaunchEntry()).toEqual({
				data: {baseVersionKey: '1.0', classPK: 1001},
				error: null,
			});
		});

		it('returns an error when the item does not support launches', async () => {
			fetchMock.mockResponseOnce(
				JSON.stringify({baseVersionKey: '', classPK: 0})
			);

			expect(await resolveLaunchEntry()).toEqual({
				data: null,
				error: 'this-item-does-not-support-launches',
			});
		});

		it('returns an error when the item cannot be read', async () => {
			fetchMock.mockResponseOnce('', {status: 500});

			expect(await resolveLaunchEntry()).toEqual({
				data: null,
				error: 'unable-to-read-the-selected-item',
			});
		});
	});
});
