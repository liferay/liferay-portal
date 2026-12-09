/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayModal, {useModal} from '@clayui/modal';
import {sub} from 'frontend-js-web';
import React from 'react';

export default function RemoveFieldModal({
	fieldLabel,
	onCloseModal,
	onRemove,
	parentFolderName,
}: {
	fieldLabel: string;
	onCloseModal: () => void;
	onRemove: () => void;
	parentFolderName?: string;
}) {
	const {observer, onClose} = useModal({onClose: onCloseModal});

	return (
		<ClayModal observer={observer} role="alertdialog" status="warning">
			<ClayModal.Header>
				{sub(Liferay.Language.get('remove-x-field'), fieldLabel)}
			</ClayModal.Header>

			<ClayModal.Body>
				<p className="mb-0">
					{parentFolderName
						? sub(
								Liferay.Language.get(
									'entries-already-inside-keep-their-x-value.-new-entries-will-get-the-default-of-x'
								),
								fieldLabel,
								parentFolderName
							)
						: sub(
								Liferay.Language.get(
									'entries-already-inside-keep-their-x-value.-new-entries-will-not-get-a-default-x'
								),
								fieldLabel
							)}
				</p>
			</ClayModal.Body>

			<ClayModal.Footer
				last={
					<ClayButton.Group spaced>
						<ClayButton displayType="secondary" onClick={onClose}>
							{Liferay.Language.get('cancel')}
						</ClayButton>

						<ClayButton
							displayType="warning"
							onClick={() => {
								onRemove();

								onClose();
							}}
						>
							{Liferay.Language.get('remove')}
						</ClayButton>
					</ClayButton.Group>
				}
			/>
		</ClayModal>
	);
}
