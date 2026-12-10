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

export interface IMetricErrors {
	criteria?: boolean;
	description?: boolean;
	name?: boolean;
}

const isCriteriaComplete = (criteria: ICriteria) =>
	isStageConfigured(criteria) &&
	criteria.conditions.every(
		(condition) => !condition.field || isConditionComplete(condition)
	);

export const getMetricErrors = (
	metric: IOverviewMetricDraft
): IMetricErrors => {
	const errors: IMetricErrors = {};

	if (!metric.name.trim()) {
		errors.name = true;
	}

	if (!metric.description.trim()) {
		errors.description = true;
	}

	if (!isCriteriaComplete(criteriaFromMetric(metric))) {
		errors.criteria = true;
	}

	return errors;
};

export const isMetricComplete = (metric: IOverviewMetricDraft): boolean => {
	const name = metric.name.trim();
	const description = metric.description.trim();

	const criteria = criteriaFromMetric(metric);

	return (
		!!name &&
		name.length <= LIFECYCLE_METRIC_NAME_MAX_LENGTH &&
		!!description &&
		description.length <= LIFECYCLE_METRIC_DESCRIPTION_MAX_LENGTH &&
		isCriteriaComplete(criteria)
	);
};

const getCopyName = (baseName: string, copyNumber: number) => {
	const suffix = ` (${copyNumber})`;

	const name = baseName
		.slice(0, LIFECYCLE_METRIC_NAME_MAX_LENGTH - suffix.length)
		.trim();

	return `${name}${suffix}`;
};

export const saveAsNewMetric = (
	metric: MetricFormValue,
	existingNames: string[] = []
): MetricFormValue => {
	const baseName = metric.name.trim();

	const takenNames = new Set(
		existingNames.map((name) => name.trim().toLowerCase())
	);

	let name = '';

	if (baseName) {
		let copyNumber = 1;

		while (
			takenNames.has(getCopyName(baseName, copyNumber).toLowerCase())
		) {
			copyNumber++;
		}

		name = getCopyName(baseName, copyNumber);
	}

	return {
		...metric,
		id: undefined,
		lifecycles: undefined,
		name,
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
