/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {openToast} from 'frontend-js-components-web';
import React, {useState} from 'react';

import DefaultValuesForm from '../../../../../../src/main/resources/META-INF/resources/js/main_view/folders/default_values/components/DefaultValuesForm';
import {
	AvailableField,
	DefaultValue,
	InheritedDefaultValue,
} from '../../../../../../src/main/resources/META-INF/resources/js/main_view/folders/default_values/types/EditFolder';

jest.mock('@liferay/object-js-components-web', () => ({
	...((jest.requireActual('@liferay/object-js-components-web') ?? {}) as any),
	RichTextEntryBaseField: ({
		label,
		value,
	}: {
		label: string;
		value: string;
	}) => (
		<label>
			{label}

			<textarea readOnly value={value} />
		</label>
	),
}));

jest.mock('frontend-js-components-web', () => ({
	...((jest.requireActual('frontend-js-components-web') ?? {}) as any),
	openToast: jest.fn(),
}));

jest.mock('frontend-js-web', () => ({
	...((jest.requireActual('frontend-js-web') ?? {}) as any),
	sub: (key: string, ...args: unknown[]) =>
		key.replace(/\{(\d+)\}/g, (_match, index) => String(args[index])),
}));

const AVAILABLE_FIELDS: AvailableField[] = [
	{
		label: 'Description',
		localized: true,
		name: 'description',
		type: 'RichText',
		typeLabel: 'Rich Text',
	},
	{
		label: 'Pages',
		localized: false,
		name: 'pages',
		type: 'Integer',
		typeLabel: 'Integer',
	},
	{
		label: 'Title',
		localized: true,
		maxLength: 10,
		name: 'title',
		type: 'Text',
		typeLabel: 'Text',
	},
];

const INHERITED_ITEMS: InheritedDefaultValue[] = [
	{
		name: 'description',
		source: {
			className: 'com.liferay.depot.model.DepotEntry',
			externalReferenceCode: 'spaceERC',
			name: 'Space',
		},
		type: 'RichText',
		value: {en_US: '<p>Space description</p>'},
	},
	{
		name: 'title',
		source: {
			className: 'com.liferay.object.model.ObjectEntryFolder',
			editFolderURL: '/edit-folder/parent',
			externalReferenceCode: 'parentFolderERC',
			name: 'Parent Folder',
		},
		type: 'Text',
		value: {en_US: 'Parent title', it_IT: 'Titolo padre'},
	},
];

const LOCALES = [
	{id: 'en_US', label: 'en-US', name: 'English', symbol: 'en-us'},
	{id: 'it_IT', label: 'it-IT', name: 'Italian', symbol: 'it-it'},
];

const renderComponent = ({
	availableFields = AVAILABLE_FIELDS,
	inheritedItems = INHERITED_ITEMS,
	items = [],
	languageId = 'en_US',
	onItemsChange = jest.fn(),
}: {
	availableFields?: AvailableField[];
	inheritedItems?: InheritedDefaultValue[];
	items?: DefaultValue[];
	languageId?: string;
	onItemsChange?: jest.Mock;
} = {}) =>
	render(
		<DefaultValuesForm
			availableFields={availableFields}
			defaultLanguageId="en_US"
			folderName="Folder"
			inheritedItems={inheritedItems}
			items={items}
			languageId={languageId}
			locales={LOCALES}
			onItemsChange={onItemsChange}
			onLanguageIdChange={jest.fn()}
		/>
	);

