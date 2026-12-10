import * as API from 'shared/api';
import ClayAlert from '@clayui/alert';
import ClayButton from '@clayui/button';
import {ClayInput} from '@clayui/form';
import BaseEditPage from 'shared/components/base-edit-page';
import Card from 'shared/components/Card';
import CriteriaBuilder from 'lifecycle/components/CriteriaBuilder';
import LifecycleFieldRow from 'lifecycle/components/LifecycleFieldRow';
import React, {useEffect, useState} from 'react';
import {getLocale} from 'shared/util/locale';
import {getFieldErrorMessage} from 'lifecycle/utils/lifecycleValidation';
import {getOverviewMetricName} from 'lifecycle/utils/lifecycleLabels';
import type {IOverviewMetricsPage} from 'shared/api/overview-metrics';
import {ICriteria} from 'lifecycle/utils/stageConfiguration';
import {
	LIFECYCLE_METRIC_DESCRIPTION_MAX_LENGTH,
	LIFECYCLE_METRIC_NAME_MAX_LENGTH,
} from 'lifecycle/utils/constants';
import {
	criteriaFromMetric,
	getMetricIdentity,
	getOtherLifecycles,
	isMetricComplete,
	MetricFormValue,
	saveAsNewMetric,
	withCriteria,
} from 'lifecycle/utils/metricForm';
import {noop} from 'lodash';
import {sub} from 'shared/util/lang';
import {Text} from '@clayui/core';
import {useAccountCatalogFields} from 'lifecycle/hooks/useAccountCatalogFields';
import {useDebounce} from 'shared/hooks/useDebounce';
import {usePageConfig} from 'shared/context/pageConfig';
import {useRequest} from 'shared/hooks/useRequest';

// `Intl.ListFormat` is missing from the TypeScript lib this module compiles
// against.

const {ListFormat} = Intl as unknown as {
	ListFormat: new (
		locale: string,
		options: {type: 'conjunction'}
	) => {format: (items: string[]) => string};
};

const joinNames = (names: string[]) =>
	new ListFormat(getLocale(), {type: 'conjunction'}).format(names);

const NAME_CHECK_DEBOUNCE_DELAY = 300;

const NAME_CHECK_PAGE_SIZE = 100;

const normalize = (value: string) => value.trim().toLowerCase();

const fetchMatchingMetrics = ({
	channelId,
	groupId,
	name,
}: {
	channelId: string;
	groupId: string;
	name: string;
}) =>
	(name
		? API.overviewMetrics.fetchOverviewMetricsPage({
				channelId,
				groupId,
				page: 1,
				pageSize: NAME_CHECK_PAGE_SIZE,
				search: name,
			})
		: Promise.resolve<IOverviewMetricsPage>({
				items: [],
				lastPage: 1,
				page: 1,
				pageSize: NAME_CHECK_PAGE_SIZE,
				totalCount: 0,
			})
	).then((page) => ({name, page}));

interface IMetricDefinitionFormProps {
	isFieldErrorVisible?: (id: string) => boolean;
	lifecycleExternalReferenceCode?: string;
	metric: MetricFormValue;
	nameAction?: React.ReactNode;
	nameError?: string;
	onChange: (metric: MetricFormValue) => void;
	onCompletenessChange?: (complete: boolean) => void;
	onFieldBlur?: (id: string) => void;
}

const NAME_ID = 'overviewMetricName';

const DESCRIPTION_ID = 'overviewMetricDescription';

