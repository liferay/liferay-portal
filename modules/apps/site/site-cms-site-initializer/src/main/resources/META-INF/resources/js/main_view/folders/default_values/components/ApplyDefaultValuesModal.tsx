/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayAlert from '@clayui/alert';
import ClayButton from '@clayui/button';
import {ClayRadio, ClayRadioGroup} from '@clayui/form';
import ClayModal, {useModal} from '@clayui/modal';
import {sub} from 'frontend-js-web';
import React, {useState} from 'react';

export default function ApplyDefaultValuesModal({
	changedFieldLabels,
	fieldLabels,
	folderName,
	onApply,
	onCloseModal,
}: {
	changedFieldLabels: string[];
	fieldLabels: string[];
	folderName: string;
	onApply: (overrideAll: boolean) => void;
	onCloseModal: () => void;
}) {
	const {observer, onClose} = useModal({onClose: onCloseModal});
	const [overrideAll, setOverrideAll] = useState<boolean>(false);

	return (
		<ClayModal observer={observer}>
			<ClayModal.Header>
				{sub(
					Liferay.Language.get(
						'apply-default-values-to-items-inside-x'
					),
					folderName
				)}
			</ClayModal.Header>

			<ClayModal.Body>
				<h2 className="border-bottom font-weight-semi-bold pb-2 text-2 text-secondary text-uppercase">
					{Liferay.Language.get('what-items-inside-get')}
				</h2>

				<ClayAlert displayType="info">
					{sub(
						Liferay.Language.get(
							'items-get-all-the-default-values-set-in-x,-not-only-the-ones-you-just-changed-x'
						),
						<strong key="folderName">{folderName}</strong>,
						fieldLabels.join(', ')
					)}
				</ClayAlert>

				{changedFieldLabels.length ? (
					<>
						<p className="mb-1 text-secondary">
							{sub(
								Liferay.Language.get('you-changed-x-fields'),
								changedFieldLabels.length
							)}
						</p>

						<ul className="text-secondary">
							{changedFieldLabels.map((changedFieldLabel) => (
								<li key={changedFieldLabel}>
									{changedFieldLabel}
								</li>
							))}
						</ul>
					</>
				) : (
					<p className="text-secondary">
						{Liferay.Language.get(
							'nothing-changed-since-the-last-save'
						)}
					</p>
				)}

				<h2 className="border-bottom font-weight-semi-bold mt-4 pb-2 text-2 text-secondary text-uppercase">
					{Liferay.Language.get('which-items')}
				</h2>

				<ClayRadioGroup
					name="overrideAll"
					onChange={(value) => setOverrideAll(value === 'all')}
					value={overrideAll ? 'all' : 'matching'}
				>
					<ClayRadio
						label={Liferay.Language.get(
							'only-values-that-match-the-current-defaults'
						)}
						value="matching"
					/>

					<ClayRadio
						label={Liferay.Language.get(
							'all-values,-including-overridden-ones'
						)}
						value="all"
					/>
				</ClayRadioGroup>

				{overrideAll && (
					<ClayAlert
						className="mt-3"
						displayType="warning"
						title={Liferay.Language.get('warning-colon')}
						variant="feedback"
					>
						<span className="component-text">
							{Liferay.Language.get(
								'overridden-values-will-be-replaced-by-the-default-values-of-this-folder'
							)}
						</span>
					</ClayAlert>
				)}

				<ClayAlert
					className="mt-3"
					displayType="info"
					variant="feedback"
				>
					{Liferay.Language.get(
						'subfolders-that-set-their-own-value-for-these-fields-keep-it,-and-so-do-the-items-inside-them'
					)}
				</ClayAlert>
			</ClayModal.Body>

			<ClayModal.Footer
				last={
					<ClayButton.Group spaced>
						<ClayButton displayType="secondary" onClick={onClose}>
							{Liferay.Language.get('cancel')}
						</ClayButton>

						<ClayButton
							onClick={() => {
								onApply(overrideAll);

								onClose();
							}}
						>
							{Liferay.Language.get('apply')}
						</ClayButton>
					</ClayButton.Group>
				}
			/>
		</ClayModal>
	);
}
