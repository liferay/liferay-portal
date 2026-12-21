import * as API from 'shared/api';
import {isModalOpen} from 'test/mock-searchable-table-modal';
import * as pedantic from 'test/pedantic';
import mockStore from 'test/mock-store';
import React from 'react';
import UserList from '../UserList';
import {ClayIconSpriteContext} from '@clayui/icon';
import {fireEvent, render, screen} from '@testing-library/react';
import {Provider} from 'react-redux';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';

jest.mock('shared/util/alerts', () => ({
	addAlert: jest.fn(),
}));

// Mock NameCell to avoid potential complex dependencies or meta property issues
jest.mock('shared/components/table/cell-components/index', () => {
	const Original = jest.requireActual(
		'shared/components/table/cell-components/index'
	);
	return {
		...Original,
		NameCell: ({data}) => <td data-testid='name-cell'>{data.name}</td>
	};
});

const defaultProps = {
	authorized: true,
	groupId: '23',
	id: 'channel-1',
	propertyName: 'Test Property'
};

const mockUsers = {
	items: [
		{
			emailAddress: 'test1@liferay.com',
			id: 'user-1',
			name: 'User 1',
			userId: 'user-1'
		},
		{
			emailAddress: 'test2@liferay.com',
			id: 'user-2',
			name: 'User 2',
			userId: 'user-2'
		}
	],
	total: 2
};

const Wrapper = ({children, store = mockStore()}) => (
	<Provider store={store}>
		<ClayIconSpriteContext.Provider value='/o/osb-faro-web/dist/sprite.svg'>
			{children}
		</ClayIconSpriteContext.Provider>
	</Provider>
);

describe('ChannelUserList', () => {
	beforeEach(() => {
		pedantic.disable();
		API.channels.fetchUsers.mockReturnValue(Promise.resolve(mockUsers));
	});

	afterEach(() => {
		pedantic.enable();
	});

	it('should render', async () => {
		const {container} = render(
			<WorkspacePage><Wrapper>
				<UserList {...defaultProps} />
			</Wrapper></WorkspacePage>
		);

		await waitForLoadingToBeRemoved(container);

		expect(screen.getByText('User 1')).toBeInTheDocument();
		expect(screen.getByText('test1@liferay.com')).toBeInTheDocument();
		expect(screen.getByText('User 2')).toBeInTheDocument();
		expect(screen.getByText('test2@liferay.com')).toBeInTheDocument();

		expect(screen.getByText(/^add user$/i)).toBeInTheDocument();
	});

	it('should render without checkboxes if user is not an AC admin', async () => {
		const {container} = render(
			<WorkspacePage><Wrapper>
				<UserList {...defaultProps} authorized={false} />
			</Wrapper></WorkspacePage>
		);

		await waitForLoadingToBeRemoved(container);

		expect(container.querySelector('input[type=checkbox]')).toBeNull();
		expect(screen.queryByText(/^add user$/i)).toBeNull();
	});

	it('should open a modal to add users', async () => {
		render(
			<WorkspacePage><Wrapper>
				<UserList {...defaultProps} />
			</Wrapper></WorkspacePage>
		);

		await waitForLoadingToBeRemoved();

		expect(isModalOpen()).toBe(false);

		fireEvent.click(screen.getByText(/^add user$/i));

		expect(isModalOpen()).toBe(true);
	});

	it('should open a modal to remove users', async () => {
		render(
			<WorkspacePage><Wrapper>
				<UserList {...defaultProps} />
			</Wrapper></WorkspacePage>
		);

		await waitForLoadingToBeRemoved();

		const deleteButtons = screen.getAllByTestId('delete-user');
		fireEvent.click(deleteButtons[0]);

		expect(await screen.findByText(/^remove user$/i)).toBeInTheDocument();
	});

	it('keeps the selected users after a search', async () => {
		const {container} = render(
			<WorkspacePage>
				<Wrapper>
					<UserList {...defaultProps} />
				</Wrapper>
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(container);

		fireEvent.click(
			container.querySelector('.table tbody tr .custom-checkbox input')
		);

		expect(screen.getByText(/^remove$/i)).toBeInTheDocument();

		const searchInput = screen.getByPlaceholderText('Search');

		fireEvent.change(searchInput, {target: {value: 'User 2'}});
		fireEvent.keyDown(searchInput, {key: 'Enter'});

		await waitForLoadingToBeRemoved(container);

		expect(API.channels.fetchUsers).toHaveBeenLastCalledWith(
			expect.objectContaining({query: 'User 2'})
		);
		expect(Liferay.Util.navigate).not.toHaveBeenCalled();
		expect(screen.getByText(/^remove$/i)).toBeInTheDocument();
	});
});
