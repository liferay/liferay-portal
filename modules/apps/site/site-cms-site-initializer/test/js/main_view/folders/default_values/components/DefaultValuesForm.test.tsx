/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import DefaultValuesForm from '../../../../../../src/main/resources/META-INF/resources/js/main_view/folders/default_values/components/DefaultValuesForm';
import {
	DefaultValue,
	InheritedDefaultValue,
} from '../../../../../../src/main/resources/META-INF/resources/js/main_view/folders/default_values/types/EditFolder';

const INHERITED_ITEMS: InheritedDefaultValue[] = [
	{
		name: 'description',
		source: {
			className: 'com.liferay.depot.model.DepotEntry',
			externalReferenceCode: 'spaceERC',
			name: 'Space',
		},
		type: 'RichText',
		value: {en_US: 'Space description'},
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
	inheritedItems = INHERITED_ITEMS,
	items = [],
	languageId = 'en_US',
	onItemsChange = jest.fn(),
}: {
	inheritedItems?: InheritedDefaultValue[];
	items?: DefaultValue[];
	languageId?: string;
	onItemsChange?: jest.Mock;
} = {}) =>
	render(
		<DefaultValuesForm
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
	it('lists the default values inherited from the parent folders and the space', async () => {
		const {container} = renderComponent({languageId: 'it_IT'});

		expect(
			screen.queryByRole('heading', {name: 'set-in-this-folder'})
		).not.toBeInTheDocument();

		const rows = screen.getAllByRole('row');

		expect(within(rows[1]).getByText('title')).toBeInTheDocument();
		expect(within(rows[1]).getByText('Titolo padre')).toBeInTheDocument();
		expect(
			within(rows[1]).getByRole('link', {name: 'Parent Folder'})
		).toHaveAttribute('href', '/edit-folder/parent');

		expect(within(rows[2]).getByText('description')).toBeInTheDocument();
		expect(
			within(rows[2]).getByText('Space description')
		).toBeInTheDocument();
		expect(within(rows[2]).getByText('Space')).toBeInTheDocument();
		expect(within(rows[2]).queryByRole('link')).not.toBeInTheDocument();

		expect(rows).toHaveLength(3);

		expect(screen.queryByRole('textbox')).not.toBeInTheDocument();

		await checkAccessibility({bestPractices: true, context: container});
	});

	it('adds an inherited default value to the folder', async () => {
		const onItemsChange = jest.fn();

		renderComponent({onItemsChange});

		const rows = screen.getAllByRole('row');

		await userEvent.click(
			within(rows[1]).getByRole('button', {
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

	it('edits a default value of the folder in the selected language', async () => {
		const onItemsChange = jest.fn();

		renderComponent({
			inheritedItems: [],
			items: [{name: 'title', type: 'Text', value: {en_US: 'Title'}}],
			languageId: 'it_IT',
			onItemsChange,
		});

		const titleInput = screen.getByLabelText('title');

		expect(titleInput).toHaveValue('');
		expect(titleInput).toHaveAttribute('placeholder', 'Title');

		await userEvent.type(titleInput, 'T');

		expect(onItemsChange).toHaveBeenLastCalledWith([
			{name: 'title', type: 'Text', value: {en_US: 'Title', it_IT: 'T'}},
		]);
	});

	it('removes a default value of the folder in every language', async () => {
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

		expect(screen.getByLabelText('title')).toHaveValue('Title');

		await userEvent.click(screen.getByRole('button', {name: 'remove-x'}));

		expect(onItemsChange).toHaveBeenCalledWith([]);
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
		expect(screen.getByLabelText('title')).toHaveValue('');
		expect(
			screen.getByRole('button', {name: 'remove-x'})
		).not.toBeDisabled();

		const rows = screen.getAllByRole('row');

		expect(within(rows[1]).getByText('description')).toBeInTheDocument();

		expect(rows).toHaveLength(2);
	});

	it('shows the translation status of each language', async () => {
		renderComponent({
			inheritedItems: [],
			items: [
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

	it('hides the parent folders when they have no default values', () => {
		renderComponent({inheritedItems: []});

		expect(
			screen.queryByText('from-parent-folders')
		).not.toBeInTheDocument();
		expect(screen.queryByRole('table')).not.toBeInTheDocument();
		expect(
			screen.queryByText('set-in-this-folder')
		).not.toBeInTheDocument();
		expect(screen.getByLabelText('title')).toHaveValue('');
		expect(screen.getByLabelText('description')).toHaveValue('');
	});
});
