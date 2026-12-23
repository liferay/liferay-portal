import React, {useContext} from 'react';
import {Criterion} from 'segment/segment-editor/dynamic/utils/types';
import {getAttributeConditionLabels} from 'segment/segment-editor/dynamic/inputs/components/attribute-conjunction-input/utils';
import {ReferencedObjectsContext} from 'segment/segment-editor/dynamic/context/referencedObjects';

interface IAttributeConjunctionDisplayProps {
	conjunctionCriterion: Criterion;
	label?: string;
}

const AttributeConjunctionDisplay: React.FC<
	IAttributeConjunctionDisplayProps
> = ({
	conjunctionCriterion,
	label = Liferay.Language.get('where-event-attribute'),
}) => {
	const {referencedEntities} = useContext(ReferencedObjectsContext);

	const labels = getAttributeConditionLabels(
		conjunctionCriterion,
		referencedEntities
	);

	if (!labels) {
		return (
			<b className="undefined-entity">
				{Liferay.Language.get('undefined-attribute')}
			</b>
		);
	}

	const {displayName, displayValue, operatorLabel} = labels;

	return (
		<>
			<span className="text-nowrap">{label.toLowerCase()}</span>

			<b className="text-secondary">{displayName}</b>

			<b className="text-secondary">{operatorLabel}</b>

			<b className="text-secondary">{displayValue}</b>
		</>
	);
};

export default AttributeConjunctionDisplay;
