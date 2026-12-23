import AttributeConjunctionDisplay from './AttributeConjunctionDisplay';
import DateFilterConjunctionDisplay from './DateFilterConjunctionDisplay';
import OccurenceConjunctionDisplay from './OccurenceConjunctionDisplay';
import React from 'react';
import {ATTRIBUTE_PROPERTY_PREFIX} from 'segment/segment-editor/dynamic/utils/constants';
import {CustomValue} from 'shared/util/records';
import {
	getFilterCriterionIMapByPropertyName,
	getFilterCriterionIMapByPropertyNamePrefix,
	hasAttributeFilterCriterion,
} from 'segment/segment-editor/dynamic/utils/custom-inputs';
import {getOperatorLabel} from '../utils';
import {getSegmentCategoryLabel} from 'segment/utils/labels';
import {IDisplayComponentProps} from '../types';
import {Map} from 'immutable';
import {SegmentCategories} from 'shared/util/constants';

const IndividualActivityDisplay: React.FC<IDisplayComponentProps> = ({
	criterion,
	property,
	segmentCategory,
}) => {
	const {operatorName, value} = criterion;

	const valueIMap = value as CustomValue;

	const {label, type} = property;

	return (
		<>
			<span className="sentence-start">
				{getSegmentCategoryLabel(segmentCategory)}
			</span>

			<span>{getOperatorLabel(operatorName ?? '', type)}</span>

			<span>
				{segmentCategory === SegmentCategories.Account
					? Liferay.Language.get(
							'at-least-one-individual-who-performed'
						)
					: Liferay.Language.get('performed').toLowerCase()}
			</span>

			<b>{label}</b>

			<OccurenceConjunctionDisplay
				operatorName={valueIMap.get('operator')}
				value={valueIMap.get('value')}
			/>

			<DateFilterConjunctionDisplay
				conjunctionCriterion={(
					getFilterCriterionIMapByPropertyName(valueIMap, 'day') ||
					Map({propertyName: 'day'})
				).toJS()}
			/>

			{hasAttributeFilterCriterion(
				valueIMap,
				ATTRIBUTE_PROPERTY_PREFIX
			) && (
				<AttributeConjunctionDisplay
					conjunctionCriterion={getFilterCriterionIMapByPropertyNamePrefix(
						valueIMap,
						ATTRIBUTE_PROPERTY_PREFIX
					).toJS()}
					label={Liferay.Language.get('where-activity-attribute')}
				/>
			)}
		</>
	);
};

export default IndividualActivityDisplay;
