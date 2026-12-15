/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {fetch} from 'frontend-js-web';

import {AssetLibraryResponse, Site, SiteResponse} from '../item_selector/types';

const sitesPromises = new Map<number | undefined, Promise<Site[]>>();

// Exported for tests.

export function clearSitesCache(): void {
	sitesPromises.clear();
}

export function fetchSites(groupId?: number): Promise<Site[]> {
	if (!sitesPromises.has(groupId)) {
		sitesPromises.set(groupId, doFetchSites(groupId));
	}

	return sitesPromises.get(groupId)!;
}

async function doFetchSites(groupId?: number): Promise<Site[]> {
	try {
		const companyGroupId = Number(
			(
				Liferay.ThemeDisplay as unknown as {
					getCompanyGroupId: () => number;
				}
			).getCompanyGroupId()
		);

		const [sitesResult, assetLibrariesResult] = await Promise.allSettled([
			fetch(
				'/o/headless-admin-user/v1.0/my-user-account/sites?pageSize=200'
			),
			fetch(
				`/o/headless-asset-library/v1.0/asset-libraries?${new URLSearchParams(
					{
						filter: "type eq 'AssetLibrary'",
						nestedFields: 'connectedSites',
						pageSize: '200',
					}
				)}`
			),
		]);

		const sitesData: Record<string, unknown> | null =
			sitesResult.status === 'fulfilled' && sitesResult.value.ok
				? await sitesResult.value.json()
				: null;

		const assetLibrariesData: Record<string, unknown> | null =
			assetLibrariesResult.status === 'fulfilled' &&
			assetLibrariesResult.value.ok
				? await assetLibrariesResult.value.json()
				: null;

		const sites = (sitesData?.items ?? []) as SiteResponse[];

		const assetLibraries = (assetLibrariesData?.items ??
			[]) as AssetLibraryResponse[];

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
			...assetLibraries
				.filter(({connectedSites}) => {
					if (groupId === undefined) {
						return true;
					}

					return connectedSites?.some(
						(site) => site.siteId === groupId
					);
				})
				.map(({name, siteId}) => ({
					id: siteId,
					kind: 'assetLibrary' as const,
					name,
				})),
		];
	}
	catch {
		clearSitesCache();

		return [];
	}
}
