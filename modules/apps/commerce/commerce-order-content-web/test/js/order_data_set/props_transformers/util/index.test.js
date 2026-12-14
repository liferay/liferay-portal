/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {screen} from '@testing-library/react';
import {openModal} from 'frontend-js-components-web';

import {openOrderNameModal} from '../../../../../src/main/resources/META-INF/resources/js/order_data_set/props_transformers/util';

jest.mock('commerce-frontend-js', () => ({
	CommerceServiceProvider: {
		DeliveryCartAPI: () => ({updateCartById: jest.fn()}),
		DeliveryOrderAPI: () => ({updatePlacedOrderById: jest.fn()}),
	},
}));

jest.mock('frontend-js-components-web', () => ({
	openModal: jest.fn(({bodyHTML}) => {
		global.document.body.innerHTML = bodyHTML;
	}),
	openToast: jest.fn(),
}));

describe('openOrderNameModal', () => {
	afterEach(() => {
		document.body.innerHTML = '';
	});

	it('shows the order name as the value of the name input', () => {
		const orderName = '"><img src=x onerror=alert(document.domain)>';

		openOrderNameModal({
			dataSetId: 'pendingOrders',
			isOpen: true,
			orderId: 12345,
			orderName,
		});

		expect(openModal).toHaveBeenCalled();
		expect(screen.getByLabelText('name')).toHaveValue(orderName);
		expect(screen.queryByRole('img')).not.toBeInTheDocument();
	});
});
