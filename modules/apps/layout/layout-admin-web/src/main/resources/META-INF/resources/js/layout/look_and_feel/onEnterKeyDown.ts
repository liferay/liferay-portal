/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {KeyboardEvent} from 'react';

export default function onEnterKeyDown(callback: () => void) {
	return (event: KeyboardEvent) => {
		if (event.key === 'Enter') {
			event.preventDefault();

			callback();
		}
	};
}
