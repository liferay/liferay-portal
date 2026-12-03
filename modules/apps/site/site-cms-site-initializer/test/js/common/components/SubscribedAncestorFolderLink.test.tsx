/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import SubscribedAncestorFolderLink from '../../../../src/main/resources/META-INF/resources/js/common/components/SubscribedAncestorFolderLink';

const clickLink = async (parentObjectEntryFolderId?: number, keys?: string) => {
	const user = userEvent.setup();

	render(
		<SubscribedAncestorFolderLink
			baseFolderViewURL="/view-folder/"
			subscribedAncestorFolder={{
				id: 1234,
				parentObjectEntryFolderId,
				title: 'Parent Folder',
			}}
		/>
	);

	const link = screen.getByRole('link', {name: 'Parent Folder'});

	link.addEventListener('click', (event) => event.preventDefault());

	if (keys) {
		await user.keyboard(keys);
	}

	await user.click(link);

	return link;
};

const getStoredFolder = () =>
	sessionStorage.getItem(
		'com.liferay.site.cms.site.initializer.selectedFolder'
	);

describe('SubscribedAncestorFolderLink', () => {
	afterEach(() => {
		sessionStorage.clear();
	});

	it('links to the folder that contains the subscribed folder and remembers the subscribed folder', async () => {
		const link = await clickLink(10);

		expect(link).toHaveAttribute('href', '/view-folder/10');

		expect(JSON.parse(getStoredFolder()!)).toEqual({
			id: 1234,
			parentObjectEntryFolderId: 10,
			title: 'Parent Folder',
		});
	});

	it('links to the subscribed folder when it has no parent folder', async () => {
		const link = await clickLink();

		expect(link).toHaveAttribute('href', '/view-folder/1234');

		expect(getStoredFolder()).toBeNull();
	});

	it('does not remember the subscribed folder when the link opens in a new tab', async () => {
		await clickLink(10, '{Control>}');

		expect(getStoredFolder()).toBeNull();
	});
});
