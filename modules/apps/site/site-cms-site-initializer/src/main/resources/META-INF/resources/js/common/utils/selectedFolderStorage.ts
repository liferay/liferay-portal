/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {sessionStorage} from 'frontend-js-web';

const SELECTED_FOLDER_SESSION_KEY =
	'com.liferay.site.cms.site.initializer.selectedFolder';

export interface ISelectedFolder {
	id: number;
	parentObjectEntryFolderId: number;
	title: string;
}

export function storeSelectedFolder(selectedFolder: ISelectedFolder) {
	try {
		sessionStorage.setItem(
			SELECTED_FOLDER_SESSION_KEY,
			JSON.stringify(selectedFolder),
			sessionStorage.TYPES.NECESSARY
		);
	}
	catch {}
}

export function takeSelectedFolder(
	parentObjectEntryFolderId: number
): ISelectedFolder | null {
	try {
		const storedSelectedFolder = sessionStorage.getItem(
			SELECTED_FOLDER_SESSION_KEY,
			sessionStorage.TYPES.NECESSARY
		);

		sessionStorage.removeItem(SELECTED_FOLDER_SESSION_KEY);

		const selectedFolder: ISelectedFolder | null = storedSelectedFolder
			? JSON.parse(storedSelectedFolder)
			: null;

		return selectedFolder?.parentObjectEntryFolderId ===
			parentObjectEntryFolderId
			? selectedFolder
			: null;
	}
	catch {
		return null;
	}
}
