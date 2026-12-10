/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {liferayConfig} from '../../liferay.config';
import {ApiHelpers} from '../ApiHelpers';

type CommerceChannel = {
	commerceChannelId: number;
	companyId: string;
	name: string;
	siteGroupId: number;
	type: string;
};

export class JSONWebServicesCommerceChannelApiHelper {
	readonly apiHelpers: ApiHelpers;
	readonly basePath: string;

	constructor(apiHelpers: ApiHelpers) {
		this.apiHelpers = apiHelpers;
		this.basePath = '/api/jsonws/commerce.commercechannel';
	}

	async getCommerceChannel(
		commerceChannelId: number
	): Promise<CommerceChannel> {
		const urlSearchParams = new URLSearchParams();

		urlSearchParams.append('commerceChannelId', String(commerceChannelId));

		return this.apiHelpers.post(
			`${liferayConfig.environment.baseUrl}${this.basePath}/get-commerce-channel`,
			{
				data: urlSearchParams.toString(),
				failOnStatusCode: true,
				headers: await this.apiHelpers.getJSONWebServicesHeaders(),
			}
		);
	}

	async updateCommerceChannelCurrencyCode(
		commerceChannel: CommerceChannel,
		commerceCurrencyCode: string
	): Promise<CommerceChannel> {
		const urlSearchParams = new URLSearchParams();

		urlSearchParams.append(
			'commerceChannelId',
			String(commerceChannel.commerceChannelId)
		);
		urlSearchParams.append('accountEntryId', '0');
		urlSearchParams.append(
			'siteGroupId',
			String(commerceChannel.siteGroupId)
		);
		urlSearchParams.append('name', commerceChannel.name);
		urlSearchParams.append('type', commerceChannel.type);
		urlSearchParams.append('-typeSettingsUnicodeProperties', '');
		urlSearchParams.append('commerceCurrencyCode', commerceCurrencyCode);
		urlSearchParams.append('priceDisplayType', 'tax-excluded');
		urlSearchParams.append('discountsTargetNetPrice', 'true');

		return this.apiHelpers.post(
			`${liferayConfig.environment.baseUrl}${this.basePath}/update-commerce-channel`,
			{
				data: urlSearchParams.toString(),
				failOnStatusCode: true,
				headers: await this.apiHelpers.getJSONWebServicesHeaders(),
			}
		);
	}
}
