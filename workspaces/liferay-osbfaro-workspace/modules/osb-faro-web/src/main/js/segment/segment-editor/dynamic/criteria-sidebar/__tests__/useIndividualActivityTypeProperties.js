import client from 'shared/apollo/client';
import React from 'react';
import {
	CustomFunctionOperators,
	NotOperators,
	RelationalOperators,
} from '../../utils/constants';
import {
	extractIndividualActivityTypes,
	useIndividualActivityTypeProperties,
} from '../useIndividualActivityTypeProperties';
import {fromJS} from 'immutable';
import {ReferencedObjectsContext} from '../../context/referencedObjects';
import {renderHook, waitFor} from '@testing-library/react';

jest.mock('shared/apollo/client', () => ({
	__esModule: true,
	default: {query: jest.fn()},
}));

const createCriterion = (operatorName, activityType) => ({
	operatorName,
	propertyName: activityType,
	value: fromJS({
		criterionGroup: {
			items: [
				{
					operatorName: RelationalOperators.EQ,
					propertyName: 'activityType',
					value: activityType,
				},
			],
		},
		operator: RelationalOperators.GE,
		value: 1,
	}),
});

describe('useIndividualActivityTypeProperties', () => {
	describe('extractIndividualActivityTypes', () => {
		it('should extract the activity types of the Marketo activity criteria', () => {
			expect(
				extractIndividualActivityTypes({
					conjunctionName: 'and',
					items: [
						createCriterion(
							CustomFunctionOperators.IndividualActivitiesFilterByCount,
							'emailOpened'
						),
						{
							conjunctionName: 'or',
							items: [
								createCriterion(
									NotOperators.NotIndividualActivitiesFilterByCount,
									'formFilled'
								),
								createCriterion(
									CustomFunctionOperators.IndividualActivitiesFilterByCount,
									'emailOpened'
								),
							],
						},
						{
							operatorName: RelationalOperators.EQ,
							propertyName: 'firstName',
							value: 'test',
						},
					],
				})
			).toEqual(['emailOpened', 'formFilled']);

			expect(extractIndividualActivityTypes(null)).toEqual([]);
		});
	});

	it('should register only the activity types the criteria use, with their names', async () => {
		const addProperty = jest.fn();

		client.query.mockResolvedValueOnce({
			data: {
				individualActivityTypes: {
					individualActivityTypes: [
						{id: 'emailOpened', name: 'Open Email'},
						{id: 'formFilled', name: 'Fill Out Form'},
					],
					total: 2,
				},
			},
		});

		const criteria = createCriterion(
			CustomFunctionOperators.IndividualActivitiesFilterByCount,
			'emailOpened'
		);

		renderHook(
			() =>
				useIndividualActivityTypeProperties({
					channelId: '123',
					criteria,
				}),
			{
				wrapper: ({children}) => (
					<ReferencedObjectsContext.Provider value={{addProperty}}>
						{children}
					</ReferencedObjectsContext.Provider>
				),
			}
		);

		await waitFor(() => expect(addProperty).toHaveBeenCalledTimes(1));

		expect(addProperty.mock.calls[0][0]).toMatchObject({
			label: 'Open Email',
			name: 'emailOpened',
		});
	});
});
