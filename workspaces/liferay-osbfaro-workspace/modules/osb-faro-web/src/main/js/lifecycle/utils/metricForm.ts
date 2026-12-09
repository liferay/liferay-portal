import {
	buildStageFilter,
	buildStageFilterMetadata,
	criteriaFromRule,
} from 'lifecycle/utils/lifecyclePayload';
import {
	createStageCondition,
	ICriteria,
	MatchLogic,
} from 'lifecycle/utils/stageConfiguration';
import type {
	IOverviewMetricDefinition,
	IOverviewMetricDraft,
	IOverviewMetricLifecycle,
} from 'shared/api/overview-metrics';
import {
	isConditionComplete,
	isStageConfigured,
} from 'lifecycle/utils/lifecycleOperators';
import {
	LIFECYCLE_METRIC_DESCRIPTION_MAX_LENGTH,
	LIFECYCLE_METRIC_NAME_MAX_LENGTH,
	LIFECYCLE_STAGE_FIELD_NAME,
} from 'lifecycle/utils/constants';

export type MetricFormValue = IOverviewMetricDraft &
	Partial<Pick<IOverviewMetricDefinition, 'lifecycles'>> & {
		draftKey?: string;
	};

export const getMetricIdentity = ({draftKey, id}: MetricFormValue) =>
	id ?? draftKey ?? 'new';

export const createMetricDraft = (): IOverviewMetricDraft => ({
	description: '',
	name: '',
});

export const criteriaFromMetric = (metric: IOverviewMetricDraft): ICriteria => {
	const {conditions, matchLogic} = criteriaFromRule(metric);

	return {
		conditions: conditions.length ? conditions : [createStageCondition()],
		matchLogic: matchLogic ?? MatchLogic.All,
	};
};

export const withCriteria = (
	metric: MetricFormValue,
	criteria: ICriteria
): MetricFormValue => ({
	...metric,
	filterMetadata: buildStageFilterMetadata(criteria),
	filterString: buildStageFilter(criteria),
});

export const hasStageCondition = (criteria: ICriteria) =>
	criteria.conditions.some(({field}) => field === LIFECYCLE_STAGE_FIELD_NAME);

export const isMetricComplete = (metric: IOverviewMetricDraft): boolean => {
	const name = metric.name.trim();
	const description = metric.description.trim();

	const criteria = criteriaFromMetric(metric);

	return (
		!!name &&
		name.length <= LIFECYCLE_METRIC_NAME_MAX_LENGTH &&
		!!description &&
		description.length <= LIFECYCLE_METRIC_DESCRIPTION_MAX_LENGTH &&
		isStageConfigured(criteria) &&
		criteria.conditions.every(
			(condition) => !condition.field || isConditionComplete(condition)
		)
	);
};

const COPY_SUFFIX = ' (1)';

export const saveAsNewMetric = (metric: MetricFormValue): MetricFormValue => {
	const baseName = metric.name
		.trim()
		.slice(0, LIFECYCLE_METRIC_NAME_MAX_LENGTH - COPY_SUFFIX.length)
		.trim();

	return {
		...metric,
		id: undefined,
		lifecycles: undefined,
		name: baseName && `${baseName}${COPY_SUFFIX}`,
	};
};

export const getOtherLifecycles = (
	metric: MetricFormValue,
	lifecycleExternalReferenceCode?: string
): IOverviewMetricLifecycle[] =>
	(metric.lifecycles ?? []).filter(
		({externalReferenceCode}) =>
			externalReferenceCode !== lifecycleExternalReferenceCode
	);
