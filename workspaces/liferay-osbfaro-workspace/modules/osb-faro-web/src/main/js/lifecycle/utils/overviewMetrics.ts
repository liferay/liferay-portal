import * as API from 'shared/api';
import {Alert} from 'shared/types';
import {addAlert} from 'shared/util/alerts';
import {
	createOverviewMetric,
	IOverviewMetricDefinition,
	updateOverviewMetric,
} from 'shared/api/overview-metrics';
import {criteriaFromMetric, MetricFormValue} from './metricForm';
import {uniqueId} from 'lodash';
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

export const toOverviewMetricDraft = ({
	description,
	filterMetadata,
	filterString,
	id,
	lifecycles,
	name,
}: OverviewMetricSlot): MetricFormValue => ({
	description,
	filterMetadata,
	filterString,
	id,
	lifecycles,
	name,
});

export const getOverviewMetricErrors = (
	metric: OverviewMetricSlot
): IOverviewMetricErrors =>
	isOverviewMetricDefinition(metric)
		? {criteria: false, description: false, name: false}
		: {
				criteria: !isStageConfigured(criteriaFromMetric(metric)),
				description: !metric.description.trim(),
				name: !metric.name.trim(),
			};

export const hasOverviewMetricErrors = (errors: IOverviewMetricErrors) =>
	errors.criteria || errors.description || errors.name;

export const getOverviewMetricSlotName = (metric: OverviewMetricSlot) =>
	isOverviewMetricDefinition(metric)
		? getOverviewMetricName(metric)
		: metric.name;

export const persistOverviewMetrics = ({
	channelId,
	groupId,
	slots,
}: {
	channelId: string;
	groupId: string;
	slots: OverviewMetricSlots<OverviewMetricSlot>;
}) => {
	const requests = new Map<
		MetricFormValue,
		Promise<IOverviewMetricDefinition>
	>();

	const persist = (metric: OverviewMetricSlot) => {
		if (isOverviewMetricDefinition(metric)) {
			return Promise.resolve(metric);
		}

		if (!requests.has(metric)) {
			requests.set(
				metric,
				metric.id
					? updateOverviewMetric({
							draft: {...metric, id: metric.id},
							groupId,
						})
					: createOverviewMetric({channelId, draft: metric, groupId})
			);
		}

		return requests.get(metric)!;
	};

	return Promise.all(slots.map(persist)) as Promise<OverviewMetricSlots>;
};

export const saveLifecycleOverviewMetrics = ({
	channelId,
	groupId,
	lifecycleId,
	slots,
}: {
	channelId: string;
	groupId: string;
	lifecycleId: string;
	slots: OverviewMetricSlots<OverviewMetricSlot>;
}) =>
	persistOverviewMetrics({channelId, groupId, slots})
		.then((metrics) =>
			API.lifecycle.updateLifecycleOverviewMetrics({
				groupId,
				lifecycleId,
				overviewMetricIds: metrics.map(
					({id}) => id
				) as OverviewMetricSlots<string>,
			})
		)
		.then((metrics) => {
			addAlert({
				alertType: Alert.Types.Success,
				message: Liferay.Language.get(
					'the-overview-metrics-were-updated'
				),
			});

			return metrics;
		});
