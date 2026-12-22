import * as API from 'shared/api';
import {useStatefulPagination} from 'shared/hooks/useStatefulPagination';

import IndividualsList from '../IndividualsList';
import React from 'react';
import {AccountTypes} from 'segment/segment-editor/dynamic/utils/constants';
import {createOrderIOMap, NAME} from 'shared/util/pagination';
import {Map, Set} from 'immutable';
import {RangeKeyTimeRanges} from 'shared/util/constants';
import {fireEvent, render} from 'test/render';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';

const {useStatefulPagination: actualUseStatefulPagination} = jest.requireActual(
	'shared/hooks/useStatefulPagination'
);

jest.mock('shared/hooks/useStatefulPagination', () => ({
	...jest.requireActual('shared/hooks/useStatefulPagination'),
	useStatefulPagination: jest.fn(),
}));

const mockedUseStatefulPagination = useStatefulPagination as jest.Mock;

describe('Individuals List', () => {
	beforeEach(() => {
		mockedUseStatefulPagination.mockImplementation(
			actualUseStatefulPagination
		);

		// @ts-ignore
		API.individuals.fetchFieldValues.mockReturnValue(
			Promise.resolve({items: ['United States', 'Canada']})
		);
	});

	it('renders', async () => {

		// @ts-ignore
		API.individuals.search.mockReturnValue(
			Promise.resolve({
				items: [
					{
						accountName: 'Liferay Inc.',
						activitiesCount: 8,
						dateCreated: 1769697362927,
						firstActivityDate: 1769697128235,
						id: '47ff64395860b1d498241d907069f649b98c198a95b3ba5303b87094058590c1',
						lastActivityDate: 1769697160365,
						name: 'Test Test',
						profileType: 'KNOWN',
						properties: {
							country: 'United States',
							email: 'test@liferay.com',
						},
					},
					{
						accountName: 'Liferay',
						activitiesCount: 8,
						dateCreated: 1769697362927,
						firstActivityDate: 1769697128235,
						id: '47ff64395860b1d498241d907069f649b98c198a95b3ba5303b87094058590c3',
						lastActivityDate: 1769697160365,
						name: 'John Doe',
						profileType: 'KNOWN',
						properties: {
							country: 'Canada',
							email: 'john.doe@liferay.com',
						},
					},
					{
						activitiesCount: 3,
						dateCreated: 1769697362927,
						firstActivityDate: 1769697128235,
						id: '47ff64395860b1d498241d907069f649b98c198a95b3ba5303b87094058590c2',
						lastActivityDate: 1769697160365,
						name: 'AC-79742349',
						profileType: 'ANONYMOUS',
						properties: {},
					},
				],
				total: 3,
			})
		);

		const {getByText} = render(
			<WorkspacePage channelId="123" groupId="23">
				<IndividualsList />
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(document.body);

		expect(getByText(/^individual profiles$/i)).toBeInTheDocument();
		expect(getByText('Test Test')).toBeInTheDocument();
	});

	it('fetches the full list of countries for the filter', async () => {

		// @ts-ignore
		API.individuals.search.mockReturnValue(
			Promise.resolve({items: [], total: 0})
		);

		render(
			<WorkspacePage channelId="123" groupId="23">
				<IndividualsList />
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(document.body);

		expect(
			API.individuals.fetchFieldValues as jest.Mock
		).toHaveBeenCalledWith(
			expect.objectContaining({
				delta: 500,
				fieldMappingFieldName: 'country',
			})
		);
	});

	it('renders empty state when no individuals are synced', async () => {

		// @ts-ignore
		API.individuals.search.mockReturnValue(
			Promise.resolve({items: [], total: 0})
		);

		const {getByText} = render(
			<WorkspacePage channelId="123" groupId="23">
				<IndividualsList />
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(document.body);

		expect(
			getByText(/^no individuals have been synced from data sources$/i)
		).toBeInTheDocument();

		expect(
			getByText(/^connect a data source with people data\.$/i)
		).toBeInTheDocument();

		expect(
			getByText(/^access our documentation to learn more\.$/i)
		).toBeInTheDocument();
	});

	it('sends the selected campaign to the search API', async () => {

		// @ts-ignore
		API.individuals.search.mockReturnValue(
			Promise.resolve({items: [], total: 0})
		);

		render(
			<WorkspacePage channelId="123" groupId="23">
				<IndividualsList campaignId="7" />
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(document.body);

		expect(API.individuals.search as jest.Mock).toHaveBeenCalledWith(
			expect.objectContaining({campaignId: '7'})
		);
	});

	it('renders the filtered empty state when the campaign has no individuals', async () => {

		// @ts-ignore
		API.individuals.search.mockReturnValue(
			Promise.resolve({items: [], total: 0})
		);

		const {getByText, queryByText} = render(
			<WorkspacePage channelId="123" groupId="23">
				<IndividualsList campaignId="7" onClearFilters={jest.fn()} />
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(document.body);

		expect(getByText(/^no results were found$/i)).toBeInTheDocument();
		expect(
			getByText(/^review your filters and try again\.$/i)
		).toBeInTheDocument();
		expect(getByText(/^clear filters$/i)).toBeInTheDocument();
		expect(
			queryByText('No Individuals Have Been Synced from Data Sources')
		).toBeNull();
	});

	it('clears the filters from the filtered empty state', async () => {
		const onClearFilters = jest.fn();

		// @ts-ignore
		API.individuals.search.mockReturnValue(
			Promise.resolve({items: [], total: 0})
		);

		const {getByText} = render(
			<WorkspacePage channelId="123" groupId="23">
				<IndividualsList
					campaignId="7"
					onClearFilters={onClearFilters}
				/>
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(document.body);

		fireEvent.click(getByText(/^clear filters$/i));

		expect(onClearFilters).toHaveBeenCalledTimes(1);
	});

	it('passes Last 30 Days as the default range key to the search API', async () => {

		// @ts-ignore
		API.individuals.search.mockReturnValue(
			Promise.resolve({items: [], total: 0})
		);

		render(
			<WorkspacePage channelId="123" groupId="23">
				<IndividualsList />
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(document.body);

		// @ts-ignore
		expect(API.individuals.search).toHaveBeenCalledWith(
			expect.objectContaining({
				rangeEnd: null,
				rangeKey: 30,
				rangeStart: null,
			})
		);
	});

	it('passes the selected range key when activeUsers filter changes', async () => {
		(API.individuals.search as jest.Mock).mockReturnValue(
			Promise.resolve({items: [], total: 0})
		);

		mockedUseStatefulPagination.mockReturnValue({
			delta: 20,
			filterBy: Map({
				activeUsers: Set([RangeKeyTimeRanges.Last7Days]),
			}) as any,
			onDeltaChange: jest.fn(),
			onFilterByChange: jest.fn(),
			onOrderIOMapChange: jest.fn(),
			onPageChange: jest.fn(),
			onQueryChange: jest.fn(),
			orderIOMap: createOrderIOMap(NAME),
			page: 1,
			query: '',
			resetPage: jest.fn(),
		});

		render(
			<WorkspacePage channelId="123" groupId="23">
				<IndividualsList />
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(document.body);

		expect(API.individuals.search as jest.Mock).toHaveBeenCalledWith(
			expect.objectContaining({
				rangeKey: 7,
			})
		);
	});

	it('passes null rangeKey when activeUsers filter is cleared', async () => {
		(API.individuals.search as jest.Mock).mockReturnValue(
			Promise.resolve({items: [], total: 0})
		);

		mockedUseStatefulPagination.mockReturnValue({
			delta: 20,
			filterBy: Map({
				activeUsers: Set([]),
			}) as any,
			onDeltaChange: jest.fn(),
			onFilterByChange: jest.fn(),
			onOrderIOMapChange: jest.fn(),
			onPageChange: jest.fn(),
			onQueryChange: jest.fn(),
			orderIOMap: createOrderIOMap(NAME),
			page: 1,
			query: '',
			resetPage: jest.fn(),
		});

		render(
			<WorkspacePage channelId="123" groupId="23">
				<IndividualsList />
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(document.body);

		expect(API.individuals.search as jest.Mock).toHaveBeenCalledWith(
			expect.objectContaining({
				rangeKey: null,
			})
		);
	});

	it('passes the selected account types to the search API', async () => {
		(API.individuals.search as jest.Mock).mockReturnValue(
			Promise.resolve({items: [], total: 0})
		);

		mockedUseStatefulPagination.mockReturnValue({
			delta: 20,
			filterBy: Map({
				accountTypes: Set([AccountTypes.UNKNOWN]),
			}) as any,
			onDeltaChange: jest.fn(),
			onFilterByChange: jest.fn(),
			onOrderIOMapChange: jest.fn(),
			onPageChange: jest.fn(),
			onQueryChange: jest.fn(),
			orderIOMap: createOrderIOMap(NAME),
			page: 1,
			query: '',
			resetPage: jest.fn(),
		});

		render(
			<WorkspacePage channelId="123" groupId="23">
				<IndividualsList />
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(document.body);

		expect(API.individuals.search as jest.Mock).toHaveBeenCalledWith(
			expect.objectContaining({
				accountTypes: [AccountTypes.UNKNOWN],
			})
		);
	});

	it('passes the selected countries to the search API', async () => {
		(API.individuals.search as jest.Mock).mockReturnValue(
			Promise.resolve({items: [], total: 0})
		);

		mockedUseStatefulPagination.mockReturnValue({
			delta: 20,
			filterBy: Map({
				countries: Set(['Brazil', 'Germany']),
			}) as any,
			onDeltaChange: jest.fn(),
			onFilterByChange: jest.fn(),
			onOrderIOMapChange: jest.fn(),
			onPageChange: jest.fn(),
			onQueryChange: jest.fn(),
			orderIOMap: createOrderIOMap(NAME),
			page: 1,
			query: '',
			resetPage: jest.fn(),
		});

		render(
			<WorkspacePage channelId="123" groupId="23">
				<IndividualsList />
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(document.body);

		expect(API.individuals.search as jest.Mock).toHaveBeenCalledWith(
			expect.objectContaining({
				countries: ['Brazil', 'Germany'],
			})
		);
		expect(API.individuals.search as jest.Mock).not.toHaveBeenCalledWith(
			expect.objectContaining({
				filter: expect.anything(),
			})
		);
	});

	it('does not pass countries to the search API when no country is selected', async () => {
		(API.individuals.search as jest.Mock).mockReturnValue(
			Promise.resolve({items: [], total: 0})
		);

		render(
			<WorkspacePage channelId="123" groupId="23">
				<IndividualsList />
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(document.body);

		expect(API.individuals.search as jest.Mock).toHaveBeenCalledWith(
			expect.objectContaining({
				countries: undefined,
			})
		);
	});

	it('does not pass accountTypes to the search API when no account type is selected', async () => {
		(API.individuals.search as jest.Mock).mockReturnValue(
			Promise.resolve({items: [], total: 0})
		);

		render(
			<WorkspacePage channelId="123" groupId="23">
				<IndividualsList />
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(document.body);

		expect(API.individuals.search as jest.Mock).toHaveBeenCalledWith(
			expect.objectContaining({
				accountTypes: undefined,
			})
		);
	});
});
