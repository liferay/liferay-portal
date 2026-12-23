import client from 'shared/apollo/client';
import {createIndividualActivityProperty} from '../utils/utils';
import {
	IndividualActivityType,
	IndividualActivityTypesData,
	IndividualActivityTypesQuery,
	IndividualActivityTypesVariables,
} from '../queries/IndividualActivitiesQuery';
import {PaginatedSource} from '../criterion-types/RemoteCriterionType';

export const individualActivityTypesPagination: PaginatedSource<IndividualActivityType> =
	{
		api: async ({channelId, keywords, page, pageSize}) => {
			const {data} = await client.query<
				IndividualActivityTypesData,
				IndividualActivityTypesVariables
			>({
				fetchPolicy: 'network-only',
				query: IndividualActivityTypesQuery,
				variables: {
					channelId,
					keyword: keywords,
					page: page - 1,
					size: pageSize,
				},
			});

			return {
				items:
					data?.individualActivityTypes?.individualActivityTypes ??
					[],
				totalCount: data?.individualActivityTypes?.total ?? 0,
			};
		},

		createProperty: createIndividualActivityProperty,
	};
