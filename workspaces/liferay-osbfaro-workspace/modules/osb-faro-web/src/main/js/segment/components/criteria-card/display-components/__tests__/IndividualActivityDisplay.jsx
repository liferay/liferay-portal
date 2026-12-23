import IndividualActivityDisplay from '../IndividualActivityDisplay';
import React from 'react';
import {
	CustomFunctionOperators,
	PropertyTypes,
	RelationalOperators,
	TimeSpans,
} from 'segment/segment-editor/dynamic/utils/constants';
import {List, Map} from 'immutable';
import {render, screen} from '@testing-library/react';
import {SegmentCategories, SegmentTypes} from 'shared/util/constants';

const ATTRIBUTE_ID = '7072696d61727941747472696275746556616c7565';

const mockCriterion = {
	operatorName: CustomFunctionOperators.IndividualActivitiesFilterByCount,
	propertyName: 'emailOpened',
	value: Map({
		criterionGroup: Map({
			items: List([
				Map({
					operatorName: RelationalOperators.EQ,
					propertyName: 'activityType',
					value: 'emailOpened',
				}),
				Map({
					operatorName: RelationalOperators.GT,
					propertyName: 'day',
					value: TimeSpans.Last24Hours,
				}),
				Map({
					operatorName: RelationalOperators.EQ,
					propertyName: `attribute/${ATTRIBUTE_ID}`,
					value: 'Welcome',
				}),
			]),
		}),
		operator: RelationalOperators.GE,
		value: 2,
	}),
};

const mockProperty = {
	entityName: 'Marketo Activity',
	label: 'Open Email',
	name: 'emailOpened',
	propertyKey: 'individual-activity',
	type: PropertyTypes.IndividualActivity,
};

describe('IndividualActivityDisplay', () => {
	it('should render the activity type, the occurrence count, the time window and the attribute filter', () => {
		render(
			<IndividualActivityDisplay
				criterion={mockCriterion}
				property={mockProperty}
				segmentCategory={SegmentCategories.Individual}
				segmentType={SegmentTypes.Batch}
			/>
		);

		expect(screen.getByText(/^individual$/i)).toBeInTheDocument();
		expect(screen.getByText(/^has$/i)).toBeInTheDocument();
		expect(screen.getByText(/^performed$/i)).toBeInTheDocument();
		expect(screen.getByText('Open Email')).toBeInTheDocument();
		expect(screen.getByText('2')).toBeInTheDocument();
		expect(screen.getByText(/^last 24 hours$/i)).toBeInTheDocument();
		expect(
			screen.getByText(/^where activity attribute$/i)
		).toBeInTheDocument();
		expect(screen.getByText('primaryAttributeValue')).toBeInTheDocument();
		expect(screen.getByText('"Welcome"')).toBeInTheDocument();
	});

	it('should render the account wording in an account segment', () => {
		render(
			<IndividualActivityDisplay
				criterion={mockCriterion}
				property={mockProperty}
				segmentCategory={SegmentCategories.Account}
				segmentType={SegmentTypes.Batch}
			/>
		);

		expect(screen.getByText(/^account$/i)).toBeInTheDocument();
		expect(
			screen.getByText(/^at least one individual who performed$/i)
		).toBeInTheDocument();
	});
});
