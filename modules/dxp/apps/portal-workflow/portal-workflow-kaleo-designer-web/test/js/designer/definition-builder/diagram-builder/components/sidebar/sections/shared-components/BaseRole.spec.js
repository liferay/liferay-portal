/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen, waitFor} from '@testing-library/react';
import * as frontendJSWebModule from 'frontend-js-web';
import React from 'react';

import BaseRole from '../../../../../../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/sidebar/sections/shared-components/BaseRole';

describe('The BaseRole component should', () => {
	const frontendJSWebFetchSpier = jest.spyOn(frontendJSWebModule, 'fetch');
	const defaultProps = {
		defaultFieldValue: {
			id: 'id',
			name: 'name',
		},
		inputLabel: 'input',
		selectLabel: 'select',
		updateSelectedItem: jest.fn(),
	};

	afterAll(() => {
		frontendJSWebFetchSpier.mockRestore();
	});

	beforeEach(() => {
		frontendJSWebFetchSpier.mockClear();
	});

	it('Call /o/headless-admin-user/v1.0/roles endpoint with the desired arguments', async () => {
		frontendJSWebFetchSpier.mockResolvedValue({
			json: async () => ({items: []}),
		});

		render(<BaseRole {...defaultProps} />);

		await waitFor(() => {
			expect(frontendJSWebFetchSpier).toHaveBeenCalledTimes(1);
		});

		expect(frontendJSWebFetchSpier).toHaveBeenCalledWith(
			'/o/headless-admin-user/v1.0/roles?fields=externalReferenceCode%2Cid%2Cname%2CroleType&pageSize=-1',
			expect.any(Object)
		);
	});

	it('Render the role ID field as read only', async () => {
		frontendJSWebFetchSpier.mockResolvedValue({
			json: async () => ({items: []}),
		});

		render(<BaseRole {...defaultProps} />);

		await waitFor(() => {
			expect(frontendJSWebFetchSpier).toHaveBeenCalled();
		});

		expect(screen.getByLabelText(/^input/)).toBeDisabled();
	});
});
