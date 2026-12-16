import ClayButton from '@clayui/button';
import PickerTriggerButton from 'shared/components/PickerTriggerButton';
import React from 'react';
import StageConditionRow from 'lifecycle/components/StageConditionRow';
import {
	CONNECTOR_LABEL_BY_MATCH_LOGIC,
	MATCH_LOGIC_OPTIONS,
} from 'lifecycle/utils/lifecycleOperators';
import {
	createStageCondition,
	ICriteria,
	IStageCondition,
	MatchLogic,
} from 'lifecycle/utils/stageConfiguration';
import {ICatalogField} from 'shared/api/catalog';
import {Icon, Option, Picker} from '@clayui/core';
import {removeAtIndex} from 'shared/util/array';
import {sub} from 'shared/util/lang';

interface ICriteriaBuilderProps {
	addLabel: string;
	criteria: ICriteria;
	fields?: ICatalogField[];
	matchLabel: string;
	onChange: (criteria: ICriteria) => void;
}

const CriteriaBuilder: React.FC<ICriteriaBuilderProps> = ({
	addLabel,
	criteria,
	fields = [],
	matchLabel,
	onChange,
}) => {
	const {conditions, matchLogic} = criteria;

	const connectorLabel = CONNECTOR_LABEL_BY_MATCH_LOGIC[matchLogic];

	const updateCondition = (
		conditionIndex: number,
		patch: Partial<IStageCondition>
	) =>
		onChange({
			...criteria,
			conditions: conditions.map((current, currentIndex) =>
				currentIndex === conditionIndex
					? {...current, ...patch}
					: current
			),
		});

	const addCondition = () =>
		onChange({
			...criteria,
			conditions: [...conditions, createStageCondition()],
		});

	const removeCondition = (conditionIndex: number) =>
		onChange({
			...criteria,
			conditions: removeAtIndex(conditions, conditionIndex),
		});

	return (
		<div className="border overflow-hidden rounded">
			<div className="align-items-center border-bottom c-gap-2 d-flex p-3 stage-configuration-panel__match text-secondary">
				{sub(
					matchLabel,
					[
						<Picker
							aria-label={Liferay.Language.get('match-logic')}
							as={PickerTriggerButton}
							buttonClassName="align-items-center d-inline-flex"
							disabled={conditions.length < 2}
							iconClassName="mt-0"
							items={MATCH_LOGIC_OPTIONS}
							key="matchLogic"
							label={
								matchLogic === MatchLogic.Any
									? Liferay.Language.get('any')
									: Liferay.Language.get('all')
							}
							onSelectionChange={(selectedMatchLogic) =>
								onChange({
									...criteria,
									matchLogic:
										selectedMatchLogic as MatchLogic,
								})
							}
							selectedKey={matchLogic}
							size="xs"
						>
							{(item) => (
								<Option key={item.value}>{item.label}</Option>
							)}
						</Picker>,
					],
					false
				)}
			</div>

			<div className="p-3">
				{conditions.map((condition, conditionIndex) => (
					<React.Fragment key={condition.key}>
						{conditionIndex > 0 && (
							<div className="font-weight-semi-bold my-2 text-secondary text-uppercase">
								{connectorLabel}
							</div>
						)}

						<StageConditionRow
							condition={condition}
							fields={fields}
							index={conditionIndex + 1}
							onChange={(patch) =>
								updateCondition(conditionIndex, patch)
							}
							onRemove={
								conditionIndex > 0
									? () => removeCondition(conditionIndex)
									: undefined
							}
						/>
					</React.Fragment>
				))}

				<ClayButton
					className="mt-3"
					displayType="secondary"
					onClick={addCondition}
					size="xs"
				>
					<Icon
						className="inline-item inline-item-before"
						symbol="plus"
					/>

					{addLabel}
				</ClayButton>
			</div>
		</div>
	);
};

export default CriteriaBuilder;
