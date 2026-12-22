import BaseEditPage from 'shared/components/base-edit-page';
import ConditionsPanel from 'shared/components/conditions-panel/ConditionsPanel';
import DownloadPDFReport, {
	ReportContainer,
} from 'shared/components/download-report/DownloadPDFReport';
import EventAnalysisBuilder from '../components/event-analysis-editor/event-analysis-builder';
import EventAnalysisEditor from '../components/event-analysis-editor';
import Form from 'shared/components/form';
import LoadingModal from 'shared/components/modals/LoadingModal';
import NavigationWarning from 'shared/components/NavigationWarning';
import React, {useMemo, useState} from 'react';
import {addAlert} from 'shared/util/alerts';
import {Alert, RangeSelectors} from 'shared/types';
import {
	Breakdowns,
	CalculationTypes,
	Event,
	Filters,
} from 'event-analysis/utils/types';
import {
	CreateEventAnalysisMutation,
	EventAnalysisMutationData,
	EventAnalysisMutationVariables,
	UpdateEventAnalysisMutation,
} from 'event-analysis/queries/EventAnalysisQuery';
import {DEFAULT_RANGE_SELECTORS} from 'shared/hooks/useQueryRangeSelectors';
import {getSafeRangeSelectors} from 'shared/util/util';
import {hasChanges} from 'shared/util/react';
import {omit} from 'lodash';
import {SortableChipTypes} from '../components/event-analysis-editor/event-analysis-builder/SortableChipTypes';
import {useAttributes} from '../components/event-analysis-editor/context/attributes';
import {useChannelContext} from 'shared/context/channel';
import {useDataSources} from 'shared/context/dataSources';
import {useModal} from '@clayui/modal';
import {useField} from 'formik';
import {useMutation} from '@apollo/client';
import {useReportContainer} from 'shared/components/download-report/DownloadReportContext';
import {usePageConfig} from 'shared/context/pageConfig';

enum MessageKeys {
	FeatureUsageLimitExceeded = 'feature-usage-limit-exceeded',
	NameCannotBeBlank = 'name-cannot-be-blank',
	NameIsAlreadyUsed = 'name-is-already-used',
}

const getErrors = (admin: boolean) => ({
	[MessageKeys.FeatureUsageLimitExceeded]: {
		alertType: Alert.Types.Warning,
		message: admin
			? Liferay.Language.get(
					'usage-limit-exceeded.-please-contact-your-sales-representative-to-upgrade-the-plan'
				)
			: Liferay.Language.get(
					'usage-limit-exceeded.-please-contact-your-workspace-administrator-to-upgrade-the-plan'
				),
	},
	[MessageKeys.NameCannotBeBlank]: {
		alertType: Alert.Types.Error,
		message: Liferay.Language.get('name-cannot-be-blank'),
	},
	[MessageKeys.NameIsAlreadyUsed]: {
		alertType: Alert.Types.Warning,
		message: Liferay.Language.get(
			'this-analysis-name-is-currently-in-use.-please-try-a-different-one'
		),
	},
});

const UNEXPECTED_ERROR = {
	alertType: Alert.Types.Error,
	message: Liferay.Language.get('an-unexpected-error-occurred'),
};

const CONDITION_DRAG_TYPES = [
	SortableChipTypes.Breakdown,
	SortableChipTypes.Filter,
];

const FORM_ID = 'eventAnalysisForm';

interface IBaseEventAnalysisPageProps
	extends React.HTMLAttributes<HTMLElement> {
	breakdowns?: Breakdowns;
	compareToPrevious?: boolean;
	event?: Event | null;
	filters?: Filters;
	name?: string;
	rangeSelectors?: RangeSelectors;
}

const EventAnalysisTitle: React.FC = () => {
	const [{onBlur, onChange, value}] = useField<string>('name');

	return (
		<BaseEditPage.Title
			id="name"
			label={Liferay.Language.get('title')}
			name="name"
			onBlur={onBlur}
			onChange={onChange}
			placeholder={Liferay.Language.get('new-analysis')}
			required
			value={value}
		/>
	);
};

