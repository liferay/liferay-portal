import AttributeFilterBox from './AttributeFilterBox';
import React from 'react';
import {ATTRIBUTES_PAGE_SIZE} from './attribute-conjunction-input/utils';
import {Attribute, AttributeTypes} from 'event-analysis/utils/types';
import {
	AttributeConjunctionChangeParams,
	AttributeFilterState,
	Criterion,
} from '../../utils/types';
import {
	AttributesDataSourceFn,
	AttributeValuesDataSourceFn,
} from './attribute-conjunction-input';
import {DataTypes} from 'shared/types/DataTypes';
import {
	IndividualActivityAttribute,
	IndividualActivityAttributesData,
	IndividualActivityAttributesQuery,
	IndividualActivityAttributesVariables,
	IndividualActivityAttributeValuesData,
	IndividualActivityAttributeValuesQuery,
	IndividualActivityAttributeValuesVariables,
} from '../../queries/IndividualActivitiesQuery';
import {IPaginatedDataSourceParams} from 'shared/hooks/usePaginatedRequest';
import {SafeResults} from 'shared/hoc/util';
import {useApolloClient, useQuery} from '@apollo/client';

export const toAttribute = ({
	displayName,
	encodedName,
	name,
}: IndividualActivityAttribute): Attribute => ({
	dataType: DataTypes.String,
	displayName: displayName || name,
	id: encodedName,
	name,
	type: AttributeTypes.Local,
});

interface IIndividualActivityAttributeFilterSectionProps {
	activityType: string;
	channelId: string;
	conjunctionCriterion: Criterion;
	onChange: (params: AttributeConjunctionChangeParams) => void;
	onClear: () => void;
	touched: AttributeFilterState;
	valid: AttributeFilterState;
}

const IndividualActivityAttributeFilterSection: React.FC<
	IIndividualActivityAttributeFilterSectionProps
> = ({
	activityType,
	channelId,
	conjunctionCriterion,
	onChange,
	onClear,
	touched,
	valid,
}) => {
	const client = useApolloClient();

	const getVariables = ({
		page,
		pageSize,
		query,
	}: IPaginatedDataSourceParams): IndividualActivityAttributesVariables => ({
		activityType,
		channelId,
		keyword: query,
		page: page - 1,
		size: pageSize,
	});

	const result = useQuery<
		IndividualActivityAttributesData,
		IndividualActivityAttributesVariables
	>(IndividualActivityAttributesQuery, {
		skip: !activityType || !channelId,
		variables: getVariables({
			page: 1,
			pageSize: ATTRIBUTES_PAGE_SIZE,
			query: '',
		}),
	});

	if (!activityType || !channelId) {
		return null;
	}

	const attributesDataSourceFn: AttributesDataSourceFn = (params) =>
		client
			.query<
				IndividualActivityAttributesData,
				IndividualActivityAttributesVariables
			>({
				query: IndividualActivityAttributesQuery,
				variables: getVariables(params),
			})
			.then(({data}) => ({
				items: data.individualActivityAttributes.individualActivityAttributes.map(
					toAttribute
				),
				total: data.individualActivityAttributes.total,
			}));

	const attributeValuesDataSourceFn: AttributeValuesDataSourceFn =
		({name}) =>
		({page, pageSize, query}) =>
			client
				.query<
					IndividualActivityAttributeValuesData,
					IndividualActivityAttributeValuesVariables
				>({
					query: IndividualActivityAttributeValuesQuery,
					variables: {
						activityType,
						attributeName: name,
						channelId,
						keywords: query,
						size: pageSize,
						start: (page - 1) * pageSize,
					},
				})
				.then(({data}) => ({
					items: data.individualActivityAttributeValues
						.individualActivityAttributeValues,
					total: data.individualActivityAttributeValues.total,
				}));

	return (
		<SafeResults {...result} page={false} pageDisplay={false}>
			{(data: IndividualActivityAttributesData | undefined) => {
				const attributes = (
					data?.individualActivityAttributes
						?.individualActivityAttributes ?? []
				).map(toAttribute);

				if (!attributes.length) {
					return null;
				}

				return (
					<AttributeFilterBox
						attributes={attributes}
						attributesDataSourceFn={attributesDataSourceFn}
						attributeValuesDataSourceFn={
							attributeValuesDataSourceFn
						}
						conjunctionCriterion={conjunctionCriterion}
						entityLabel={Liferay.Language.get(
							'activity-attributes'
						)}
						label={Liferay.Language.get('where-activity-attribute')}
						onChange={onChange}
						onClear={onClear}
						touched={touched}
						valid={valid}
					/>
				);
			}}
		</SafeResults>
	);
};

export default IndividualActivityAttributeFilterSection;
