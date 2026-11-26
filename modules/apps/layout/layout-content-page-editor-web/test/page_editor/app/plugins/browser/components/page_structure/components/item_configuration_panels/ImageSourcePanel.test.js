/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import {EDITABLE_FRAGMENT_ENTRY_PROCESSOR} from '../../../../../../../../../src/main/resources/META-INF/resources/page_editor/app/config/constants/editableFragmentEntryProcessor';
import {EDITABLE_TYPES} from '../../../../../../../../../src/main/resources/META-INF/resources/page_editor/app/config/constants/editableTypes';
import {VIEWPORT_SIZES} from '../../../../../../../../../src/main/resources/META-INF/resources/page_editor/app/config/constants/viewportSizes';
import {StoreAPIContextProvider} from '../../../../../../../../../src/main/resources/META-INF/resources/page_editor/app/contexts/StoreContext';
import updateEditableValues from '../../../../../../../../../src/main/resources/META-INF/resources/page_editor/app/thunks/updateEditableValues';
import ImageSourcePanel from '../../../../../../../../../src/main/resources/META-INF/resources/page_editor/plugins/browser/components/page_structure/components/item_configuration_panels/ImageSourcePanel';

jest.mock(
	'../../../../../../../../../src/main/resources/META-INF/resources/page_editor/app/config/index',
	() => ({
		config: {
			availableLanguages: {
				en_US: {
					default: false,
					displayName: 'English (United States)',
					languageIcon: 'en-us',
					languageId: 'en_US',
					w3cLanguageId: 'en-US',
				},
			},
			defaultLanguageId: 'en_US',
			getAvailableImageConfigurationsURL:
				'getAvailableImageConfigurationsURL',
			getImageDescriptionFieldsURL: 'getImageDescriptionFieldsURL',
			getInfoItemFieldValueURL: 'getInfoItemFieldValueURL',
			selectedMappingTypes: {
				subtype: {id: '2', label: 'Basic Web Content'},
				type: {id: '1', label: 'Web Content Article'},
			},
		},
	})
);

jest.mock(
	'../../../../../../../../../src/main/resources/META-INF/resources/page_editor/app/thunks/updateEditableValues',
	() => jest.fn()
);

const frontendJsWebMock = jest.requireMock('frontend-js-web');

function getEditableConfig() {
	const [[{editableValues}]] = updateEditableValues.mock.calls.slice(-1);

	return editableValues[EDITABLE_FRAGMENT_ENTRY_PROCESSOR]['editable-id-0']
		.config;
}

function renderImageSourcePanel(
	editableValue,
	selectedViewportSize = VIEWPORT_SIZES.tablet
) {
	const state = {
		fragmentEntryLinks: {
			0: {
				editableValues: {
					[EDITABLE_FRAGMENT_ENTRY_PROCESSOR]: {
						'editable-id-0': editableValue,
					},
				},
			},
		},
		languageId: 'en_US',
		mappingFields: {},
		selectedViewportSize,
	};

	return render(
		<StoreAPIContextProvider dispatch={() => {}} getState={() => state}>
			<ImageSourcePanel
				item={{
					editableId: 'editable-id-0',
					editableValueNamespace: EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
					fragmentEntryLinkId: '0',
					itemId: '',
					type: EDITABLE_TYPES.image,
				}}
			/>
		</StoreAPIContextProvider>
	);
}

