/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {act, render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {openSelectionModal} from 'frontend-js-components-web';
import * as React from 'react';

import MasterLayoutConfiguration from '../../../../src/main/resources/META-INF/resources/js/layout/look_and_feel/MasterLayoutConfiguration';

jest.mock('frontend-js-components-web', () => ({
	openSelectionModal: jest.fn(),
}));

jest.mock('frontend-js-web', () => ({
	sub: jest.fn((_key: string, ...args: string[]) => args.join(' ')),
}));

const openSelectionModalMock = openSelectionModal as jest.Mock<
	typeof openSelectionModal
>;

const DEFAULT_PROPS = {
	changeMasterLayoutURL: '/change-master-layout',
	editMasterLayoutURL: '/edit-master-layout',
	isReadOnly: false,
	masterLayoutName: 'Initial Master',
	masterLayoutPageTemplateEntryERC: 'initial-erc',
	masterLayoutPageTemplateEntryScopeERC: '',
	masterLayoutPageTemplateEntryScopeName: '',
	portletNamespace: 'ns_',
};

describe('MasterLayoutConfiguration', () => {
	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('hides the edit master link when another master is selected', async () => {
		render(<MasterLayoutConfiguration {...DEFAULT_PROPS} />);

		expect(screen.getByLabelText('edit-master')).toHaveAttribute(
			'href',
			'/edit-master-layout'
		);

		await userEvent.click(screen.getByLabelText('change-master'));

		const [[{onSelect}]] = openSelectionModalMock.mock.calls;

		act(() => {
			onSelect({
				value: JSON.stringify({
					masterLayoutPageTemplateEntryERC: 'library-erc',
					masterLayoutPageTemplateEntryScopeERC: 'library-scope-erc',
					masterLayoutPageTemplateEntryScopeName: 'Library',
					name: 'Library Master',
				}),
			});
		});

		expect(screen.queryByLabelText('edit-master')).not.toBeInTheDocument();
	});
});
