import OverviewSection from 'lifecycle/components/OverviewSection';
import React from 'react';
import {OverviewMetricCardNumber} from 'lifecycle/utils/lifecycleRoutes';
import {OverviewMetricSlots} from 'lifecycle/utils/types';
import {useOverviewMetricValues} from 'lifecycle/hooks/useOverviewMetricValues';

interface ILifecycleOverviewProps {
	metrics: OverviewMetricSlots;
	onEditMetric?: (card: OverviewMetricCardNumber) => void;
}

const LifecycleOverview: React.FC<ILifecycleOverviewProps> = ({
	metrics,
	onEditMetric,
}) => {
	const {error, loading, metricValues} = useOverviewMetricValues();

	return (
		<OverviewSection
			error={error}
			loading={loading}
			metrics={metrics}
			metricValues={metricValues}
			onEditMetric={onEditMetric}
		/>
	);
};

export default LifecycleOverview;
