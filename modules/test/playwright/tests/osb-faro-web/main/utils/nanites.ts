/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page} from '@playwright/test';

import {ApiHelpers} from '../../../../helpers/ApiHelpers';

export enum Nanites {
	AccountLifecycleNanite = 'AccountLifecycleNanite',
	UpdateMembershipsNanite = 'UpdateMembershipsNanite',
	ClearChannelsNanite = 'ClearChannelsNanite',
	DataControlNanite = 'DataControlNanite',
	DataExportNanite = 'DataExportNanite',
	DeleteChannelsNanite = 'DeleteChannelsNanite',
	ExperimentNanite = 'ExperimentNanite',
}

export async function runNanites({
	apiHelpers,
	naniteNames,
	page,
}: {
	apiHelpers: ApiHelpers;
	naniteNames: Nanites[];
	page: Page;
}) {
	await apiHelpers.jsonWebServicesOSBAsah.runNanites(naniteNames);
	await page.waitForTimeout(10000);
}
