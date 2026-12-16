/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	EConfigInURLBehavior,
	IFrontendDataSetProps,
} from '@liferay/frontend-data-set-web';
import {openItemSelectorModal} from '@liferay/frontend-js-item-selector-web';

import LaunchStatusRenderer from '../../props_transformer/cell_renderers/LaunchStatusRenderer';
import {Launch} from '../../services/launches';
import {WORKFLOW_STATUS} from '../../utils/constants';

const LAUNCH_ITEM_SELECTOR_VIEWS: IFrontendDataSetProps['views'] = [
	{
		contentRenderer: 'table',
		label: Liferay.Language.get('table'),
		name: 'table',
		schema: {
			fields: [
				{
					fieldName: 'name',
					label: Liferay.Language.get('name'),
					sortable: true,
				},
				{
					fieldName: 'description',
					label: Liferay.Language.get('description'),
				},
				{
					contentRenderer: 'launchStatus',
					fieldName: 'status',
					label: Liferay.Language.get('status'),
				},
				{
					contentRenderer: 'dateTime',
					fieldName: 'scheduledDate',
					label: Liferay.Language.get('scheduled-date'),
				},
			],
		},
	},
];

const LAUNCH_SETS_API_URL = '/o/launch-sets';

function getAPIURL(excludeLaunchIds: number[]): string {
	let filter = `status in (${WORKFLOW_STATUS.DRAFT}, ${WORKFLOW_STATUS.SCHEDULED})`;

	if (excludeLaunchIds.length) {
		filter += ` and not (id in (${excludeLaunchIds
			.map((launchId) => `'${launchId}'`)
			.join(', ')}))`;
	}

	return `${LAUNCH_SETS_API_URL}?filter=${encodeURIComponent(filter)}`;
}

export default function openLaunchItemSelectorModal({
	excludeLaunchIds = [],
	onClose,
	onSelect,
}: {
	excludeLaunchIds?: number[];
	onClose?: () => void;
	onSelect: (launch: Launch) => void;
}): void {
	openItemSelectorModal<Launch>({
		apiURL: getAPIURL(excludeLaunchIds),
		confirmButtonLabel: Liferay.Language.get('add-to-launch'),
		fdsProps: {
			configInURLBehavior: EConfigInURLBehavior.OFF,
			customRenderers: {
				tableCell: [
					{
						component: LaunchStatusRenderer,
						name: 'launchStatus',
						type: 'internal',
					},
				],
			},
			emptyState: {
				description: Liferay.Language.get(
					'there-are-no-launches-available-for-this-item.-go-to-applications-launches-to-create-one'
				),
				image: '/states/empty_state.svg',
				title: Liferay.Language.get('no-launches-available'),
			},
			id: 'launchItemSelector',
			pagination: {
				deltas: [{label: 20}, {label: 40}, {label: 60}],
				initialDelta: 20,
			},
			sorts: [
				{
					direction: 'asc',
					key: 'name',
					label: Liferay.Language.get('name'),
				},
				{
					direction: 'desc',
					key: 'dateModified',
					label: Liferay.Language.get('last-modified'),
				},
			],
			views: LAUNCH_ITEM_SELECTOR_VIEWS,
		},
		itemTypeLabel: Liferay.Language.get('launch'),
		items: [],
		locator: {
			id: 'id',
			label: 'name',
			value: 'id',
		},
		multiSelect: false,
		onClose,
		onItemsChange: (launches: Launch[]) => {
			if (launches.length) {
				onSelect(launches[0]);
			}
		},
		size: 'lg',
	});
}
