/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {fetch} from 'frontend-js-web';

import {Site, SiteResponse} from '../item_selector/types';

let sitesPromise: Promise<Site[]> | null = null;

// Exported for tests.

export function clearSitesCache(): void {
	sitesPromise = null;
}

export function fetchSites(): Promise<Site[]> {
	if (!sitesPromise) {
		sitesPromise = doFetchSites();
	}

	return sitesPromise;
}

async function doFetchSites(): Promise<Site[]> {
	try {
		const companyGroupId = Number(
			(
				Liferay.ThemeDisplay as unknown as {
					getCompanyGroupId: () => number;
				}
			).getCompanyGroupId()
		);

		const response = await fetch(
			'/o/headless-admin-user/v1.0/my-user-account/sites?pageSize=200'
		);

		const data: Record<string, unknown> | null = response.ok
			? await response.json()
			: null;

		const sites = (data?.items ?? []) as SiteResponse[];

		return [
			...sites
				.filter(({id}) => id !== companyGroupId)
				.map(({descriptiveName, id, name}) => ({
					id,
					kind: 'site' as const,
					name: descriptiveName || name,
				})),
			{
				id: companyGroupId,
				kind: 'global' as const,
				name: Liferay.Language.get('global'),
			},
		];
	}
	catch {
		sitesPromise = null;

		return [];
	}
}
