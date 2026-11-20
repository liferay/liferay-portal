import * as API from 'shared/api';
import mockStore from 'test/mock-store';
import React from 'react';
import {DataTransformation, processFieldMappings} from '../DataTransformation';
import {fromJS} from 'immutable';
import {InMemoryCache} from '@apollo/client';
import {MockedProvider} from '@apollo/client/testing';
import {mockFieldMapping, mockMapping} from 'test/data';
import {Provider} from 'react-redux';
import {render, screen} from '@testing-library/react';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {mockPageConfig, WorkspacePage} from 'test/mock-page-context';

const defaultProps = {
	groupId: '23',
	id: '123',
	onSubmit: jest.fn()
};

const WrappedComponent = ({ldpEnabled, ...props}) => (
	<Provider store={mockStore()}>
		<WorkspacePage ldpEnabled={ldpEnabled} params={{id: '123'}}>
			<MockedProvider
				cache={
					new InMemoryCache({
						addTypename: false,
						freezeResults: false
					})
				}
			>
				<DataTransformation
					{...defaultProps}
					pageConfig={mockPageConfig({ldpEnabled})}
					{...props}
				/>
			</MockedProvider>
		</WorkspacePage>
	</Provider>
);

describe('processFieldMappings', () => {
	it('should return fieldMappings', () => {
		const foo = 'foo';
		const bar = 'bar';
		const baz = 'baz';

		const inputValue = fromJS([
			{source: {name: foo}, suggestion: {}},
			{source: {name: bar}, suggestion: {}},
			{source: {name: baz}, suggestion: {}}
		]);

		const result = processFieldMappings(inputValue);

		expect(result.length).toEqual(3);

		expect(result).toMatchSnapshot();
	});
});

describe('DataTransformation', () => {
	it('should render', async () => {
		const {container} = render(<WrappedComponent />);

		await waitForLoadingToBeRemoved(container);

		expect(container).toMatchSnapshot();
	});

	it('should render w/ the done button enabled', async () => {
		API.dataSource.fetchMappings.mockReturnValue(
			Promise.resolve([
				mockMapping('Matched Field', {
					suggestions: [mockFieldMapping()]
				})
			])
		);

		const {getByText} = render(<WrappedComponent />);

		await waitForLoadingToBeRemoved(document.body);

		expect(getByText(/^done$/i)).not.toBeDisabled();
	});

	it('should render w/ the done button disabled if there are duplicate CSV field mappings', async () => {
		API.dataSource.fetchMappings.mockReturnValue(
			Promise.resolve([
				mockMapping('Has default match 1', {
					suggestions: [
						mockFieldMapping(null, {name: 'foo'}),
						mockFieldMapping(null, {name: 'jack', value: 'dupe'})
					]
					// eslint-disable-next-line comma-dangle
				}),
				mockMapping('Has default match 2', {
					suggestions: [
						mockFieldMapping(null, {name: 'bar'}),
						mockFieldMapping(null, {name: 'jack', value: 'dupe'})
					]
					// eslint-disable-next-line comma-dangle
				}),
				mockMapping('No default match')
			])
		);

		const {getByText} = render(<WrappedComponent />);

		await waitForLoadingToBeRemoved(document.body);

		expect(getByText(/^done$/i)).toBeDisabled();
	});

	it('names Liferay Data Platform in the mapping instructions, column and field placeholder for an LDP workspace', async () => {
		API.dataSource.fetchMappings.mockReturnValue(
			Promise.resolve([mockMapping('No default match')])
		);

		render(<WrappedComponent ldpEnabled />);

		await waitForLoadingToBeRemoved(document.body);

		expect(
			screen.getByText(
				/you may only map one source data field to a single liferay data platform field\.$/i
			)
		).toBeInTheDocument();
		expect(
			screen.getByText(/^liferay data platform field$/i)
		).toBeInTheDocument();
		expect(
			screen.getByText(/^select liferay data platform field$/i)
		).toBeInTheDocument();
	});
});