describe('ImageSourcePanel', () => {
	beforeEach(() => {
		frontendJsWebMock.fetch.mockImplementation((url) =>
			Promise.resolve({
				clone() {
					return this;
				},
				json: () =>
					Promise.resolve(
						url === 'getImageDescriptionFieldsURL'
							? [
									{
										fields: [
											{
												key: 'FileEntry_title',
												label: 'title',
												type: 'text',
											},
											{
												default: true,
												key: 'FileEntry_description',
												label: 'description',
												type: 'text',
											},
										],
										label: 'basic-information',
										name: 'basic-information',
									},
								]
							: url === 'getInfoItemFieldValueURL'
								? {
										fieldValue: {
											fileEntryId: '1234',
											url: 'http://localhost/image.png',
										},
									}
								: [
										{
											label: 'Auto',
											size: 300,
											value: 'auto',
											width: 2560,
										},
										{
											label: 'Thumbnail-300x300',
											size: 20,
											value: 'Thumbnail-300x300',
											width: 300,
										},
									]
					),
				status: 200,
			})
		);
	});

	afterEach(() => {
		frontendJsWebMock.fetch.mockReset();
		updateEditableValues.mockReset();
	});

	it('selects the image description field of a direct image', async () => {
		renderImageSourcePanel(
			{
				config: {},
				en_US: {
					fileEntryId: '1234',
					url: 'http://localhost/image.png',
				},
			},
			VIEWPORT_SIZES.desktop
		);

		await userEvent.selectOptions(
			await screen.findByRole('combobox', {name: /image-description/}),
			'field'
		);

		expect(getEditableConfig().altFieldId).toBe('FileEntry_description');
	});

	it('removes the manual image description when a field is selected', async () => {
		renderImageSourcePanel(
			{
				config: {
					alt: {
						en_US: 'Manual description',
						es_ES: 'Descripción manual',
					},
				},
				en_US: {
					fileEntryId: '1234',
					url: 'http://localhost/image.png',
				},
			},
			VIEWPORT_SIZES.desktop
		);

		await userEvent.selectOptions(
			await screen.findByRole('combobox', {name: /image-description/}),
			'field'
		);

		expect(getEditableConfig()).toEqual({
			alt: {},
			altFieldId: 'FileEntry_description',
		});
	});

	it('removes the image description field when the source changes', async () => {
		renderImageSourcePanel(
			{
				config: {altFieldId: 'FileEntry_title'},
				en_US: {
					fileEntryId: '1234',
					url: 'http://localhost/image.png',
				},
			},
			VIEWPORT_SIZES.desktop
		);

		await userEvent.selectOptions(
			screen.getByLabelText('source-selection'),
			'mapping'
		);

		expect(getEditableConfig()).not.toHaveProperty('altFieldId');
	});

	it('shows the manual description only when no field is selected', async () => {
		renderImageSourcePanel(
			{
				config: {},
				en_US: {
					fileEntryId: '1234',
					url: 'http://localhost/image.png',
				},
			},
			VIEWPORT_SIZES.desktop
		);

		expect(
			await screen.findByRole('textbox', {name: /image-description/})
		).toBeInTheDocument();
	});

	it('keeps the image description field when the image has it', async () => {
		renderImageSourcePanel(
			{
				config: {altFieldId: 'FileEntry_title'},
				en_US: {
					fileEntryId: '1234',
					url: 'http://localhost/image.png',
				},
			},
			VIEWPORT_SIZES.desktop
		);

		expect(
			await screen.findByRole('combobox', {name: 'field'})
		).toHaveValue('FileEntry_title');
		expect(
			screen.queryByRole('textbox', {name: /image-description/})
		).not.toBeInTheDocument();
		expect(updateEditableValues).not.toHaveBeenCalled();
	});

	it('shows only the image description fields of a mapped image', async () => {
		renderImageSourcePanel(
			{
				classNameId: '1',
				classPK: '2',
				config: {},
				defaultValue: 'data:image/png;base64,AAAA',
				fieldId: 'fileURL',
			},
			VIEWPORT_SIZES.desktop
		);

		const select = await screen.findByRole('combobox', {
			name: 'image-description',
		});

		expect(
			Array.from(select.options).map((option) => option.value)
		).toEqual(['', 'FileEntry_title', 'FileEntry_description']);
	});

	it('shows the image description fields of an image mapped to the structure', async () => {
		renderImageSourcePanel(
			{
				config: {},
				defaultValue: 'data:image/png;base64,AAAA',
				mappedField: 'DDMStructure_image',
			},
			VIEWPORT_SIZES.desktop
		);

		const select = await screen.findByRole('combobox', {
			name: 'image-description',
		});

		expect(
			Array.from(select.options).map((option) => option.value)
		).toEqual(['', 'FileEntry_title', 'FileEntry_description']);
		expect(
			screen.getByText(
				'images-whose-document-type-does-not-have-the-selected-field-are-displayed-without-alt-text'
			)
		).toBeInTheDocument();
	});

	it('shows the image sizes of a mapped image with a default value', async () => {
		renderImageSourcePanel({
			classNameId: '1',
			classPK: '2',
			config: {},
			defaultValue: 'data:image/png;base64,AAAA',
			fieldId: 'fileURL',
		});

		await screen.findByRole('option', {name: 'Thumbnail-300x300'});

		const select = screen.getByLabelText('resolution');

		expect(
			Array.from(select.options).map((option) => option.value)
		).toEqual(['Thumbnail-300x300', 'auto']);
	});
});
