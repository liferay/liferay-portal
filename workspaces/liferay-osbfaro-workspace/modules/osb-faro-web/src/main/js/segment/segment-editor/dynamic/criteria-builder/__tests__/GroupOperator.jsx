import GroupOperator from '../GroupOperator';
import React from 'react';
import {cleanup, render, screen} from '@testing-library/react';
import {Conjunctions} from '../../utils/constants';
import {selectPickerOption} from 'test/helpers';

const renderOperator = ({conjunctionName = Conjunctions.And, onChange} = {}) =>
	render(
		<GroupOperator
			conjunctionName={conjunctionName}
			id='group-operator'
			onChange={onChange ?? jest.fn()}
		/>
	);

const PICKER_NAME = /^(all|any) of these criteria are met\.$/i;

describe('GroupOperator', () => {
	afterEach(cleanup);

	it('should render the AND conjunction as "All" followed by the sentence', () => {
		const {container} = renderOperator();

		expect(
			screen.getByRole('combobox', {name: PICKER_NAME})
		).toHaveTextContent(/^all/i);
		expect(container).toHaveTextContent(
			/of these criteria are met\./i
		);
	});

	it('should render the OR conjunction as "Any"', () => {
		renderOperator({conjunctionName: Conjunctions.Or});

		expect(
			screen.getByRole('combobox', {name: PICKER_NAME})
		).toHaveTextContent(/^any/i);
	});

	it.each`
		from                | option      | expected
		${Conjunctions.And} | ${/^any$/i} | ${Conjunctions.Or}
		${Conjunctions.Or}  | ${/^all$/i} | ${Conjunctions.And}
	`(
		'should call onChange with $expected when $option is chosen',
		({expected, from, option}) => {
			const onChange = jest.fn();

			renderOperator({conjunctionName: from, onChange});

			selectPickerOption(PICKER_NAME, option);

			expect(onChange).toHaveBeenCalledWith(expected);
		}
	);
});
