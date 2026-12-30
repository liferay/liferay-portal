import * as API from 'shared/api';
import {Alert} from 'shared/types';
import ValidationError from 'shared/util/ValidationError';
import {addAlert} from 'shared/util/alerts';
import {
	buildOverviewMetricPayload,
	IOverviewMetricDefinition,
	IOverviewMetricEntry,
	updateOverviewMetric,
} from 'shared/api/overview-metrics';
import {criteriaFromRule} from './lifecyclePayload';
import {MetricFormValue} from './metricForm';
import {uniqBy, uniqueId} from 'lodash';
import {DEFAULT_OVERVIEW_METRIC_KEYS} from './constants';
import {getOverviewMetricName} from './lifecycleLabels';
import {isCriteriaComplete, isStageConfigured} from './lifecycleOperators';
import {OverviewMetricSlots, OverviewMetricSource} from './types';

export type OverviewMetricSlot = IOverviewMetricDefinition | MetricFormValue;

export interface IOverviewMetricErrors {
	criteria: boolean;
	description: boolean;
	incompleteCriteria: boolean;
	name: boolean;
}

export const replaceDeletedOverviewMetric = (
	slots: OverviewMetricSlots<OverviewMetricSlot>,
	deletedId: string,
	replacement: IOverviewMetricDefinition
) =>
	slots.map((metric) =>
		metric.id === deletedId ? replacement : metric
	) as OverviewMetricSlots<OverviewMetricSlot>;

export const isOverviewMetricDefinition = (
	metric: OverviewMetricSlot
): metric is IOverviewMetricDefinition =>
	'accountLifecycleMetricSource' in metric;

export const isSuggestedOverviewMetric = (metric: OverviewMetricSlot) =>
	isOverviewMetricDefinition(metric) &&
	metric.accountLifecycleMetricSource === OverviewMetricSource.Suggested;

export const getDefaultOverviewMetrics = () =>
	DEFAULT_OVERVIEW_METRIC_KEYS.map(
		(key): IOverviewMetricDefinition => ({
			accountLifecycleMetricSource: OverviewMetricSource.Suggested,
			accountLifecycles: [],
			description: '',
			id: `suggested-${key}`,
			key,
			name: '',
		})
	) as OverviewMetricSlots;

export const createOverviewMetricDraft = (): MetricFormValue => ({
	description: '',
	draftKey: uniqueId('overview-metric-draft-'),
	name: '',
});

export const toOverviewMetricDraft = (
	metric: OverviewMetricSlot
): MetricFormValue => {
	const {
		accountLifecycles,
		description,
		filterMetadata,
		filterString,
		id,
		name,
	} = metric;

	return {
		accountLifecycles,
		description,
		draftKey: isOverviewMetricDefinition(metric)
			? undefined
			: metric.draftKey,
		filterMetadata,
		filterString,
		id,
		name,
	};
};

export const getOverviewMetricErrors = (
	metric: OverviewMetricSlot
): IOverviewMetricErrors => {
	if (isOverviewMetricDefinition(metric)) {
		return {
			criteria: false,
			description: false,
			incompleteCriteria: false,
			name: false,
		};
	}

	const criteria = criteriaFromRule(metric);

	const configured = isStageConfigured(criteria);

	return {
		criteria: !configured,
		description: !metric.description.trim(),
		incompleteCriteria: configured && !isCriteriaComplete(criteria),
		name: !metric.name.trim(),
	};
};

export const hasOverviewMetricErrors = (errors: IOverviewMetricErrors) =>
	errors.criteria ||
	errors.description ||
	errors.incompleteCriteria ||
	errors.name;

export const getOverviewMetricSlotName = (metric: OverviewMetricSlot) =>
	isOverviewMetricDefinition(metric)
		? getOverviewMetricName(metric)
		: metric.name;

const NAME_IS_ALREADY_USED = 'name-is-already-used';

export const toMetricNameError = (error: Error): never => {
	if (error.message === NAME_IS_ALREADY_USED) {
		throw new ValidationError(
			'name',
			Liferay.Language.get(
				'a-metric-already-exists-with-that-name.-please-enter-a-different-name'
			)
		);
	}

	throw error;
};

export const hasNewOverviewMetric = (
	slots: OverviewMetricSlots<OverviewMetricSlot>
) => slots.some((metric) => !isOverviewMetricDefinition(metric) && !metric.id);

export const toOverviewMetricEntry = (
	metric: OverviewMetricSlot
): IOverviewMetricEntry =>
	isOverviewMetricDefinition(metric) || metric.id
		? {id: metric.id as string}
		: buildOverviewMetricPayload(metric);

export const toOverviewMetricEntries = (
	slots: OverviewMetricSlots<OverviewMetricSlot>
) =>
	slots.map(
		toOverviewMetricEntry
	) as OverviewMetricSlots<IOverviewMetricEntry>;

// A new metric travels inside the lifecycle request, so only the edits of the
// metrics that already exist are saved here.

export const updateEditedOverviewMetrics = ({
	groupId,
	slots,
}: {
	groupId: string;
	slots: OverviewMetricSlots<OverviewMetricSlot>;
}) => {
	const edited = uniqBy(
		slots.filter(
			(metric): metric is MetricFormValue & {id: string} =>
				!isOverviewMetricDefinition(metric) && !!metric.id
		),
		'id'
	);

	return Promise.all(
		edited.map((draft) => updateOverviewMetric({draft, groupId}))
	);
};

export const saveLifecycleOverviewMetrics = async ({
	groupId,
	lifecycleId,
	slots,
}: {
	groupId: string;
	lifecycleId: string;
	slots: OverviewMetricSlots<OverviewMetricSlot>;
}) => {
	let metrics;

	try {
		await updateEditedOverviewMetrics({groupId, slots});

		metrics = await API.lifecycle.updateLifecycleOverviewMetrics({
			accountLifecycleMetrics: toOverviewMetricEntries(slots),
			groupId,
			lifecycleId,
		});
	}
	catch (error) {
		return toMetricNameError(error as Error);
	}

	addAlert({
		alertType: Alert.Types.Success,
		message: Liferay.Language.get('the-overview-metrics-were-updated'),
	});

	return metrics;
};
