import * as API from 'shared/api';
import ClayAlert from '@clayui/alert';
import ClayButton from '@clayui/button';
import {ClayInput} from '@clayui/form';
import BaseEditPage from 'shared/components/base-edit-page';
import Card from 'shared/components/Card';
import CriteriaBuilder from 'lifecycle/components/CriteriaBuilder';
import LifecycleFieldRow from 'lifecycle/components/LifecycleFieldRow';
import React, {useEffect, useMemo, useState} from 'react';
import {getFieldErrorMessage} from 'lifecycle/utils/lifecycleValidation';
import {getOverviewMetricName} from 'lifecycle/utils/lifecycleLabels';
import {ICatalogField} from 'shared/api/catalog';
import type {IOverviewMetricsPage} from 'shared/api/overview-metrics';
import {ICriteria} from 'lifecycle/utils/stageConfiguration';
import {
	LIFECYCLE_METRIC_DESCRIPTION_MAX_LENGTH,
	LIFECYCLE_METRIC_NAME_MAX_LENGTH,
	LIFECYCLE_STAGE_FIELD_NAME,
} from 'lifecycle/utils/constants';
import {
	criteriaFromMetric,
	getMetricIdentity,
	getOtherLifecycles,
	hasStageCondition,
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
	nameError?: string;
	onChange: (metric: MetricFormValue) => void;
	onCompletenessChange?: (complete: boolean) => void;
	onFieldBlur?: (id: string) => void;
	stages: string[];
}

const NAME_ID = 'overviewMetricName';

const DESCRIPTION_ID = 'overviewMetricDescription';

const MetricDefinitionForm: React.FC<IMetricDefinitionFormProps> = ({
	isFieldErrorVisible = () => false,
	lifecycleExternalReferenceCode,
	metric,
	nameError,
	onChange,
	onCompletenessChange = noop,
	onFieldBlur = noop,
	stages,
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

	const fields = useMemo<ICatalogField[]>(
		() => [
			...(catalogFields?.items ?? []),
			...(stages.length
				? [
						{
							dataCategory: 'Text' as const,
							dataType: 'STRING',
							description: null,
							displayName: Liferay.Language.get('stage'),
							id: LIFECYCLE_STAGE_FIELD_NAME,
							name: LIFECYCLE_STAGE_FIELD_NAME,
							parentField: null,
							tableName: 'account',
						},
					]
				: []),
		],
		[catalogFields, stages]
	);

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
			{!!otherLifecycles.length && (
				<ClayAlert
					className="mb-4"
					displayType="warning"
					title={
						sub(
							Liferay.Language.get(
								'this-custom-metric-is-also-used-in-x.-changes-apply-to-all-of-them'
							),
							[otherLifecycles.map(({name}) => name).join(', ')],
							false
						) as string
					}
				>
					<ClayButton
						displayType="link"
						onClick={() => onChange(saveAsNewMetric(metric))}
						size="sm"
					>
						{Liferay.Language.get('save-as-a-new-metric-instead')}
					</ClayButton>
				</ClayAlert>
			)}

			<div className="mb-5">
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
							fields={fields}
							fieldValueOptions={{
								[LIFECYCLE_STAGE_FIELD_NAME]: stages,
							}}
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
					{hasStageCondition(criteria) && (
						<ClayAlert
							className="mt-3"
							displayType="warning"
							title={Liferay.Language.get(
								'stage-names-differ-between-lifecycles,-so-this-metric-only-works-in-lifecycles-with-the-same-stages'
							)}
						/>
					)}
				</Card.Body>
			</Card>
		</>
	);
};

export default MetricDefinitionForm;
