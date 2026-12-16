/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {fetch} from 'frontend-js-web';

import {
	getLastBreadcrumbFolders,
	setLastBreadcrumbFolders,
} from '../src/main/resources/META-INF/resources/item_selector/lastBreadcrumbFoldersMemory';
import openCMSFileSelectorModal from '../src/main/resources/META-INF/resources/item_selector/openCMSFileSelectorModal';
import {clearSitesCache} from '../src/main/resources/META-INF/resources/utils/fetchSites';
import {decodeSearchURL} from './__lib__';

const FOLDER_MEMORY_KEY = 'test-field';

const fileItem = {
	embedded: {id: 1, title: 'File'},
	id: 1,
};

function folderResponse(status: {code: number} = {code: 0}) {
	return Promise.resolve({
		json: () => Promise.resolve({id: 555, status, title: 'Folder'}),
		ok: true,
	});
}

function jsonResponse(items: object[]) {
	return Promise.resolve({
		json: () =>
			Promise.resolve({
				items,
				lastPage: 1,
				page: 1,
				totalCount: items.length,
			}),
		ok: true,
	});
}

jest.mock('frontend-js-web', () => ({
	...(jest.requireActual('frontend-js-web') as any),
	fetch: jest.fn(),
}));

const mockedFetch = fetch as jest.Mock;

function getDecodedSearchURLs() {
	return mockedFetch.mock.calls
		.map(([url]) => decodeSearchURL(url?.toString?.() ?? ''))
		.filter((url) => url.includes('/o/search/v1.0/search'));
}

