/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Analytics} from '../types';
import {ANALYTICS_CLIENT_VERSION} from '../utils/constants';

/**
 * Updates context with the version of the SDK
 */
function sdk(request: {context: Analytics.Context}) {
	request.context.sdkVersion = ANALYTICS_CLIENT_VERSION;

	return request;
}

export {sdk};
export default sdk;
