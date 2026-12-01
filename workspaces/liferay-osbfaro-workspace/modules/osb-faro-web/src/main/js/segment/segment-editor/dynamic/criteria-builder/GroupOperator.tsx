import Form from 'shared/components/form';
import PickerTriggerButton from 'shared/components/PickerTriggerButton';
import React from 'react';
import {Conjunctions} from '../utils/constants';
import {Option, Picker} from '@clayui/core';
import {sub} from 'shared/util/lang';

const GROUP_OPERATOR_OPTIONS = [
	{label: Liferay.Language.get('all'), value: Conjunctions.And},
	{label: Liferay.Language.get('any'), value: Conjunctions.Or},
];

const getSelectedOption = (conjunctionName: string) =>
	GROUP_OPERATOR_OPTIONS.find(({value}) => value === conjunctionName) ??
	GROUP_OPERATOR_OPTIONS[0];

/**
 * The operator of a group as a plain sentence, such as "All of these criteria
 * are met.", used as the accessible name of the group.
 */
export const getGroupOperatorLabel = (conjunctionName: string): string =>
	sub(Liferay.Language.get('x-of-these-criteria-are-met'), [
		getSelectedOption(conjunctionName).label,
	]) as string;

interface IGroupOperatorProps {
	conjunctionName: string;
	id: string;
	onChange: (conjunctionName: Conjunctions) => void;
}

/**
 * The "All / Any of these criteria are met" control the lifecycle stage
 * configuration uses to match its conditions, with the same trigger button.
 */
const GroupOperator: React.FC<IGroupOperatorProps> = ({
	conjunctionName,
	id,
	onChange,
}) => {
	const selectedOption = getSelectedOption(conjunctionName);

	const parts = sub(
		Liferay.Language.get('x-of-these-criteria-are-met'),
		[
			<Picker
				aria-label={getGroupOperatorLabel(conjunctionName)}
				as={PickerTriggerButton}
				buttonClassName="align-items-center d-inline-flex"
				id={id}
				items={GROUP_OPERATOR_OPTIONS}
				key="matchLogic"
				label={selectedOption.label}
				onSelectionChange={(value) => onChange(value as Conjunctions)}
				selectedKey={selectedOption.value}
				size="xs"
			>
				{({label, value}) => <Option key={value}>{label}</Option>}
			</Picker>,
		],
		false
	) as React.ReactNode[];

	return (
		<div className="group-operator">
			<Form.Group autoFit className="align-items-center mb-0">
				{parts.map((part, index) =>
					typeof part === 'string' ? (
						part.trim() && (
							<Form.GroupItem
								className="entity-name"
								key={index}
								label
								shrink
							>
								{part.trim()}
							</Form.GroupItem>
						)
					) : (
						<Form.GroupItem key={index} shrink>
							{part}
						</Form.GroupItem>
					)
				)}
			</Form.Group>
		</div>
	);
};

export default GroupOperator;
