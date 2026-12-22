/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {liferayConfig} from '../../liferay.config';
import getRandomString from '../../utils/getRandomString';
import {ApiHelpers} from '../ApiHelpers';

type CommerceShippingFixedOption = {
	commerceShippingFixedOptionId: number;
	commerceShippingMethodId: number;
};

type CommerceShippingMethod = {
	commerceShippingMethodId: number;
	engineKey: string;
	groupId: number;
};

export class JSONWebServicesCommerceShippingMethodApiHelper {
	readonly apiHelpers: ApiHelpers;

	constructor(apiHelpers: ApiHelpers) {
		this.apiHelpers = apiHelpers;
	}

	async addCommerceShippingFixedOption(
		commerceShippingMethod: CommerceShippingMethod,
		name: string
	): Promise<CommerceShippingFixedOption> {
		const urlSearchParams = new URLSearchParams();

		urlSearchParams.append(
			'groupId',
			String(commerceShippingMethod.groupId)
		);
		urlSearchParams.append(
			'commerceShippingMethodId',
			String(commerceShippingMethod.commerceShippingMethodId)
		);
		urlSearchParams.append('amount', '0');
		urlSearchParams.append('-descriptionMap', '');
		urlSearchParams.append('key', getRandomString().toLowerCase());
		urlSearchParams.append('nameMap', JSON.stringify({en_US: name}));
		urlSearchParams.append('priority', '1');

		return this.apiHelpers.post(
			`${liferayConfig.environment.baseUrl}/api/jsonws/commerce.commerceshippingfixedoption/add-commerce-shipping-fixed-option`,
			{
				data: urlSearchParams.toString(),
				failOnStatusCode: true,
				headers: await this.apiHelpers.getJSONWebServicesHeaders(),
			}
		);
	}

	async addCommerceShippingMethod(
		engineKey: string,
		groupId: number,
		name: string
	): Promise<CommerceShippingMethod> {
		const urlSearchParams = new URLSearchParams();

		urlSearchParams.append('externalReferenceCode', getRandomString());
		urlSearchParams.append('groupId', String(groupId));
		urlSearchParams.append('nameMap', JSON.stringify({en_US: name}));
		urlSearchParams.append('-descriptionMap', '');
		urlSearchParams.append('active', 'true');
		urlSearchParams.append('engineKey', engineKey);
		urlSearchParams.append('-imageFile', '');
		urlSearchParams.append('priority', '1');
		urlSearchParams.append('trackingURL', '');

		return this.apiHelpers.post(
			`${liferayConfig.environment.baseUrl}/api/jsonws/commerce.commerceshippingmethod/add-commerce-shipping-method`,
			{
				data: urlSearchParams.toString(),
				failOnStatusCode: true,
				headers: await this.apiHelpers.getJSONWebServicesHeaders(),
			}
		);
	}
}