const MetricDefinitionForm: React.FC<IMetricDefinitionFormProps> = ({
	isFieldErrorVisible = () => false,
	lifecycleExternalReferenceCode,
	metric,
	nameAction,
	nameError,
	onChange,
	onCompletenessChange = noop,
	onFieldBlur = noop,
}) => {
	const {channelId, groupId} = usePageConfig();

	const {catalogFields} = useAccountCatalogFields();

	const identity = getMetricIdentity(metric);

	const [criteriaState, setCriteriaState] = useState<{
		criteria: ICriteria;
		identity: string;
	}>(() => ({criteria: criteriaFromMetric(metric), identity}));

	let {criteria} = criteriaState;

	if (criteriaState.identity !== identity) {
		criteria = criteriaFromMetric(metric);

		setCriteriaState({criteria, identity});
	}

	const debouncedName = useDebounce(
		metric.name.trim(),
		NAME_CHECK_DEBOUNCE_DELAY
	);

	const {data: matchingMetrics} = useRequest({
		dataSourceFn: fetchMatchingMetrics,
		variables: {
			channelId: channelId!,
			groupId: groupId!,
			name: debouncedName,
		},
	});

	const nameIsChecked = matchingMetrics?.name === metric.name.trim();

	const nameIsTaken =
		nameIsChecked &&
		!!matchingMetrics?.page.items.some(
			(item) =>
				item.id !== metric.id &&
				normalize(getOverviewMetricName(item)) ===
					normalize(metric.name)
		);

	const complete = isMetricComplete(metric) && nameIsChecked && !nameIsTaken;

	useEffect(() => {
		onCompletenessChange(complete);
	}, [complete, onCompletenessChange]);

	const [warningDismissed, setWarningDismissed] = useState(false);

	const otherLifecycles = getOtherLifecycles(
		metric,
		lifecycleExternalReferenceCode
	);

	const descriptionErrorMessage = getFieldErrorMessage({
		maxLength: LIFECYCLE_METRIC_DESCRIPTION_MAX_LENGTH,
		requiredMessage: Liferay.Language.get(
			'the-description-field-is-required'
		),
		showErrors: isFieldErrorVisible(DESCRIPTION_ID),
		value: metric.description,
	});

	const nameErrorMessage =
		nameError ||
		(nameIsTaken
			? Liferay.Language.get(
					'a-metric-already-exists-with-that-name.-please-enter-a-different-name'
				)
			: getFieldErrorMessage({
					maxLength: LIFECYCLE_METRIC_NAME_MAX_LENGTH,
					requiredMessage: Liferay.Language.get(
						'the-name-field-is-required'
					),
					showErrors: isFieldErrorVisible(NAME_ID),
					value: metric.name,
				}));

	return (
		<>
			{!!otherLifecycles.length && !warningDismissed && (
				<ClayAlert
					actions={
						<ClayButton
							displayType="warning"
							onClick={() =>
								onChange(
									saveAsNewMetric(
										metric,
										matchingMetrics?.page.items.map(
											getOverviewMetricName
										)
									)
								)
							}
							size="sm"
						>
							{Liferay.Language.get('save-as-new-metric')}
						</ClayButton>
					}
					className="mb-4"
					displayType="warning"
					onClose={() => setWarningDismissed(true)}
					title={`${Liferay.Language.get('warning')}:`}
					variant="inline"
				>
					{sub(
						Liferay.Language.get(
							'this-custom-metric-is-also-used-in-x.-changes-apply-to-all-of-them'
						),
						[joinNames(otherLifecycles.map(({name}) => name))],
						false
					)}
				</ClayAlert>
			)}

			<div className="align-items-center d-flex mb-5">
				<div className="flex-grow-1">
					<BaseEditPage.Title
						errorMessage={nameErrorMessage}
						id={NAME_ID}
						label={Liferay.Language.get('name')}
						maxLength={LIFECYCLE_METRIC_NAME_MAX_LENGTH}
						onBlur={() => onFieldBlur(NAME_ID)}
						onChange={(event) =>
							onChange({...metric, name: event.target.value})
						}
						placeholder={Liferay.Language.get('new-metric')}
						required
						value={metric.name}
					/>
				</div>

				{nameAction && (
					<div className="flex-shrink-0 ml-3">{nameAction}</div>
				)}
			</div>

			<LifecycleFieldRow
				errorMessage={descriptionErrorMessage}
				icon="align-left"
				id={DESCRIPTION_ID}
				label={Liferay.Language.get('description')}
				required
			>
				<ClayInput
					aria-describedby={
						descriptionErrorMessage
							? `${DESCRIPTION_ID}Error`
							: undefined
					}
					id={DESCRIPTION_ID}
					maxLength={LIFECYCLE_METRIC_DESCRIPTION_MAX_LENGTH}
					onBlur={() => onFieldBlur(DESCRIPTION_ID)}
					onChange={(event) =>
						onChange({...metric, description: event.target.value})
					}
					required
					value={metric.description}
				/>
			</LifecycleFieldRow>

			<Card className="mt-4">
				<Card.Body>
					<div className="mb-4">
						<Text size={6} weight="semi-bold">
							{Liferay.Language.get('metric-definition')}
						</Text>
					</div>

					<Text color="secondary" size={4} weight="semi-bold">
						{Liferay.Language.get('criteria')}
					</Text>

					<p className="mt-2 text-secondary">
						{Liferay.Language.get(
							'an-account-is-counted-when-it-meets-these-criteria.-add-at-least-one-criterion'
						)}
					</p>

					<div className="mt-3">
						<CriteriaBuilder
							addLabel={Liferay.Language.get('add-criterion')}
							fields={catalogFields?.items ?? []}
							matchLabel={Liferay.Language.get(
								'x-of-these-criteria-are-met'
							)}
							onChange={(nextCriteria) => {
								setCriteriaState({
									criteria: nextCriteria,
									identity,
								});

								onChange(withCriteria(metric, nextCriteria));
							}}
							value={criteria}
						/>
					</div>
				</Card.Body>
			</Card>
		</>
	);
};

export default MetricDefinitionForm;
