import * as API from 'shared/api';
import {Alert} from 'shared/types';
import {addAlert} from 'shared/util/alerts';
import {
	buildOverviewMetricPayload,
	IOverviewMetricDefinition,
	IOverviewMetricEntry,
	toNameError,
	updateOverviewMetric,
} from 'shared/api/overview-metrics';
import {criteriaFromRule} from './lifecyclePayload';
import {MetricFormValue} from './metricForm';
import {uniqBy, uniqueId} from 'lodash';
import {DEFAULT_OVERVIEW_METRIC_KEYS} from './constants';
import {getOverviewMetricName} from './lifecycleLabels';
import {isStageConfigured} from './lifecycleOperators';
import {OverviewMetricSlots, OverviewMetricSource} from './types';

export type OverviewMetricSlot = IOverviewMetricDefinition | MetricFormValue;

export interface IOverviewMetricErrors {
	criteria: boolean;
	description: boolean;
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
): metric is IOverviewMetricDefinition => 'source' in metric;

export const isSuggestedOverviewMetric = (metric: OverviewMetricSlot) =>
	isOverviewMetricDefinition(metric) &&
	metric.source === OverviewMetricSource.Suggested;

export const getDefaultOverviewMetrics = () =>
	DEFAULT_OVERVIEW_METRIC_KEYS.map(
		(key): IOverviewMetricDefinition => ({
			description: '',
			id: `suggested-${key}`,
			key,
			lifecycles: [],
			name: '',
			source: OverviewMetricSource.Suggested,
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
	const {description, filterMetadata, filterString, id, lifecycles, name} =
		metric;

	return {
		description,
		draftKey: isOverviewMetricDefinition(metric)
			? undefined
			: metric.draftKey,
		filterMetadata,
		filterString,
		id,
		lifecycles,
		name,
	};
};

export const getOverviewMetricErrors = (
	metric: OverviewMetricSlot
): IOverviewMetricErrors =>
	isOverviewMetricDefinition(metric)
		? {criteria: false, description: false, name: false}
		: {
				criteria: !isStageConfigured(criteriaFromRule(metric)),
				description: !metric.description.trim(),
				name: !metric.name.trim(),
			};

export const hasOverviewMetricErrors = (errors: IOverviewMetricErrors) =>
	errors.criteria || errors.description || errors.name;

export const getOverviewMetricSlotName = (metric: OverviewMetricSlot) =>
	isOverviewMetricDefinition(metric)
		? getOverviewMetricName(metric)
		: metric.name;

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

export const saveLifecycleOverviewMetrics = ({
	groupId,
	lifecycleId,
	slots,
}: {
	groupId: string;
	lifecycleId: string;
	slots: OverviewMetricSlots<OverviewMetricSlot>;
}) =>
	updateEditedOverviewMetrics({groupId, slots})
		.then(() =>
			API.lifecycle.updateLifecycleOverviewMetrics({
				accountLifecycleMetrics: toOverviewMetricEntries(slots),
				groupId,
				lifecycleId,
			})
		)
		.catch(toNameError)
		.then((metrics) => {
			addAlert({
				alertType: Alert.Types.Success,
				message: Liferay.Language.get(
					'the-overview-metrics-were-updated'
				),
			});

			return metrics;
		});
