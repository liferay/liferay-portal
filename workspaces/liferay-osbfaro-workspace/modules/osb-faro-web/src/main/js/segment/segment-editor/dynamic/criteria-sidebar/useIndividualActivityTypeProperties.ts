import client from 'shared/apollo/client';
import {
	createIndividualActivityProperty,
	getIndividualActivityType,
} from '../utils/utils';
import {CustomFunctionOperators, NotOperators} from '../utils/constants';
import {
	IndividualActivityTypesData,
	IndividualActivityTypesQuery,
	IndividualActivityTypesVariables,
} from '../queries/IndividualActivitiesQuery';
import {ReferencedObjectsContext} from '../context/referencedObjects';
import {useContext, useEffect} from 'react';

export const INDIVIDUAL_ACTIVITY_TYPES_MAX_SIZE = 1000;

const INDIVIDUAL_ACTIVITY_OPERATORS: string[] = [
	CustomFunctionOperators.IndividualActivitiesFilterByCount,
	NotOperators.NotIndividualActivitiesFilterByCount,
];

export const extractIndividualActivityTypes = (criteria: any): string[] => {
	if (!criteria) {
		return [];
	}

	if (criteria.items) {
		return Array.from(
			new Set<string>(
				criteria.items.flatMap(extractIndividualActivityTypes)
			)
		);
	}

	if (!INDIVIDUAL_ACTIVITY_OPERATORS.includes(criteria.operatorName)) {
		return [];
	}

	const activityType = getIndividualActivityType(criteria.value);

	return activityType ? [activityType] : [];
};

export const useIndividualActivityTypeProperties = ({
	channelId,
	criteria,
}: {
	channelId?: string;
	criteria: any;
}) => {
	const {addProperty} = useContext(ReferencedObjectsContext);

	useEffect(() => {
		const activityTypes = extractIndividualActivityTypes(criteria);

		if (!addProperty || !channelId || !activityTypes.length) {
			return;
		}

		let cancelled = false;

		client
			.query<
				IndividualActivityTypesData,
				IndividualActivityTypesVariables
			>({
				query: IndividualActivityTypesQuery,
				variables: {
					channelId,
					page: 0,
					size: INDIVIDUAL_ACTIVITY_TYPES_MAX_SIZE,
				},
			})
			.then(({data}) => {
				if (cancelled) {
					return;
				}

				(data?.individualActivityTypes?.individualActivityTypes ?? [])
					.filter(({id}) => activityTypes.includes(id))
					.forEach((individualActivityType) =>
						addProperty(
							createIndividualActivityProperty(
								individualActivityType
							)
						)
					);
			})
			.catch(() => {});

		return () => {
			cancelled = true;
		};
	}, [channelId, criteria]);
};
