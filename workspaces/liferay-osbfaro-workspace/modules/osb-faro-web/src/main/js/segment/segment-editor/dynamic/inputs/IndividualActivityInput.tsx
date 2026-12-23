import ClayButton from '@clayui/button';
import ClayIcon from 'shared/components/Icon';
import DateFilterConjunctionInput from './components/DateFilterConjunctionInput';
import Form from 'shared/components/form';
import IndividualActivityAttributeFilterSection from './components/IndividualActivityAttributeFilterSection';
import OccurenceConjunctionInput from './components/OccurenceConjunctionInput';
import React, {useCallback, useMemo, useState} from 'react';
import {
	ACTIVITY_TYPE_KEY,
	ATTRIBUTE_PROPERTY_PREFIX,
	FunctionalOperators,
	RelationalOperators,
} from '../utils/constants';
import {
	AttributeConjunctionChangeParams,
	Criterion,
	ISegmentEditorCustomInputBase,
} from '../utils/types';
import {CustomValue} from 'shared/util/records';
import {fromJS, Map} from 'immutable';
import {
	getFilterCriterionIMapByPropertyName,
	getFilterCriterionIMapByPropertyNamePrefix,
	getFilterValueByPropertyName,
	getIndexFromPropertyName,
	getIndexFromPropertyNamePrefix,
	hasAttributeFilterCriterion,
	removeItemsByIndex,
} from '../utils/custom-inputs';
import {getSegmentCategoryLabel} from 'segment/utils/labels';
import {isBoolean, isNil} from 'lodash';
import {SegmentCategories} from 'shared/util/constants';

const DAY_KEY = 'day';

type State = {
	attribute: boolean;
	attributeValue: boolean;
	dateFilter: boolean;
	occurenceCount: boolean;
};

interface IIndividualActivityInputProps extends ISegmentEditorCustomInputBase {
	channelId: string;
	segmentCategory: SegmentCategories;
	touched: State;
	valid: State;
}

