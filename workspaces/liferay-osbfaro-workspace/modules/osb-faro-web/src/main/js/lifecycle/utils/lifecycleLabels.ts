import {getPluralMessage, sub} from 'shared/util/lang';
import type {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {OverviewMetricKey} from 'lifecycle/utils/types';

export const getMetricCardLabel = (index: number) =>
	sub(Liferay.Language.get('metric-card-x'), [index + 1]) as string;

export const getStageCountLabel = (count: number) =>
	getPluralMessage(
		Liferay.Language.get('1-stage'),
		Liferay.Language.get('x-stages'),
		count,
		true
	) as string;

export const getMaxTimeInStageLabel = (maxDuration: number | null) => {
	if (maxDuration == null) {
		return Liferay.Language.get('disabled');
	}

	return getPluralMessage(
		Liferay.Language.get('enabled-1-day'),
		Liferay.Language.get('enabled-x-days'),
		maxDuration,
		true
	) as string;
};

const OVERVIEW_METRIC_TEXT: Record<
	OverviewMetricKey,
	{description: string; name: string}
> = {
	'new-accounts': {
		description: Liferay.Language.get(
			'displays-the-accounts-that-entered-this-lifecycle-within-the-selected-timeframe'
		),
		name: Liferay.Language.get('new-accounts'),
	},
	'stalled-accounts': {
		description: Liferay.Language.get(
			'displays-the-accounts-that-exceeded-the-max-time-in-stage-set-for-their-current-stage'
		),
		name: Liferay.Language.get('stalled-accounts'),
	},
	'total-accounts': {
		description: Liferay.Language.get(
			'displays-all-accounts-in-this-lifecycle-within-the-selected-timeframe'
		),
		name: Liferay.Language.get('total-accounts'),
	},
};

type OverviewMetricText = Pick<
	IOverviewMetricDefinition,
	'description' | 'key' | 'name'
>;

export const getOverviewMetricName = ({key, name}: OverviewMetricText) =>
	(key && OVERVIEW_METRIC_TEXT[key]?.name) || name;

export const getOverviewMetricDescription = ({
	description,
	key,
}: OverviewMetricText) =>
	(key && OVERVIEW_METRIC_TEXT[key]?.description) || description;

export const matchesOverviewMetricName = (
	metric: OverviewMetricText,
	term: string
) =>
	getOverviewMetricName(metric)
		.toLowerCase()
		.includes(term.trim().toLowerCase());

export const sortOverviewMetricsByName = <T extends OverviewMetricText>(
	metrics: T[]
) =>
	metrics
		.map((metric) => ({metric, name: getOverviewMetricName(metric)}))
		.sort((metricA, metricB) => metricA.name.localeCompare(metricB.name))
		.map(({metric}) => metric);