const BaseEventAnalysisPage: React.FC<IBaseEventAnalysisPageProps> = ({
	compareToPrevious: initialCompareToPrevious = false,
	event: initialEvent = null as Event | null,
	name: initialName = '',
	rangeSelectors: rangeSelectorsProp,
}) => {
	const {
		channelId = '',
		currentUser,
		eventsURL,
		params: {id: eventAnalysisId},
	} = usePageConfig();

	const loadingModal = useModal();

	useReportContainer(ReportContainer.EventAnalysisPage);

	const dataSourceStates = useDataSources();

	const {selectedChannel} = useChannelContext();

	const [compareToPrevious, setCompareToPrevious] = useState<boolean>(
		initialCompareToPrevious ?? false
	);
	const [event, setEvent] = useState<Event | null>(initialEvent);
	const [initialRangeSelectors] = useState<RangeSelectors>(() => ({
		...DEFAULT_RANGE_SELECTORS,
		...rangeSelectorsProp,
	}));
	const [rangeSelectors, setRangeSelectors] = useState<
		RangeSelectors | undefined
	>(initialRangeSelectors);
	const [submitted, setSubmitted] = useState<boolean>(false);
	const [type, setType] = useState<CalculationTypes>(CalculationTypes.Total);

	const {
		breakdownOrder,
		breakdowns,
		changed: attributesContextChanged,
		filterOrder,
		filters,
	} = useAttributes();

	const Mutation = eventAnalysisId
		? UpdateEventAnalysisMutation
		: CreateEventAnalysisMutation;

	const [saveEventAnalysis] = useMutation<
		EventAnalysisMutationData,
		EventAnalysisMutationVariables
	>(Mutation);

	const handleSubmit = (
		{name}: {name: string},
		{setSubmitting}: {setSubmitting: (submitting: boolean) => void}
	) => {
		loadingModal.onOpenChange(true);

		saveEventAnalysis({
			variables: {
				analysisType: type,
				channelId,
				compareToPrevious,
				eventAnalysisBreakdowns: breakdownOrder.map((breakdownId) =>
					omit(breakdowns[breakdownId], 'id')
				),
				eventAnalysisFilters: filterOrder.map((filterId) =>
					omit(filters[filterId], 'id')
				),
				eventAnalysisId,
				eventDefinitionId: event!.id,
				name,
				userId: String(currentUser.userId),
				userName: currentUser.name,
				...getSafeRangeSelectors(rangeSelectors!),
			},
		})
			.then(() => {
				setSubmitting(false);
				setSubmitted(true);

				loadingModal.onOpenChange(false);

				Liferay.Util.navigate(eventsURL);

				addAlert({
					alertType: Alert.Types.Success,
					message: Liferay.Language.get(
						'the-analysis-was-saved-successfully'
					),
				});
			})
			.catch(
				({
					graphQLErrors,
				}: {
					graphQLErrors?: {messageKey?: MessageKeys}[];
				}) => {
					setSubmitting(false);
					setSubmitted(false);

					loadingModal.onOpenChange(false);

					const messageKey = graphQLErrors?.[0]?.messageKey;

					const {alertType, message} =
						(messageKey &&
							getErrors(currentUser.isAdmin())[messageKey]) ||
						UNEXPECTED_ERROR;

					addAlert({
						alertType,
						message,
						timeout: false,
					});
				}
			);
	};

	const compareToPreviousChanged: boolean =
		initialCompareToPrevious !== compareToPrevious;

	const eventChanged: boolean = useMemo(
		() => hasChanges(initialEvent || {}, event || {}, 'id'),
		[initialEvent, event]
	);

	const rangeSelectorsChanged: boolean = useMemo(
		() =>
			hasChanges(
				(initialRangeSelectors ?? {}) as object,
				(rangeSelectors ?? {}) as object,
				'rangeStart',
				'rangeKey',
				'rangeEnd'
			),
		[initialRangeSelectors, rangeSelectors]
	);

	const onCompareToPreviousChange = (compareToPrevious: boolean) => {
		setCompareToPrevious(compareToPrevious);
	};

	const onEventChange = (event: Event | null) => {
		setEvent(event);
	};

	const onRangeSelectorsChange = (rangeSelectors: RangeSelectors) => {
		setRangeSelectors(rangeSelectors);
	};

	const onTypeChange = (type: CalculationTypes) => {
		setType(type);
	};

	// Built outside the form's render prop so typing the title does not re-render them

	const conditionsPanel = (
		<BaseEditPage.Sidebar
			label={Liferay.Language.get('conditions-library')}
			position="left"
		>
			<ConditionsPanel
				dragTypes={CONDITION_DRAG_TYPES}
				title={Liferay.Language.get('conditions-library')}
			>
				<EventAnalysisBuilder
					event={event ?? undefined}
					onEventChange={onEventChange}
				/>
			</ConditionsPanel>
		</BaseEditPage.Sidebar>
	);

	const editor = (
		<EventAnalysisEditor
			channelId={channelId}
			compareToPrevious={compareToPrevious}
			event={event}
			onCompareToPreviousChange={onCompareToPreviousChange}
			onRangeSelectorsChange={onRangeSelectorsChange}
			onTypeChange={onTypeChange}
			rangeSelectors={rangeSelectors!}
			type={type}
		/>
	);

	return (
		<>
			<BaseEditPage
				documentTitle={Liferay.Language.get('event-analysis')}
			>
				<div
					className="d-flex flex-column"
					id={ReportContainer.EventAnalysisPage}
				>
					<Form
						initialValues={{
							name: initialName,
						}}
						onSubmit={handleSubmit}
					>
						{({
							dirty,
							handleSubmit,
							isSubmitting,
							values: {name},
						}) => {
							const hasChanges =
								attributesContextChanged ||
								dirty ||
								compareToPreviousChanged ||
								eventChanged ||
								rangeSelectorsChanged;

							const listURL = eventsURL;

							return (
								<>
									<BaseEditPage.Toolbar
										backURL={listURL}
										title={
											eventAnalysisId
												? Liferay.Language.get(
														'edit-event-analysis'
													)
												: Liferay.Language.get(
														'new-event-analysis'
													)
										}
									>
										<BaseEditPage.Toolbar.Item>
											<DownloadPDFReport
												disabled={
													!!dataSourceStates.empty
												}
												infoMessage={Liferay.Language.get(
													'the-report-will-be-downloaded-exactly-as-it-is-displayed-on-your-screen.-please-verify-if-the-desired-tabs-and-filters-are-selected-before-proceeding'
												)}
												subtitle={selectedChannel?.name}
												title={Liferay.Language.get(
													'event-analysis-report'
												)}
											/>
										</BaseEditPage.Toolbar.Item>

										<BaseEditPage.Toolbar.Divider />

										<BaseEditPage.Toolbar.Cancel
											href={listURL}
										/>

										<BaseEditPage.Toolbar.Save
											disabled={
												!name ||
												!event?.id ||
												!hasChanges ||
												isSubmitting
											}
											form={FORM_ID}
											label={Liferay.Language.get(
												'save-analysis'
											)}
											type="submit"
										/>
									</BaseEditPage.Toolbar>

									<BaseEditPage.Body>
										{conditionsPanel}

										<BaseEditPage.Main className="page-container">
											<Form.Form
												id={FORM_ID}
												onSubmit={handleSubmit}
											>
												<NavigationWarning
													when={
														!submitted &&
														hasChanges &&
														!isSubmitting
													}
												/>

												<div className="mb-4">
													<EventAnalysisTitle />
												</div>
											</Form.Form>

											{editor}
										</BaseEditPage.Main>
									</BaseEditPage.Body>
								</>
							);
						}}
					</Form>
				</div>
			</BaseEditPage>

			{loadingModal.open && (
				<LoadingModal
					message={Liferay.Language.get(
						'this-will-only-take-a-moment'
					)}
					observer={loadingModal.observer}
					title={
						eventAnalysisId
							? Liferay.Language.get('updating')
							: Liferay.Language.get('creating')
					}
				/>
			)}
		</>
	);
};

export default BaseEventAnalysisPage;
