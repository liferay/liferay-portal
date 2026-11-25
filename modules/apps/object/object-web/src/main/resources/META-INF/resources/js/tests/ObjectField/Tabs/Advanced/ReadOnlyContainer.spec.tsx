/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {fireEvent, render, screen} from '@testing-library/react';
import React from 'react';

import {ReadOnlyContainer} from '../../../../components/ObjectField/Tabs/Advanced/ReadOnlyContainer';

const setValues = jest.fn();

const defaultValues: Partial<ObjectField> = {
	businessType: 'Text',
	readOnly: 'false',
};

const renderComponent = (
	props: Partial<React.ComponentProps<typeof ReadOnlyContainer>> = {}
) =>
	render(
		<ReadOnlyContainer
			onSubmit={jest.fn()}
			readOnlySidebarElements={[]}
			requiredField={false}
			setValues={setValues}
			values={defaultValues}
			{...props}
		/>
	);

describe('ReadOnlyContainer', () => {
	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('calls setValues with only readOnly when true is clicked', () => {
		renderComponent({requiredField: true});

		fireEvent.click(screen.getByLabelText('true'));

		expect(setValues).toHaveBeenCalledWith({readOnly: 'true'});
	});

	it('disables the conditional option when the field is required', () => {
		renderComponent({requiredField: true});

		expect(screen.getByLabelText('conditional')).toBeDisabled();
	});

	it('enables the conditional option when the field is not required', () => {
		renderComponent({requiredField: false});

		expect(screen.getByLabelText('conditional')).toBeEnabled();
	});
});
