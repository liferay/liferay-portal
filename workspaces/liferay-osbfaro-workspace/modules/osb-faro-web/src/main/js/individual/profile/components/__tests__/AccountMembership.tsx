import AccountMembership from '../AccountMembership';
import mockStore from 'test/mock-store';
import React from 'react';
import {fromJS} from 'immutable';
import {Provider} from 'react-redux';
import {render} from '@testing-library/react';
import {WorkspacePage} from 'test/mock-page-context';

const renderWithStore = (children: React.ReactNode) =>
	render(
		<WorkspacePage>
			<Provider store={mockStore()}>{children}</Provider>
		</WorkspacePage>
	);

describe('Account Membership', () => {
	const mockData = {
		accountName: 'Acme Corporation',
		accountType: 'Customer',
		annualRevenue: '1000000',
		country: 'United States',
		createdDate: '2020-01-01T00:00:00.000Z',
		currencyCode: 'USD',
		customerSince: 2015,
		id: '001xx000003DGbYAAW',
		industry: 'Manufacturing',
		lastActivityDate: '2021-12-01T00:00:00.000Z',
		numberOfEmployees: '500',
		state: 'California',
	};

	it('should render the snapshot', () => {
		const {container} = renderWithStore(
			<AccountMembership accountData={fromJS(mockData)} />
		);
		expect(container).toMatchSnapshot();
	});

	it('should render the empty state when showEmptyState is true', () => {
		const {getByText, queryByText} = renderWithStore(
			<AccountMembership accountData={fromJS(mockData)} showEmptyState>
				<div>{'empty state rendered'}</div>
			</AccountMembership>
		);

		expect(getByText('empty state rendered')).toBeInTheDocument();
		expect(queryByText('industry')).toBeNull();
	});

	it('should correctly format the time entries', () => {
		const {getByText} = renderWithStore(
			<AccountMembership accountData={fromJS(mockData)} />
		);

		expect(getByText('2015')).toBeInTheDocument();
		expect(getByText('Dec 1, 2021')).toBeInTheDocument();
		expect(getByText('Jan 1, 2020')).toBeInTheDocument();
	});

	it('should display no data for missing account values', () => {
		const {getAllByText} = renderWithStore(
			<AccountMembership accountData={fromJS({})} />
		);

		const noDataValues = getAllByText('–');

		expect(noDataValues.length).toBeGreaterThan(0);
	});

	it('should display a missing annual revenue as no data', () => {
		const {getByText} = renderWithStore(
			<AccountMembership
				accountData={fromJS({...mockData, annualRevenue: null})}
			/>
		);

		expect(
			getByText(/^annual revenue$/i).nextElementSibling
		).toHaveTextContent('–');
	});

	it('should display a zero annual revenue', () => {
		const {getByText} = renderWithStore(
			<AccountMembership
				accountData={fromJS({...mockData, annualRevenue: 0})}
			/>
		);

		expect(
			getByText(/^annual revenue$/i).nextElementSibling
		).not.toHaveTextContent('–');
		expect(
			getByText(/^annual revenue$/i).nextElementSibling
		).toHaveTextContent('0');
	});

	it('should render annualRevenue without throwing when currencyCode is null', () => {
		expect(() =>
			renderWithStore(
				<AccountMembership
					accountData={fromJS({
						...mockData,
						currencyCode: null,
					})}
				/>
			)
		).not.toThrow();
	});

	it('links the account name to the account page', () => {
		const {getByRole} = renderWithStore(
			<AccountMembership accountData={fromJS(mockData)} />
		);

		expect(getByRole('link', {name: 'Acme Corporation'})).toHaveAttribute(
			'href',
			'/account?id=001xx000003DGbYAAW'
		);
	});

	it('does not link the account name without an account id', () => {
		const {getByText, queryByRole} = renderWithStore(
			<AccountMembership
				accountData={fromJS({...mockData, id: undefined})}
			/>
		);

		expect(getByText('Acme Corporation')).toBeInTheDocument();

		expect(queryByRole('link', {name: 'Acme Corporation'})).toBeNull();
	});
});
