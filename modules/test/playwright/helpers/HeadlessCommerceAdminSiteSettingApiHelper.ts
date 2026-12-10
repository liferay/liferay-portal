/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import getRandomString from '../utils/getRandomString';
import {ApiHelpers, DataApiHelpers} from './ApiHelpers';

type TMeasurementUnit = {
	id?: number;
	key?: string;
	name?: {[key: string]: string};
	primary?: boolean;
	priority?: number;
	rate?: number;
	type?: string;
};

export class HeadlessCommerceAdminSiteSettingApiHelper {
	readonly apiHelpers: ApiHelpers | DataApiHelpers;
	readonly basePath: string;

	constructor(apiHelpers: ApiHelpers | DataApiHelpers) {
		this.apiHelpers = apiHelpers;
		this.basePath = 'headless-commerce-admin-site-setting/v1.0';
	}

	async deleteMeasurementUnit(measurementUnitId: number) {
		return this.apiHelpers.delete(
			`${this.apiHelpers.baseUrl}${this.basePath}/measurement-units/${measurementUnitId}`
		);
	}

	async getMeasurementUnitsByType(
		measurementUnitType: string
	): Promise<{items: TMeasurementUnit[]}> {
		return this.apiHelpers.get(
			`${this.apiHelpers.baseUrl}${this.basePath}/measurement-units/by-type/${measurementUnitType}?pageSize=-1`
		);
	}

	async patchMeasurementUnit(
		measurementUnitId: number,
		measurementUnit: TMeasurementUnit
	) {
		return this.apiHelpers.patch(
			`${this.apiHelpers.baseUrl}${this.basePath}/measurement-units/${measurementUnitId}`,
			measurementUnit
		);
	}

	async postMeasurementUnit(
		measurementUnit: TMeasurementUnit
	): Promise<TMeasurementUnit> {
		measurementUnit = await this.apiHelpers.post(
			`${this.apiHelpers.baseUrl}${this.basePath}/measurement-units`,
			{
				data: {
					key: getRandomString(),
					name: {en_US: getRandomString()},
					priority: 0,
					rate: 1,
					...measurementUnit,
				},
			}
		);

		if (this.apiHelpers instanceof DataApiHelpers) {
			this.apiHelpers.data.push({
				id: measurementUnit.id,
				type: 'measurementUnit',
			});
		}

		return measurementUnit;
	}
}
