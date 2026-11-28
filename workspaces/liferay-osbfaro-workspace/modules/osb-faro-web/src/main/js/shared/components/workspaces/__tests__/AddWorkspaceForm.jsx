import * as data from 'test/data';
import AddWorkspaceForm from '../AddWorkspaceForm';
import mockStore from 'test/mock-store';
import React from 'react';
import {BasePageContext} from '../BasePage';
import {MemoryRouter} from 'react-router-dom';
import {Project, User} from 'shared/util/records';
import {Provider} from 'react-redux';
import {fireEvent, render, screen, waitFor} from '@testing-library/react';

jest.mock('react-router-dom', () => ({
	...jest.requireActual('react-router-dom'),
	useBlocker: () => ({state: 'unblocked'}),
}));

const mockUser = new User(data.mockUser());

const DefaultComponent = props => (
	<Provider store={mockStore()}>
		<BasePageContext.Provider value={{currentUser: mockUser}}>
			<MemoryRouter>
				<AddWorkspaceForm
					onSubmit={jest.fn()}
					project={new Project(data.mockProject())}
					{...props}
				/>
			</MemoryRouter>
		</BasePageContext.Provider>
	</Provider>
);

describe('AddWorkspaceForm', () => {
	it('should render', () => {
		const {container} = render(<DefaultComponent />);
		expect(container).toMatchSnapshot();
	});

	it('should render the edit version', () => {
		const {container, getByTestId, queryByText} = render(
			<DefaultComponent
				editing
				project={data.getImmutableMock(Project, data.mockProject)}
			/>
		);

		expect(
			queryByText('You can only set your friendly workspace url once')
		).toBeNull();

		expect(container.querySelector('.select-root')).toBeDisabled();
		expect(queryByText(/^save$/i)).not.toBeNull();
		expect(getByTestId('server-location-input')).toBeDisabled();
	});

	it('should disable friendlyURL input if friendlyURL exists on Project', () => {
		const {getByTestId} = render(
			<DefaultComponent
				project={data.getImmutableMock(Project, data.mockProject, 1, {
					friendlyURL: 'foo'
				})}
			/>
		);

		expect(getByTestId('friendly-url-input')).toBeDisabled();
	});

	it('stops asking about unsaved changes while the changes are being saved', async () => {
		jest.clearAllMocks();

		render(
			<DefaultComponent
				editing
				onSubmit={jest.fn(() => new Promise(() => {}))}
			/>
		);

		fireEvent.change(screen.getByLabelText(/^workspace name/i), {
			target: {value: 'Renamed Workspace'}
		});

		await waitFor(() =>
			expect(Liferay.on).toHaveBeenCalledWith(
				'beforeNavigate',
				expect.any(Function)
			)
		);

		fireEvent.click(screen.getByRole('button', {name: /^save$/i}));

		await waitFor(() =>
			expect(Liferay.detach).toHaveBeenCalledWith(
				'beforeNavigate',
				expect.any(Function)
			)
		);
	});
});
