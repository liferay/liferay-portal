/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayAlert from '@clayui/alert';
import {Form, Formik, FormikValues} from 'formik';
import {sub} from 'frontend-js-web';
import React, {useEffect, useRef, useState} from 'react';

import DataSelection from '../../components/DataSelection';
import Footer from '../../components/Footer';
import {PageTreeModalConfiguration} from '../../components/PageTreeModal';
import SectionHeader from '../../components/SectionHeader';
import Setup from '../../components/Setup';
import {DateFilterValues, Range} from '../../components/date_filter';
import {ContentSelection} from '../../components/forms/content_selector/ContentSelector';
import {
	FormikFieldCheckbox,
	FormikFieldText,
} from '../../components/forms/formik';
import {usePreview} from '../../hooks/usePreview';
import {deleteScheduledPublishProcess} from '../../services/deleteScheduledPublishProcess';
import {getScheduledPublishProcess} from '../../services/getScheduledPublishProcess';
import {postPublishProcess} from '../../services/postPublishProcess';
import {postScheduledPublishProcess} from '../../services/postScheduledPublishProcess';
import {
	PublishProcessRequest,
	RemoteConnection,
} from '../../types/exportImportProcess';
import {
	getSelectedDeletionCount,
	getSelectedItemsCount,
	toPortletDataHandlerSections,
	toProcessRequestFlags,
	withSelectedLayoutSetCount,
} from '../../utils/contentSelection';
import {toWallClockDateTime, toZonedDate} from '../../utils/dateTime';
import {getProcessFormErrors} from '../../utils/getProcessFormErrors';
import {navigateToProcesses} from '../../utils/navigateToProcesses';
import {toContentSelection} from '../../utils/toContentSelection';
import {toDateFilterValues} from '../../utils/toDateFilterValues';
import {toPortletDataHandlers} from '../../utils/toPortletDataHandlers';
import {FormikFieldPublishScheduler} from './components/scheduler/FormikFieldPublishScheduler';
import {
	fromCronExpression,
	toCronExpression,
} from './components/scheduler/cron';
import {ScheduleValues, TimeZoneOption} from './components/scheduler/types';
import {
	getInitialScheduleValues,
	getScheduleValuesErrors,
	hasEndDate,
} from './components/scheduler/utils';

type PublishFormValues = {
	contentSelection: ContentSelection | null | undefined;
	dateFilterValues: DateFilterValues;
	deletions: boolean;
	name: string;
	permissions: boolean;
	remoteConnection: RemoteConnection | undefined;
	scheduleValues: ScheduleValues;
};

function getActionButtonLabel(remote: boolean, scheduled: boolean) {
	if (remote) {
		return scheduled
			? Liferay.Language.get('schedule-publication-to-remote-live')
			: Liferay.Language.get('publish-to-remote-live');
	}

	return scheduled
		? Liferay.Language.get('schedule-publication-to-live')
		: Liferay.Language.get('publish-to-live');
}

