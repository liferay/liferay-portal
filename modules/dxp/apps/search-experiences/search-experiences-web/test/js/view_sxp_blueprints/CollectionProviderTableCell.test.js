/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import React from 'react';

import CollectionProviderTableCell from '../../../src/main/resources/META-INF/resources/sxp_blueprint_admin/js/view_sxp_blueprints/CollectionProviderTableCell';

import '@testing-library/jest-dom';

describe('CollectionProviderTableCell', () => {
	it('renders disabled when the configuration has no general configuration', () => {
		render(
			<CollectionProviderTableCell
				itemData={{
					configuration: {
						sortConfiguration: {
							sorts: [{title_sortable: 'asc'}],
						},
					},
				}}
			/>
		);

		expect(screen.getByText('disabled')).toBeInTheDocument();
	});

	it('renders enabled when the blueprint is a collection provider', () => {
		render(
			<CollectionProviderTableCell
				itemData={{
					configuration: {
						generalConfiguration: {collectionProvider: true},
					},
				}}
			/>
		);

		expect(screen.getByText('enabled')).toBeInTheDocument();
	});
});
