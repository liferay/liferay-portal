/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import ApplyDefaultValuesModal from '../../../../../../src/main/resources/META-INF/resources/js/main_view/folders/default_values/components/ApplyDefaultValuesModal';

describe('ApplyDefaultValuesModal', () => {
	const renderComponent = async ({
		changedFieldLabels = [],
		onApply = jest.fn(),
		onCloseModal = jest.fn(),
	}: {
		changedFieldLabels?: string[];
		onApply?: jest.Mock;
		onCloseModal?: jest.Mock;
	} = {}) => {
		const renderResult = render(
			<ApplyDefaultValuesModal
				changedFieldLabels={changedFieldLabels}
				fieldLabels={['description', 'title']}
				folderName="My Folder"
				onApply={onApply}
				onCloseModal={onCloseModal}
			/>
		);

		expect(
			await screen.findByText('apply-default-values-to-items-inside-x')
		).toBeInTheDocument();

		return renderResult;
	};

	it('says that nothing changed when there are no changed fields', async () => {
		const {baseElement} = await renderComponent();

		expect(
			screen.getByText('nothing-changed-since-the-last-save')
		).toBeInTheDocument();
		expect(screen.queryByRole('list')).not.toBeInTheDocument();

		await checkAccessibility({bestPractices: true, context: baseElement});
	});

	it('lists the changed fields', async () => {
		await renderComponent({changedFieldLabels: ['description', 'title']});

		expect(screen.getByText('you-changed-x-fields')).toBeInTheDocument();
		expect(screen.getByText('description')).toBeInTheDocument();
		expect(screen.getByText('title')).toBeInTheDocument();
		expect(
			screen.queryByText('nothing-changed-since-the-last-save')
		).not.toBeInTheDocument();
		expect(screen.getAllByRole('listitem')).toHaveLength(2);
	});

	it('applies only the matching values by default', async () => {
		const onApply = jest.fn();

		await renderComponent({onApply});

		expect(
			screen.getByLabelText('only-values-that-match-the-current-defaults')
		).toBeChecked();
		expect(
			screen.queryByText(
				'overridden-values-will-be-replaced-by-the-default-values-of-this-folder'
			)
		).not.toBeInTheDocument();

		await userEvent.click(screen.getByRole('button', {name: 'apply'}));

		expect(onApply).toHaveBeenCalledWith(false);
	});

	it('warns and applies all the values when all values are chosen', async () => {
		const onApply = jest.fn();

		await renderComponent({onApply});

		await userEvent.click(
			screen.getByLabelText('all-values,-including-overridden-ones')
		);

		expect(
			screen.getByText(
				'overridden-values-will-be-replaced-by-the-default-values-of-this-folder'
			)
		).toBeInTheDocument();

		await userEvent.click(screen.getByRole('button', {name: 'apply'}));

		expect(onApply).toHaveBeenCalledWith(true);
	});

	it('closes without applying when cancel is clicked', async () => {
		const onApply = jest.fn();
		const onCloseModal = jest.fn();

		await renderComponent({onApply, onCloseModal});

		await userEvent.click(screen.getByRole('button', {name: 'cancel'}));

		await waitFor(() => expect(onCloseModal).toHaveBeenCalled());

		expect(onApply).not.toHaveBeenCalled();
	});
});
