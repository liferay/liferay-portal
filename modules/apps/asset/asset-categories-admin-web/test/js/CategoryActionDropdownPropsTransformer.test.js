/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {openSelectionModal, openToast} from 'frontend-js-components-web';
import {escapeHTML} from 'frontend-js-web';

import propsTransformer from '../../src/main/resources/META-INF/resources/js/CategoryActionDropdownPropsTransformer';

jest.mock('frontend-js-components-web', () => ({
	openModal: jest.fn(),
	openSelectionModal: jest.fn(),
	openToast: jest.fn(),
}));

jest.mock('frontend-js-web', () => ({
	...jest.requireActual('frontend-js-web'),
	sub: jest.fn((langKey, data) => data),
}));

const CATEGORY_ID = 1;
const CATEGORY_TITLE = '<i class="zqmark">evil</i>';
const PORTLET_NAMESPACE = '_namespace_';

const clickMoveCategory = () => {
	const transformedProps = propsTransformer({
		items: [
			{
				items: [
					{
						data: {
							action: 'moveCategory',
							categoryId: CATEGORY_ID,
							categoryTitle: CATEGORY_TITLE,
							selectParentCategoryURL: '/select-parent',
						},
					},
				],
			},
		],
		portletNamespace: PORTLET_NAMESPACE,
	});

	transformedProps.items[0].items[0].onClick({
		preventDefault: jest.fn(),
	});

	return openSelectionModal.mock.calls[0][0];
};

describe('CategoryActionDropdownPropsTransformer', () => {
	afterEach(() => {
		jest.clearAllMocks();
	});

	it('escapes the category title in the move-category error toast', () => {
		const {onSelect} = clickMoveCategory();

		onSelect({
			0: {
				categoryId: CATEGORY_ID,
				unchecked: false,
			},
		});

		expect(openToast).toHaveBeenCalledWith(
			expect.objectContaining({
				message: escapeHTML(CATEGORY_TITLE),
				type: 'danger',
			})
		);
	});

	it('does not render the raw category title in the toast', () => {
		const {onSelect} = clickMoveCategory();

		onSelect({
			0: {
				categoryId: CATEGORY_ID,
				unchecked: false,
			},
		});

		const {message} = openToast.mock.calls[0][0];

		expect(message).not.toContain('<i');
	});
});
