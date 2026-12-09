/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {openToast} from 'frontend-js-components-web';
import React from 'react';

import ApiHelper from '../../../../../src/main/resources/META-INF/resources/js/common/services/ApiHelper';
import CMSDefaultValueService from '../../../../../src/main/resources/META-INF/resources/js/common/services/CMSDefaultValueService';
import FolderService from '../../../../../src/main/resources/META-INF/resources/js/common/services/FolderService';
import EditFolderDefaultValues from '../../../../../src/main/resources/META-INF/resources/js/main_view/folders/default_values/EditFolderDefaultValues';
import {mockNavigate} from '../../../__mocks__/frontend-js-web';

jest.mock('frontend-js-components-web', () => ({
	...((jest.requireActual('frontend-js-components-web') ?? {}) as any),
	openToast: jest.fn(),
}));

const mockFolder = {
	description: 'Folder description',
	id: 123,
	label_i18n: {
		en_US: 'My Folder',
		es_ES: 'Mi carpeta',
	},
	scopeKey: 'Default',
	title: 'My Folder',
};

describe('EditFolderDefaultValues', () => {
	let addOrUpdateObjectEntrySpy: jest.SpyInstance;
	let getFolderSpy: jest.SpyInstance;
	let postSpy: jest.SpyInstance;
	let updateFolderSpy: jest.SpyInstance;

	beforeEach(() => {
		addOrUpdateObjectEntrySpy = jest
			.spyOn(CMSDefaultValueService, 'addOrUpdateObjectEntry')
			.mockResolvedValue({data: {} as any, error: null});

		getFolderSpy = jest
			.spyOn(FolderService, 'getFolder')
			.mockResolvedValue(mockFolder);

		postSpy = jest
			.spyOn(ApiHelper, 'post')
			.mockResolvedValue({data: {} as any, error: null});

		updateFolderSpy = jest
			.spyOn(FolderService, 'updateFolder')
			.mockResolvedValue({data: mockFolder, error: null});

		mockNavigate.mockClear();
		(openToast as jest.Mock).mockClear();
	});

	afterEach(() => {
		addOrUpdateObjectEntrySpy.mockRestore();
		getFolderSpy.mockRestore();
		postSpy.mockRestore();
		updateFolderSpy.mockRestore();
	});

	const openApplyModal = async () => {
		await userEvent.click(
			screen.getByRole('button', {name: 'more-options'})
		);
		await userEvent.click(
			await screen.findByRole('menuitem', {
				name: 'save-and-apply-to-items',
			})
		);
	};

	const renderComponent = async (
		skipFirstRender = false,
		navigation = '',
		entriesCount = 5
	) => {
		const renderResult = render(
			<EditFolderDefaultValues
				backURL="/back"
				defaultValues={{
					availableFields: [],
					entriesCount,
					externalReferenceCode: 'defaultValuesERC',
					folderExternalReferenceCode: 'folderERC',
					groupId: 20121,
					inheritedItems: [],
					items: [
						{
							name: 'title',
							type: 'Text',
							value: {en_US: 'Title'},
						},
					],
					subfoldersCount: 2,
				}}
				folderId={String(mockFolder.id)}
				navigation={navigation}
			/>
		);

		if (!skipFirstRender) {
			await waitFor(() =>
				expect(
					screen.getByRole('heading', {name: 'edit-x'})
				).toBeInTheDocument()
			);
		}

		return renderResult;
	};

	it('renders the loading state and then the form with fetched data', async () => {
		await renderComponent(true);

		expect(screen.getByRole('heading', {name: ''})).toBeInTheDocument();
		expect(
			screen
				.getByRole('heading', {name: ''})
				.querySelector('.loading-animation')
		).toBeInTheDocument();

		await waitFor(() => {
			expect(getFolderSpy).toHaveBeenCalledWith(String(mockFolder.id));
		});

		expect(
			await screen.findByRole('heading', {name: 'edit-x'})
		).toBeInTheDocument();

		const nameInput = await screen.findByLabelText(/name/i);
		expect(nameInput).toHaveValue(mockFolder.title);

		expect(screen.getByLabelText('description')).toHaveValue(
			mockFolder.description
		);

		const combobox = screen.getByRole('textbox', {name: /space/i});
		await waitFor(() => {
			expect(combobox).toHaveValue(mockFolder.scopeKey);
		});
		expect(combobox).toHaveAttribute('aria-readonly', 'true');
	});

	it('shows the subfolders and entries inside the folder', async () => {
		await renderComponent();

		const summary = screen
			.getByText('inside-this-folder')
			.closest('section') as HTMLElement;

		expect(
			within(summary).getByText('subfolders').nextElementSibling
		).toHaveTextContent('2');
		expect(
			within(summary).getByText('entries').nextElementSibling
		).toHaveTextContent('5');
	});

	it('lists the unsaved changes', async () => {
		await renderComponent();

		expect(screen.getByText('unsaved-changes')).toBeInTheDocument();
		expect(screen.getByText('nothing-changed-yet')).toBeInTheDocument();

		const nameInput = await screen.findByLabelText(/name/i);

		await userEvent.type(nameInput, ' 2');

		expect(screen.getByText('x-colon-value-changed')).toBeInTheDocument();
		expect(
			screen.queryByText('nothing-changed-yet')
		).not.toBeInTheDocument();

		await userEvent.clear(nameInput);
		await userEvent.type(nameInput, mockFolder.title);

		expect(screen.getByText('nothing-changed-yet')).toBeInTheDocument();
	});

	it('keeps the general values when switching navigation', async () => {
		await renderComponent();

		const nameInput = await screen.findByLabelText(/name/i);

		await userEvent.type(nameInput, ' 2');

		await userEvent.click(
			within(screen.getByTestId('cms-vertical-nav')).getByText(
				'default-values'
			)
		);

		expect(screen.queryByLabelText(/name/i)).not.toBeInTheDocument();
		expect(
			screen.getByRole('heading', {name: 'default-values'})
		).toBeInTheDocument();

		await userEvent.click(
			within(screen.getByTestId('cms-vertical-nav')).getByText('general')
		);

		expect(await screen.findByLabelText(/name/i)).toHaveValue(
			`${mockFolder.title} 2`
		);
	});

	it('opens the navigation given in the props', async () => {
		await renderComponent(false, 'default-values');

		expect(
			screen.getByRole('heading', {name: 'default-values'})
		).toBeInTheDocument();
		expect(screen.queryByLabelText(/name/i)).not.toBeInTheDocument();
	});

	it('hides the default values navigation without default values', async () => {
		render(
			<EditFolderDefaultValues
				backURL="/back"
				defaultValues={null}
				folderId={String(mockFolder.id)}
				navigation="default-values"
			/>
		);

		expect(
			await screen.findByRole('heading', {name: 'edit-x'})
		).toBeInTheDocument();
		expect(screen.getByLabelText(/name/i)).toHaveValue(mockFolder.title);
		expect(
			within(screen.getByTestId('cms-vertical-nav')).queryByText(
				'default-values'
			)
		).not.toBeInTheDocument();
	});

	it('opens the general navigation when the name is missing on save', async () => {
		await renderComponent();

		await userEvent.clear(await screen.findByLabelText(/name/i));

		await userEvent.click(
			within(screen.getByTestId('cms-vertical-nav')).getByText(
				'default-values'
			)
		);

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		expect(
			await screen.findByText('this-field-is-required')
		).toBeInTheDocument();
		expect(updateFolderSpy).not.toHaveBeenCalled();
	});

	it('navigates back when the back button is clicked', async () => {
		await renderComponent();

		await userEvent.click(screen.getByRole('button', {name: 'back'}));

		expect(mockNavigate).toHaveBeenCalledWith('/back');
	});

	it('submits the form with updated values and shows a success message', async () => {
		await renderComponent();

		await waitFor(() =>
			expect(
				screen.getByRole('heading', {name: 'edit-x'})
			).toBeInTheDocument()
		);

		const nameInput = await screen.findByLabelText(/name/i);
		const descriptionInput = screen.getByLabelText('description');

		await userEvent.clear(nameInput);
		await userEvent.type(nameInput, 'Updated Folder Name');

		await userEvent.clear(descriptionInput);
		await userEvent.type(descriptionInput, 'Updated Description');

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		await waitFor(() => {
			expect(updateFolderSpy).toHaveBeenCalledWith({
				description: 'Updated Description',
				id: 123,
				label: 'Updated Folder Name',
				label_i18n: {
					en_US: 'Updated Folder Name',
					es_ES: 'Mi carpeta',
				},
				title: 'Updated Folder Name',
			});
		});

		expect(addOrUpdateObjectEntrySpy).not.toHaveBeenCalled();
		expect(mockNavigate).toHaveBeenCalledWith('/back');
		expect(openToast).toHaveBeenCalledWith(
			expect.objectContaining({
				message: 'x-was-updated-successfully',
				type: 'success',
			})
		);
	});

	it('keeps the title in the default language when the user language is not the default one', async () => {
		const getLanguageIdSpy = jest
			.spyOn(Liferay.ThemeDisplay, 'getLanguageId')
			.mockReturnValue('es_ES');

		try {
			await renderComponent();

			await userEvent.click(screen.getByRole('button', {name: 'save'}));

			await waitFor(() => {
				expect(updateFolderSpy).toHaveBeenCalledWith({
					description: mockFolder.description,
					id: 123,
					label: 'Mi carpeta',
					label_i18n: mockFolder.label_i18n,
					title: 'My Folder',
				});
			});
		}
		finally {
			getLanguageIdSpy.mockRestore();
		}
	});

	it('saves the changed default values after the folder', async () => {
		await renderComponent(false, 'default-values');

		await userEvent.type(screen.getByLabelText('title'), '!');

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		await waitFor(() => {
			expect(addOrUpdateObjectEntrySpy).toHaveBeenCalledWith({
				classExternalReferenceCode: 'folderERC',
				className: 'com.liferay.object.model.ObjectEntryFolder',
				defaultValues: [
					{name: 'title', type: 'Text', value: {en_US: 'Title!'}},
				],
				externalReferenceCode: 'defaultValuesERC',
				groupId: 20121,
			});
		});

		expect(updateFolderSpy).toHaveBeenCalled();
		expect(mockNavigate).toHaveBeenCalledWith('/back');
	});

	it('stays on the page when the default values cannot be saved', async () => {
		addOrUpdateObjectEntrySpy.mockResolvedValue({
			data: null,
			error: 'Save failed!',
		});

		await renderComponent(false, 'default-values');

		await userEvent.type(screen.getByLabelText('title'), '!');

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		await waitFor(() => {
			expect(openToast).toHaveBeenCalledWith({
				message: 'Save failed!',
				type: 'danger',
			});
		});

		expect(mockNavigate).not.toHaveBeenCalled();
	});

	it('applies the default values to the items after saving', async () => {
		await renderComponent(false, 'default-values');

		await userEvent.type(screen.getByLabelText('title'), '!');

		await openApplyModal();
		await userEvent.click(
			await screen.findByLabelText(
				'all-values,-including-overridden-ones'
			)
		);
		await userEvent.click(
			screen.getByRole('button', {name: 'apply-to-x-items'})
		);

		await waitFor(() => {
			expect(postSpy).toHaveBeenCalledWith('/o/bulk/v1.0/bulk-action', {
				bulkActionItems: [
					{
						classExternalReferenceCode: 'folderERC',
						className: 'com.liferay.object.model.ObjectEntryFolder',
						classPK: 123,
						name: mockFolder.title,
					},
				],
				overrideAll: true,
				previousDefaultValues: JSON.stringify([
					{name: 'title', type: 'Text', value: {en_US: 'Title'}},
				]),
				type: 'ApplyDefaultValuesObjectBulkSelectionAction',
			});
		});

		expect(addOrUpdateObjectEntrySpy).toHaveBeenCalled();
		expect(mockNavigate).toHaveBeenCalledWith('/back');
		expect(openToast).toHaveBeenCalledWith({
			message:
				'the-default-values-are-being-applied-to-the-items-inside-x',
			type: 'info',
		});
	});

	it('disables applying the default values without entries to apply them to', async () => {
		await renderComponent(false, '', 0);

		await userEvent.click(
			screen.getByRole('button', {name: 'more-options'})
		);

		expect(
			await screen.findByRole('menuitem', {
				name: 'save-and-apply-to-items',
			})
		).toBeDisabled();
	});

	it('stays on the page when the default values cannot be applied', async () => {
		postSpy.mockResolvedValue({data: null, error: 'Apply failed!'});

		await renderComponent();

		await openApplyModal();
		await userEvent.click(
			await screen.findByRole('button', {name: 'apply-to-x-items'})
		);

		await waitFor(() => {
			expect(openToast).toHaveBeenCalledWith({
				message: 'Apply failed!',
				type: 'danger',
			});
		});

		expect(mockNavigate).not.toHaveBeenCalled();
	});

	it('shows an error message if the update fails', async () => {
		updateFolderSpy.mockResolvedValue({error: 'Update failed!'});

		await renderComponent();

		await waitFor(() =>
			expect(
				screen.getByRole('heading', {name: 'edit-x'})
			).toBeInTheDocument()
		);

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		await waitFor(() => {
			expect(updateFolderSpy).toHaveBeenCalled();
		});

		expect(mockNavigate).not.toHaveBeenCalled();
		expect(openToast).toHaveBeenCalledWith({
			message: 'Update failed!',
			type: 'danger',
		});
	});

	it('shows a validation error if the name is empty', async () => {
		await renderComponent();

		await waitFor(() =>
			expect(
				screen.getByRole('heading', {name: 'edit-x'})
			).toBeInTheDocument()
		);

		const nameInput = await screen.findByLabelText(/name/i);

		await userEvent.clear(nameInput);

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		expect(
			await screen.findByText('this-field-is-required')
		).toBeInTheDocument();
		expect(updateFolderSpy).not.toHaveBeenCalled();
		expect(mockNavigate).not.toHaveBeenCalled();
	});
});
