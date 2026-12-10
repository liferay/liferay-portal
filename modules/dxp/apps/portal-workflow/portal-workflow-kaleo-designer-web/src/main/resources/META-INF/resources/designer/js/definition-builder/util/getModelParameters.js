/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {retrieveModelProviderModelParameters} from './fetchUtil';

export default function getModelParameters(modelProvider) {
	return retrieveModelProviderModelParameters(modelProvider)
		.then((response) => (response.ok ? response.json() : {}))
		.then(({items = []}) => items)
		.catch(() => []);
}
