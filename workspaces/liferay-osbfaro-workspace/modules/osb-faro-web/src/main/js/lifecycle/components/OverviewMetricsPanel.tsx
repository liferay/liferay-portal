import ConditionChip from 'shared/components/condition-chip/ConditionChip';
import ConditionsPanel from 'shared/components/conditions-panel/ConditionsPanel';
import React from 'react';
import {ErrorIcon} from 'lifecycle/components/LifecycleStructure';
import {getMetricCardLabel} from 'lifecycle/utils/lifecycleLabels';
import {
	getOverviewMetricSlotName,
	OverviewMetricSlot,
} from 'lifecycle/utils/overviewMetrics';
import {OverviewMetricSlots} from 'lifecycle/utils/types';

interface IOverviewMetricsPanelProps {
	complete: OverviewMetricSlots<boolean>;
	errorCards: boolean[];
	onSelect: (index: number) => void;
	selectedIndex: number;
	slots: OverviewMetricSlots<OverviewMetricSlot>;
}

const OverviewMetricsPanel: React.FC<IOverviewMetricsPanelProps> = ({
	complete,
	errorCards,
	onSelect,
	selectedIndex,
	slots,
}) => (
	<ConditionsPanel title={Liferay.Language.get('overview-metrics')}>
		<div className="c-gap-2 d-flex flex-column px-4 py-3">
			{slots.map((metric, index) => {
				const failed = errorCards[index];

				return (
					<ConditionChip
						key={index}
						label={
							failed ? (
								<ErrorIcon />
							) : (
								getOverviewMetricSlotName(metric) ||
								Liferay.Language.get('new-metric')
							)
						}
						name={getMetricCardLabel(index)}
						onSelect={() => onSelect(index)}
						overline={getMetricCardLabel(index)}
						selected={index === selectedIndex}
						sticker={
							complete[index] && !failed
								? {
										displayType: 'success',
										symbol: 'check-circle',
									}
								: {
										displayType: 'warning',
										symbol: 'exclamation-circle',
									}
						}
					/>
				);
			})}
		</div>
	</ConditionsPanel>
);

export default OverviewMetricsPanel;
