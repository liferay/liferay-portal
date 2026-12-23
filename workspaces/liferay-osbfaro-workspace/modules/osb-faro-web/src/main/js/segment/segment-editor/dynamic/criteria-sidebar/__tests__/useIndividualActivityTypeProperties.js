import {
	CustomFunctionOperators,
	NotOperators,
	RelationalOperators,
} from '../../utils/constants';
import {extractIndividualActivityTypes} from '../useIndividualActivityTypeProperties';
import {fromJS} from 'immutable';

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
});
