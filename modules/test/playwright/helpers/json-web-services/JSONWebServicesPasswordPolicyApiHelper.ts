/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {liferayConfig} from '../../liferay.config';
import {ApiHelpers, DataApiHelpers} from '../ApiHelpers';

type TPasswordPolicy = {
	name: string;
	passwordPolicyId: string;
};

export class JSONWebServicesPasswordPolicyApiHelper {
	readonly apiHelpers: ApiHelpers | DataApiHelpers;
	readonly basePath: string;

	constructor(apiHelpers: ApiHelpers | DataApiHelpers) {
		this.apiHelpers = apiHelpers;
		this.basePath = '/api/jsonws/passwordpolicy';
	}

	async addPasswordPolicy(name: string): Promise<TPasswordPolicy> {
		const urlSearchParams = new URLSearchParams({
			allowDictionaryWords: 'true',
			changeRequired: 'false',
			changeable: 'true',
			checkSyntax: 'false',
			description: '',
			expireable: 'false',
			graceLimit: '0',
			history: 'false',
			historyCount: '6',
			lockout: 'false',
			lockoutDuration: '0',
			maxAge: '0',
			maxFailure: '3',
			minAge: '0',
			minAlphanumeric: '0',
			minLength: '6',
			minLowerCase: '0',
			minNumbers: '0',
			minSymbols: '0',
			minUpperCase: '0',
			name,
			regex: '',
			resetFailureCount: '600',
			resetTicketMaxAge: '86400',
			warningTime: '0',
		});

		const passwordPolicy: TPasswordPolicy = await this.apiHelpers.post(
			`${liferayConfig.environment.baseUrl}${this.basePath}/add-password-policy`,
			{
				data: urlSearchParams.toString(),
				failOnStatusCode: true,
				headers: await this.apiHelpers.getJSONWebServicesHeaders(),
			}
		);

		if (this.apiHelpers instanceof DataApiHelpers) {
			this.apiHelpers.data.push({
				id: passwordPolicy.passwordPolicyId,
				type: 'passwordPolicy',
			});
		}

		return passwordPolicy;
	}

	async deletePasswordPolicy(passwordPolicyId: string) {
		const urlSearchParams = new URLSearchParams();

		urlSearchParams.append('passwordPolicyId', passwordPolicyId);

		return this.apiHelpers.post(
			`${liferayConfig.environment.baseUrl}${this.basePath}/delete-password-policy`,
			{
				data: urlSearchParams.toString(),
				failOnStatusCode: true,
				headers: await this.apiHelpers.getJSONWebServicesHeaders(),
			}
		);
	}
}
