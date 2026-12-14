/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen, within} from '@testing-library/react';
import React from 'react';

import {getDateValue, reportParameters} from '../js/index.js';

describe('getDateValue', () => {
	it('returns the date in the correct format', () => {
		const parameterDate = new Date('06/27/2025');

		const day = parameterDate.getDate();
		const month = parameterDate.getMonth();
		const year = parameterDate.getFullYear();

		render(
			<>
				<input id="parameterDateDay" value={day} />
				<input id="parameterDateMonth" value={month} />
				<input id="parameterDateYear" value={year} />
			</>
		);

		const dateFormat = getDateValue('');

		expect(dateFormat).toBe('2025-06-27');
	});
});

describe('reportParameters', () => {
	it('shows the saved parameter fields as entered', () => {
		const randomString = Math.random().toString(36).slice(2);

		const parameterKey = '&lt;key' + randomString + '&gt;';
		const parameterType = '&lt;type' + randomString + '&gt;';
		const parameterValue = '&lt;value' + randomString + '&gt;';

		render(
			<>
				<div className="report-message" />
				<input className="parameters-key" type="hidden" />
				<input className="parameters-value" type="hidden" />
				<select className="parameters-input-type" />
				<input className="report-parameters" type="hidden" />
				<button className="add-parameter" />
				<button className="remove-existing-report" />
				<div className="lfr-reports__template-report-file-name" />
				<div className="lfr-reports__template-report-input" />
				<button className="cancel-update-template-report" />
				<div className="report-tags" />
			</>
		);

		const {dispose} = reportParameters({
			namespace: '',
			parameters: JSON.stringify([
				{
					key: parameterKey,
					type: parameterType,
					value: parameterValue,
				},
			]),
		});

		const removeButton = screen.getByRole('button', {name: 'times'});

		expect(removeButton).toHaveAttribute('data-parameterKey', parameterKey);
		expect(removeButton).toHaveAttribute(
			'data-parameterType',
			parameterType
		);
		expect(removeButton).toHaveAttribute(
			'data-parameterValue',
			parameterValue
		);

		const [keyInput, valueInput] = within(
			removeButton.closest('.row')
		).getAllByRole('textbox');

		expect(keyInput).toHaveValue(parameterKey);
		expect(valueInput).toHaveValue(parameterValue);

		dispose();
	});
});
