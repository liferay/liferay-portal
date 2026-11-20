import * as data from 'test/data';
import mockStore from 'test/mock-store';
import React from 'react';
import MarketoCampaignOverview from '../MarketoCampaignOverview';
import {cleanup, render, screen} from '@testing-library/react';
import {DataSource} from 'shared/util/records';
import {MockedProvider} from '@apollo/client/testing';
import {Provider} from 'react-redux';
import {useRequest} from 'shared/hooks/useRequest';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';
import {mockCurrentUser} from 'test/mock-page-context';

jest.mock('shared/hooks/useRequest', () => ({
	useRequest: jest.fn()
}));

beforeEach(() => mockCurrentUser());

const WrappedComponent = ({ldpEnabled, ...props}) => (
	<Provider store={mockStore()}>
		<WorkspacePage ldpEnabled={ldpEnabled} params={{id: 'test'}}>
			<MockedProvider addTypename={false}>
				<MarketoCampaignOverview {...props} />
			</MockedProvider>
		</WorkspacePage>
	</Provider>
);

describe('MarketoCampaignOverview', () => {
	afterEach(cleanup);

	it('should render the connected data source with the synced leads and companies count', async () => {
		useRequest.mockReturnValue({
			data: 10,
			loading: false
		});

		const {container} = render(
			<WrappedComponent
				dataSource={data.getImmutableMock(
					DataSource,
					data.mockMarketoCampaignDataSource
				)}
			/>
		);

		await waitForLoadingToBeRemoved(container);

		expect(container).toMatchSnapshot();
	});

	it('should render the reconnect view when the data source is disconnected', async () => {
		useRequest.mockReturnValue({
			data: 10,
			loading: false
		});

		const {container} = render(
			<WrappedComponent
				dataSource={data.getImmutableMock(
					DataSource,
					data.mockMarketoCampaignDataSource,
					1,
					{
						state: 'DISCONNECTED',
						status: 'INACTIVE'
					}
				)}
			/>
		);

		await waitForLoadingToBeRemoved(container);

		expect(container).toMatchSnapshot();
	});

	it('should render an error when the count requests fail', async () => {
		useRequest.mockReturnValue({
			error: true,
			loading: false
		});

		const {container} = render(
			<WrappedComponent
				dataSource={data.getImmutableMock(
					DataSource,
					data.mockMarketoCampaignDataSource
				)}
			/>
		);

		await waitForLoadingToBeRemoved(container);

		expect(container).toMatchSnapshot();
	});

	it('names Liferay Data Platform in the authentication message for an LDP workspace', () => {
		useRequest.mockReturnValue({data: 10, loading: false});

		render(
			<WrappedComponent
				ldpEnabled
				dataSource={data.getImmutableMock(
					DataSource,
					data.mockMarketoCampaignDataSource
				)}
			/>
		);

		expect(
			screen.getByText(
				/^you have successfully authenticated your credentials with liferay data platform\. you can now select the data to sync\.$/i
			)
		).toBeInTheDocument();
	});

	it('shows the Liferay Data Platform reconnection instructions for an LDP workspace', () => {
		useRequest.mockReturnValue({data: 10, loading: false});

		render(
			<WrappedComponent
				ldpEnabled
				dataSource={data.getImmutableMock(
					DataSource,
					data.mockMarketoCampaignDataSource,
					1,
					{state: 'DISCONNECTED', status: 'INACTIVE'}
				)}
			/>
		);

		expect(
			screen.getByText(
				/^to reestablish the connection between marketo and liferay data platform, check your credentials and paste them in the field below\.$/i
			)
		).toBeInTheDocument();
	});
});
