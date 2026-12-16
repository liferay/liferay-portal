/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {sub} from 'frontend-js-web';

import LaunchEntryService from '../../services/LaunchEntryService';
import {Launch} from '../../types/Launch';
import {LaunchEntry} from '../../types/LaunchEntry';
import {openErrorToast, openSuccessToast} from '../../utils/toasts';
import openLaunchItemSelectorModal from './openLaunchItemSelectorModal';

export interface AddToLaunchAsset {
	className: string;
	classPK: number;
	classVersion: string;
}

export interface AddToLaunchResult {
	launch: Launch;
	launchEntry: LaunchEntry;
}

let busy = false;

function selectLaunch(excludeLaunchIds: number[]): Promise<Launch | null> {
	return new Promise((resolve) => {
		openLaunchItemSelectorModal({
			excludeLaunchIds,
			onClose: () => resolve(null),
			onSelect: resolve,
		});
	});
}

export default async function openAddToLaunchModal(
	asset: AddToLaunchAsset
): Promise<AddToLaunchResult | null> {
	if (busy) {
		return null;
	}

	busy = true;

	try {
		const {data: excludeLaunchIds, error: listError} =
			await LaunchEntryService.getLaunchIdsForAsset(asset);

		if (listError) {
			openErrorToast(listError);

			return null;
		}

		const launch = await selectLaunch(excludeLaunchIds ?? []);

		if (!launch) {
			return null;
		}

		const {data: launchEntry, error} =
			await LaunchEntryService.postLaunchEntry({
				baseVersionKey: asset.classVersion,
				className: asset.className,
				classPK: asset.classPK,
				launchSetId: launch.id,
			});

		if (error) {
			openErrorToast(error);

			return null;
		}

		if (!launchEntry) {
			return null;
		}

		openSuccessToast(
			sub(Liferay.Language.get('the-item-was-added-to-x'), launch.name)
		);

		return {launch, launchEntry};
	}
	finally {
		busy = false;
	}
}
