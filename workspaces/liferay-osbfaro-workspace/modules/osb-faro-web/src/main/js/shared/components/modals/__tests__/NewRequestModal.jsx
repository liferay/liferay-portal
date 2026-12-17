import mockStore from 'test/mock-store';
import NewRequestModal from '../NewRequestModal';
import React from 'react';
import {downloadDataAsFile} from 'shared/util/util';
import {fireEvent, render, screen} from '@testing-library/react';
import {DndProvider} from 'react-dnd';
import {HTML5Backend} from 'react-dnd-html5-backend';
import {useModal} from '@clayui/modal';
import {Provider} from 'react-redux';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {waitForModal} from 'test/render-modal';

jest.mock('shared/util/util', () => ({
	...jest.requireActual('shared/util/util'),
	downloadDataAsFile: jest.fn()
}));

const TestModal = () => {
	const {observer} = useModal({defaultOpen: true});

	return <NewRequestModal observer={observer} />;
};

describe('NewRequestModal', () => {
	it('renders', async () => {
		render(
			<Provider store={mockStore()}>
				<DndProvider backend={HTML5Backend}>
					<TestModal />
				</DndProvider>
			</Provider>
		);

		await waitForModal();

		await waitForLoadingToBeRemoved(document.body, {
			selector: '.loading-animation'
		});

		expect(document.body).toMatchSnapshot();
	});

	it('checks both Delete & Suppress checkbox when Delete is clicked', async () => {
		const {getByLabelText} = render(
			<Provider store={mockStore()}>
				<DndProvider backend={HTML5Backend}>
					<TestModal />
				</DndProvider>
			</Provider>
		);

		await waitForModal();

		await waitForLoadingToBeRemoved(document.body, {
			selector: '.loading-animation'
		});

		const deleteCheckbox = getByLabelText(/Delete/);
		const suppressCheckbox = getByLabelText(/Suppress/);

		expect(deleteCheckbox.checked).toBeFalse();
		expect(suppressCheckbox.checked).toBeFalse();

		fireEvent.click(deleteCheckbox);

		expect(deleteCheckbox.checked).toBeTrue();
		expect(suppressCheckbox.checked).toBeTrue();
	});

	it('downloads the sample CSV file when the sample file link is clicked', async () => {
		render(
			<Provider store={mockStore()}>
				<DndProvider backend={HTML5Backend}>
					<TestModal />
				</DndProvider>
			</Provider>
		);

		await waitForModal();

		await waitForLoadingToBeRemoved(document.body, {
			selector: '.loading-animation'
		});

		fireEvent.click(screen.getByRole('button', {name: /^here$/i}));

		expect(downloadDataAsFile).toHaveBeenCalledWith({
			data: 'user@example.com\nuser1@example.com\nuser2@example.com',
			name: 'example_user_request.csv',
			type: 'text/octet-stream;charset=utf-8'
		});
	});
});