export function NewPublish({
	backURL,
	commentsAndRatingsEnabled = false,
	defaultScheduled = false,
	pageTreeModalConfiguration,
	processesBackURL,
	publishPreviewAPIURL,
	publishProcessAPIURL,
	remote = false,
	remoteConnection,
	scheduledBackURL,
	scheduledPublishProcessAPIURL,
	scheduledPublishProcessId,
	timeZoneId,
	timeZones,
}: {
	backURL: string;
	commentsAndRatingsEnabled?: boolean;
	defaultScheduled?: boolean;
	pageTreeModalConfiguration: PageTreeModalConfiguration;
	processesBackURL: string;
	publishPreviewAPIURL: string;
	publishProcessAPIURL: string;
	remote?: boolean;
	remoteConnection?: RemoteConnection;
	scheduledBackURL: string;
	scheduledPublishProcessAPIURL?: string;
	scheduledPublishProcessId?: number;
	timeZoneId: string;
	timeZones: TimeZoneOption[];
}) {
	const {
		appliedDateFilterRef,
		error,
		handleApplyFilter,
		loading,
		preview,
		setError,
	} = usePreview(publishPreviewAPIURL, timeZoneId);
	const [initialFormValues, setInitialFormValues] =
		useState<PublishFormValues>(() => ({
			contentSelection: undefined,
			dateFilterValues: {range: Range.All},
			deletions: false,
			name: '',
			permissions: false,
			remoteConnection,
			scheduleValues: getInitialScheduleValues(
				timeZoneId,
				defaultScheduled
			),
		}));
	const editedScheduledPublishProcessId = scheduledPublishProcessId ?? 0;

	const [seeding, setSeeding] = useState(!!editedScheduledPublishProcessId);
	const seededRef = useRef(false);

	useEffect(() => {
		if (!editedScheduledPublishProcessId || !preview || seededRef.current) {
			return;
		}

		seededRef.current = true;

		getScheduledPublishProcess({
			url: `${scheduledPublishProcessAPIURL}/${editedScheduledPublishProcessId}`,
		}).then((scheduledPublishProcessResponse) => {
			if (scheduledPublishProcessResponse.error !== null) {
				setError(scheduledPublishProcessResponse.error);

				return;
			}

			const scheduledPublishProcess =
				scheduledPublishProcessResponse.data;

			const scheduledPublishProcessRequest =
				scheduledPublishProcess.scheduledPublishProcessRequest;

			const publishProcessRequest =
				scheduledPublishProcessRequest?.publishProcessRequest ?? {
					name: '',
				};

			const dateFilterValues = toDateFilterValues(
				publishProcessRequest.dateFilter,
				timeZoneId
			);

			handleApplyFilter(dateFilterValues);

			const scheduledTimeZoneId =
				scheduledPublishProcessRequest?.timeZoneId ?? timeZoneId;

			let scheduleStartDate = scheduledPublishProcess.scheduleStartDate;

			if (
				scheduleStartDate &&
				scheduledPublishProcess.nextFireDate &&
				Date.parse(scheduleStartDate) < Date.now()
			) {
				scheduleStartDate = scheduledPublishProcess.nextFireDate;
			}

			const scheduleStartDateTime = scheduleStartDate
				? toWallClockDateTime(scheduleStartDate, scheduledTimeZoneId)
				: '';

			setInitialFormValues((currentInitialFormValues) => ({
				contentSelection: toContentSelection(
					toPortletDataHandlerSections(
						preview.portletDataHandlers ?? []
					),
					publishProcessRequest,
					{commentsAndRatingsEnabled}
				),
				dateFilterValues,
				deletions: !!publishProcessRequest.deletions,
				name: scheduledPublishProcess.name ?? '',
				permissions: !!publishProcessRequest.permissions,
				remoteConnection:
					publishProcessRequest.remoteConnection ??
					currentInitialFormValues.remoteConnection,
				scheduleValues: {
					...currentInitialFormValues.scheduleValues,
					enabled: true,
					endDateTime: scheduledPublishProcess.scheduleEndDate
						? toWallClockDateTime(
								scheduledPublishProcess.scheduleEndDate,
								scheduledTimeZoneId
							)
						: '',
					neverEnd: !scheduledPublishProcess.scheduleEndDate,
					startDateTime: scheduleStartDateTime,
					timeZoneId: scheduledTimeZoneId,
					...(scheduledPublishProcessRequest?.cronExpression
						? fromCronExpression(
								scheduledPublishProcessRequest.cronExpression,
								scheduleStartDateTime
							)
						: {}),
				},
			}));

			setSeeding(false);
		});
	}, [
		commentsAndRatingsEnabled,
		editedScheduledPublishProcessId,
		handleApplyFilter,
		preview,
		scheduledPublishProcessAPIURL,
		setError,
		timeZoneId,
	]);

	if (error) {
		return <ClayAlert displayType="danger">{error}</ClayAlert>;
	}

	if (seeding) {
		return (
			<div className="sheet">
				<span
					aria-hidden="true"
					className="loading-animation mb-9 mt-8"
				></span>
			</div>
		);
	}

	const portletDataHandlerSections = toPortletDataHandlerSections(
		preview?.portletDataHandlers ?? []
	);

	return (
		<Formik
			initialValues={initialFormValues}
			onSubmit={async (values, {setStatus}) => {
				const scheduleValues = values.scheduleValues;

				const scheduled = scheduleValues.enabled;

				const publishProcessRequest: PublishProcessRequest = {
					...toProcessRequestFlags(values.contentSelection),
					dateFilter: appliedDateFilterRef.current,
					deletions: values.deletions,
					name: values.name,
					permissions: values.permissions,
					portletDataHandlers: toPortletDataHandlers(
						portletDataHandlerSections,
						values.contentSelection
					),
					remoteConnection: values.remoteConnection,
				};

				const result =
					scheduled && scheduledPublishProcessAPIURL
						? await postScheduledPublishProcess({
								scheduledPublishProcessRequest: {
									cronExpression:
										toCronExpression(scheduleValues),
									publishProcessRequest,
									scheduleEndDate: hasEndDate(scheduleValues)
										? toZonedDate(
												scheduleValues.endDateTime,
												scheduleValues.timeZoneId
											).toISOString()
										: undefined,
									scheduleStartDate: toZonedDate(
										scheduleValues.startDateTime,
										scheduleValues.timeZoneId
									).toISOString(),
									timeZoneId: scheduleValues.timeZoneId,
								},
								url: scheduledPublishProcessAPIURL,
							})
						: await postPublishProcess({
								publishProcessRequest,
								url: publishProcessAPIURL,
							});

				if (result.error) {
					Liferay.Util.openToast({
						message: result.error,
						type: 'danger',
					});

					return;
				}

				if (editedScheduledPublishProcessId) {
					const deleteResult = await deleteScheduledPublishProcess({
						url: `${scheduledPublishProcessAPIURL}/${editedScheduledPublishProcessId}`,
					});

					if (deleteResult.error && deleteResult.status !== '404') {
						Liferay.Util.openToast({
							message: deleteResult.error,
							type: 'danger',
						});
					}
				}

				navigateToProcesses(
					setStatus,
					scheduled
						? Liferay.Language.get(
								'the-publication-has-been-scheduled'
							)
						: Liferay.Language.get('the-process-has-started'),
					scheduled ? scheduledBackURL : processesBackURL
				);
			}}
			validate={(values: FormikValues) => {
				const errors = getProcessFormErrors(values);

				const {
					cronExpression,
					endDateTime,
					repeatOnTime,
					startDateTime,
				} = getScheduleValuesErrors(values.scheduleValues);

				const scheduleValuesError =
					startDateTime ??
					cronExpression ??
					repeatOnTime ??
					endDateTime;

				if (scheduleValuesError) {
					errors.scheduleValues = scheduleValuesError;
				}

				return errors;
			}}
			validateOnMount
		>
			{(formik) => {
				const contentSelection = formik.values.contentSelection;

				return (
					<Form noValidate>
						<Setup
							placeholder={Liferay.Language.get(
								'process-name-placeholder'
							)}
							title={sub(
								Liferay.Language.get('x-details'),
								Liferay.Language.get('publish')
							)}
						/>

						{scheduledPublishProcessAPIURL && (
							<FormikFieldPublishScheduler
								name="scheduleValues"
								timeZones={timeZones}
							/>
						)}

						{remoteConnection && (
							<>
								<SectionHeader
									title={Liferay.Language.get(
										'where-to-publish'
									)}
								/>

								<FormikFieldText
									label={Liferay.Language.get(
										'remote-host-ip'
									)}
									name="remoteConnection.address"
									required
								/>

								<FormikFieldText
									label={Liferay.Language.get('remote-port')}
									name="remoteConnection.port"
									required
									type="number"
								/>

								<FormikFieldText
									label={Liferay.Language.get(
										'remote-path-context'
									)}
									name="remoteConnection.pathContext"
								/>

								<FormikFieldText
									label={Liferay.Language.get(
										'remote-site-id'
									)}
									name="remoteConnection.siteId"
									required
									type="number"
								/>

								<FormikFieldCheckbox
									label={Liferay.Language.get(
										'use-a-secure-network-connection'
									)}
									name="remoteConnection.secureConnection"
								/>
							</>
						)}

						<DataSelection
							commentsAndRatingsEnabled={
								commentsAndRatingsEnabled
							}
							deletionCount={getSelectedDeletionCount(
								preview?.deletionCount,
								portletDataHandlerSections,
								contentSelection
							)}
							deletionsDescription={Liferay.Language.get(
								'deletions-help'
							)}
							deletionsLabel={Liferay.Language.get(
								'replicate-individual-deletions'
							)}
							itemsCount={getSelectedItemsCount(
								preview?.additionCount,
								portletDataHandlerSections,
								contentSelection
							)}
							loading={loading}
							onApplyFilter={handleApplyFilter}
							pageTreeModalConfiguration={{
								...pageTreeModalConfiguration,
								title: Liferay.Language.get('pages-to-publish'),
							}}
							permissionsDescription={Liferay.Language.get(
								'publish-permissions-help'
							)}
							permissionsLabel={Liferay.Language.get(
								'publish-permissions'
							)}
							portletDataHandlerSections={withSelectedLayoutSetCount(
								portletDataHandlerSections,
								contentSelection
							)}
							process="publish"
							subtitle={Liferay.Language.get(
								'select-and-filter-the-data-you-want-to-publish'
							)}
							timeZoneId={timeZoneId}
						/>

						<Footer
							actionButtonLabel={getActionButtonLabel(
								remote,
								formik.values.scheduleValues.enabled
							)}
							actionButtonSymbol="change"
							backURL={backURL}
						/>
					</Form>
				);
			}}
		</Formik>
	);
}
