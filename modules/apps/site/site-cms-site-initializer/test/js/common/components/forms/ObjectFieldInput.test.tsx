/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import ObjectFieldInput, {
	ObjectFieldInputField,
} from '../../../../../src/main/resources/META-INF/resources/js/common/components/forms/ObjectFieldInput';

jest.mock('@liferay/object-js-components-web', () => ({
	...((jest.requireActual('@liferay/object-js-components-web') ?? {}) as any),
	RichTextEntryBaseField: ({label}: {label: string}) => (
		<div data-testid="richTextEditor">{label}</div>
	),
}));

function renderObjectFieldInput(
	field: Partial<ObjectFieldInputField>,
	value: unknown = undefined
) {
	const onChange = jest.fn();

	render(
		<ObjectFieldInput
			field={{
				businessType: 'Text',
				label: 'Field',
				name: 'field',
				...field,
			}}
			id="field"
			onChange={onChange}
			value={value}
		/>
	);

	return onChange;
}

describe('ObjectFieldInput', () => {
	it('renders a toggle for a required boolean field', async () => {
		const onChange = renderObjectFieldInput(
			{businessType: 'Boolean', required: true},
			false
		);

		await userEvent.click(screen.getByRole('switch', {name: 'Field'}));

		expect(onChange).toHaveBeenCalledWith(true);
	});

	it('renders a select that can be left empty for an optional boolean field', () => {
		renderObjectFieldInput({businessType: 'Boolean'});

		expect(screen.queryByRole('switch')).not.toBeInTheDocument();
		expect(screen.getByRole('combobox')).toBeInTheDocument();
	});

	it('renders a text area for a long text field', async () => {
		const onChange = renderObjectFieldInput({businessType: 'LongText'});

		const textArea = screen.getByRole('textbox', {name: 'Field'});

		expect(textArea.tagName).toBe('TEXTAREA');

		await userEvent.type(textArea, 'a');

		expect(onChange).toHaveBeenCalledWith('a');
	});

	it('renders the rich text editor for a rich text field', () => {
		renderObjectFieldInput({businessType: 'RichText'});

		expect(screen.getByTestId('richTextEditor')).toHaveTextContent('Field');
	});

	it('renders a password input for an encrypted field', () => {
		renderObjectFieldInput({businessType: 'Encrypted'});

		expect(screen.getByLabelText('Field')).toHaveAttribute(
			'type',
			'password'
		);
	});

	it('adds and removes the keys of a multiselect picklist field', async () => {
		const options = [
			{key: 'a', label: 'Option A'},
			{key: 'b', label: 'Option B'},
		];

		const onChange = renderObjectFieldInput(
			{businessType: 'MultiselectPicklist', options},
			['a']
		);

		expect(screen.getByRole('group', {name: 'Field'})).toBeInTheDocument();

		await userEvent.click(screen.getByRole('checkbox', {name: 'Option B'}));

		expect(onChange).toHaveBeenLastCalledWith(['a', 'b']);

		await userEvent.click(screen.getByRole('checkbox', {name: 'Option A'}));

		expect(onChange).toHaveBeenLastCalledWith([]);
	});
});