describe('openCMSFileSelectorModal', () => {
	let root: {unmount?: () => void} | undefined;

	function openModal(...args: Parameters<typeof openCMSFileSelectorModal>) {
		root = openCMSFileSelectorModal(...args) as {unmount?: () => void};

		return root;
	}

	beforeAll(() => {
		Object.assign(Liferay.ThemeDisplay, {
			isImpersonated: () => false,
		});
	});

	beforeEach(() => {
		setLastBreadcrumbFolders(FOLDER_MEMORY_KEY, null);

		mockedFetch.mockImplementation(() => jsonResponse([fileItem]));
	});

	afterEach(() => {
		root?.unmount?.();
		root = undefined;

		document.body.innerHTML = '';

		jest.clearAllMocks();
	});

	afterAll(() => {
		Object.assign(Liferay.ThemeDisplay, {
			isImpersonated: undefined,
		});
	});

	it('renders cards and table options in the view-toggle picker', async () => {
		const user = userEvent.setup();

		openModal({
			groupId: 123,
			onSelect: jest.fn(),
		});

		const dialog = await screen.findByRole('dialog');

		const viewToggle = await within(dialog).findByRole('combobox', {
			name: 'x-view-selected',
		});

		await user.click(viewToggle);

		const options = await screen.findAllByRole('option');

		expect(options).toHaveLength(2);

		expect(options[0]).toHaveTextContent('cards');

		expect(options[1]).toHaveTextContent('table');
	});

	it('opens without a group and lists the files', async () => {
		openModal({
			onSelect: jest.fn(),
		});

		await screen.findByRole('dialog');

		await waitFor(() => {
			expect(getDecodedSearchURLs().length).toBeGreaterThan(0);
		});

		expect(
			mockedFetch.mock.calls.every(
				([url]) => !url?.toString?.().includes('undefined')
			)
		).toBe(true);
	});

	it('fetches with a folder-inclusive root filter', async () => {
		openModal({
			groupId: 123,
			onSelect: jest.fn(),
		});

		await screen.findByRole('dialog');

		await waitFor(() => {
			expect(getDecodedSearchURLs().length).toBeGreaterThan(0);
		});

		const [firstURL] = getDecodedSearchURLs();

		expect(firstURL).toContain("(cmsSection eq 'files')");

		expect(firstURL).toContain('(rootDescendantNode eq false)');

		expect(firstURL).not.toContain(
			"objectDefinitionExternalReferenceCode ne 'L_OBJECT_ENTRY_FOLDER'"
		);

		expect(firstURL).not.toContain('folderId eq ');
	});

	it("widens the extension filter so folders pass through with objectDefinitionExternalReferenceCode eq 'L_OBJECT_ENTRY_FOLDER'", async () => {
		openModal({
			allowedExtensions: 'jpg,png',
			groupId: 123,
			onSelect: jest.fn(),
		});

		await screen.findByRole('dialog');

		await waitFor(() => {
			expect(getDecodedSearchURLs().length).toBeGreaterThan(0);
		});

		const [firstURL] = getDecodedSearchURLs();

		expect(firstURL).toContain("extension in ('jpg','png')");

		expect(firstURL).toContain(
			"objectDefinitionExternalReferenceCode eq 'L_OBJECT_ENTRY_FOLDER'"
		);
	});

	it('reopens at the folder browsed when the previous selection was confirmed', async () => {
		setLastBreadcrumbFolders(FOLDER_MEMORY_KEY, [
			{id: null, label: 'Files'},
			{id: 555, label: 'Folder', scopeId: 1},
		]);

		mockedFetch.mockImplementation((url) => {
			if (url.toString().includes('/object-entry-folders/555')) {
				return folderResponse();
			}

			return jsonResponse([fileItem]);
		});

		openModal({
			folderMemoryKey: FOLDER_MEMORY_KEY,
			groupId: 123,
			onSelect: jest.fn(),
		});

		await screen.findByRole('dialog');

		await waitFor(() => {
			expect(getDecodedSearchURLs().length).toBeGreaterThan(0);
		});

		expect(
			getDecodedSearchURLs().every((url) =>
				url.includes('folderId eq 555')
			)
		).toBe(true);
	});

	it('reopens at the root when the remembered folder was deleted', async () => {
		setLastBreadcrumbFolders(FOLDER_MEMORY_KEY, [
			{id: null, label: 'Files'},
			{id: 555, label: 'Folder', scopeId: 1},
		]);

		mockedFetch.mockImplementation((url) => {
			if (url.toString().includes('/object-entry-folders/555')) {
				return Promise.resolve({ok: false, status: 404});
			}

			return jsonResponse([fileItem]);
		});

		openModal({
			folderMemoryKey: FOLDER_MEMORY_KEY,
			groupId: 123,
			onSelect: jest.fn(),
		});

		await screen.findByRole('dialog');

		await waitFor(() => {
			expect(getLastBreadcrumbFolders(FOLDER_MEMORY_KEY)).toBeNull();
		});

		await waitFor(() => {
			expect(
				getDecodedSearchURLs().some(
					(url) => !url.includes('folderId eq ')
				)
			).toBe(true);
		});

		expect(
			mockedFetch.mock.calls.some(([url]) =>
				url?.toString?.().includes('/object-entry-folders/555')
			)
		).toBe(true);
	});

	it('keeps the remembered folder when the validation request fails transiently', async () => {
		setLastBreadcrumbFolders(FOLDER_MEMORY_KEY, [
			{id: null, label: 'Files'},
			{id: 555, label: 'Folder', scopeId: 1},
		]);

		mockedFetch.mockImplementation((url) => {
			if (url.toString().includes('/object-entry-folders/555')) {
				return Promise.resolve({ok: false, status: 500});
			}

			return jsonResponse([fileItem]);
		});

		openModal({
			folderMemoryKey: FOLDER_MEMORY_KEY,
			groupId: 123,
			onSelect: jest.fn(),
		});

		await screen.findByRole('dialog');

		await waitFor(() => {
			expect(getDecodedSearchURLs().length).toBeGreaterThan(0);
		});

		expect(getLastBreadcrumbFolders(FOLDER_MEMORY_KEY)).not.toBeNull();

		expect(
			getDecodedSearchURLs().every((url) =>
				url.includes('folderId eq 555')
			)
		).toBe(true);
	});

	it('treats a trashed remembered folder as deleted and reopens at the root', async () => {
		setLastBreadcrumbFolders(FOLDER_MEMORY_KEY, [
			{id: null, label: 'Files'},
			{id: 555, label: 'Folder', scopeId: 1},
		]);

		mockedFetch.mockImplementation((url) => {
			if (url.toString().includes('/object-entry-folders/555')) {
				return folderResponse({code: 8});
			}

			return jsonResponse([fileItem]);
		});

		openModal({
			folderMemoryKey: FOLDER_MEMORY_KEY,
			groupId: 123,
			onSelect: jest.fn(),
		});

		await screen.findByRole('dialog');

		await waitFor(() => {
			expect(getLastBreadcrumbFolders(FOLDER_MEMORY_KEY)).toBeNull();
		});
	});

	it('reopens at the root when a remembered DL folder was deleted', async () => {
		setLastBreadcrumbFolders(FOLDER_MEMORY_KEY, [
			{id: null, label: 'Files'},
			{id: 555, label: 'Folder', scopeId: 1, type: 'dl'},
		]);

		mockedFetch.mockImplementation((url) => {
			if (url.toString().includes('/document-folders/555')) {
				return Promise.resolve({ok: false, status: 404});
			}

			return jsonResponse([fileItem]);
		});

		openModal({
			folderMemoryKey: FOLDER_MEMORY_KEY,
			groupId: 123,
			onSelect: jest.fn(),
		});

		await screen.findByRole('dialog');

		await waitFor(() => {
			expect(getLastBreadcrumbFolders(FOLDER_MEMORY_KEY)).toBeNull();
		});

		await waitFor(() => {
			expect(
				getDecodedSearchURLs().some(
					(url) => !url.includes('folderId eq ')
				)
			).toBe(true);
		});

		expect(
			mockedFetch.mock.calls.some(([url]) =>
				url?.toString?.().includes('/document-folders/555')
			)
		).toBe(true);
	});

	it('keeps a remembered DL folder when its validation request fails transiently', async () => {
		setLastBreadcrumbFolders(FOLDER_MEMORY_KEY, [
			{id: null, label: 'Files'},
			{id: 555, label: 'Folder', scopeId: 1, type: 'dl'},
		]);

		mockedFetch.mockImplementation((url) => {
			if (url.toString().includes('/document-folders/555')) {
				return Promise.resolve({ok: false, status: 500});
			}

			return jsonResponse([fileItem]);
		});

		openModal({
			folderMemoryKey: FOLDER_MEMORY_KEY,
			groupId: 123,
			onSelect: jest.fn(),
		});

		await screen.findByRole('dialog');

		await waitFor(() => {
			expect(getDecodedSearchURLs().length).toBeGreaterThan(0);
		});

		expect(getLastBreadcrumbFolders(FOLDER_MEMORY_KEY)).not.toBeNull();

		expect(
			getDecodedSearchURLs().every((url) =>
				url.includes('folderId eq 555')
			)
		).toBe(true);
	});

	it('does not restore a folder remembered by a different field', async () => {
		setLastBreadcrumbFolders(FOLDER_MEMORY_KEY, [
			{id: null, label: 'Files'},
			{id: 555, label: 'Folder', scopeId: 1},
		]);

		openModal({
			folderMemoryKey: 'another-field',
			groupId: 123,
			onSelect: jest.fn(),
		});

		await screen.findByRole('dialog');

		await waitFor(() => {
			expect(getDecodedSearchURLs().length).toBeGreaterThan(0);
		});

		expect(
			getDecodedSearchURLs().every((url) => !url.includes('folderId eq '))
		).toBe(true);
	});

	describe('with Sites sidebar enabled (LPD-95652)', () => {
		beforeAll(() => {
			Object.assign(Liferay.ThemeDisplay, {
				getCompanyGroupId: () => 999,
			});
		});

		afterAll(() => {
			Object.assign(Liferay.ThemeDisplay, {
				getCompanyGroupId: undefined,
			});
		});

		beforeEach(() => {
			clearSitesCache();

			Liferay.FeatureFlags['LPD-95652'] = true;

			mockedFetch.mockImplementation((url: string | URL) => {
				if (url.toString().includes('/my-user-account/sites')) {
					return Promise.resolve({
						json: () =>
							Promise.resolve({
								items: [
									{
										descriptiveName: 'Site A',
										id: 123,
										name: 'Site A',
									},
									{
										descriptiveName: 'Site B',
										id: 456,
										name: 'Site B',
									},
								],
							}),
						ok: true,
					});
				}

				if (url.toString().includes('/headless-asset-library/')) {
					return Promise.resolve({
						json: () =>
							Promise.resolve({
								items: [
									{
										connectedSites: [{siteId: 123}],
										name: 'Asset Library A',
										siteId: 789,
									},
									{
										connectedSites: [{siteId: 456}],
										name: 'Asset Library B',
										siteId: 790,
									},
								],
							}),
						ok: true,
					});
				}

				return jsonResponse([fileItem]);
			});
		});

		afterEach(() => {
			Liferay.FeatureFlags['LPD-95652'] = false;
		});

		it('switches to DL search API when clicking a site in the sidebar', async () => {
			const user = userEvent.setup();

			openModal({
				allowedExtensions: 'mp4',
				groupId: 123,
				onSelect: jest.fn(),
				siteScoped: true,
			});

			await screen.findByRole('dialog');

			await user.click(await screen.findByText('Site A'));

			await waitFor(() => {
				expect(
					getDecodedSearchURLs().some(
						(url) =>
							url.includes('scopeGroupId eq 123') &&
							url.includes('folderId eq 0') &&
							url.includes(
								'com.liferay.document.library.kernel.model.DLFolder'
							)
					)
				).toBe(true);
			});
		});

		it('applies the extension filter to DL search request even when filters prop is also passed', async () => {
			const user = userEvent.setup();

			openModal({
				allowedExtensions: 'mp4',
				filters: ['(videoURL ne null)'],
				groupId: 123,
				onSelect: jest.fn(),
				siteScoped: true,
			});

			await screen.findByRole('dialog');

			await user.click(await screen.findByText('Site A'));

			await waitFor(() => {
				expect(
					getDecodedSearchURLs().some(
						(url) =>
							url.includes('scopeGroupId eq 123') &&
							url.includes("extension in ('mp4')")
					)
				).toBe(true);
			});
		});

		it('shows the site name in the breadcrumb root when reopening on a remembered DM source', async () => {
			const user = userEvent.setup();

			root = openModal({
				folderMemoryKey: 'dm-remember-test',
				groupId: 123,
				onSelect: jest.fn(),
				siteScoped: true,
			}) as {unmount?: () => void};

			await user.click(await screen.findByText('Site A'));

			root.unmount?.();
			document.body.innerHTML = '';
			root = undefined;

			clearSitesCache();

			openModal({
				folderMemoryKey: 'dm-remember-test',
				onSelect: jest.fn(),
				siteScoped: true,
			});

			await waitFor(() => {
				const breadcrumbWrapper = document.querySelector(
					'.item-selector-modal-breadcrumb-wrapper'
				);

				expect(breadcrumbWrapper).toHaveTextContent('Site A');
				expect(breadcrumbWrapper).not.toHaveTextContent('files');
			});
		});

		describe('asset libraries', () => {
			it('shows asset libraries connected to the groupId in the sidebar', async () => {
				openModal({
					groupId: 123,
					onSelect: jest.fn(),
					siteScoped: true,
				});

				await screen.findByRole('dialog');

				expect(
					await screen.findByText('Asset Library A')
				).toBeInTheDocument();
				expect(
					screen.queryByText('Asset Library B')
				).not.toBeInTheDocument();
			});

			it('switches to DL search API when clicking an asset library', async () => {
				const user = userEvent.setup();

				openModal({
					groupId: 123,
					onSelect: jest.fn(),
					siteScoped: true,
				});

				await screen.findByRole('dialog');

				await user.click(await screen.findByText('Asset Library A'));

				await waitFor(() => {
					expect(
						getDecodedSearchURLs().some(
							(url) =>
								url.includes('scopeGroupId eq 789') &&
								url.includes('folderId eq 0')
						)
					).toBe(true);
				});
			});
		});

		describe('URL source', () => {
			it('hides URL source when allowURLSource is not set', async () => {
				openModal({
					groupId: 123,
					onSelect: jest.fn(),
				});

				await screen.findByRole('dialog');

				await screen.findByText('spaces');

				expect(screen.queryByText('url')).not.toBeInTheDocument();
			});

			it('shows URL source when allowURLSource is true', async () => {
				openModal({
					allowURLSource: true,
					groupId: 123,
					onSelect: jest.fn(),
				});

				await screen.findByRole('dialog');

				expect(await screen.findByText('url')).toBeInTheDocument();
			});

			it('shows URL source when allowURLSource is true and extension filter is set', async () => {
				openModal({
					allowURLSource: true,
					allowedExtensions: 'jpg,png',
					groupId: 123,
					onSelect: jest.fn(),
				});

				await screen.findByRole('dialog');

				expect(await screen.findByText('url')).toBeInTheDocument();
			});

			it('disables the Select button when URL source is active with an empty URL', async () => {
				const user = userEvent.setup();

				openModal({
					allowURLSource: true,
					groupId: 123,
					onSelect: jest.fn(),
				});

				await screen.findByRole('dialog');

				await user.click(await screen.findByText('url'));

				expect(
					screen.getByRole('button', {name: 'select'})
				).toBeDisabled();
			});

			it('enables Select and calls onSelect with the URL structure when a valid URL is typed', async () => {
				const user = userEvent.setup();
				const onSelect = jest.fn();

				openModal({
					allowURLSource: true,
					groupId: 123,
					onSelect,
				});

				await screen.findByRole('dialog');

				await user.click(await screen.findByText('url'));

				await user.type(
					await screen.findByLabelText('external-image-url'),
					'https://example.com/photo.jpg'
				);

				const selectButton = screen.getByRole('button', {
					name: 'select',
				});

				expect(selectButton).not.toBeDisabled();

				await user.click(selectButton);

				expect(onSelect).toHaveBeenCalledWith([
					{
						description: '',
						embedded: {
							file: {
								link: {href: 'https://example.com/photo.jpg'},
								mimeType: '',
								thumbnailURL: 'https://example.com/photo.jpg',
							},
							id: 0,
							title: 'https://example.com/photo.jpg',
						},
						source: 'url',
						title: 'https://example.com/photo.jpg',
					},
				]);
			});

			it('shows the external URL label in the breadcrumb when URL source is active', async () => {
				const user = userEvent.setup();

				openModal({
					allowURLSource: true,
					groupId: 123,
					onSelect: jest.fn(),
				});

				await screen.findByRole('dialog');

				await user.click(await screen.findByText('url'));

				await waitFor(() => {
					expect(
						document.querySelector(
							'.item-selector-modal-breadcrumb-wrapper'
						)
					).toHaveTextContent('external-url');
				});
			});

			it('disables Select when switching back to file source after a valid URL was typed', async () => {
				const user = userEvent.setup();

				openModal({
					allowURLSource: true,
					groupId: 123,
					onSelect: jest.fn(),
				});

				await screen.findByRole('dialog');

				await user.click(await screen.findByText('url'));

				await user.type(
					await screen.findByLabelText('external-image-url'),
					'https://example.com/photo.jpg'
				);

				expect(
					screen.getByRole('button', {name: 'select'})
				).not.toBeDisabled();

				await user.click(screen.getByText('spaces'));

				expect(
					screen.getByRole('button', {name: 'select'})
				).toBeDisabled();
			});
		});
	});
});
