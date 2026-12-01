/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayAlert from '@clayui/alert';
import ClayButton from '@clayui/button';
import ClayLoadingIndicator from '@clayui/loading-indicator';
import ClayModal from '@clayui/modal';
import {ItemSelector} from '@liferay/frontend-js-item-selector-web';
import {Form, Formik} from 'formik';
import {FieldBase} from 'frontend-js-components-web';
import React, {useState} from 'react';

import {addRemoteImportProcess} from '../../services/remoteImportProcesses';
import {REMOTE_INSTANCE_NAMES_API_URL} from '../../services/remoteInstances';
import {RemoteInstance} from '../../types/remoteInstance';

type RemoteInstanceItem = Pick<RemoteInstance, 'id' | 'name'>;

const REMOTE_INSTANCE_FIELD_ID = 'remoteInstance';

export default function RemoteImportModal({
	closeModal,
	exportProcessId,
}: {
	closeModal: () => void;
	exportProcessId: number;
}) {
	const [error, setError] = useState<string | null>(null);

	return (
		<Formik
			initialValues={{remoteInstance: null as RemoteInstanceItem | null}}
			onSubmit={async (values) => {
				const {error} = await addRemoteImportProcess(
					exportProcessId,
					values.remoteInstance!.id
				);

				if (error !== null) {
					setError(error);

					return;
				}

				Liferay.Util.openToast({
					message: Liferay.Language.get(
						'the-remote-import-was-requested.-you-will-be-notified-when-it-starts-and-when-it-finishes'
					),
					type: 'success',
				});

				closeModal();
			}}
		>
			{(formik) => (
				<Form noValidate>
					<ClayModal.Header
						closeButtonAriaLabel={Liferay.Language.get('close')}
					>
						{Liferay.Language.get('execute-remote-import')}
					</ClayModal.Header>

					<ClayModal.Body>
						{error && (
							<ClayAlert
								displayType="danger"
								title={Liferay.Language.get('error')}
							>
								{error}
							</ClayAlert>
						)}

						<FieldBase
							id={REMOTE_INSTANCE_FIELD_ID}
							label={Liferay.Language.get('remote-environment')}
							required
						>
							<ItemSelector<RemoteInstanceItem>
								apiURL={`${location.origin}${REMOTE_INSTANCE_NAMES_API_URL}`}
								id={REMOTE_INSTANCE_FIELD_ID}
								items={
									formik.values.remoteInstance
										? [formik.values.remoteInstance]
										: []
								}
								locator={{
									id: 'id',
									label: 'name',
									value: 'id',
								}}
								onItemsChange={(
									remoteInstances: RemoteInstanceItem[]
								) => {
									setError(null);

									formik.setFieldValue(
										'remoteInstance',
										remoteInstances[0] ?? null
									);
								}}
							>
								{(remoteInstance: RemoteInstanceItem) => (
									<ItemSelector.Item
										key={remoteInstance.id}
										textValue={remoteInstance.name}
									>
										{remoteInstance.name}
									</ItemSelector.Item>
								)}
							</ItemSelector>
						</FieldBase>
					</ClayModal.Body>

					<ClayModal.Footer
						last={
							<ClayButton.Group spaced>
								<ClayButton
									displayType="secondary"
									onClick={closeModal}
									type="button"
								>
									{Liferay.Language.get('cancel')}
								</ClayButton>

								<ClayButton
									disabled={
										formik.isSubmitting ||
										!formik.values.remoteInstance
									}
									type="submit"
								>
									{formik.isSubmitting && (
										<span className="inline-item inline-item-before">
											<ClayLoadingIndicator size="xs" />
										</span>
									)}

									{Liferay.Language.get('execute')}
								</ClayButton>
							</ClayButton.Group>
						}
					/>
				</Form>
			)}
		</Formik>
	);
}
