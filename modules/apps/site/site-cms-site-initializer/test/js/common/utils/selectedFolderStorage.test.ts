/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	storeSelectedFolder,
	takeSelectedFolder,
} from '../../../../src/main/resources/META-INF/resources/js/common/utils/selectedFolderStorage';

describe('selectedFolderStorage', () => {
	const selectedFolder = {
		id: 1234,
		parentObjectEntryFolderId: 10,
		title: 'Brand Assets',
	};

	afterEach(() => {
		sessionStorage.clear();
	});

	it('takes the stored folder only once', () => {
		storeSelectedFolder(selectedFolder);

		expect(takeSelectedFolder(10)).toEqual(selectedFolder);

		expect(takeSelectedFolder(10)).toBeNull();
	});

	it('discards the stored folder in another folder', () => {
		storeSelectedFolder(selectedFolder);

		expect(takeSelectedFolder(20)).toBeNull();

		expect(takeSelectedFolder(10)).toBeNull();
	});
});
