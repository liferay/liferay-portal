/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import React from 'react';

import '@testing-library/jest-dom';

import SidebarHeader from '../../../src/main/resources/META-INF/resources/js/components/sidebar/SidebarHeader';

describe('SidebarHeader', () => {
	const languageGet = Liferay.Language.get as jest.Mock;

	const languageGetImplementation = languageGet.getMockImplementation();

	beforeEach(() => {
		languageGet.mockImplementation((key: string) =>
			key === 'x-related-objects-for-x'
				? '{0} related objects for {1}.'
				: languageGetImplementation!(key)
		);
	});

	afterEach(() => {
		languageGet.mockImplementation(languageGetImplementation);
	});

	it('renders the parent object definition label as text', () => {
		const label = '<img src="x" onerror="alert(1)"><b>Parent</b>';

		render(
			<SidebarHeader
				navHistory={
					[
						[{id: 2, objectRelationships: []}],
						[
							{
								id: 1,
								label: {en_US: label},
								objectRelationships: [{objectDefinitionId2: 2}],
							},
						] as unknown as ObjectDefinition[],
					] as unknown as ObjectDefinition[][]
				}
				searchKeyword=""
				setNavHistory={jest.fn()}
				setSearchKeyword={jest.fn()}
			/>
		);

		const labelElement = screen.getByText(`"${label}"`);

		expect(labelElement.tagName).toBe('STRONG');
		expect(labelElement.childElementCount).toBe(0);
		expect(screen.queryByRole('img')).not.toBeInTheDocument();
		expect(
			screen.getByText(/1 related objects for/, {
				selector: '.sidebar-results-text',
			})
		).toBeInTheDocument();
	});
});
