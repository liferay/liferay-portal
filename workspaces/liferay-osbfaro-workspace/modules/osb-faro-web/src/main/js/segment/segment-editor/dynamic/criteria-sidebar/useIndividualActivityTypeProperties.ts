import client from 'shared/apollo/client';
import {createIndividualActivityProperty} from '../utils/utils';
import {
	IndividualActivityTypesData,
	IndividualActivityTypesQuery,
	IndividualActivityTypesVariables,
} from '../queries/IndividualActivitiesQuery';
import {PropertyTypes, SUPPORTED_PROPERTY_TYPES_MAP} from '../utils/constants';
import {ReferencedObjectsContext} from '../context/referencedObjects';
import {useContext, useEffect} from 'react';

export const INDIVIDUAL_ACTIVITY_TYPES_MAX_SIZE = 1000;

const INDIVIDUAL_ACTIVITY_OPERATORS: string[] =
	SUPPORTED_PROPERTY_TYPES_MAP[PropertyTypes.IndividualActivity];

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

	return criteria.propertyName ? [criteria.propertyName] : [];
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
