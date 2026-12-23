import client from 'shared/apollo/client';
import mockStore from 'test/mock-store';
import React from 'react';
import ValueInput from '../ValueInput';
import {ApolloProvider} from '@apollo/client';
import {DataTypes} from 'shared/types/DataTypes';
import {fireEvent, render, screen, waitFor} from '@testing-library/react';
import {
	FunctionalOperators,
	RelationalOperators
} from '../../../../utils/constants';
import {MockedProvider} from '@apollo/client/testing';
import {mockPreferenceReq} from 'test/graphql-data';
import {Provider} from 'react-redux';

jest.mock('shared/hooks/useTimeZone', () => ({
	useTimeZone: () => ({
		timeZoneId: 'UTC'
	})
}));

const WrapperComponent = ({children}) => (
	<ApolloProvider client={client}>
		<Provider store={mockStore()}>
			<MockedProvider mocks={[mockPreferenceReq()]}>
				{children}
			</MockedProvider>
		</Provider>
	</ApolloProvider>
);

describe('ValueInput', () => {
	it('should render', () => {
		const {container, getAllByText, getByText} = render(
			<WrapperComponent>
				<ValueInput
					dataType={DataTypes.Boolean}
					onChange={jest.fn()}
					operatorName={RelationalOperators.EQ}
					touched={false}
					valid
					value='true'
				/>
			</WrapperComponent>
		);
		fireEvent.click(getByText(/^true$/i));

		expect(getAllByText(/^true$/i)[1]).toBeTruthy();
		expect(getByText(/^false$/i)).toBeInTheDocument();

		expect(container).toMatchSnapshot();
	});

	it.each`
		dataType             | operatorName                    | value                                       | testId
		${DataTypes.Boolean} | ${RelationalOperators.EQ}       | ${'true'}                                   | ${'attribute-value-boolean-input'}
		${DataTypes.Date}    | ${RelationalOperators.EQ}       | ${'2020-12-12'}                             | ${'date-input'}
		${DataTypes.Date}    | ${FunctionalOperators.Between}  | ${{end: '2020-12-12', start: '2020-12-01'}} | ${'date-range-input'}
		${DataTypes.Number}  | ${RelationalOperators.GT}       | ${1000}                                     | ${'number-input'}
		${DataTypes.Number}  | ${FunctionalOperators.Between}  | ${{end: 1000, start: 1}}                    | ${'between-number-end-input'}
		${DataTypes.String}  | ${FunctionalOperators.Contains} | ${'Stuff'}                                  | ${'attribute-value-string-input'}
	`(
		'should find $testId if dataType is $dataType and operatorName is $operatorName',
		({dataType, operatorName, testId, value}) => {
			const {getByTestId} = render(
				<WrapperComponent>
					<ValueInput
						dataType={dataType}
						onChange={jest.fn()}
						operatorName={operatorName}
						touched={false}
						valid
						value={value}
					/>
				</WrapperComponent>
			);

			expect(getByTestId(testId)).toBeInTheDocument();
		}
	);

	it('should request the suggestions of the data source and pass on the typed value', async () => {
		const onChange = jest.fn();
		const valuesDataSourceFn = jest
			.fn()
			.mockResolvedValue({items: ['Spring Newsletter'], total: 1});

		render(
			<WrapperComponent>
				<ValueInput
					dataType={DataTypes.String}
					onChange={onChange}
					operatorName={RelationalOperators.EQ}
					touched={false}
					valid
					value='Spring'
					valuesDataSourceFn={valuesDataSourceFn}
				/>
			</WrapperComponent>
		);

		await waitFor(() =>
			expect(valuesDataSourceFn).toHaveBeenCalledWith(
				expect.objectContaining({page: 1, query: 'Spring'})
			)
		);

		fireEvent.change(screen.getByRole('combobox'), {
			target: {value: 'Spring Newsletter'}
		});

		expect(onChange).toHaveBeenCalledWith({
			criterion: {value: 'Spring Newsletter'},
			touched: {attributeValue: true},
			valid: {attributeValue: true}
		});
	});
});
