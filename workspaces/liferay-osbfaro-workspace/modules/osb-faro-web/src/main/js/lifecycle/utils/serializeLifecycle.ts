import {IStageConfig} from 'lifecycle/utils/stageConfiguration';
import {OverviewMetricSlot} from 'lifecycle/utils/overviewMetrics';
import {OverviewMetricSlots} from 'lifecycle/utils/types';

export const serializeLifecycle = ({
	description,
	name,
	overviewMetrics,
	stageConfigs,
}: {
	description: string;
	name: string;
	overviewMetrics?: OverviewMetricSlots<OverviewMetricSlot>;
	stageConfigs: IStageConfig[];
}) =>
	JSON.stringify({
		description,
		name,
		overviewMetrics,
		stages: stageConfigs.map((stage) => ({
			conditions: stage.conditions.map(
				({conditionValue, field, operator}) => ({
					conditionValue,
					field,
					operator,
				})
			),
			description: stage.description,
			id: stage.id,
			matchLogic: stage.matchLogic,
			maxTimeDays: stage.maxTimeDays,
			maxTimeEnabled: stage.maxTimeEnabled,
			name: stage.name,
		})),
	});
