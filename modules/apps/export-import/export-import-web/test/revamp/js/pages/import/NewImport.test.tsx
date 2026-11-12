/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {
	act,
	fireEvent,
	render,
	screen,
	waitFor,
	within,
} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import fetch from 'jest-fetch-mock';
import React from 'react';

import {NewImport} from '../../../../../src/main/resources/META-INF/resources/revamp/js/pages/import/NewImport';
import {uploadImportFile} from '../../../../../src/main/resources/META-INF/resources/revamp/js/services/uploadImportFile';
import {ImportPreview} from '../../../../../src/main/resources/META-INF/resources/revamp/js/types/exportImportPreview';
import {SCOPES} from '../../../../../src/main/resources/META-INF/resources/revamp/js/types/scope';
import formatDate from '../../../../../src/main/resources/META-INF/resources/revamp/js/utils/formatDate';
import {mockImportPreview} from '../../mocks/mockImportPreview';
import {toMockPortletDataHandlers} from '../../mocks/mockPortletDataHandlerSections';
import {mockPortletDataHandlerSectionsForFilterTest} from '../../mocks/mockSectionsForFilterTest';

jest.mock(
	'../../../../../src/main/resources/META-INF/resources/revamp/js/services/uploadImportFile',
	() => ({
		uploadImportFile: jest.fn(() =>
			Promise.resolve({
				data: {
					importPreview: mockImportPreview,
					importUploadId: 'upload',
				},
				error: null,
			})
		),
	})
);

const renderComponent = ({
	commentsAndRatingsEnabled,
	siteSelectionEnabled,
	spaceSelectionEnabled,
}: {
	commentsAndRatingsEnabled?: boolean;
	siteSelectionEnabled?: boolean;
	spaceSelectionEnabled?: boolean;
} = {}) =>
	render(
		<NewImport
			backURL="/some/back/url"
			commentsAndRatingsEnabled={commentsAndRatingsEnabled}
			importProcessAPIURL="/o/export-import/v1.0/import-processes"
			importUploadAPIURL="/o/export-import/v1.0/import-uploads"
			scope={SCOPES.SITE}
			siteSelectionEnabled={siteSelectionEnabled}
			spaceSelectionEnabled={spaceSelectionEnabled}
		/>
	);

let user: ReturnType<typeof userEvent.setup>;

const uploadFile = async (fileName = 'site.lar') => {
	jest.useFakeTimers();

	const fakeUser = userEvent.setup({
		advanceTimers: jest.advanceTimersByTime,
	});

	const file = new File(['test'], fileName, {type: '.lar'});
	const fileInput = document.querySelector(
		'input[type="file"]'
	) as HTMLInputElement;

	await fakeUser.upload(fileInput, file);

	act(() => {
		jest.runAllTimers();
	});

	jest.useRealTimers();
};

const goToDataSelectionStep = async (
	options: {
		commentsAndRatingsEnabled?: boolean;
		siteSelectionEnabled?: boolean;
		spaceSelectionEnabled?: boolean;
	} = {}
) => {
	const result = renderComponent(options);

	await user.type(screen.getByLabelText(/^name/i), 'My import');

	await uploadFile('site.lar');

	await waitFor(() => {
		expect(screen.getByRole('button', {name: /continue/i})).toBeEnabled();
	});

	await user.click(screen.getByRole('button', {name: /continue/i}));

	return result;
};

const mockInterruptedUpload = () =>
	(uploadImportFile as jest.Mock).mockImplementationOnce(
		({onImportUploadId}: {onImportUploadId: (id: string) => void}) => {
			onImportUploadId('interrupted');

			return new Promise((resolve) =>
				setTimeout(() =>
					resolve({
						data: null,
						error: 'the-upload-was-interrupted-select-the-same-file-again-to-resume-it',
					})
				)
			);
		}
	);

const mockPreviewWith = (overrides: Partial<ImportPreview>) =>
	(uploadImportFile as jest.Mock).mockImplementationOnce(() =>
		Promise.resolve({
			data: {
				importPreview: {...mockImportPreview, ...overrides},
				importUploadId: 'upload',
			},
			error: null,
		})
	);

const clearSections = async () => {
	for (const name of ['Design', 'Site Builder', 'Content & Data']) {
		await user.click(screen.getByRole('checkbox', {name}));
	}
};

