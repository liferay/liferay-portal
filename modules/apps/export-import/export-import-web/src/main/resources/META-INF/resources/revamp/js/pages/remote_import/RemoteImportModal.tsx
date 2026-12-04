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
import {sub} from 'frontend-js-web';
import React, {useEffect, useState} from 'react';

import {addRemoteImportProcess} from '../../services/remoteImportProcesses';
import {
	REMOTE_INSTANCE_NAMES_API_URL,
	getRemoteInstancesCount,
} from '../../services/remoteInstances';
import {RemoteInstance} from '../../types/remoteInstance';

type RemoteInstanceItem = Pick<RemoteInstance, 'id' | 'name'>;

const REMOTE_INSTANCES_FIELD_ID = 'remoteInstances';

export default function RemoteImportModal({
	closeModal,
	exportProcessId,
}: {
	closeModal: () => void;
	exportProcessId: number;
}) {
	const [errors, setErrors] = useState<string[]>([]);
	const [loading, setLoading] = useState(true);
	const [remoteInstancesCount, setRemoteInstancesCount] = useState(0);

	useEffect(() => {
		getRemoteInstancesCount().then((result) => {
			if (result.error !== null) {
				setErrors([result.error]);
			}
			else {
				setRemoteInstancesCount(result.data);
			}

			setLoading(false);
		});
	}, []);

	return (
		<Formik
			initialValues={{remoteInstances: [] as RemoteInstanceItem[]}}
			onSubmit={async (values, {setFieldValue}) => {
				const results = await Promise.all(
					values.remoteInstances.map(async (remoteInstance) => {
						const {error} = await addRemoteImportProcess(
							exportProcessId,
							remoteInstance.id
						);

						return {error, remoteInstance};
					})
				);

				const failedResults = results.flatMap(
					({error, remoteInstance}) =>
						error === null ? [] : [{error, remoteInstance}]
				);

				if (failedResults.length < results.length) {
					Liferay.Util.openToast({
						message:
							results.length - failedResults.length === 1
								? Liferay.Language.get(
										'the-remote-import-was-requested.-you-will-be-notified-when-it-starts-and-when-it-finishes'
									)
								: Liferay.Language.get(
										'the-remote-imports-were-requested.-you-will-be-notified-when-each-one-starts-and-when-it-finishes'
									),
						type: 'success',
					});
				}

				if (!failedResults.length) {
					closeModal();

					return;
				}

				setErrors(
					failedResults.map(({error, remoteInstance}) =>
						sub(
							Liferay.Language.get('x-colon-y'),
							remoteInstance.name,
							error
						)
					)
				);

				setFieldValue(
					'remoteInstances',
					failedResults.map(({remoteInstance}) => remoteInstance)
				);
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
						{loading && (
							<div className="py-4">
								<ClayLoadingIndicator />
							</div>
						)}

						{!!errors.length && (
							<ClayAlert
								displayType="danger"
								title={Liferay.Language.get('error')}
							>
								{errors.length === 1 ? (
									errors[0]
								) : (
									<ul className="mb-0 pl-3">
										{errors.map((error, index) => (
											<li key={index}>{error}</li>
										))}
									</ul>
								)}
							</ClayAlert>
						)}

						{!loading &&
							!remoteInstancesCount &&
							!errors.length && (
								<p className="text-secondary">
									{Liferay.Language.get(
										'no-remote-environments-have-been-added'
									)}
								</p>
							)}

						{!!remoteInstancesCount && (
							<FieldBase
								id={REMOTE_INSTANCES_FIELD_ID}
								label={Liferay.Language.get(
									'remote-environments'
								)}
								required
							>
								<ItemSelector<RemoteInstanceItem>
									allowDuplicateValues={false}
									apiURL={`${location.origin}${Liferay.ThemeDisplay.getPathContext()}${REMOTE_INSTANCE_NAMES_API_URL}`}
									clearAllTitle={Liferay.Language.get(
										'clear-all'
									)}
									closeButtonAriaLabel={Liferay.Language.get(
										'remove-x'
									)}
									id={REMOTE_INSTANCES_FIELD_ID}
									items={formik.values.remoteInstances}
									locator={{
										id: 'id',
										label: 'name',
										value: 'id',
									}}
									multiSelect
									onItemsChange={(
										remoteInstances: RemoteInstanceItem[]
									) => {
										setErrors([]);

										formik.setFieldValue(
											'remoteInstances',
											remoteInstances
										);
									}}
									placeholder={Liferay.Language.get(
										'select-remote-environments'
									)}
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
						)}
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
										!formik.values.remoteInstances.length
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
