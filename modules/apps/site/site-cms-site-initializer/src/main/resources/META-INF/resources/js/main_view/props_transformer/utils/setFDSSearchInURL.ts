/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	getConfigParamName,
	serializeFDSConfig,
} from '@liferay/frontend-data-set-web';

export default function setFDSSearchInURL(fdsName: string, search: string) {
	const searchParams = new URLSearchParams(window.location.search);

	searchParams.set(
		getConfigParamName(fdsName),
		serializeFDSConfig({q: search})
	);

	window.history.replaceState(
		window.history.state,
		'',
		`${window.location.pathname}?${searchParams}`
	);
}