const IndividualActivityInput: React.FC<IIndividualActivityInputProps> = ({
	channelId,
	displayValue,
	onChange,
	operatorRenderer: OperatorDropdown,
	property,
	segmentCategory,
	touched,
	valid,
	value: valueIMap,
}) => {
	const [showAttributeFilter, setShowAttributeFilter] = useState(() =>
		hasAttributeFilterCriterion(valueIMap, ATTRIBUTE_PROPERTY_PREFIX)
	);

	const activityType =
		getFilterValueByPropertyName(valueIMap, ACTIVITY_TYPE_KEY) ??
		property.name;

	const setItem = (
		value: CustomValue,
		index: number,
		criterion: Criterion
	): CustomValue =>
		(index >= 0
			? value.mergeIn(
					['criterionGroup', 'items', index],
					fromJS(criterion)
				)
			: value.updateIn(['criterionGroup', 'items'], (items: any) =>
					items.push(fromJS(criterion))
				)) as CustomValue;

	const handleAttributeConjunctionChange = useCallback(
		({
			criterion,
			touched: conjunctionTouched,
			valid: conjunctionValid,
		}: AttributeConjunctionChangeParams) => {
			onChange({
				touched: {...touched, ...conjunctionTouched},
				valid: {...valid, ...conjunctionValid},
				value: setItem(
					valueIMap,
					getIndexFromPropertyNamePrefix(
						valueIMap,
						ATTRIBUTE_PROPERTY_PREFIX
					),
					criterion
				),
			});
		},
		[onChange, valueIMap, touched, valid]
	);

	const handleClearAttributeFilter = useCallback(() => {
		const attributeIndex = getIndexFromPropertyNamePrefix(
			valueIMap,
			ATTRIBUTE_PROPERTY_PREFIX
		);

		setShowAttributeFilter(false);

		onChange({
			touched: {...touched, attribute: false, attributeValue: false},
			valid: {...valid, attribute: true, attributeValue: true},
			value:
				attributeIndex >= 0
					? removeItemsByIndex(valueIMap, [attributeIndex])
					: valueIMap,
		});
	}, [onChange, valueIMap, touched, valid]);

	const handleDateFilterConjunctionChange = useCallback(
		(criterion: Criterion | null) => {
			const dayIndex = getIndexFromPropertyName(valueIMap, DAY_KEY);

			let value: CustomValue;

			if (isNil(criterion)) {
				value =
					dayIndex >= 0
						? removeItemsByIndex(valueIMap, [dayIndex])
						: valueIMap;
			}
			else {
				value = setItem(valueIMap, dayIndex, criterion);
			}

			onChange({
				touched: {
					...touched,
					dateFilter: !!criterion?.touched,
				},
				valid: {
					...valid,
					dateFilter: isNil(criterion) || !!criterion.valid,
				},
				value,
			});
		},
		[onChange, valueIMap, touched, valid]
	);

	const handleOccurenceConjunctionChange = useCallback(
		({
			criterion,
			touched: occurenceCountTouched,
			valid: occurenceCountValid,
		}: {
			criterion?: Criterion;
			touched?: boolean;
			valid?: boolean;
		}) => {
			let value = valueIMap;

			if (criterion?.operatorName) {
				value = valueIMap.set(
					'operator',
					criterion.operatorName
				) as CustomValue;
			}
			else if (!isNil(criterion?.value)) {
				value = valueIMap.set('value', criterion.value) as CustomValue;
			}

			onChange({
				touched: isBoolean(occurenceCountTouched)
					? {...touched, occurenceCount: occurenceCountTouched}
					: touched,
				valid: isBoolean(occurenceCountValid)
					? {...valid, occurenceCount: occurenceCountValid}
					: valid,
				value,
			});
		},
		[onChange, valueIMap, touched, valid]
	);

	const dateFilterConjunctionCriterion = useMemo(
		() =>
			(
				getFilterCriterionIMapByPropertyName(valueIMap, DAY_KEY) ||
				Map({propertyName: DAY_KEY})
			).toJS(),
		[valueIMap]
	);

	return (
		<div className="criteria-statement">
			<Form.Group autoFit>
				<Form.GroupItem
					className="font-weight-semibold text-secondary"
					label
					shrink
				>
					{getSegmentCategoryLabel(segmentCategory)}
				</Form.GroupItem>

				<OperatorDropdown />

				<Form.GroupItem className="entity-name" label shrink>
					{segmentCategory === SegmentCategories.Account
						? Liferay.Language.get(
								'at-least-one-individual-who-performed'
							)
						: Liferay.Language.get('performed').toLowerCase()}
				</Form.GroupItem>

				<Form.GroupItem className="display-value" label shrink>
					<b>{displayValue}</b>
				</Form.GroupItem>

				<OccurenceConjunctionInput
					onChange={handleOccurenceConjunctionChange}
					operatorName={
						valueIMap.get('operator') as FunctionalOperators &
							RelationalOperators
					}
					touched={touched.occurenceCount}
					valid={valid.occurenceCount}
					value={valueIMap.get('value')}
				/>

				<DateFilterConjunctionInput
					conjunctionCriterion={dateFilterConjunctionCriterion}
					onChange={handleDateFilterConjunctionChange}
				/>
			</Form.Group>

			{showAttributeFilter ? (
				<IndividualActivityAttributeFilterSection
					activityType={activityType}
					channelId={channelId}
					conjunctionCriterion={(
						getFilterCriterionIMapByPropertyNamePrefix(
							valueIMap,
							ATTRIBUTE_PROPERTY_PREFIX
						) || Map({propertyName: ATTRIBUTE_PROPERTY_PREFIX})
					).toJS()}
					onChange={handleAttributeConjunctionChange}
					onClear={handleClearAttributeFilter}
					touched={{
						attribute: touched.attribute,
						attributeValue: touched.attributeValue,
					}}
					valid={{
						attribute: valid.attribute,
						attributeValue: valid.attributeValue,
					}}
				/>
			) : (
				<Form.Group autoFit>
					<ClayButton
						className="button-root"
						displayType="secondary"
						onClick={() => setShowAttributeFilter(true)}
					>
						<ClayIcon symbol="plus" />

						<span className="ml-2">
							{Liferay.Language.get('add-activity-attribute')}
						</span>
					</ClayButton>
				</Form.Group>
			)}
		</div>
	);
};

export default IndividualActivityInput;
