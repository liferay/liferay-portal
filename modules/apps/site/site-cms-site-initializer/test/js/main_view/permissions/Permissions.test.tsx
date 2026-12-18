/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {openToast} from 'frontend-js-components-web';
import {fetch, navigate} from 'frontend-js-web';
import React from 'react';

import Permissions from '../../../../src/main/resources/META-INF/resources/js/main_view/permissions/Permissions';

jest.mock('frontend-js-components-web', () => ({
	...jest.requireActual('frontend-js-components-web'),
	openToast: jest.fn(),
}));

const mockFetch = fetch as jest.Mock;

const ACTIONS = {
	L_CONTENTS: [{key: 'VIEW', label: 'View Content'}],
	OBJECT_ENTRY_FOLDERS: [
		{key: 'UPDATE', label: 'Update'},
		{key: 'VIEW', label: 'View'},
	],
};

const BACK_URL = '/cms/contents';

const DEFAULT_PERMISSIONS_EXTERNAL_REFERENCE_CODE = 'DEFAULT_PERMISSIONS_ERC';

const DEFAULT_PERMISSIONS_URL = '/o/cms/default-permissions';

const FOLDER_EXTERNAL_REFERENCE_CODE = 'FOLDER_ERC';

const FOLDER_CLASS_NAME = 'com.liferay.object.model.ObjectEntryFolder';

const FOLDER_PERMISSIONS_RESPONSE = {
	json: async () => ({
		items: [
			{actionIds: ['VIEW'], roleName: 'Space Member'},
			{actionIds: ['VIEW'], roleName: 'User'},
		],
	}),
	ok: true,
	status: 200,
};

const OK_RESPONSE = {
	json: async () => ({}),
	ok: true,
	status: 200,
};

const ROLES = [
	{key: 'Space Member', name: 'Space Member', type: '5'},
	{actions: ['VIEW'], key: 'User', name: 'User', type: '1'},
];

function _findCheckbox(roleKey: string, actionKey: string) {
	return screen.findByTestId(`row-checkbox-${roleKey}_${actionKey}`);
}

function _getCheckbox(roleKey: string, actionKey: string) {
	return screen.getByTestId(`row-checkbox-${roleKey}_${actionKey}`);
}

function _getDefaultPermissionsFetchCount() {
	return mockFetch.mock.calls.filter(([url]) =>
		url.startsWith(DEFAULT_PERMISSIONS_URL)
	).length;
}

function _getDefaultPermissionsResponse(defaultPermissions?: object) {
	return {
		json: async () => ({
			items: defaultPermissions
				? [
						{
							defaultPermissions:
								JSON.stringify(defaultPermissions),
							externalReferenceCode:
								DEFAULT_PERMISSIONS_EXTERNAL_REFERENCE_CODE,
						},
					]
				: [],
		}),
		ok: true,
		status: 200,
	};
}

function _getFolderPermissionsFetchCount() {
	return mockFetch.mock.calls.filter(([url]) => url.endsWith('/permissions'))
		.length;
}

function _getRequests(method: string) {
	return mockFetch.mock.calls
		.filter(([, init]) => init?.method === method)
		.map(([url, init]) => ({body: JSON.parse(init.body), url}));
}

function _mockFolderPermissions() {
	mockFetch.mockResolvedValueOnce(FOLDER_PERMISSIONS_RESPONSE);
}

function _mockRequests({
	defaultPermissions,
	saveDefaultPermissions = async () => OK_RESPONSE,
	saveFolderPermissions = async () => OK_RESPONSE,
}: {
	defaultPermissions?: object;
	saveDefaultPermissions?: () => Promise<unknown>;
	saveFolderPermissions?: () => Promise<unknown>;
}) {
	mockFetch.mockImplementation(async (url: string, {method}: RequestInit) => {
		if (method === 'PUT') {
			return saveFolderPermissions();
		}

		if (method === 'PATCH' || method === 'POST') {
			return saveDefaultPermissions();
		}

		if (url.endsWith('/permissions')) {
			return FOLDER_PERMISSIONS_RESPONSE;
		}

		return _getDefaultPermissionsResponse(defaultPermissions);
	});
}

async function _toggleOwnAndContentsPermissions() {
	await userEvent.click(await _findCheckbox('Space Member', 'UPDATE'));

	await userEvent.click(screen.getByText('contents'));

	await userEvent.click(await _findCheckbox('Space Member', 'VIEW'));
}

function _renderFolder(defaultSections = ['subfolders', 'contents']) {
	return render(
		<Permissions
			actions={ACTIONS}
			backURL={BACK_URL}
			classExternalReferenceCode={FOLDER_EXTERNAL_REFERENCE_CODE}
			className={FOLDER_CLASS_NAME}
			classPK={1}
			defaultSections={defaultSections as any}
			roles={ROLES}
		/>
	);
}

