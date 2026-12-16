import ChangeMetricMenu from 'lifecycle/components/ChangeMetricMenu';
import ClayAlert from '@clayui/alert';
import ClayLabel from '@clayui/label';
import LifecycleFieldRow from 'lifecycle/components/LifecycleFieldRow';
import React from 'react';
import {ClayInput} from '@clayui/form';
import {
	getOverviewMetricDescription,
	getOverviewMetricName,
} from 'lifecycle/utils/lifecycleLabels';
import {Heading, Text} from '@clayui/core';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';

interface ISuggestedMetricDetailsProps {
	metric: IOverviewMetricDefinition;
	onCreateMetric: () => void;
	onSelectExistingMetric: () => void;
}

const SuggestedMetricDetails: React.FC<ISuggestedMetricDetailsProps> = ({
	metric,
	onCreateMetric,
	onSelectExistingMetric,
}) => (
	<>
		<ClayAlert
			displayType="info"
			title={`${Liferay.Language.get('info')}:`}
		>
			{Liferay.Language.get(
				'this-is-a-suggested-metric-defined-by-liferay,-so-its-criteria-cannot-be-changed.-to-use-different-criteria,-change-the-metric-and-create-a-new-one'
			)}
		</ClayAlert>

		<ClayLabel displayType="info">
			{Liferay.Language.get('suggested')}
		</ClayLabel>

		<div className="mb-5 mt-3">
			<Text size={3}>{Liferay.Language.get('name')}</Text>

			<div className="align-items-center d-flex justify-content-between">
				<Heading level={2} weight="bold">
					{getOverviewMetricName(metric)}
				</Heading>

				<ChangeMetricMenu
					onCreate={onCreateMetric}
					onSelectExisting={onSelectExistingMetric}
				/>
			</div>
		</div>

		<LifecycleFieldRow
			icon="align-left"
			id="overviewMetricDescription"
			label={Liferay.Language.get('description')}
		>
			<ClayInput
				className="bg-white"
				id="overviewMetricDescription"
				readOnly
				value={getOverviewMetricDescription(metric)}
			/>
		</LifecycleFieldRow>
	</>
);

export default SuggestedMetricDetails;
