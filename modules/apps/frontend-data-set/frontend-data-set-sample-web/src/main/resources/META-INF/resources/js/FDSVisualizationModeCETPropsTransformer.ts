/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import type {
	IFrontendDataSetProps,
	IView,
} from '@liferay/frontend-data-set-web';

interface IFDSVisualizationModeCET {
	externalReferenceCode: string;
	icon: string;
	label: string;
	url: string;
}

type TViewSettings = Pick<
	IView,
	'configuration' | 'initialPaginationDelta' | 'schema' | 'showPagination'
>;

const DEFAULT_VIEW_SETTINGS: TViewSettings = {
	schema: {
		createdDate: 'dateCreated',
		description: 'description',
		modifiedDate: 'dateModified',
		title: 'title',
	},
};

// How each sample maps the sections it declares to the fields of the items,
// how it takes part in the pagination of the data set, and the configuration
// it reads. A sample that is not here gets the default settings, with the
// pagination of the data set.

const VIEW_SETTINGS: Record<string, TViewSettings> = {

	// The timeline loads more items on scroll, so the data set hides its own
	// pagination and gives it only the first page.

	'LXC:liferay-sample-fds-visualization-mode-1': {
		...DEFAULT_VIEW_SETTINGS,
		showPagination: false,
	},

	// The kanban board makes a column for each state of the items. With the
	// pagination hidden the data set shows only its first page, so this one is
	// as big as the sample, to fill the columns.

	'LXC:liferay-sample-fds-visualization-mode-2': {
		configuration: {columns: ['Backlog', 'Doing', 'Done']},
		initialPaginationDelta: 100,
		schema: {
			description: 'description',
			dueDate: 'date',
			priority: 'priority',
			status: 'state',
			title: 'title',
		},
		showPagination: false,
	},
};

export default function propsTransformer({
	additionalProps,
	views,
	...otherProps
}: IFrontendDataSetProps & {
	additionalProps?: {fdsVisualizationModeCETs?: IFDSVisualizationModeCET[]};
}): IFrontendDataSetProps {
	const fdsVisualizationModeCETs =
		additionalProps?.fdsVisualizationModeCETs ?? [];

	return {
		...otherProps,
		views: [
			...views,
			...fdsVisualizationModeCETs.map(
				({externalReferenceCode, icon, label, url}) => ({
					contentRenderer: 'clientExtension',
					contentRendererClientExtension: true,
					contentRendererModuleURL: `default from ${url}`,
					label,
					name: `clientExtension-${externalReferenceCode}`,
					thumbnail: icon,
					...(VIEW_SETTINGS[externalReferenceCode] ??
						DEFAULT_VIEW_SETTINGS),
				})
			),
		],
	};
}
