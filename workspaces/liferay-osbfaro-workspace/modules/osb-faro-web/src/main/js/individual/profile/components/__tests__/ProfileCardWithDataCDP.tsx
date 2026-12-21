import mockStore from 'test/mock-store';
import ProfileCardWithDataCDP from '../ProfileCardWithDataCDP';
import React from 'react';
import {act, fireEvent, render} from '@testing-library/react';
import {Individual} from 'shared/util/records';
import {MockedProvider} from '@apollo/client/testing';
import {
	mockEventMetrics,
	mockEventsTrend,
	mockPreferenceReq,
	mockSessions,
	mockTimeRangeReq,
} from 'test/graphql-data';
import {mockIndividual} from 'test/data';
import {Provider} from 'react-redux';
import {RangeKeyTimeRanges} from 'shared/util/constants';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';

const mockIndividualActivities = [
	{
		__typename: 'IndividualActivity',
		activityDate: '2021-12-06T17:30:00Z',
		activityType: 'marketo#erc-1#2',
		activityTypeName: 'Fill Out Form',
		commonActivityType: 'formFilledOut',
		primaryAttributeName: 'Webform ID',
		primaryAttributeValue: 'Contact Us',
		properties: [
			{
				__typename: 'Property',
				name: 'Client IP Address',
				value: '127.0.0.1',
			},
		],
		recordSource: 'data-sources/1',
	},
];

const mockSessionsWithActivities = () => {
	const mock = mockSessions({rangeKey: 30});

	return {
		...mock,
		result: {
			data: {
				eventsByUserSessions: {
					...mock.result.data.eventsByUserSessions,
					individualActivities: mockIndividualActivities,
					totalIndividualActivities: 3,
				},
			},
		},
	};
};

const DefaultComponent = ({children}: {children: React.ReactNode}) => (
	<Provider store={mockStore()}>
		<WorkspacePage
			channelId="123123"
			groupId="23"
			params={{id: '4423123123'}}
		>
			{children}
		</WorkspacePage>
	</Provider>
);

const inputValue = 'add to cart';
const searchKeyword = {keywords: inputValue};

