/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page} from '@playwright/test';

import {ApiHelpers} from '../../../../helpers/ApiHelpers';
import {captureAnalyticsEvents} from '../../../analytics-client-js/main/utils/captureAnalyticsEvents';
import {syncAnalyticsCloudViaAPI} from '../../../analytics-settings-web/main/utils/analytics-settings';

async function addTrackedLayout(
	apiHelpers: ApiHelpers,
	site: Site,
	title: string
) {
	const layout = await apiHelpers.jsonWebServicesLayout.addLayout({
		groupId: String(site.id),
		title,
	});

	return `/web${site.friendlyUrlPath}${layout.friendlyURL}`;
}

export async function setUpTrackedSite({
	analyticsChannel,
	apiHelpers,
	project,
	site,
}: {
	analyticsChannel: any;
	apiHelpers: ApiHelpers;
	project: any;
	site: Site;
}) {
	await syncAnalyticsCloudViaAPI({
		apiHelpers,
		channel: analyticsChannel,
		project,
		siteId: Number(site.id),
	});

	return [
		await addTrackedLayout(apiHelpers, site, 'MyPage1'),
		await addTrackedLayout(apiHelpers, site, 'MyPage2'),
		await addTrackedLayout(apiHelpers, site, 'MyPage3'),
	];
}

export function trackPageViewedEvents(page: Page) {
	const capturedEvents = captureAnalyticsEvents(page);

	return (title: string) =>
		capturedEvents.filter(
			(event) =>
				event.eventId === 'pageViewed' &&
				typeof event.context.title === 'string' &&
				event.context.title.includes(title)
		).length;
}
