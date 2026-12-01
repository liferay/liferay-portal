/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {liferayConfig} from '../../liferay.config';
import {ApiHelpers} from '../ApiHelpers';

export class JSONWebServicesAssetEntryApiHelper {
	readonly apiHelpers: ApiHelpers;
	readonly basePath: string;

	constructor(apiHelpers: ApiHelpers) {
		this.apiHelpers = apiHelpers;
		this.basePath = '/api/jsonws/assetentry';
	}

	async getEntry({
		className,
		classPK,
	}: {
		className: string;
		classPK: string;
	}): Promise<AssetEntry> {
		const urlSearchParams = new URLSearchParams();

		urlSearchParams.append('className', className);
		urlSearchParams.append('classPK', classPK);

		return await this.apiHelpers.post(
			`${liferayConfig.environment.baseUrl}${this.basePath}/get-entry`,
			{
				data: urlSearchParams.toString(),
				failOnStatusCode: true,
				headers: await this.apiHelpers.getJSONWebServicesHeaders(),
			}
		);
	}
}
