/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {openModal, openToast} from 'frontend-js-components-web';
import {sub} from 'frontend-js-web';

import DesignLibraryService from '../../services/DesignLibraryService';
import {ConfirmationMessage, EntryActions} from '../../types';

type DeletableEntry = {actions?: EntryActions};

export default function confirmAndDeleteEntriesAction<
	T extends DeletableEntry,
>({
	confirmationMessage: {
		bodyHTML,
		partialSuccessMessage,
		successMessage,
		title,
	},
	getErrorMessage,
	items,
	loadData,
}: {
	confirmationMessage: ConfirmationMessage;
	getErrorMessage?: (item: T, status: number) => string | undefined;
	items: T[];
	loadData?: () => void;
}) {
	return openModal({
		bodyHTML,
		buttons: [
			{
				autoFocus: true,
				displayType: 'secondary',
				label: Liferay.Language.get('cancel'),
				type: 'cancel',
			},
			{
				displayType: 'danger',
				label: Liferay.Language.get('delete'),
				onClick: async ({processClose}: {processClose: () => void}) => {
					processClose();

					const results = await Promise.allSettled(
						items.map((item) =>
							item.actions?.delete
								? DesignLibraryService.remove(
										item.actions.delete
									)
								: Promise.reject()
						)
					);

					const deletedCount = results.filter(
						(result) => result.status === 'fulfilled'
					).length;

					if (deletedCount === items.length) {
						openToast({message: successMessage, type: 'success'});
					}
					else if (deletedCount) {
						openToast({
							message: sub(
								partialSuccessMessage,
								deletedCount,
								items.length
							),
							type: 'warning',
						});
					}
					else {
						const errorMessages = new Set(
							results.map((result, index) =>
								result.status === 'rejected'
									? getErrorMessage?.(
											items[index],
											result.reason?.status
										)
									: undefined
							)
						);

						openToast({
							message:
								(errorMessages.size === 1 &&
									Array.from(errorMessages)[0]) ||
								Liferay.Language.get(
									'an-unexpected-error-occurred'
								),
							type: 'danger',
						});
					}

					if (deletedCount) {
						loadData?.();
					}
				},
			},
		],
		role: 'alert',
		status: 'danger',
		title,
	});
}
