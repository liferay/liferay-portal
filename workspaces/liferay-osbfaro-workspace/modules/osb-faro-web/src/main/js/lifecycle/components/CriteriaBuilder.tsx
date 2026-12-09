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
	MatchLogic,
} from 'lifecycle/utils/stageConfiguration';
import {ICatalogField} from 'shared/api/catalog';
import {Icon, Option, Picker} from '@clayui/core';
import {removeAtIndex} from 'shared/util/array';
import {sub} from 'shared/util/lang';

interface ICriteriaBuilderProps {
	addLabel: string;
	fields?: ICatalogField[];
	matchLabel: string;
	onChange: (value: ICriteria) => void;
	value: ICriteria;
}

const CriteriaBuilder: React.FC<ICriteriaBuilderProps> = ({
	addLabel,
	fields = [],
	matchLabel,
	onChange,
	value,
}) => {
	const {conditions, matchLogic} = value;

	const connectorLabel = CONNECTOR_LABEL_BY_MATCH_LOGIC[matchLogic];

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
							iconClassName="mt-0"
							disabled={conditions.length < 2}
							items={MATCH_LOGIC_OPTIONS}
							key="matchLogic"
							label={
								matchLogic === MatchLogic.Any
									? Liferay.Language.get('any')
									: Liferay.Language.get('all')
							}
							onSelectionChange={(key) =>
								onChange({
									...value,
									matchLogic: key as MatchLogic,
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
								onChange({
									...value,
									conditions: conditions.map(
										(current, currentIndex) =>
											currentIndex === conditionIndex
												? {...current, ...patch}
												: current
									),
								})
							}
							onRemove={
								conditionIndex > 0
									? () =>
											onChange({
												...value,
												conditions: removeAtIndex(
													conditions,
													conditionIndex
												),
											})
									: undefined
							}
						/>
					</React.Fragment>
				))}

				<ClayButton
					className="mt-3"
					displayType="secondary"
					onClick={() =>
						onChange({
							...value,
							conditions: [...conditions, createStageCondition()],
						})
					}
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