describe('DefaultValuesForm', () => {
	beforeEach(() => {
		(openToast as jest.Mock).mockClear();
	});

	it('lists the default values inherited from the parent folders and the space', async () => {
		const {container} = renderComponent({languageId: 'it_IT'});

		expect(
			screen.queryByRole('heading', {name: 'set-in-this-folder'})
		).not.toBeInTheDocument();

		const rows = screen.getAllByRole('row');

		expect(within(rows[1]).getByText('Description')).toBeInTheDocument();
		expect(
			within(rows[1]).getByText('Space description')
		).toBeInTheDocument();
		expect(within(rows[1]).getByText('Space')).toBeInTheDocument();
		expect(within(rows[1]).queryByRole('link')).not.toBeInTheDocument();

		expect(within(rows[2]).getByText('Title')).toBeInTheDocument();
		expect(within(rows[2]).getByText('Titolo padre')).toBeInTheDocument();
		expect(
			within(rows[2]).getByRole('link', {name: 'Parent Folder'})
		).toHaveAttribute('href', '/edit-folder/parent');

		expect(rows).toHaveLength(3);

		expect(screen.queryByRole('textbox')).not.toBeInTheDocument();
		expect(screen.getByRole('button', {name: 'add-field'})).toBeEnabled();

		await checkAccessibility({bestPractices: true, context: container});
	});

	it('adds an inherited default value to the folder', async () => {
		const onItemsChange = jest.fn();

		renderComponent({onItemsChange});

		const rows = screen.getAllByRole('row');

		await userEvent.click(
			within(rows[2]).getByRole('button', {
				name: 'add-to-this-folder-x',
			})
		);

		expect(onItemsChange).toHaveBeenCalledWith([
			{
				name: 'title',
				type: 'Text',
				value: {en_US: 'Parent title', it_IT: 'Titolo padre'},
			},
		]);
	});

	it('adds the selected fields with a copy of the nearest parent value', async () => {
		const onItemsChange = jest.fn();

		renderComponent({
			items: [{name: 'title', type: 'Text', value: {en_US: 'Title'}}],
			onItemsChange,
		});

		await userEvent.click(screen.getByRole('button', {name: 'add-field'}));

		const dialog = await screen.findByRole('dialog');

		const titleCheckbox = await within(dialog).findByRole('checkbox', {
			name: 'Title',
		});

		expect(titleCheckbox).toBeChecked();
		expect(titleCheckbox).toBeDisabled();
		expect(within(dialog).getByText('already-added')).toBeInTheDocument();
		expect(within(dialog).getByText('Rich Text')).toBeInTheDocument();

		const addButton = within(dialog).getByRole('button', {
			name: 'add-field',
		});

		expect(addButton).toBeDisabled();

		await userEvent.click(
			within(dialog).getByRole('checkbox', {name: 'Description'})
		);
		await userEvent.click(
			within(dialog).getByRole('checkbox', {name: 'Pages'})
		);

		await userEvent.click(
			within(dialog).getByRole('button', {name: 'add-x-fields'})
		);

		expect(onItemsChange).toHaveBeenCalledWith([
			{name: 'title', type: 'Text', value: {en_US: 'Title'}},
			{
				name: 'description',
				type: 'RichText',
				value: {en_US: '<p>Space description</p>'},
			},
			{name: 'pages', type: 'Integer', value: undefined},
		]);
		expect(openToast).toHaveBeenCalledWith({
			message: 'x-fields-were-added-to-x',
			type: 'success',
		});
	});

	it('selects every field that is not added yet', async () => {
		const onItemsChange = jest.fn();

		renderComponent({
			inheritedItems: [],
			items: [{name: 'title', type: 'Text', value: {en_US: 'Title'}}],
			onItemsChange,
		});

		await userEvent.click(screen.getByRole('button', {name: 'add-field'}));

		const dialog = await screen.findByRole('dialog');

		await userEvent.click(
			await within(dialog).findByRole('checkbox', {name: 'select-all'})
		);

		await userEvent.click(
			within(dialog).getByRole('button', {name: 'add-x-fields'})
		);

		expect(onItemsChange).toHaveBeenCalledWith([
			{name: 'title', type: 'Text', value: {en_US: 'Title'}},
			{name: 'description', type: 'RichText', value: undefined},
			{name: 'pages', type: 'Integer', value: undefined},
		]);
	});

	it('disables Add Field when every field is added', () => {
		renderComponent({
			items: AVAILABLE_FIELDS.map(({name, type}) => ({
				name,
				type,
				value: undefined,
			})),
		});

		const addFieldButton = screen.getByRole('button', {name: 'add-field'});

		expect(addFieldButton).toBeDisabled();
		expect(addFieldButton).toHaveAttribute(
			'title',
			'all-fields-have-already-been-added'
		);
	});

	it('edits a default value of the folder in the selected language', async () => {
		const onItemsChange = jest.fn();

		renderComponent({
			inheritedItems: [],
			items: [{name: 'title', type: 'Text', value: {en_US: 'Title'}}],
			languageId: 'it_IT',
			onItemsChange,
		});

		const titleInput = screen.getByLabelText('Title');

		expect(titleInput).toHaveValue('');
		expect(titleInput).toHaveAttribute('maxlength', '10');
		expect(titleInput).toHaveAttribute('placeholder', 'Title');

		await userEvent.type(titleInput, 'T');

		expect(onItemsChange).toHaveBeenLastCalledWith([
			{name: 'title', type: 'Text', value: {en_US: 'Title', it_IT: 'T'}},
		]);
	});

	it('edits a default value that is not localized', async () => {
		const onItemsChange = jest.fn();

		renderComponent({
			inheritedItems: [],
			items: [{name: 'pages', type: 'Integer', value: undefined}],
			languageId: 'it_IT',
			onItemsChange,
		});

		await userEvent.type(screen.getByLabelText('Pages'), '5');

		expect(onItemsChange).toHaveBeenLastCalledWith([
			{name: 'pages', type: 'Integer', value: '5'},
		]);
	});

	it('adds the type to the labels of two fields that share a name', () => {
		jest.spyOn(Liferay.Language, 'get').mockImplementation((key) =>
			key === 'x-y' ? '{0} ({1})' : key
		);

		renderComponent({
			availableFields: [
				{
					label: 'Code',
					localized: false,
					name: 'code',
					type: 'Integer',
					typeLabel: 'Integer',
				},
				{
					label: 'Code',
					localized: false,
					name: 'code',
					type: 'Text',
					typeLabel: 'Text',
				},
			],
			inheritedItems: [],
			items: [
				{name: 'code', type: 'Integer', value: 5},
				{name: 'code', type: 'Text', value: 'A'},
			],
		});

		expect(
			screen.getByRole('textbox', {name: 'Code (Integer)'})
		).toHaveValue('5');
		expect(screen.getByRole('textbox', {name: 'Code (Text)'})).toHaveValue(
			'A'
		);

		jest.restoreAllMocks();
	});

	it('adds the list name to the labels of two picklists that share a name', () => {
		jest.spyOn(Liferay.Language, 'get').mockImplementation((key) =>
			key === 'x-y' ? '{0} ({1})' : key
		);

		renderComponent({
			availableFields: [
				{
					label: 'Kind',
					listTypeDefinitionERC: 'COLORS',
					listTypeDefinitionName: 'Colors',
					localized: false,
					name: 'kind',
					options: [{key: 'red', label: 'Red'}],
					type: 'MultiselectPicklist',
					typeLabel: 'Multiselect Picklist',
				},
				{
					label: 'Kind',
					listTypeDefinitionERC: 'SIZES',
					listTypeDefinitionName: 'Sizes',
					localized: false,
					name: 'kind',
					options: [{key: 'small', label: 'Small'}],
					type: 'MultiselectPicklist',
					typeLabel: 'Multiselect Picklist',
				},
			],
			inheritedItems: [],
			items: [
				{
					listTypeDefinitionERC: 'COLORS',
					name: 'kind',
					type: 'MultiselectPicklist',
					value: ['red'],
				},
				{
					listTypeDefinitionERC: 'SIZES',
					name: 'kind',
					type: 'MultiselectPicklist',
					value: ['small'],
				},
			],
		});

		expect(
			within(
				screen.getByRole('group', {name: 'Kind (Colors)'})
			).getByRole('checkbox', {name: 'Red'})
		).toBeChecked();
		expect(
			within(screen.getByRole('group', {name: 'Kind (Sizes)'})).getByRole(
				'checkbox',
				{name: 'Small'}
			)
		).toBeChecked();

		jest.restoreAllMocks();
	});

	it('removes a field after confirming that its parent value applies', async () => {
		const onItemsChange = jest.fn();

		renderComponent({
			items: [
				{
					name: 'title',
					type: 'Text',
					value: {en_US: 'Title', it_IT: 'Titolo'},
				},
			],
			onItemsChange,
		});

		expect(screen.getByLabelText('Title')).toHaveValue('Title');

		await userEvent.click(screen.getByRole('button', {name: 'remove-x'}));

		const dialog = await screen.findByRole('alertdialog');

		expect(
			await within(dialog).findByText('remove-x-field')
		).toBeInTheDocument();
		expect(
			within(dialog).getByText(
				'entries-already-inside-keep-their-x-value.-new-entries-will-get-the-default-of-x'
			)
		).toBeInTheDocument();
		expect(onItemsChange).not.toHaveBeenCalled();

		await userEvent.click(
			within(dialog).getByRole('button', {name: 'remove'})
		);

		expect(onItemsChange).toHaveBeenCalledWith([]);
	});

	it('moves the focus to Add Field after removing a field', async () => {
		function StatefulDefaultValuesForm() {
			const [items, setItems] = useState<DefaultValue[]>([
				{name: 'pages', type: 'Integer', value: 5},
			]);

			return (
				<DefaultValuesForm
					availableFields={AVAILABLE_FIELDS}
					defaultLanguageId="en_US"
					folderName="Folder"
					inheritedItems={[]}
					items={items}
					languageId="en_US"
					locales={LOCALES}
					onItemsChange={setItems}
					onLanguageIdChange={jest.fn()}
				/>
			);
		}

		render(<StatefulDefaultValuesForm />);

		await userEvent.click(screen.getByRole('button', {name: 'remove-x'}));

		const dialog = await screen.findByRole('alertdialog');

		await userEvent.click(
			await within(dialog).findByRole('button', {name: 'remove'})
		);

		await waitFor(() =>
			expect(
				screen.getByRole('button', {name: 'add-field'})
			).toHaveFocus()
		);
	});

	it('warns that new entries get no default when no parent sets the field', async () => {
		renderComponent({
			inheritedItems: [],
			items: [{name: 'pages', type: 'Integer', value: 5}],
		});

		await userEvent.click(screen.getByRole('button', {name: 'remove-x'}));

		const dialog = await screen.findByRole('alertdialog');

		expect(
			await within(dialog).findByText(
				'entries-already-inside-keep-their-x-value.-new-entries-will-not-get-a-default-x'
			)
		).toBeInTheDocument();
	});

	it('keeps a cleared default value in the folder', () => {
		renderComponent({
			items: [
				{name: 'title', type: 'Text', value: {en_US: '', it_IT: ''}},
			],
			languageId: 'it_IT',
		});

		expect(
			screen.getByRole('heading', {name: 'set-in-this-folder'})
		).toBeInTheDocument();
		expect(screen.getByLabelText('Title')).toHaveValue('');
		expect(
			screen.getByRole('button', {name: 'remove-x'})
		).not.toBeDisabled();

		const rows = screen.getAllByRole('row');

		expect(within(rows[1]).getByText('Description')).toBeInTheDocument();

		expect(rows).toHaveLength(2);
	});

	it('shows the translation status of each language', async () => {
		renderComponent({
			inheritedItems: [],
			items: [
				{name: 'pages', type: 'Integer', value: 5},
				{
					name: 'title',
					type: 'Text',
					value: {en_US: 'Title', it_IT: 'Titolo'},
				},
			],
		});

		await userEvent.click(screen.getByRole('combobox'));

		expect(screen.getByRole('option', {name: /Italian/})).toHaveTextContent(
			'Translated'
		);
	});

	it('shows an inherited date in the format of the date input', () => {
		renderComponent({
			availableFields: [
				{
					label: 'Publish Date',
					localized: false,
					name: 'publishDate',
					type: 'Date',
					typeLabel: 'Date',
				},
			],
			inheritedItems: [
				{
					name: 'publishDate',
					source: {
						className: 'com.liferay.depot.model.DepotEntry',
						externalReferenceCode: 'spaceERC',
						name: 'Space',
					},
					type: 'Date',
					value: '2026-12-25',
				},
			],
		});

		expect(screen.getByText('12/25/2026')).toBeInTheDocument();
	});

	it('shows only the Add Field button when nothing is set', () => {
		renderComponent({inheritedItems: []});

		expect(
			screen.queryByText('from-parent-folders')
		).not.toBeInTheDocument();
		expect(screen.queryByRole('table')).not.toBeInTheDocument();
		expect(
			screen.queryByText('set-in-this-folder')
		).not.toBeInTheDocument();
		expect(screen.queryByRole('textbox')).not.toBeInTheDocument();
		expect(screen.getByRole('button', {name: 'add-field'})).toBeEnabled();
	});
});
