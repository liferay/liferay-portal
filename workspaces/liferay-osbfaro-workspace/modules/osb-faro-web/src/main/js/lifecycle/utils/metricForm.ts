import {
	buildDuplicateLifecycleName,
	buildStageFilter,
	buildStageFilterMetadata,
	criteriaFromRule,
} from 'lifecycle/utils/lifecyclePayload';
import {ICriteria} from 'lifecycle/utils/stageConfiguration';
import type {
	IOverviewMetricDefinition,
	IOverviewMetricDraft,
	IOverviewMetricLifecycle,
} from 'shared/api/overview-metrics';
import {isCriteriaComplete} from 'lifecycle/utils/lifecycleOperators';
import {
	LIFECYCLE_METRIC_DESCRIPTION_MAX_LENGTH,
	LIFECYCLE_METRIC_NAME_MAX_LENGTH,
} from 'lifecycle/utils/constants';

export type MetricFormValue = IOverviewMetricDraft &
	Partial<Pick<IOverviewMetricDefinition, 'accountLifecycles'>> & {
		draftKey?: string;
	};

export const getMetricIdentity = ({draftKey, id}: MetricFormValue) =>
	id ?? draftKey ?? 'new';

export const withCriteria = (
	metric: MetricFormValue,
	criteria: ICriteria
): MetricFormValue => ({
	...metric,
	filterMetadata: buildStageFilterMetadata(criteria),
	filterString: buildStageFilter(criteria),
});

export const isMetricComplete = (metric: IOverviewMetricDraft): boolean => {
	const name = metric.name.trim();
	const description = metric.description.trim();

	const criteria = criteriaFromRule(metric);

	return (
		name.length > 0 &&
		name.length <= LIFECYCLE_METRIC_NAME_MAX_LENGTH &&
		description.length > 0 &&
		description.length <= LIFECYCLE_METRIC_DESCRIPTION_MAX_LENGTH &&
		isCriteriaComplete(criteria)
	);
};

export const copyMetric = (
	metric: MetricFormValue,
	existingNames: string[] = []
): MetricFormValue => ({
	...metric,
	accountLifecycles: undefined,
	id: undefined,
	name: metric.name.trim()
		? buildDuplicateLifecycleName(
				metric.name,
				existingNames,
				LIFECYCLE_METRIC_NAME_MAX_LENGTH
			)
		: '',
});

export const getOtherLifecycles = (
	metric: MetricFormValue,
	lifecycleExternalReferenceCode?: string
): IOverviewMetricLifecycle[] =>
	(metric.accountLifecycles ?? []).filter(
		({externalReferenceCode}) =>
			externalReferenceCode !== lifecycleExternalReferenceCode
	);
