/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen, within} from '@testing-library/react';
import React from 'react';

import UnsavedChanges from '../../../../../../src/main/resources/META-INF/resources/js/main_view/folders/default_values/components/UnsavedChanges';

describe('UnsavedChanges', () => {
	it('says that nothing changed when there are no unsaved changes', async () => {
		const {container} = render(<UnsavedChanges unsavedChanges={[]} />);

		expect(
			screen.getByRole('heading', {name: 'unsaved-changes'})
		).toBeInTheDocument();
		expect(screen.getByRole('status')).toHaveTextContent(
			'nothing-changed-yet'
		);
		expect(screen.queryByRole('list')).not.toBeInTheDocument();

		await checkAccessibility({bestPractices: true, context: container});
	});

	it('lists one message per unsaved change', async () => {
		const {container} = render(
			<UnsavedChanges
				unsavedChanges={[
					{field: 'name', navigation: 'general', type: 'changed'},
					{
						field: 'title',
						navigation: 'default-values',
						type: 'added',
					},
					{
						field: 'description',
						navigation: 'default-values',
						type: 'removed',
					},
				]}
			/>
		);

		const listItems = within(screen.getByRole('status')).getAllByRole(
			'listitem'
		);

		expect(listItems[0]).toHaveTextContent('x-colon-value-changed');
		expect(listItems[1]).toHaveTextContent('x-colon-added');
		expect(listItems[2]).toHaveTextContent('x-colon-removed');

		expect(listItems).toHaveLength(3);

		expect(
			screen.queryByText('nothing-changed-yet')
		).not.toBeInTheDocument();

		await checkAccessibility({bestPractices: true, context: container});
	});
});
