import {setUriQueryValues} from 'shared/util/url';

export const OVERVIEW_METRICS_VIEW = 'overview-metrics';

export type OverviewMetricCardNumber = 1 | 2 | 3;

export const toEditOverviewMetricsURL = ({
	card,
	editLifecycleURL,
	lifecycleId,
}: {
	card: OverviewMetricCardNumber;
	editLifecycleURL: string;
	lifecycleId: string;
}) =>
	setUriQueryValues(
		{card, lifecycleId, view: OVERVIEW_METRICS_VIEW},
		editLifecycleURL
	);

export const getOverviewMetricCardIndex = (card?: string) => {
	const number = Number(card);

	return [1, 2, 3].includes(number) ? number - 1 : 0;
};
