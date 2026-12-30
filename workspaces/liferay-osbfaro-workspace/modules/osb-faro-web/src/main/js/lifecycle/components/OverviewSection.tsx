import ClayLayout from '@clayui/layout';
import type {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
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

const renderTrendLabel = (percentageNode: React.ReactNode) =>
	sub(Liferay.Language.get('x-vs-last-x-months'), [percentageNode, 3], false);

interface IOverviewMetricCardProps {
	cardNumber: OverviewMetricCardNumber;
	error: boolean;
	loading: boolean;
	metric: IOverviewMetricDefinition;
	metricValue?: IOverviewMetricValue;
	onEditMetric?: (card: OverviewMetricCardNumber) => void;
}

const OverviewMetricCard: React.FC<IOverviewMetricCardProps> = ({
	cardNumber,
	error,
	loading,
	metric,
	metricValue,
	onEditMetric,
}) => {
	const failed = !loading && (error || !metricValue || metricValue.error);

	const trend =
		metric.accountLifecycleMetricSource === OverviewMetricSource.Suggested
			? metricValue?.trend
			: null;

	return (
		<ClayLayout.Col className="d-flex" lg={4} md={12}>
			<MetricCard
				actions={
					onEditMetric && [
						{
							label: Liferay.Language.get('edit-metric'),
							onClick: () => onEditMetric(cardNumber),
							symbol: 'pencil',
						},
					]
				}
				description={getOverviewMetricDescription(metric)}
				errorMessage={
					failed
						? Liferay.Language.get(
								'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
							)
						: undefined
				}
				loading={loading}
				minHeight={CARD_MIN_HEIGHT}
				renderTrendLabel={trend ? renderTrendLabel : undefined}
				title={getOverviewMetricName(metric)}
				trend={trend ?? undefined}
				trendClassName="text-lowercase"
				value={metricValue?.value ?? 0}
			/>
		</ClayLayout.Col>
	);
};

interface IOverviewSectionProps {
	error?: boolean;
	loading?: boolean;
	metricValues?: OverviewMetricSlots<IOverviewMetricValue> | null;
	metrics: OverviewMetricSlots;
	onEditMetric?: (card: OverviewMetricCardNumber) => void;
}

const OverviewSection: React.FC<IOverviewSectionProps> = ({
	error = false,
	loading = false,
	metricValues,
	metrics,
	onEditMetric,
}) => (
	<>
		<SectionHeader
			icon="box-container"
			title={Liferay.Language.get('overview')}
		/>

		<ClayLayout.Row className="row g-4">
			{metrics.map((metric, index) => (
				<OverviewMetricCard
					cardNumber={(index + 1) as OverviewMetricCardNumber}
					error={error}
					key={`${index}-${metric.id}`}
					loading={loading}
					metric={metric}
					metricValue={metricValues?.find(
						({metricId}) => metricId === metric.id
					)}
					onEditMetric={onEditMetric}
				/>
			))}
		</ClayLayout.Row>
	</>
);

export default OverviewSection;
