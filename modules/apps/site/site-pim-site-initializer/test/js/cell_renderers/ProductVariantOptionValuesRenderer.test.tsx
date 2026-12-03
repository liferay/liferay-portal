/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render} from '@testing-library/react';
import React from 'react';

import ProductVariantOptionValuesRenderer from '../../../src/main/resources/META-INF/resources/js/cell_renderers/ProductVariantOptionValuesRenderer';

describe('ProductVariantOptionValuesRenderer', () => {
	it('renders the labels of the values and their count', () => {
		const {container} = render(
			<ProductVariantOptionValuesRenderer
				itemData={{
					label: 'Color',
					name: 'color',
					productVariantOptionValues: [
						{key: 'black', label: 'Black'},
						{key: 'white', label: 'White'},
					],
				}}
			/>
		);

		expect(container).toHaveTextContent('Black, White (2)');
	});
});
