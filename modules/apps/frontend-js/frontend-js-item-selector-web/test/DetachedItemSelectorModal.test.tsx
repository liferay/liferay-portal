/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import DetachedItemSelectorModal from '../src/main/resources/META-INF/resources/item_selector/DetachedItemSelectorModal';
import {TDetachedItemSelectorModal} from '../src/main/resources/META-INF/resources/item_selector/types';

const DEFAULT_PROPS: TDetachedItemSelectorModal<{id: number}> = {
	apiURL: `${location.origin}/o/headless-delivery/v1.0/test-api-url`,
	fdsProps: {
		id: 'DetachedItemSelectorModal-test',
		views: [],
	},
	items: [],
	onItemsChange: () => {},
};

describe('DetachedItemSelectorModal', () => {
	it('calls the latest onClose when it changes while the modal is open', async () => {
		const user = userEvent.setup();

		const firstOnClose = jest.fn();
		const secondOnClose = jest.fn();

		const {rerender} = render(
			<DetachedItemSelectorModal
				{...DEFAULT_PROPS}
				onClose={firstOnClose}
			/>
		);

		const dialog = await screen.findByRole('dialog');

		rerender(
			<DetachedItemSelectorModal
				{...DEFAULT_PROPS}
				onClose={secondOnClose}
			/>
		);

		expect(firstOnClose).not.toHaveBeenCalled();

		await user.click(
			await within(dialog).findByRole('button', {name: 'cancel'})
		);

		await waitFor(() => {
			expect(secondOnClose).toHaveBeenCalledTimes(1);
		});

		expect(firstOnClose).not.toHaveBeenCalled();
	});
});
