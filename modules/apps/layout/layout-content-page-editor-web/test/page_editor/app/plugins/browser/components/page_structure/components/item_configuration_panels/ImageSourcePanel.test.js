/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen, waitFor} from '@testing-library/react';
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
			portletNamespace: '_portlet_',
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
											{
												key: 'FileEntry_createDate',
												label: 'create-date',
												type: 'date',
											},
											{
												key: 'FileEntry_previewImage',
												label: 'preview-image',
												type: 'image',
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

	it('replaces the manual image description with a field', async () => {
		renderImageSourcePanel(
			{
				config: {alt: {en_US: 'Manual description'}},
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

	it('requests the image description fields of an image mapped by external reference code', async () => {
		renderImageSourcePanel(
			{
				classNameId: '1',
				config: {},
				defaultValue: 'data:image/png;base64,AAAA',
				externalReferenceCode: 'external-reference-code',
				fieldId: 'fileURL',
			},
			VIEWPORT_SIZES.desktop
		);

		await screen.findByRole('combobox', {name: 'image-description'});

		const [, {body}] = frontendJsWebMock.fetch.mock.calls.find(
			([url]) => url === 'getImageDescriptionFieldsURL'
		);

		expect(body.get('_portlet_classPK')).toBeNull();
		expect(body.get('_portlet_externalReferenceCode')).toBe(
			'external-reference-code'
		);
	});

	it('shows the image description label of an image without description fields', async () => {
		frontendJsWebMock.fetch.mockImplementation(() =>
			Promise.resolve({
				clone() {
					return this;
				},
				json: () => Promise.resolve([]),
				status: 200,
			})
		);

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

		await waitFor(() =>
			expect(frontendJsWebMock.fetch).toHaveBeenCalledWith(
				'getImageDescriptionFieldsURL',
				expect.anything()
			)
		);

		expect(
			screen.getByText('image-description').closest('label')
		).not.toHaveClass('sr-only');
	});

	it('shows only the text image description fields of a mapped image', async () => {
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
		).toEqual([
			'',
			'FileEntry_title',
			'FileEntry_description',
			'FileEntry_createDate',
		]);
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
