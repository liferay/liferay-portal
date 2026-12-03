import ClayLayout from '@clayui/layout';
import MetricCard from 'shared/components/MetricCard';
import React from 'react';
import {
	getOverviewMetricDescription,
	getOverviewMetricName,
} from '../utils/lifecycleLabels';
import {
	IOverviewMetricValue,
	OverviewMetricSlots,
	OverviewMetricSource,
} from '../utils/types';
import {OverviewMetricCardNumber} from '../utils/lifecycleRoutes';
import {SectionHeader} from 'shared/components/SectionHeader';
import {sub} from 'shared/util/lang';

const CARD_MIN_HEIGHT = 140;

interface IOverviewSectionProps {
	error?: boolean;
	loading?: boolean;
	metrics?: OverviewMetricSlots;
	onEditMetric?: (card: OverviewMetricCardNumber) => void;
	values?: OverviewMetricSlots<IOverviewMetricValue> | null;
}

const renderTrendLabel = (percentageNode: React.ReactNode) =>
	sub(Liferay.Language.get('x-vs-last-x-months'), [percentageNode, 3], false);

const OverviewSection: React.FC<IOverviewSectionProps> = ({
	error = false,
	loading = false,
	metrics,
	onEditMetric,
	values,
}) => {
	if (!metrics) {
		return null;
	}

	return (
		<>
			<SectionHeader
				icon="box-container"
				title={Liferay.Language.get('overview')}
			/>

			<ClayLayout.Row className="row g-4">
				{metrics.map((metric, index) => {
					const cardNumber = (index + 1) as OverviewMetricCardNumber;

					const metricValue = values?.find(
						({metricId}) => metricId === metric.id
					);

					const failed =
						!loading &&
						(error || !metricValue || metricValue.error);

					const trend =
						metric.source === OverviewMetricSource.Suggested
							? metricValue?.trend
							: null;

					return (
						<ClayLayout.Col
							key={`${cardNumber}-${metric.id}`}
							lg={4}
							md={12}
						>
							<MetricCard
								actions={
									onEditMetric && [
										{
											label: Liferay.Language.get(
												'edit-metric'
											),
											onClick: () =>
												onEditMetric(cardNumber),
											symbol: 'pencil',
										},
									]
								}
								description={getOverviewMetricDescription(
									metric
								)}
								errorMessage={
									failed
										? Liferay.Language.get(
												'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
											)
										: undefined
								}
								loading={loading}
								minHeight={CARD_MIN_HEIGHT}
								renderTrendLabel={
									trend ? renderTrendLabel : undefined
								}
								title={getOverviewMetricName(metric)}
								trend={trend ?? undefined}
								trendClassName="text-lowercase"
								value={metricValue?.value ?? 0}
							/>
						</ClayLayout.Col>
					);
				})}
			</ClayLayout.Row>
		</>
	);
};

export default OverviewSection;
