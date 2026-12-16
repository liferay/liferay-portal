import {DEFAULT_OVERVIEW_METRIC_KEYS} from './constants';
import * as mock from 'shared/api/overview-metrics-mock';
import {
	findMockLifecycleSlots,
	findMockMetric,
	saveMockLifecycleSlots,
} from 'shared/api/overview-metrics-mock';
import {IOverviewMetricEntry} from 'shared/api/overview-metrics';
import {IOverviewMetricValue, OverviewMetricSlots} from './types';
import {TrendClassification} from 'segment/types';

export const MOCK_FAILING_OVERVIEW_METRIC_ID = 'custom-inactive-accounts';

const MOCK_VALUES: Partial<
	Record<string, Omit<IOverviewMetricValue, 'metricId'>>
> = {
	'custom-at-risk-accounts': {error: false, trend: null, value: 27},
	'custom-enterprise-accounts': {error: false, trend: null, value: 64},
	'custom-net-new-pipeline-generated': {error: false, trend: null, value: 38},
	[MOCK_FAILING_OVERVIEW_METRIC_ID]: {error: true, trend: null, value: 0},
	'suggested-new-accounts': {
		error: false,
		trend: {
			percentage: 22.5,
			trendClassification: TrendClassification.Positive,
		},
		value: 142,
	},
	'suggested-stalled-accounts': {
		error: false,
		trend: {
			percentage: 0,
			trendClassification: TrendClassification.Neutral,
		},
		value: 0,
	},
	'suggested-total-accounts': {
		error: false,
		trend: {
			percentage: 8.4,
			trendClassification: TrendClassification.Positive,
		},
		value: 512,
	},
};

const getDefaultOverviewMetricIds = () =>
	DEFAULT_OVERVIEW_METRIC_KEYS.map(
		(key) => `suggested-${key}`
	) as OverviewMetricSlots<string>;

const getLifecycleOverviewMetricIds = (lifecycleId: string) =>
	(findMockLifecycleSlots(lifecycleId) as
		| OverviewMetricSlots<string>
		| undefined) ?? getDefaultOverviewMetricIds();

const toOverviewMetricSlots = (ids: OverviewMetricSlots<string>) =>
	ids.map((id) => findMockMetric(id)!) as OverviewMetricSlots;

export function getMockLifecycleOverviewMetrics(lifecycleId: string) {
	return toOverviewMetricSlots(getLifecycleOverviewMetricIds(lifecycleId));
}

const resolveMockEntryId = async (entry: IOverviewMetricEntry) =>
	'id' in entry && entry.id
		? entry.id
		: (await mock.create(entry as Parameters<typeof mock.create>[0])).id;

export async function saveMockLifecycleOverviewMetrics(
	lifecycle: {id: string; name?: string},
	entries?: OverviewMetricSlots<IOverviewMetricEntry>
) {
	const ids = entries
		? ((await Promise.all(
				entries.map(resolveMockEntryId)
			)) as OverviewMetricSlots<string>)
		: getDefaultOverviewMetricIds();

	if (ids.some((id) => !findMockMetric(id))) {
		throw new Error(`Unknown overview metric in ${ids.join(', ')}`);
	}

	saveMockLifecycleSlots({...lifecycle, slots: ids});

	return toOverviewMetricSlots(ids);
}

export function getMockOverviewMetricValues(lifecycleId: string) {
	return getLifecycleOverviewMetricIds(lifecycleId).map((metricId) => ({
		error: false,
		trend: null,
		value: 0,
		...MOCK_VALUES[metricId],
		metricId,
	})) as OverviewMetricSlots<IOverviewMetricValue>;
}
