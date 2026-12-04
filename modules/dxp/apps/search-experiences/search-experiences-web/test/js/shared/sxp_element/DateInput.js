/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen, within} from '@testing-library/react';
import React from 'react';

import DateInput from '../../../../src/main/resources/META-INF/resources/sxp_blueprint_admin/js/shared/sxp_element/DateInput';

import '@testing-library/jest-dom';

describe('DateInput', () => {
	afterEach(() => {
		Liferay.ThemeDisplay.getBCP47LanguageId.mockReturnValue('en-US');
	});

	it('allows selecting the current year', () => {
		render(
			<DateInput
				name="start_date"
				setFieldTouched={() => {}}
				setFieldValue={() => {}}
				value=""
			/>
		);

		const currentYear = String(new Date().getFullYear());

		expect(
			within(screen.getByLabelText('select-a-year')).getByRole('option', {
				hidden: true,
				name: currentYear,
			})
		).toBeInTheDocument();
	});

	it('shows the date in Latin digits for an Arabic user', () => {
		Liferay.ThemeDisplay.getBCP47LanguageId.mockReturnValue('ar-SA');

		render(
			<DateInput
				name="start_date"
				setFieldTouched={() => {}}
				setFieldValue={() => {}}
				value={1609459200}
			/>
		);

		expect(screen.getByPlaceholderText('MM/DD/YYYY')).toHaveValue(
			'01/01/2021'
		);
	});
});
