/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {openSelectionModal} from 'frontend-js-components-web';

import LaunchEntryService from '../../services/LaunchEntryService';
import getSelectedItemData from '../../utils/getSelectedItemData';
import {openErrorToast} from '../../utils/toasts';

export interface LaunchEntryManagerProps {
	className: string;
	itemSelectorURL: string;
	label: string;
}

export default function addLaunchEntryAction({
	itemSelectedEventName,
	launchEntryManager,
	launchSetId,
	onAdd,
	portletNamespace,
	resolveLaunchEntryURL,
}: {
	itemSelectedEventName: string;
	launchEntryManager: LaunchEntryManagerProps;
	launchSetId: number;
	onAdd: () => void;
	portletNamespace: string;
	resolveLaunchEntryURL: string;
}) {
	openSelectionModal({
		onSelect: async (selectedItem: unknown) => {
			const {data: item, error: resolveError} =
				await LaunchEntryService.resolveLaunchEntry({
					className: launchEntryManager.className,
					portletNamespace,
					resourceURL: resolveLaunchEntryURL,
					selectedItemData: getSelectedItemData(selectedItem),
				});

			if (resolveError) {
				openErrorToast(resolveError);

				return;
			}

			if (!item) {
				return;
			}

			const {data: launchEntries, error: listError} =
				await LaunchEntryService.getLaunchEntries({
					className: launchEntryManager.className,
					classPK: item.classPK,
					launchSetId,
				});

			if (listError) {
				openErrorToast(listError);

				return;
			}

			if (launchEntries?.length) {
				openErrorToast(
					Liferay.Language.get('this-item-is-already-in-the-launch')
				);

				return;
			}

			const {error} = await LaunchEntryService.postLaunchEntry({
				baseVersionKey: item.baseVersionKey,
				className: launchEntryManager.className,
				classPK: item.classPK,
				launchSetId,
			});

			if (error) {
				openErrorToast(error);

				return;
			}

			onAdd();
		},
		selectEventName: itemSelectedEventName,
		title: launchEntryManager.label,
		url: launchEntryManager.itemSelectorURL,
	});
}
