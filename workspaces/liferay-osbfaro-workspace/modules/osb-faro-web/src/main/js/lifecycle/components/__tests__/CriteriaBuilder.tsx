import CriteriaBuilder from '../CriteriaBuilder';
import React from 'react';
import {
	createStageCondition,
	ICriteria,
	MatchLogic,
} from 'lifecycle/utils/stageConfiguration';
import {render, screen} from '@testing-library/react';

const renderBuilder = (criteria: ICriteria) => {
	const onChange = jest.fn();

	render(
		<CriteriaBuilder
			addLabel="Add Criterion"
			criteria={criteria}
			matchLabel="{0} of these criteria are met."
			onChange={onChange}
		/>
	);

	return {onChange};
};

const buildCriteria = (
	count: number,
	matchLogic = MatchLogic.All
): ICriteria => ({
	conditions: Array.from({length: count}, () => createStageCondition()),
	matchLogic,
});

describe('CriteriaBuilder', () => {
	it('shows the match sentence with the current match logic', () => {
		renderBuilder(buildCriteria(2, MatchLogic.Any));

		expect(screen.getByText(/of these criteria are met/i)).toBeTruthy();
		expect(screen.getByLabelText(/match.logic/i).textContent).toMatch(
			/any/i
		);
	});
});
