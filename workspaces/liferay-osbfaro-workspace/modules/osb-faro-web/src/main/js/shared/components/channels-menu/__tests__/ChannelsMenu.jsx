import ChannelsMenu, {ChannelsMenu as UnconnectedChannelsMenu, isValidChannel} from '../index';
import mockStore from 'test/mock-store';
import React from 'react';
import {cleanup, fireEvent, render, screen, waitFor, within} from '@testing-library/react';
import {Provider} from 'react-redux';
import {WorkspacePage} from 'test/mock-page-context';

const mockMenuItems = () => [
	{
		id: '1',
		name: 'Link 1',
		url: '/1'
	},
	{
		id: '2',
		name: 'Link 2',
		url: '/2'
	}
];

describe('ChannelsMenu', () => {
	afterEach(cleanup);

	it('should render the first item as label', () => {
		const {container} = render(
			<WorkspacePage><Provider store={mockStore()}>
				<ChannelsMenu channels={mockMenuItems()} groupId='123456' />
			</Provider></WorkspacePage>
		);

		expect(container).toHaveTextContent('Link 1');
		expect(container).toMatchSnapshot();
	});

	it.each([
		['saved', () => Promise.resolve()],
		['not saved', () => Promise.reject(new Error())],
	])(
		'opens the sites of the picked property once its preference is %s',
		async (_, update) => {
			const navigate = Liferay.Util.navigate;

			navigate.mockClear();

			const updateDefaultChannelId = jest.fn(update);

			render(
				<WorkspacePage>
					<UnconnectedChannelsMenu
						channels={mockMenuItems()}
						defaultChannelId='1'
						groupId='123456'
						updateDefaultChannelId={updateDefaultChannelId}
					/>
				</WorkspacePage>
			);

			fireEvent.click(
				screen.getByRole('combobox', {name: /^property$/i})
			);

			fireEvent.click(screen.getByRole('option', {name: 'Link 2'}));

			expect(updateDefaultChannelId).toHaveBeenCalledWith({
				defaultChannelId: '2',
				groupId: '123456'
			});

			await waitFor(() =>
				expect(navigate).toHaveBeenCalledWith('/sites?channelId=2')
			);
		}
	);

	it('should render the empty state label when channels is not provided', () => {
		const {container} = render(
			<WorkspacePage><Provider store={mockStore()}>
				<ChannelsMenu groupId='123456' />
			</Provider></WorkspacePage>
		);

		expect(container).toHaveTextContent(/no properties/i);
	});

	it('should render dropdown menu when clicked', () => {
		render(
			<WorkspacePage><Provider store={mockStore()}>
				<ChannelsMenu
					channels={mockMenuItems()}
					defaultChannelId='1'
					groupId='123456'
				/>
			</Provider></WorkspacePage>
		);

		const toggleButton = screen.getByRole('combobox', {name: /^property$/i});

		fireEvent.click(toggleButton);

		expect(screen.getByRole('listbox')).toBeInTheDocument();
	});

	it('should mark the selected channel and let the other one be picked', () => {
		render(
			<WorkspacePage><Provider store={mockStore()}>
				<ChannelsMenu
					channels={mockMenuItems()}
					defaultChannelId='1'
					groupId='123456'
				/>
			</Provider></WorkspacePage>
		);

		fireEvent.click(screen.getByRole('combobox', {name: /^property$/i}));

		expect(screen.getByText('Link 2')).toBeInTheDocument();
	});

	it('should show the full name of a long channel in the options', () => {
		const channelName = 'A property name longer than the label length';

		render(
			<WorkspacePage><Provider store={mockStore()}>
				<ChannelsMenu
					channels={[...mockMenuItems(), {id: '3', name: channelName}]}
					defaultChannelId='1'
					groupId='123456'
				/>
				</Provider></WorkspacePage>
		);

		fireEvent.click(screen.getByRole('combobox', {name: /^property$/i}));

		fireEvent.change(screen.getByPlaceholderText(/^search$/i), {
			target: {value: channelName}
		});

		expect(screen.getAllByRole('option')).toHaveLength(1);

		expect(screen.getByRole('option')).toHaveTextContent(channelName);
	});

	it('should truncate a selected property name longer than the picker', () => {
		const channelName =
			'A property name much longer than the product menu picker width';

		render(
			<WorkspacePage><Provider store={mockStore()}>
				<ChannelsMenu
					channels={[{id: '1', name: channelName}]}
					defaultChannelId='1'
					groupId='123456'
				/>
				</Provider></WorkspacePage>
		);

		expect(
			within(
				screen.getByRole('combobox', {name: /^property$/i})
			).getByText(channelName)
		).toHaveClass('text-truncate');
	});
});

describe('isValidChannel', () => {
	const channels = [{id: '1'}, {id: '2'}];

	it('accepts a channel that belongs to the workspace', () => {
		expect(isValidChannel('2', channels)).toBe(true);
	});

	it('rejects a channel that does not belong to the workspace', () => {
		expect(isValidChannel('999', channels)).toBe(false);
	});

	it('accepts a URL without a channel', () => {
		expect(isValidChannel(undefined, channels)).toBe(true);
	});

	it('accepts any channel while the workspace has none', () => {
		expect(isValidChannel('999', [])).toBe(true);
	});
});
