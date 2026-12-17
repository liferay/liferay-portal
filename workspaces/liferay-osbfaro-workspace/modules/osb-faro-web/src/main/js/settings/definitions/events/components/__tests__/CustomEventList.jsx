import * as data from 'test/data';
import CustomEventList from '../CustomEventList';
import mockStore from 'test/mock-store';
import React from 'react';
import {fireEvent, render} from '@testing-library/react';
import {InMemoryCache} from '@apollo/client';
import {MockedProvider} from '@apollo/client/testing';
import {mockEventDefinitionsReq} from 'test/graphql-data';
import {NotificationSubtypes} from 'shared/util/records/Notification';
import {Provider} from 'react-redux';
import {range} from 'lodash';
import {useNotificationsAPI} from 'shared/components/NotificationAlertList';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';
import {mockCurrentUser} from 'test/mock-page-context';
import {UserRoleNames} from 'shared/util/constants';

jest.mock('shared/components/NotificationAlertList', () => {
	const actual = jest.requireActual('shared/components/NotificationAlertList');

	return {
		__esModule: true,
		...actual,
		useNotificationsAPI: jest.fn(actual.useNotificationsAPI),
	};
});

const WrappedComponent = ({
	children,
	mocks = [
		mockEventDefinitionsReq(
			[
				data.mockEventDefinition(0, {
					__typename: 'EventDefinition',
					type: 'CUSTOM'
				})
			],
			{
				blocked: false,
				eventType: 'CUSTOM'
			}
		)
	]
}) => (
	<Provider store={mockStore()}>
		<WorkspacePage params={{delta: '1', tab: 'custom'}}>
			<MockedProvider
				cache={new InMemoryCache({freezeResults: false})}
				mocks={mocks}
			>
				{children}
			</MockedProvider>
		</WorkspacePage>
	</Provider>
);

describe('CustomEventList', () => {
	it('should render', async () => {
		mockCurrentUser();

		const {container, getByTestId} = render(
			<WrappedComponent>
				<CustomEventList groupId='23' />
			</WrappedComponent>
		);

		await waitForLoadingToBeRemoved(container);

		expect(getByTestId('select-all-checkbox')).toBeInTheDocument();
		expect(container).toMatchSnapshot();
	});

	it('should render w/o select all checkbox if user is not an admin', async () => {
		mockCurrentUser({roleName: UserRoleNames.Member});

		const {container, queryByTestId} = render(
			<WrappedComponent>
				<CustomEventList groupId='23' />
			</WrappedComponent>
		);

		await waitForLoadingToBeRemoved(container);

		expect(queryByTestId('select-all-checkbox')).toBeNull();
	});

	it('should render alert notification', async () => {
		mockCurrentUser();

		useNotificationsAPI.mockImplementation(() => ({
			isLoadingNotifications: false,
			notifications: range(1).map(i =>
				data.mockNotification(i, {
					subtype: NotificationSubtypes.BlockedEventsLimit
				})
			),
			refetchNotifications: () => {}
		}));

		const {container} = render(
			<WrappedComponent>
				<CustomEventList groupId='23' />
			</WrappedComponent>
		);

		await waitForLoadingToBeRemoved(container);

		expect(container).toMatchSnapshot();
	});

	it('keeps the selected events after a search', async () => {
		mockCurrentUser();

		const {container, getByPlaceholderText, getByText} = render(
			<WrappedComponent
				mocks={[
					mockEventDefinitionsReq(
						[
							data.mockEventDefinition(0, {
								__typename: 'EventDefinition',
								type: 'CUSTOM',
							}),
						],
						{blocked: false, eventType: 'CUSTOM'}
					),
					mockEventDefinitionsReq(
						[
							data.mockEventDefinition(1, {
								__typename: 'EventDefinition',
								type: 'CUSTOM',
							}),
						],
						{blocked: false, eventType: 'CUSTOM', keyword: 'foo'}
					),
				]}
			>
				<CustomEventList groupId="23" />
			</WrappedComponent>
		);

		await waitForLoadingToBeRemoved(container);

		fireEvent.click(
			container.querySelector('.table tbody tr .custom-checkbox input')
		);

		expect(getByText('Block Events')).toBeInTheDocument();

		const searchInput = getByPlaceholderText('Search');

		fireEvent.change(searchInput, {target: {value: 'foo'}});
		fireEvent.keyDown(searchInput, {key: 'Enter'});

		await waitForLoadingToBeRemoved(container);

		expect(Liferay.Util.navigate).not.toHaveBeenCalled();
		expect(getByText('Block Events')).toBeInTheDocument();
	});
});