describe('Permissions', () => {
	beforeEach(() => {
		jest.clearAllMocks();

		mockFetch.mockResolvedValue(_getDefaultPermissionsResponse());
	});

	it('shows the folder sections in the sidebar', async () => {
		_mockFolderPermissions();

		_renderFolder();

		expect(
			screen.getByRole('heading', {name: 'permissions'})
		).toBeInTheDocument();
		expect(
			screen.getByRole('heading', {name: 'this-folder'})
		).toBeInTheDocument();
		expect(screen.getByText('subfolders')).toBeInTheDocument();
		expect(screen.queryByText('files')).not.toBeInTheDocument();

		await screen.findByText('Space Member');

		await userEvent.click(screen.getByText('contents'));

		expect(
			screen.getByRole('heading', {name: 'contents'})
		).toBeInTheDocument();
	});

	it('shows the files section for a folder that holds files', async () => {
		_mockFolderPermissions();

		_renderFolder(['subfolders', 'files']);

		expect(screen.getByText('files')).toBeInTheDocument();
		expect(screen.queryByText('contents')).not.toBeInTheDocument();

		await screen.findByText('Space Member');
	});

	it('shows the subfolders section for a folder outside contents and files', async () => {
		_mockFolderPermissions();

		_renderFolder(['subfolders']);

		await screen.findByText('Space Member');

		await userEvent.click(screen.getByText('subfolders'));

		expect(
			screen.getByRole('heading', {name: 'subfolders'})
		).toBeInTheDocument();
	});

	it('shows the folder roles and their current permissions', async () => {
		_mockFolderPermissions();

		_renderFolder();

		await screen.findByText('Space Member');

		expect(screen.getByText('User')).toBeInTheDocument();
		expect(screen.getByText('Update')).toBeInTheDocument();
		expect(screen.getByText('View')).toBeInTheDocument();

		expect(_getCheckbox('Space Member', 'VIEW')).toBeChecked();
		expect(_getCheckbox('Space Member', 'UPDATE')).not.toBeChecked();
	});

	it('shows inherited permissions as checked and read only', async () => {
		_mockFolderPermissions();

		_renderFolder();

		await screen.findByText('User');

		expect(_getCheckbox('User', 'VIEW')).toBeChecked();
		expect(_getCheckbox('User', 'VIEW')).toBeDisabled();
		expect(_getCheckbox('User', 'UPDATE')).toBeEnabled();
	});

	it('keeps changes across sections without saving them', async () => {
		_mockFolderPermissions();

		_renderFolder();

		await screen.findByText('Space Member');

		await userEvent.click(_getCheckbox('Space Member', 'UPDATE'));

		expect(_getCheckbox('Space Member', 'UPDATE')).toBeChecked();

		await userEvent.click(screen.getByText('subfolders'));
		await userEvent.click(screen.getByText('this-folder'));

		expect(_getCheckbox('Space Member', 'UPDATE')).toBeChecked();
		expect(_getFolderPermissionsFetchCount()).toBe(1);
	});

	it('loads the folder permissions once when the folder section is reopened while they load', async () => {
		let resolveFetch: (response: unknown) => void = () => {};

		mockFetch.mockReturnValueOnce(
			new Promise((resolve) => {
				resolveFetch = resolve;
			})
		);

		_renderFolder();

		await userEvent.click(screen.getByText('subfolders'));
		await userEvent.click(screen.getByText('this-folder'));

		resolveFetch(FOLDER_PERMISSIONS_RESPONSE);

		await screen.findByText('Space Member');

		await userEvent.click(_getCheckbox('Space Member', 'UPDATE'));

		expect(_getCheckbox('Space Member', 'UPDATE')).toBeChecked();
		expect(_getFolderPermissionsFetchCount()).toBe(1);
	});

	it('filters the roles', async () => {
		_mockFolderPermissions();

		_renderFolder();

		await screen.findByText('Space Member');

		await userEvent.type(screen.getByPlaceholderText('search-for'), 'spa');

		expect(screen.getByText('Space Member')).toBeInTheDocument();
		expect(screen.queryByText('User')).not.toBeInTheDocument();
	});

	it('shows an error when the permissions cannot be loaded', async () => {
		mockFetch.mockResolvedValueOnce({
			json: async () => ({title: 'Not allowed'}),
			ok: false,
			status: 403,
		});

		_renderFolder();

		await waitFor(() =>
			expect(openToast).toHaveBeenCalledWith({
				message: 'Not allowed',
				type: 'danger',
			})
		);

		expect(screen.queryByText('Space Member')).not.toBeInTheDocument();
	});

	it('describes the folder section', async () => {
		_mockFolderPermissions();

		_renderFolder();

		expect(
			screen.getByText(
				'these-permissions-are-only-applied-to-this-folder'
			)
		).toBeInTheDocument();

		await screen.findByText('Space Member');
	});

	it('describes the defaults sections', async () => {
		_mockFolderPermissions();

		_renderFolder(['subfolders', 'contents', 'files']);

		await screen.findByText('Space Member');

		for (const type of ['subfolders', 'contents', 'files']) {
			await userEvent.click(screen.getByText(type));

			expect(
				screen.getByText(
					`new-${type}-in-this-folder-get-these-permissions.-existing-${type}-keep-theirs-unless-you-apply-these-defaults-to-them`
				)
			).toBeInTheDocument();
		}
	});

	it('does not show a sidebar for an item', () => {
		render(
			<Permissions
				actions={{}}
				backURL={BACK_URL}
				classExternalReferenceCode=""
				className="com.liferay.object.model.ObjectDefinition#Z7P5"
				classPK={1}
				defaultSections={[]}
				roles={[]}
			/>
		);

		expect(
			screen.getByRole('heading', {level: 2, name: 'permissions'})
		).toBeInTheDocument();
		expect(screen.queryByText('this-folder')).not.toBeInTheDocument();
	});

	it('loads each defaults section from its own type in the folder default permissions', async () => {
		_mockFolderPermissions();

		mockFetch.mockResolvedValueOnce(
			_getDefaultPermissionsResponse({
				L_CONTENTS: {'Space Member': ['VIEW']},
				OBJECT_ENTRY_FOLDERS: {'Space Member': ['UPDATE']},
			})
		);

		_renderFolder();

		await screen.findByText('Space Member');

		await userEvent.click(screen.getByText('subfolders'));

		await waitFor(() =>
			expect(_getCheckbox('Space Member', 'UPDATE')).toBeChecked()
		);

		expect(_getCheckbox('Space Member', 'VIEW')).not.toBeChecked();

		await userEvent.click(screen.getByText('contents'));

		await waitFor(() =>
			expect(_getCheckbox('Space Member', 'VIEW')).toBeChecked()
		);

		expect(mockFetch).toHaveBeenCalledWith(
			expect.stringContaining(
				`classExternalReferenceCode eq '${FOLDER_EXTERNAL_REFERENCE_CODE}'`
			),
			expect.anything()
		);
		expect(_getDefaultPermissionsFetchCount()).toBe(1);
	});

	it('keeps changes in one defaults section out of the others', async () => {
		_mockFolderPermissions();

		mockFetch.mockResolvedValueOnce(
			_getDefaultPermissionsResponse({
				L_CONTENTS: {},
				OBJECT_ENTRY_FOLDERS: {},
			})
		);

		_renderFolder();

		await screen.findByText('Space Member');

		await userEvent.click(screen.getByText('subfolders'));

		await userEvent.click(await _findCheckbox('Space Member', 'VIEW'));

		await userEvent.click(screen.getByText('contents'));

		expect(await _findCheckbox('Space Member', 'VIEW')).not.toBeChecked();

		await userEvent.click(screen.getByText('subfolders'));

		expect(_getCheckbox('Space Member', 'VIEW')).toBeChecked();
	});

	it('shows empty defaults sections when the folder has no default permissions', async () => {
		_mockFolderPermissions();

		_renderFolder();

		await screen.findByText('Space Member');

		await userEvent.click(screen.getByText('subfolders'));

		expect(await _findCheckbox('Space Member', 'UPDATE')).not.toBeChecked();
		expect(_getCheckbox('Space Member', 'VIEW')).not.toBeChecked();
		expect(openToast).not.toHaveBeenCalled();
	});

	it('enables save only after a change', async () => {
		_mockFolderPermissions();

		_renderFolder();

		await screen.findByText('Space Member');

		expect(screen.getByRole('button', {name: 'save'})).toBeDisabled();
		expect(screen.queryByText('unsaved-changes')).not.toBeInTheDocument();

		await userEvent.click(_getCheckbox('Space Member', 'UPDATE'));

		expect(screen.getByRole('button', {name: 'save'})).toBeEnabled();
		expect(screen.getByText('unsaved-changes')).toBeInTheDocument();
	});

	it('disables save when a change is undone', async () => {
		_mockFolderPermissions();

		_renderFolder();

		await screen.findByText('Space Member');

		await userEvent.click(_getCheckbox('Space Member', 'UPDATE'));
		await userEvent.click(_getCheckbox('Space Member', 'UPDATE'));

		expect(screen.getByRole('button', {name: 'save'})).toBeDisabled();
		expect(screen.queryByText('unsaved-changes')).not.toBeInTheDocument();
	});

	it('saves the folder permissions and the changed defaults', async () => {
		_mockRequests({
			defaultPermissions: {
				L_CONTENTS: {},
				L_FILES: {User: ['VIEW']},
				OBJECT_ENTRY_FOLDERS: {},
			},
		});

		_renderFolder();

		await _toggleOwnAndContentsPermissions();

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		await waitFor(() =>
			expect(openToast).toHaveBeenCalledWith({
				message:
					'permissions-were-saved.-new-items-created-inside-will-use-the-updated-defaults',
				type: 'success',
			})
		);

		expect(_getRequests('PUT')).toEqual([
			{
				body: [
					{actionIds: ['VIEW', 'UPDATE'], roleName: 'Space Member'},
					{actionIds: ['VIEW'], roleName: 'User'},
				],
				url: '/o/headless-object/v1.0/object-entry-folders/1/permissions',
			},
		]);

		const patchRequests = _getRequests('PATCH');

		expect(patchRequests).toHaveLength(1);
		expect(patchRequests[0].url).toBe(
			`${DEFAULT_PERMISSIONS_URL}/by-external-reference-code/${DEFAULT_PERMISSIONS_EXTERNAL_REFERENCE_CODE}`
		);
		expect(JSON.parse(patchRequests[0].body.defaultPermissions)).toEqual({
			L_CONTENTS: {'Space Member': ['VIEW']},
			L_FILES: {User: ['VIEW']},
			OBJECT_ENTRY_FOLDERS: {},
		});

		expect(screen.getByRole('button', {name: 'save'})).toBeDisabled();
		expect(screen.queryByText('unsaved-changes')).not.toBeInTheDocument();
	});

	it('sends both saves without waiting for each other', async () => {
		let resolveSaveFolderPermissions: (
			response: unknown
		) => void = () => {};

		_mockRequests({
			saveFolderPermissions: () =>
				new Promise((resolve) => {
					resolveSaveFolderPermissions = resolve;
				}),
		});

		_renderFolder();

		await _toggleOwnAndContentsPermissions();

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		await waitFor(() => expect(_getRequests('POST')).toHaveLength(1));

		expect(_getRequests('PUT')).toHaveLength(1);

		resolveSaveFolderPermissions(OK_RESPONSE);

		await waitFor(() =>
			expect(screen.getByRole('button', {name: 'save'})).toBeDisabled()
		);
	});

	it('adds the default permissions when the folder has none', async () => {
		_mockRequests({});

		_renderFolder();

		await screen.findByText('Space Member');

		await userEvent.click(screen.getByText('contents'));

		await userEvent.click(await _findCheckbox('Space Member', 'VIEW'));

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		await waitFor(() => expect(_getRequests('POST')).toHaveLength(1));

		const [{body, url}] = _getRequests('POST');

		expect(url).toBe(DEFAULT_PERMISSIONS_URL);
		expect(body).toEqual({
			classExternalReferenceCode: FOLDER_EXTERNAL_REFERENCE_CODE,
			className: FOLDER_CLASS_NAME,
			defaultPermissions: JSON.stringify({
				L_CONTENTS: {'Space Member': ['VIEW']},
			}),
		});
		expect(_getRequests('PUT')).toHaveLength(0);
	});

	it('keeps the changes and names the save that failed', async () => {
		let saveFolderPermissionsResponse: object = {
			json: async () => ({title: 'Server error'}),
			ok: false,
			status: 500,
		};

		_mockRequests({
			defaultPermissions: {L_CONTENTS: {}},
			saveFolderPermissions: async () => saveFolderPermissionsResponse,
		});

		_renderFolder();

		await _toggleOwnAndContentsPermissions();

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		await waitFor(() =>
			expect(openToast).toHaveBeenCalledWith({
				message: 'the-folder-permissions-could-not-be-saved',
				type: 'danger',
			})
		);

		expect(openToast).toHaveBeenCalledTimes(1);
		expect(screen.getByRole('button', {name: 'save'})).toBeEnabled();
		expect(screen.getByText('unsaved-changes')).toBeInTheDocument();

		await userEvent.click(screen.getByText('this-folder'));

		expect(await _findCheckbox('Space Member', 'UPDATE')).toBeChecked();

		saveFolderPermissionsResponse = OK_RESPONSE;

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		await waitFor(() =>
			expect(screen.getByRole('button', {name: 'save'})).toBeDisabled()
		);

		expect(_getRequests('PUT')).toHaveLength(2);
		expect(_getRequests('PATCH')).toHaveLength(1);
	});

	it('returns to the previous view on cancel', async () => {
		_mockFolderPermissions();

		_renderFolder();

		await screen.findByText('Space Member');

		await userEvent.click(screen.getByRole('button', {name: 'cancel'}));

		expect(navigate).toHaveBeenCalledWith(BACK_URL);
	});

	it('links the back button to the previous view', async () => {
		_mockFolderPermissions();

		_renderFolder();

		await screen.findByText('Space Member');

		expect(screen.getByRole('button', {name: 'back'})).toHaveAttribute(
			'href',
			BACK_URL
		);
	});
});
