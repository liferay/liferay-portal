/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {openToast} from 'frontend-js-components-web';
import {escapeHTML} from 'frontend-js-web';
import React from 'react';

import LaunchEntryService from '../services/LaunchEntryService';
import {LaunchEntry} from '../types/LaunchEntry';
import addLaunchEntryAction, {
	LaunchEntryManagerProps,
} from './actions/addLaunchEntryAction';
import LaunchEntryBaseVersionRenderer from './cell_renderers/LaunchEntryBaseVersionRenderer';
import LaunchEntryStatusRenderer from './cell_renderers/LaunchEntryStatusRenderer';
import LaunchEntrySummaryRenderer, {
	LaunchEntrySummaryField,
} from './cell_renderers/LaunchEntrySummaryRenderer';
import LaunchEntryTitleRenderer from './cell_renderers/LaunchEntryTitleRenderer';

interface AdditionalProps {
	getLaunchEntrySummaryURL: string;
	getLaunchEntryVersionsURL: string;
	itemSelectedEventName: string;
	launchEntryManagers: LaunchEntryManagerProps[];
	launchSetId: number;
	published: boolean;
	resolveLaunchEntryURL: string;
}

interface CreationMenu {
	primaryItems: Array<{[key: string]: unknown}>;
}

interface Props {
	additionalProps: AdditionalProps;
	creationMenu?: CreationMenu;
	portletNamespace: string;
	[key: string]: unknown;
}

export default function LaunchEntriesFDSPropsTransformer({
	additionalProps,
	creationMenu,
	portletNamespace,
	...props
}: Props) {
	const summaryCellProps = {
		getLaunchEntrySummaryURL: additionalProps.getLaunchEntrySummaryURL,
		portletNamespace,
	};

	return {
		...props,
		additionalProps,
		creationMenu: creationMenu && {
			...creationMenu,
			primaryItems: creationMenu.primaryItems.map(
				(primaryItem, index) => ({
					...primaryItem,
					onClick: ({loadData}: {loadData: () => void}) =>
						addLaunchEntryAction({
							itemSelectedEventName:
								additionalProps.itemSelectedEventName,
							launchEntryManager:
								additionalProps.launchEntryManagers[index],
							launchSetId: additionalProps.launchSetId,
							onAdd: loadData,
							portletNamespace,
							resolveLaunchEntryURL:
								additionalProps.resolveLaunchEntryURL,
						}),
				})
			),
		},
		customRenderers: {
			tableCell: [
				{
					component: (cellProps: {itemData: LaunchEntry}) => (
						<LaunchEntryTitleRenderer
							{...cellProps}
							{...summaryCellProps}
						/>
					),
					name: 'launchEntryTitle',
					type: 'internal',
				},
				{
					component: (cellProps: {
						itemData: LaunchEntry;
						loadData: () => void;
					}) => (
						<LaunchEntryBaseVersionRenderer
							{...cellProps}
							getLaunchEntrySummaryURL={
								additionalProps.getLaunchEntrySummaryURL
							}
							getLaunchEntryVersionsURL={
								additionalProps.getLaunchEntryVersionsURL
							}
							portletNamespace={portletNamespace}
							published={additionalProps.published}
						/>
					),
					name: 'launchEntryBaseVersion',
					type: 'internal',
				},
				...(
					['author', 'modified', 'space', 'type', 'version'] as const
				).map((field: LaunchEntrySummaryField) => ({
					component: (cellProps: {itemData: LaunchEntry}) => (
						<LaunchEntrySummaryRenderer
							{...cellProps}
							{...summaryCellProps}
							field={field}
						/>
					),
					name: `launchEntry${field[0].toUpperCase()}${field.slice(1)}`,
					type: 'internal',
				})),
				{
					component: (cellProps: {itemData: LaunchEntry}) => (
						<LaunchEntryStatusRenderer
							{...cellProps}
							{...summaryCellProps}
						/>
					),
					name: 'launchEntryStatus',
					type: 'internal',
				},
			],
		},
		onActionDropdownItemClick({
			action,
			itemData,
			loadData,
		}: {
			action: {data?: {id?: string}};
			itemData: LaunchEntry;
			loadData: () => void;
		}) {
			if (action?.data?.id !== 'delete') {
				return;
			}

			LaunchEntryService.deleteLaunchEntry(itemData.id).then(
				({error}) => {
					if (error) {
						openToast({
							message: escapeHTML(error),
							type: 'danger',
						});

						return;
					}

					loadData();
				}
			);
		},
		portletNamespace,
	};
}