const pickGroup = async (label: string, title: string) => {
	await user.click(screen.getByRole('button', {name: label}));

	const row = await screen.findByText(title);

	await user.click(
		within(row.closest('tr') as HTMLElement).getByRole('checkbox')
	);
	await user.click(screen.getByRole('button', {name: 'select'}));
};

describe('NewImport', () => {
	beforeAll(() => {
		(Liferay.Language.get as jest.Mock).mockImplementation(
			(key: string) =>
				({
					'collapse-x': 'Collapse {0}',
					'expand-x': 'Expand {0}',
					'hide-all-x': 'Hide All {0}',
					'select-x': 'Select {0}',
					'selected-x': 'Selected {0}',
					'show-all-x': 'Show All {0}',
				})[key] ?? key
		);
	});

	afterAll(() => {
		(Liferay.Language.get as jest.Mock).mockImplementation(
			(key: string) => key
		);
	});

	beforeEach(() => {
		jest.clearAllMocks();

		user = userEvent.setup();
	});

	it('renders the FileSelectionStep with the Name field', async () => {
		const {container} = renderComponent();

		expect(screen.getByLabelText(/^name/i)).toBeInTheDocument();

		expect(screen.getByText('file-upload')).toBeInTheDocument();

		expect(
			screen.getByText('select-and-upload-your-prepared-file')
		).toBeInTheDocument();

		expect(
			screen.getByRole('button', {name: /drag-and-drop-to-upload/i})
		).toBeInTheDocument();

		await checkAccessibility({context: container});
	});

	it('shows a required error when the Name field is left empty on blur', async () => {
		renderComponent();

		const nameInput = screen.getByLabelText(/^name/i);

		await user.click(nameInput);
		nameInput.blur();

		await screen.findByText('this-field-is-required');
	});

	it('shows a client-side error when a non-lar file is selected', async () => {
		renderComponent();

		const dropzone = screen.getByRole('button', {
			name: /drag-and-drop-to-upload/i,
		});

		const file = new File(['test'], 'Document.jpg', {type: 'image/jpeg'});

		fireEvent.drop(dropzone, {
			dataTransfer: {
				files: [file],
				items: [
					{
						getAsFile: () => file,
						kind: 'file',
						type: 'image/jpeg',
					},
				],
				types: ['Files'],
			},
		});

		expect(await screen.findByRole('alert')).toHaveTextContent(
			'File type must be .lar'
		);
	});

	it('shows the import preview error and keeps Continue disabled when the lar is invalid', async () => {
		(uploadImportFile as jest.Mock).mockImplementationOnce(() =>
			Promise.resolve({
				data: null,
				error: 'Uploaded LAR file type Portlet does not match layout-prototype, layout-set, layout-set-prototype.',
			})
		);

		renderComponent();

		await uploadFile('folder.portlet.lar');

		expect(await screen.findByRole('alert')).toHaveTextContent(
			'Uploaded LAR file type Portlet does not match'
		);

		expect(screen.getByRole('button', {name: /continue/i})).toBeDisabled();
	});

	it('deletes the validated upload when the file is removed', async () => {
		fetch.mockResponseOnce('');

		renderComponent();

		await uploadFile('site.lar');

		await user.click(
			await screen.findByRole('button', {name: 'remove-file'})
		);

		await waitFor(() =>
			expect(fetch).toHaveBeenCalledWith(
				'/o/export-import/v1.0/import-uploads/upload',
				expect.objectContaining({method: 'DELETE'})
			)
		);
	});

	it('deletes the validated upload when the wizard is cancelled', async () => {
		fetch.mockResponseOnce('');

		renderComponent();

		await uploadFile('site.lar');

		await user.click(await screen.findByRole('link', {name: 'cancel'}));

		await waitFor(() =>
			expect(fetch).toHaveBeenCalledWith(
				'/o/export-import/v1.0/import-uploads/upload',
				expect.objectContaining({keepalive: true, method: 'DELETE'})
			)
		);
	});

	it('resumes the interrupted upload when the same file is selected again', async () => {
		mockInterruptedUpload();

		renderComponent();

		const file = new File(['test'], 'site.lar', {type: '.lar'});

		await user.upload(
			document.querySelector('input[type="file"]') as HTMLInputElement,
			file
		);

		expect(await screen.findByRole('alert')).toHaveTextContent(
			'the-upload-was-interrupted-select-the-same-file-again-to-resume-it'
		);

		await user.upload(
			document.querySelector('input[type="file"]') as HTMLInputElement,
			file
		);

		await waitFor(() =>
			expect(uploadImportFile).toHaveBeenLastCalledWith(
				expect.objectContaining({importUploadId: 'interrupted'})
			)
		);
	});

	it('starts a new upload when another file with the same name and size is selected', async () => {
		mockInterruptedUpload();

		renderComponent();

		const input = document.querySelector(
			'input[type="file"]'
		) as HTMLInputElement;

		await user.upload(
			input,
			new File(['test'], 'site.lar', {lastModified: 1, type: '.lar'})
		);

		expect(await screen.findByRole('alert')).toHaveTextContent(
			'the-upload-was-interrupted-select-the-same-file-again-to-resume-it'
		);

		await user.upload(
			input,
			new File(['test'], 'site.lar', {lastModified: 2, type: '.lar'})
		);

		await waitFor(() =>
			expect(uploadImportFile).toHaveBeenLastCalledWith(
				expect.objectContaining({importUploadId: undefined})
			)
		);
	});

	it('auto-fills the Name field with the uploaded file name when Name is empty', async () => {
		renderComponent();

		const nameInput = screen.getByLabelText(/^name/i) as HTMLInputElement;

		expect(nameInput).toHaveValue('');

		await uploadFile('site.lar');

		await waitFor(() => {
			expect(nameInput).toHaveValue('site');
		});
	});

	it('preserves the user-provided Name when a file is uploaded', async () => {
		renderComponent();

		const nameInput = screen.getByLabelText(/^name/i) as HTMLInputElement;

		await user.type(nameInput, 'My custom import');

		await uploadFile('site.lar');

		await waitFor(() => {
			expect(nameInput).toHaveValue('My custom import');
		});
	});

	it('re-fills the Name field with the new file name when Name has been cleared', async () => {
		renderComponent();

		const nameInput = screen.getByLabelText(/^name/i) as HTMLInputElement;

		await uploadFile('first.lar');

		await waitFor(() => {
			expect(nameInput).toHaveValue('first');
		});

		await user.clear(nameInput);

		await user.click(
			await screen.findByRole('button', {name: /remove-file/i})
		);

		await uploadFile('second.lar');

		await waitFor(() => {
			expect(nameInput).toHaveValue('second');
		});
	});

	it('does not re-fill the Name after the user manually clears it while the same file is still selected', async () => {
		renderComponent();

		const nameInput = screen.getByLabelText(/^name/i) as HTMLInputElement;

		await uploadFile('site.lar');

		await waitFor(() => {
			expect(nameInput).toHaveValue('site');
		});

		await user.clear(nameInput);

		expect(nameInput).toHaveValue('');
	});

	it('does not auto-fill the Name when the user clears a name they typed before uploading the file', async () => {
		renderComponent();

		const nameInput = screen.getByLabelText(/^name/i) as HTMLInputElement;

		await user.type(nameInput, 'My custom import');

		await uploadFile('site.lar');

		await waitFor(() => {
			expect(nameInput).toHaveValue('My custom import');
		});

		await user.clear(nameInput);

		expect(nameInput).toHaveValue('');
	});

	it('checks every section by default', async () => {
		await goToDataSelectionStep();

		expect(screen.getByRole('checkbox', {name: 'Design'})).toBeChecked();
		expect(
			screen.getByRole('checkbox', {name: 'Site Builder'})
		).toBeChecked();
		expect(
			screen.getByRole('checkbox', {name: 'Content & Data'})
		).toBeChecked();
	});

	it('shows the file summary and the lar contents on the Data Selection step after uploading a file and clicking Continue', async () => {
		mockPreviewWith({deletionCount: 0});

		const {container} = await goToDataSelectionStep();

		expect(screen.getByText('file-summary')).toBeInTheDocument();
		expect(screen.getAllByText('site.lar').length).toBeGreaterThan(0);
		expect(screen.getByText('Test User')).toBeInTheDocument();
		expect(
			screen.getByText(formatDate('2000-07-27T00:00:00Z'))
		).toBeInTheDocument();
		expect(screen.getByText('4 KB')).toBeInTheDocument();

		expect(screen.getByText('Design')).toBeInTheDocument();

		await user.click(screen.getByRole('button', {name: 'Expand Design'}));

		expect(
			screen.getByRole('checkbox', {name: 'Theme Settings'})
		).toBeChecked();
		expect(screen.getByRole('checkbox', {name: 'Logo'})).toBeChecked();
		expect(screen.getByRole('checkbox', {name: 'Fragments'})).toBeChecked();

		expect(
			screen.getByLabelText(/^import-permissions/)
		).toBeInTheDocument();
		expect(
			screen.queryByLabelText(/^replicate-selected-deletions/)
		).not.toBeInTheDocument();

		await checkAccessibility({context: container});
	});

	it('disables Import and goes to the processes list once the import has started', async () => {
		fetch.mockResponseOnce(JSON.stringify({id: 1}));

		await goToDataSelectionStep();

		await user.click(screen.getByRole('button', {name: /continue/i}));

		const importButton = screen.getByRole('button', {name: /^import$/i});

		await waitFor(() => expect(importButton).toBeEnabled());

		await user.click(importButton);

		await waitFor(() =>
			expect(Liferay.Util.navigate).toHaveBeenCalledWith('/some/back/url')
		);

		expect(Liferay.Util.openToast).toHaveBeenCalledWith({
			message: 'the-process-has-started',
			type: 'success',
		});
		expect(screen.getByRole('button', {name: /^import$/i})).toBeDisabled();
	});

	it('sends the import upload ID with the import request', async () => {
		fetch.mockResponseOnce(JSON.stringify({id: 1}));

		await goToDataSelectionStep();

		await user.click(screen.getByRole('button', {name: /continue/i}));

		const importButton = screen.getByRole('button', {name: /^import$/i});

		await waitFor(() => expect(importButton).toBeEnabled());

		await user.click(importButton);

		await waitFor(() =>
			expect(Liferay.Util.navigate).toHaveBeenCalledWith('/some/back/url')
		);

		expect(String(fetch.mock.calls[0][0])).toBe(
			'/o/export-import/v1.0/import-processes'
		);
		expect(
			JSON.parse(String(fetch.mock.calls[0][1]?.body)).importUploadId
		).toBe('upload');
	});

	it('shows the error and stays in the wizard when the import request fails', async () => {
		fetch.mockResponseOnce(
			JSON.stringify({title: 'The import could not start.'}),
			{status: 400}
		);

		await goToDataSelectionStep();

		await user.click(screen.getByRole('button', {name: /continue/i}));

		const importButton = screen.getByRole('button', {name: /^import$/i});

		await waitFor(() => expect(importButton).toBeEnabled());

		await user.click(importButton);

		await waitFor(() =>
			expect(Liferay.Util.openToast).toHaveBeenCalledWith({
				message: 'The import could not start.',
				type: 'danger',
			})
		);

		expect(Liferay.Util.navigate).not.toHaveBeenCalled();
	});

	it('shows the section as indeterminate and summarizes the selected handlers when the selection is partial', async () => {
		await goToDataSelectionStep();

		await user.click(screen.getByRole('button', {name: 'Expand Design'}));

		await user.click(screen.getByRole('checkbox', {name: 'Fragments'}));

		expect(
			screen.getByRole('checkbox', {name: 'Design'})
		).toBePartiallyChecked();

		expect(
			screen.getByText('Selected Theme Settings, Logo')
		).toBeInTheDocument();
	});

	it('lists the available handlers with a Select prefix when nothing is selected', async () => {
		await goToDataSelectionStep();

		await user.click(screen.getByRole('checkbox', {name: 'Design'}));

		expect(
			screen.getByText('Select Theme Settings, Logo, Fragments')
		).toBeInTheDocument();
	});

	it('reveals and hides the nested handler controls through the Show all and Hide all toggle', async () => {
		await goToDataSelectionStep();

		await user.click(
			screen.getByRole('button', {name: 'Expand Content & Data'})
		);

		expect(
			screen.queryByRole('checkbox', {name: 'Version History'})
		).not.toBeInTheDocument();

		await user.click(
			screen.getByRole('button', {name: 'Show All Web Content'})
		);

		expect(
			screen.getByRole('checkbox', {name: 'Version History'})
		).toBeInTheDocument();

		await user.click(
			screen.getByRole('button', {name: 'Hide All Web Content'})
		);

		expect(
			screen.queryByRole('checkbox', {name: 'Version History'})
		).not.toBeInTheDocument();
	});

	it('filters deletions-only sections based on the deletions toggle', async () => {
		mockPreviewWith({
			portletDataHandlers: toMockPortletDataHandlers(
				mockPortletDataHandlerSectionsForFilterTest
			),
		});

		await goToDataSelectionStep();

		expect(screen.getByText('Additions Only')).toBeInTheDocument();
		expect(screen.queryByText('Deletions Only')).not.toBeInTheDocument();
		expect(screen.getByText('Both')).toBeInTheDocument();
		expect(screen.getByText('No Counts')).toBeInTheDocument();

		await user.click(
			screen.getByLabelText(/^replicate-selected-deletions/)
		);

		expect(screen.getByText('Deletions Only')).toBeInTheDocument();
	});

	it('keeps the entity types deselected when going back after selecting only sites', async () => {
		mockPreviewWith({
			sites: [
				{
					descriptiveName: 'Support',
					existsInInstance: true,
					externalReferenceCode: 'erc-support',
					path: 'Global / Support',
				},
			],
		});

		await goToDataSelectionStep({siteSelectionEnabled: true});

		await clearSections();

		await pickGroup('select-sites', 'Support');

		await waitFor(() => {
			expect(
				screen.getByRole('button', {name: /continue/i})
			).toBeEnabled();
		});

		await user.click(screen.getByRole('button', {name: /continue/i}));

		await user.click(await screen.findByRole('button', {name: 'previous'}));

		expect(
			await screen.findByRole('checkbox', {name: 'Design'})
		).not.toBeChecked();
		expect(
			screen.getByRole('checkbox', {name: 'Site Builder'})
		).not.toBeChecked();
		expect(
			screen.getByRole('checkbox', {name: 'Content & Data'})
		).not.toBeChecked();
	});

	it('hides the spaces section when the file has no spaces', async () => {
		await goToDataSelectionStep({spaceSelectionEnabled: true});

		await screen.findByRole('checkbox', {name: 'Design'});

		expect(
			screen.queryByRole('button', {name: 'select-spaces'})
		).not.toBeInTheDocument();
	});

	it('offers only the spaces among the asset libraries of the file', async () => {
		mockPreviewWith({
			assetLibraries: [
				{
					descriptiveName: 'Book',
					existsInInstance: false,
					externalReferenceCode: 'erc-book',
					type: 'Space',
				},
				{
					descriptiveName: 'Pictures',
					existsInInstance: true,
					externalReferenceCode: 'erc-pictures',
					type: 'AssetLibrary',
				},
			],
		});

		await goToDataSelectionStep({spaceSelectionEnabled: true});

		expect(
			await screen.findByText(
				'import-complete-spaces-from-your-file,-including-all-their-content-and-permissions'
			)
		).toBeInTheDocument();

		await user.click(screen.getByRole('button', {name: 'select-spaces'}));

		expect(await screen.findByText('Book')).toBeInTheDocument();
		expect(screen.queryByText('Pictures')).not.toBeInTheDocument();
	});

	it('imports only the spaces selected in the spaces section', async () => {
		mockPreviewWith({
			assetLibraries: [
				{
					descriptiveName: 'Book',
					existsInInstance: false,
					externalReferenceCode: 'erc-book',
					type: 'Space',
				},
			],
		});

		fetch.mockResponse(JSON.stringify({id: 1}));

		await goToDataSelectionStep({
			siteSelectionEnabled: true,
			spaceSelectionEnabled: true,
		});

		await clearSections();

		await pickGroup('select-spaces', 'Book');

		await waitFor(() => {
			expect(
				screen.getByRole('button', {name: /continue/i})
			).toBeEnabled();
		});

		await user.click(screen.getByRole('button', {name: /continue/i}));

		await user.click(await screen.findByRole('button', {name: /^import$/}));

		await waitFor(() =>
			expect(
				fetch.mock.calls.find(([url]) =>
					String(url).includes('import-processes')
				)
			).toBeDefined()
		);

		const [, init] = fetch.mock.calls.find(([url]) =>
			String(url).includes('import-processes')
		)!;

		expect(JSON.parse(String(init?.body))).toMatchObject({
			assetLibraries: [{externalReferenceCode: 'erc-book'}],
			importUploadId: 'upload',
			portletDataHandlers: [],
			sites: [],
		});
	});

	it('renders the Comments and Ratings block inside the Site Content section when commentsAndRatingsEnabled is true', async () => {
		await goToDataSelectionStep({commentsAndRatingsEnabled: true});

		expect(
			await screen.findByText('comments-and-ratings')
		).toBeInTheDocument();
		expect(screen.getByLabelText('comments')).toBeInTheDocument();
		expect(screen.getByLabelText('ratings')).toBeInTheDocument();
	});
});
