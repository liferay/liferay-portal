/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayLink from '@clayui/link';
import {openToast} from 'frontend-js-components-web';
import {escapeHTML} from 'frontend-js-web';
import React from 'react';

import useLaunchEntrySummary from '../../hooks/useLaunchEntrySummary';
import openSelectLaunchEntryVersionModal from '../../modals/openSelectLaunchEntryVersionModal';
import LaunchEntryService from '../../services/LaunchEntryService';
import {LaunchEntry} from '../../types/LaunchEntry';

interface Props {
	getLaunchEntrySummaryURL: string;
	getLaunchEntryVersionsURL: string;
	itemData: LaunchEntry;
	loadData: () => void;
	portletNamespace: string;
	published: boolean;
}

export default function LaunchEntryBaseVersionRenderer({
	getLaunchEntrySummaryURL,
	getLaunchEntryVersionsURL,
	itemData,
	loadData,
	portletNamespace,
	published,
}: Props) {
	const launchEntrySummary = useLaunchEntrySummary(
		{...itemData, draftId: 0, versionKey: itemData.baseVersionKey},
		portletNamespace,
		getLaunchEntrySummaryURL
	);

	async function handleClick(event: React.MouseEvent) {
		event.preventDefault();

		const {data: launchEntryVersions, error} =
			await LaunchEntryService.getLaunchEntryVersions({
				className: itemData.className,
				classPK: itemData.classPK,
				portletNamespace,
				resourceURL: getLaunchEntryVersionsURL,
			});

		if (error) {
			openToast({
				message: escapeHTML(error),
				type: 'danger',
			});

			return;
		}

		if (!launchEntryVersions) {
			return;
		}

		openSelectLaunchEntryVersionModal({
			baseVersionKey: itemData.baseVersionKey,
			launchEntryVersions,
			onSelect: async (baseVersionKey) => {
				const {error} = await LaunchEntryService.rebaseLaunchEntry({
					baseVersionKey,
					className: itemData.className,
					classPK: itemData.classPK,
					id: itemData.id,
				});

				if (error) {
					openToast({
						message: escapeHTML(error),
						type: 'danger',
					});

					return;
				}

				loadData();
			},
		});
	}

	if (!launchEntrySummary) {
		return <span className="text-secondary">&mdash;</span>;
	}

	if (published) {
		return <span>{launchEntrySummary.version}</span>;
	}

	return (
		<ClayLink href="#" onClick={handleClick}>
			{launchEntrySummary.version}
		</ClayLink>
	);
}
