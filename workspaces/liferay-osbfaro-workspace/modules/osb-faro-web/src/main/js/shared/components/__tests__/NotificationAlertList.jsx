import * as API from 'shared/api';
import * as data from 'test/data';
import mockStore from 'test/mock-store';
import NotificationAlertList from '../NotificationAlertList';
import React from 'react';
import {fireEvent, render} from '@testing-library/react';
import {Provider} from 'react-redux';
import {range} from 'lodash';
import {WorkspacePage} from 'test/mock-page-context';

jest.mock('shared/hooks/useTimeZone', () => ({
	useTimeZone: () => ({
		displayTimeZone: 'UTC -03:00 Brasilia Time (America/Recife)'
	})
}));

const defaultProps = {
	groupId: '23',
	loading: false,
	notifications: range(1).map(i => data.mockNotification(i)),
	refetch: () => {}
};

describe('NotificationAlertList', () => {
	API.notifications.fetchNotifications.mockReturnValue(
		Promise.resolve(range(1).map(i => data.mockNotification(i)))
	);

	it('should render', () => {
		const {container} = render(
			<WorkspacePage><Provider store={mockStore()}>
				<NotificationAlertList {...defaultProps} />
			</Provider></WorkspacePage>
		);

		jest.runAllTimers();

		expect(container).toMatchSnapshot();
	});

	it('should hide notification when click on close button', () => {
		const {container, queryByText} = render(
			<WorkspacePage><Provider store={mockStore()}>
				<NotificationAlertList {...defaultProps} />
			</Provider></WorkspacePage>
		);

		jest.runAllTimers();

		fireEvent.click(container.querySelector('.close'));

		expect(
			queryByText('Workspace timezone has changed to as of today')
		).toBeNull();
	});
});
