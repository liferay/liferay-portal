/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import AddFieldsModal from '../../../../../../src/main/resources/META-INF/resources/js/main_view/folders/default_values/components/AddFieldsModal';
import {AvailableField} from '../../../../../../src/main/resources/META-INF/resources/js/main_view/folders/default_values/types/EditFolder';

const AVAILABLE_FIELDS: AvailableField[] = [
	{
		label: 'Code',
		localized: false,
		name: 'code',
		type: 'Integer',
		typeLabel: 'Integer',
	},
	{
		label: 'Description',
		localized: true,
		name: 'description',
		type: 'LongText',
		typeLabel: 'Long Text',
	},
	{
		label: 'Title',
		localized: true,
		name: 'title',
		type: 'Text',
		typeLabel: 'Text',
	},
];

describe('AddFieldsModal', () => {
	const renderComponent = async ({
		addedKeys = new Set<string>(),
		onAdd = jest.fn(),
	}: {
		addedKeys?: Set<string>;
		onAdd?: jest.Mock;
	} = {}) => {
		const renderResult = render(
			<AddFieldsModal
				addedKeys={addedKeys}
				availableFields={AVAILABLE_FIELDS}
				onAdd={onAdd}
				onCloseModal={jest.fn()}
			/>
		);

		expect(await screen.findByText('add-fields')).toBeInTheDocument();

		return renderResult;
	};

	it('filters the fields by their label', async () => {
		const {baseElement} = await renderComponent();

		await userEvent.type(
			screen.getByRole('searchbox', {name: 'search'}),
			' TIT '
		);

		expect(
			screen.getByRole('checkbox', {name: 'Title'})
		).toBeInTheDocument();
		expect(
			screen.queryByRole('checkbox', {name: 'Code'})
		).not.toBeInTheDocument();
		expect(
			screen.queryByRole('checkbox', {name: 'Description'})
		).not.toBeInTheDocument();

		await checkAccessibility({bestPractices: true, context: baseElement});
	});

	it('says that no field matches the search', async () => {
		await renderComponent();

		await userEvent.type(
			screen.getByRole('searchbox', {name: 'search'}),
			'missing'
		);

		expect(screen.getByText('no-results-found')).toBeInTheDocument();
		expect(
			screen.getByRole('checkbox', {name: 'select-all'})
		).toBeDisabled();
	});

	it('selects only the matching fields and keeps the earlier selection', async () => {
		const onAdd = jest.fn();

		await renderComponent({onAdd});

		await userEvent.click(screen.getByRole('checkbox', {name: 'Code'}));

		await userEvent.type(
			screen.getByRole('searchbox', {name: 'search'}),
			't'
		);

		await userEvent.click(
			screen.getByRole('checkbox', {name: 'select-all'})
		);

		await userEvent.clear(screen.getByRole('searchbox', {name: 'search'}));

		expect(screen.getByRole('checkbox', {name: 'Code'})).toBeChecked();
		expect(
			screen.getByRole('checkbox', {name: 'Description'})
		).toBeChecked();
		expect(screen.getByRole('checkbox', {name: 'Title'})).toBeChecked();

		await userEvent.click(
			screen.getByRole('button', {name: 'add-x-fields'})
		);

		expect(onAdd).toHaveBeenCalledWith(AVAILABLE_FIELDS);
	});

	it('clears only the matching fields from the selection', async () => {
		await renderComponent();

		await userEvent.click(
			screen.getByRole('checkbox', {name: 'select-all'})
		);

		await userEvent.type(
			screen.getByRole('searchbox', {name: 'search'}),
			'title'
		);

		await userEvent.click(
			screen.getByRole('checkbox', {name: 'select-all'})
		);

		await userEvent.clear(screen.getByRole('searchbox', {name: 'search'}));

		expect(screen.getByRole('checkbox', {name: 'Code'})).toBeChecked();
		expect(
			screen.getByRole('checkbox', {name: 'Description'})
		).toBeChecked();
		expect(screen.getByRole('checkbox', {name: 'Title'})).not.toBeChecked();
	});
});
