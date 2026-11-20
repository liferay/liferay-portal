import * as data from 'test/data';
import LiferayOverview from '../LiferayOverview';
import mockStore from 'test/mock-store';
import React from 'react';
import {DataSource} from 'shared/util/records';
import {DataSourceStatuses, UserRoleNames} from 'shared/util/constants';
import {fetchToken} from 'shared/api/data-source';
import {MockedProvider} from '@apollo/client/testing';
import {Provider} from 'react-redux';
import {act, render, screen, waitFor} from '@testing-library/react';
import {addAlert} from 'shared/util/alerts';
import {mockCurrentUser, WorkspacePage} from 'test/mock-page-context';

jest.mock('shared/api/data-source');

jest.mock('shared/util/alerts', () => ({
	addAlert: jest.fn()
}));

jest.mock('shared/hooks/useRequest', () => ({
	useRequest: () => ({
		data: {
			channelsCount: 5,
			groupsCount: 10,
			individualsCount: 100
		},
		loading: false
	})
}));

const defaultProps = {
	dataSource: new DataSource(data.mockLiferayDataSource())
};

const WrappedComponent = ({ldpEnabled = false, ...props}) => (
	<Provider store={mockStore()}>
		<WorkspacePage ldpEnabled={ldpEnabled} params={{id: 'test'}}>
			<MockedProvider>
				<LiferayOverview {...defaultProps} {...props} />
			</MockedProvider>
		</WorkspacePage>
	</Provider>
);

const disconnectedDataSource = new DataSource(
	data.mockLiferayDataSource(1, {status: DataSourceStatuses.Inactive})
);

describe('LiferayOverview', () => {
	beforeEach(() => {
		jest.clearAllMocks();

		mockCurrentUser();
	});

	it('should render', async () => {
		const {container} = render(<WrappedComponent />);

		expect(container).toMatchSnapshot();
	});

	it('names Liferay Data Platform in the authentication message for an LDP workspace', () => {
		render(<WrappedComponent ldpEnabled />);

		expect(
			screen.getByText(
				/^you have successfully authenticated your token with liferay data platform\. you can now select the data to sync\.$/i
			)
		).toBeInTheDocument();
	});

	it.each([
		{
			instructions:
				/between the liferay dxp instance and liferay analytics cloud, copy the token below and go to dxp instance settings > analytics cloud to/i,
			ldpEnabled: false,
			tokenLabel: /^analytics cloud token$/i
		},
		{
			instructions:
				/between the liferay dxp instance and liferay data platform, copy the token below and go to dxp instance settings > liferay data platform to/i,
			ldpEnabled: true,
			tokenLabel: /^liferay data platform token$/i
		}
	])(
		'names the product in the reconnection instructions when ldpEnabled is $ldpEnabled',
		({instructions, ldpEnabled, tokenLabel}) => {
			render(
				<WrappedComponent
					ldpEnabled={ldpEnabled}
					dataSource={
						new DataSource(
							data.mockLiferayDataSource(1, {
								status: DataSourceStatuses.Inactive
							})
						)
					}
				/>
			);

			expect(screen.getByText(instructions)).toBeInTheDocument();
			expect(screen.getByText(tokenLabel)).toBeInTheDocument();
		}
	);

	it('should show the token of a disconnected data source to an admin', async () => {
		const {findByDisplayValue, getByText, queryByText} = render(
			<WrappedComponent dataSource={disconnectedDataSource} />
		);

		await findByDisplayValue('Test Token');

		expect(fetchToken).toHaveBeenCalledWith('23', 'test');
		expect(getByText(/you can reconnect to resume syncing/i)).toBeInTheDocument();
		expect(queryByText(/contact a workspace administrator/i)).toBeNull();
	});

	it('should show a single error and keep retrying silently when the token request fails', async () => {
		fetchToken
			.mockRejectedValueOnce(new Error())
			.mockRejectedValueOnce(new Error());

		const {findByDisplayValue, getByDisplayValue} = render(
			<WrappedComponent dataSource={disconnectedDataSource} />
		);

		await waitFor(() =>
			expect(addAlert).toHaveBeenCalledWith(
				expect.objectContaining({
					message: expect.stringMatching(
						/there was an error processing your request/i
					)
				})
			)
		);

		expect(getByDisplayValue(/loading/i)).toBeInTheDocument();

		await act(async () => {
			jest.advanceTimersByTime(5000);
		});

		expect(fetchToken).toHaveBeenCalledTimes(2);
		expect(addAlert).toHaveBeenCalledTimes(1);

		await act(async () => {
			jest.advanceTimersByTime(5000);
		});

		await findByDisplayValue('Test Token');

		expect(fetchToken).toHaveBeenCalledTimes(3);
		expect(addAlert).toHaveBeenCalledTimes(1);
	});

	it('should ask a non admin to contact an admin instead of showing the token', () => {
		mockCurrentUser({roleName: UserRoleNames.Member});

		const {getByText, queryByText} = render(
			<WrappedComponent dataSource={disconnectedDataSource} />
		);

		expect(
			getByText(/contact a workspace administrator/i)
		).toBeInTheDocument();
		expect(
			getByText(/data is no longer being synced from liferay dxp\.$/i)
		).toBeInTheDocument();
		expect(queryByText(/you can reconnect to resume syncing/i)).toBeNull();
		expect(fetchToken).not.toHaveBeenCalled();
		expect(queryByText(/analytics cloud token/i)).toBeNull();
	});
});