describe('IndividualProfileCard', () => {
	it('should render', async () => {
		const {getByPlaceholderText} = render(
			<DefaultComponent>
				<MockedProvider
					mocks={[
						mockEventMetrics({
							rangeKey: 30,
						}),
						mockEventsTrend({
							rangeKey: 30,
						}),
						mockTimeRangeReq(),
						mockPreferenceReq(),
						mockSessions({
							rangeKey: 30,
						}),
					]}
				>
					<ProfileCardWithDataCDP
						channelId="123123"
						delta={50}
						entity={new Individual(mockIndividual())}
						interval="D"
						onChangeInterval={jest.fn()}
						onDeltaChange={jest.fn()}
						onPageChange={jest.fn()}
						onQueryChange={jest.fn()}
						onRangeSelectorsChange={jest.fn()}
						page={1}
						query=""
						rangeSelectors={{
							rangeEnd: '',
							rangeKey: RangeKeyTimeRanges.Last30Days,
							rangeStart: '',
						}}
						resetPage={jest.fn()}
						tabId=""
					/>
				</MockedProvider>
			</DefaultComponent>
		);

		await waitForLoadingToBeRemoved(document.body);

		expect(getByPlaceholderText(/^search$/i)).toBeInTheDocument();
	});

	it('renders the activities count and the trend versus the previous period', async () => {
		const {container, getByText} = render(
			<DefaultComponent>
				<MockedProvider
					mocks={[
						mockEventMetrics({
							rangeKey: 30,
						}),
						mockEventsTrend({
							rangeKey: 30,
						}),
						mockTimeRangeReq(),
						mockPreferenceReq(),
						mockSessions({
							rangeKey: 30,
						}),
					]}
				>
					<ProfileCardWithDataCDP
						channelId="123123"
						delta={50}
						entity={new Individual(mockIndividual())}
						interval="D"
						onChangeInterval={jest.fn()}
						onDeltaChange={jest.fn()}
						onPageChange={jest.fn()}
						onQueryChange={jest.fn()}
						onRangeSelectorsChange={jest.fn()}
						page={1}
						query=""
						rangeSelectors={{
							rangeEnd: '',
							rangeKey: RangeKeyTimeRanges.Last30Days,
							rangeStart: '',
						}}
						resetPage={jest.fn()}
						tabId=""
					/>
				</MockedProvider>
			</DefaultComponent>
		);

		await waitForLoadingToBeRemoved(container);

		expect(container.querySelector('.trend-summary')).toBeInTheDocument();
		expect(getByText('56 Activities')).toBeInTheDocument();
		expect(getByText('22.5%')).toBeInTheDocument();
	});

	it('shows Marketo activities in the stream and counts them in the total', async () => {
		const {container, getByText} = render(
			<DefaultComponent>
				<MockedProvider
					mocks={[
						mockEventMetrics({
							rangeKey: 30,
						}),
						mockEventsTrend({
							rangeKey: 30,
						}),
						mockTimeRangeReq(),
						mockPreferenceReq(),
						mockSessionsWithActivities(),
					]}
				>
					<ProfileCardWithDataCDP
						channelId="123123"
						delta={50}
						entity={new Individual(mockIndividual())}
						interval="D"
						onChangeInterval={jest.fn()}
						onDeltaChange={jest.fn()}
						onPageChange={jest.fn()}
						onQueryChange={jest.fn()}
						onRangeSelectorsChange={jest.fn()}
						page={1}
						query=""
						rangeSelectors={{
							rangeEnd: '',
							rangeKey: RangeKeyTimeRanges.Last30Days,
							rangeStart: '',
						}}
						resetPage={jest.fn()}
						tabId=""
					/>
				</MockedProvider>
			</DefaultComponent>
		);

		await waitForLoadingToBeRemoved(container);

		expect(getByText('Fill Out Form')).toBeInTheDocument();
		expect(getByText('Contact Us')).toBeInTheDocument();
		expect(
			container.querySelector('.event-row .data-source-label')
		).toHaveTextContent(/marketo/i);
		expect(container.textContent).toMatch(/of 45/i);
	});

	it('should clear search input when X clear button is clicked', async () => {
		const {container, getByPlaceholderText} = render(
			<DefaultComponent>
				<MockedProvider
					mocks={[
						mockEventMetrics(),
						mockEventsTrend(),
						mockTimeRangeReq(),
						mockPreferenceReq(),
						mockSessions(),
						mockEventMetrics(),
						mockEventsTrend(),
						mockSessions(),
						mockEventMetrics(),
						mockEventsTrend(),
						mockSessions(),
						mockTimeRangeReq(),
						mockEventMetrics(),
						mockEventsTrend(),
						mockSessions(),
						mockTimeRangeReq(),
						mockEventMetrics(searchKeyword),
						mockEventsTrend(searchKeyword),
						mockTimeRangeReq(),
						mockSessions(searchKeyword),
						mockEventMetrics(searchKeyword),
						mockEventsTrend(searchKeyword),
						mockSessions(searchKeyword),
						mockEventMetrics(searchKeyword),
						mockEventsTrend(searchKeyword),
						mockSessions(searchKeyword),
					]}
				>
					<ProfileCardWithDataCDP
						channelId="123123"
						delta={20}
						entity={new Individual(mockIndividual())}
						interval="D"
						onChangeInterval={jest.fn()}
						onDeltaChange={jest.fn()}
						onPageChange={jest.fn()}
						onQueryChange={jest.fn()}
						onRangeSelectorsChange={jest.fn()}
						page={0}
						query=""
						rangeSelectors={{
							rangeEnd: '',
							rangeKey: RangeKeyTimeRanges.Last30Days,
							rangeStart: '',
						}}
						resetPage={jest.fn()}
						tabId=""
					/>
				</MockedProvider>
			</DefaultComponent>
		);

		await act(async () => {
			await jest.advanceTimersByTimeAsync(500);
		});

		const searchInput = getByPlaceholderText(/^search$/i);

		fireEvent.change(searchInput, {target: {value: inputValue}});

		fireEvent.keyDown(searchInput, {
			charCode: 13,
			code: 'Enter',
			key: 'Enter',
		});

		await jest.advanceTimersByTimeAsync(500);

		expect(getByPlaceholderText(/^search$/i)).toHaveValue(inputValue);

		fireEvent.click(container.querySelector('.lexicon-icon-times')!);

		await jest.advanceTimersByTimeAsync(500);

		expect(getByPlaceholderText(/^search$/i)).toHaveValue('');
	});

	it('should render w/ an error display', async () => {
		const {container, getByText} = render(
			<DefaultComponent>
				<MockedProvider mocks={[]}>
					<ProfileCardWithDataCDP
						channelId="123123"
						delta={20}
						entity={new Individual(mockIndividual())}
						interval="D"
						onChangeInterval={jest.fn()}
						onDeltaChange={jest.fn()}
						onPageChange={jest.fn()}
						onQueryChange={jest.fn()}
						onRangeSelectorsChange={jest.fn()}
						page={0}
						query=""
						rangeSelectors={{
							rangeEnd: '',
							rangeKey: RangeKeyTimeRanges.Last30Days,
							rangeStart: '',
						}}
						resetPage={jest.fn()}
						tabId=""
					/>
				</MockedProvider>
			</DefaultComponent>
		);

		jest.runAllTimers();

		await waitForLoadingToBeRemoved(container);

		expect(
			getByText(/^an unexpected error occurred\.$/i)
		).toBeInTheDocument();
	});

	it('should render w/ loading', () => {
		const {container} = render(
			<DefaultComponent>
				<MockedProvider mocks={[]}>
					<ProfileCardWithDataCDP
						channelId="123123"
						delta={20}
						entity={new Individual(mockIndividual())}
						interval="D"
						onChangeInterval={jest.fn()}
						onDeltaChange={jest.fn()}
						onPageChange={jest.fn()}
						onQueryChange={jest.fn()}
						onRangeSelectorsChange={jest.fn()}
						page={0}
						query=""
						rangeSelectors={{
							rangeEnd: '',
							rangeKey: RangeKeyTimeRanges.Last30Days,
							rangeStart: '',
						}}
						resetPage={jest.fn()}
						tabId=""
					/>
				</MockedProvider>
			</DefaultComponent>
		);

		jest.runAllTimers();

		expect(container.querySelector('.loading-root')).toBeTruthy();
	});
});
