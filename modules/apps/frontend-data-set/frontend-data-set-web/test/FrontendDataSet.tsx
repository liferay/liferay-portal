/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import fetch from 'jest-fetch-mock';
import React, {useContext, useEffect} from 'react';

import '@testing-library/jest-dom';

import FrontendDataSet from '../src/main/resources/META-INF/resources/FrontendDataSet';
import FrontendDataSetContext from '../src/main/resources/META-INF/resources/FrontendDataSetContext';
import {FDSConnection} from '../src/main/resources/META-INF/resources/js/api/FDSConnection';
import {readConfigFromURL} from '../src/main/resources/META-INF/resources/utils/configInURL';
import EVENTS from '../src/main/resources/META-INF/resources/utils/eventsDefinitions';
import recentSearches from '../src/main/resources/META-INF/resources/utils/recentSearches';
import {EConfigInURLKeys} from '../src/main/resources/META-INF/resources/utils/types';

const ID = 'test-fds';

// The Data Set state lives in an atom keyed by the Data Set name, and atoms
// outlive a test, so every test works against a name of its own

let fdsCount = 0;

const VIEWS = [
	{
		contentRenderer: 'table',
		default: true,
		label: 'Table',
		name: 'table',
		schema: {
			fields: [
				{
					fieldName: 'name',
					label: 'Name',
				},
			],
		},
	},
];

function itemsResponse(names: Array<string>) {
	return JSON.stringify({
		items: names.map((name, index) => ({id: index + 1, name})),
		lastPage: 1,
		page: 1,
		pageSize: 20,
		totalCount: names.length,
	});
}

function mockPendingRequests() {
	const requests: Array<{
		resolve: (body: string) => void;
		signal?: AbortSignal | null;
		url: string;
	}> = [];

	fetch.mockResponse(
		(request) =>
			new Promise<string>((resolve) => {
				requests.push({
					resolve,
					signal: request.signal,
					url: request.url,
				});
			})
	);

	return requests;
}

async function settle() {
	await act(async () => {
		await new Promise((resolve) => setTimeout(resolve, 0));
	});
}

// The shared Liferay mock records listeners instead of dispatching to them

function refreshFromTheOutside(id: string) {
	const calls = (Liferay.on as jest.Mock).mock.calls.filter(
		([eventName]) => eventName === EVENTS.UPDATE_DISPLAY
	);

	const [, handleRefreshFromTheOutside] = calls[calls.length - 1];

	act(() => handleRefreshFromTheOutside({id}));
}

function NestedRowsView({
	items,
	onItemSelectionChange,
}: {
	items: Array<{id: number; name: string}>;
	onItemSelectionChange: (item: {id: number; name: string}) => void;
}) {
	const {isItemSelected} = useContext(FrontendDataSetContext);

	return (
		<>
			{[...items, {id: 3, name: 'Green'}].map((item) => (
				<input
					aria-label={item.name}
					checked={isItemSelected(item.id)}
					key={item.id}
					onChange={() => onItemSelectionChange(item)}
					type="checkbox"
				/>
			))}
		</>
	);
}

const NESTED_ROWS_VIEWS = [
	{
		component: NestedRowsView,
		default: true,
		label: 'Nested Rows',
		name: 'nestedRows',
	},
];

function nestedItemsResponse() {
	return JSON.stringify({
		items: [
			{id: 1, name: 'Blue'},
			{id: 2, name: 'Red'},
		],
		lastPage: 1,
		page: 1,
		pageSize: 20,
		totalCount: 3,
	});
}

describe('FrontendDataSet', () => {
	let id: string;

	beforeEach(() => {
		jest.clearAllMocks();

		id = `${ID}-${++fdsCount}`;

		window.history.pushState({}, '', '/');
	});

	it('renders nothing when there are no views', () => {
		const {container} = render(
			<FrontendDataSet apiURL="/o/products" id={id} views={[]} />
		);

		expect(container).toBeEmptyDOMElement();
	});

	it('opens the info panel on load', async () => {
		const requests = mockPendingRequests();

		const {container} = render(
			<FrontendDataSet
				apiURL="/o/products"
				defaultInfoPanelOpen
				id={id}
				infoPanelComponent={() => <p>Info panel content</p>}
				views={VIEWS}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(1));

		act(() => requests[0].resolve(itemsResponse(['first'])));

		expect(await screen.findByText('first')).toBeInTheDocument();

		expect(container.querySelector('.fds-info-panel')).toHaveClass(
			'c-slideout-show'
		);
	});

	it('fills the default selected items with the loaded items', async () => {
		const onSelectedItemsChange = jest.fn();
		const requests = mockPendingRequests();

		render(
			<FrontendDataSet
				apiURL="/o/products"
				defaultSelectedItems={[{id: 2}]}
				id={id}
				onSelectedItemsChange={onSelectedItemsChange}
				selectionType="multiple"
				views={VIEWS}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(1));

		act(() => requests[0].resolve(itemsResponse(['first', 'second'])));

		await waitFor(() =>
			expect(onSelectedItemsChange).toHaveBeenCalledWith([
				expect.objectContaining({id: 2, name: 'second'}),
			])
		);
	});

	it('does not replace the controlled selected items with the loaded items', async () => {
		const onSelectedItemsChange = jest.fn();
		const requests = mockPendingRequests();

		render(
			<FrontendDataSet
				apiURL="/o/products"
				id={id}
				onSelectedItemsChange={onSelectedItemsChange}
				selectedItems={[{id: 2}]}
				selectionType="multiple"
				views={VIEWS}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(1));

		act(() => requests[0].resolve(itemsResponse(['first', 'second'])));

		expect(await screen.findByText('second')).toBeInTheDocument();

		expect(onSelectedItemsChange).not.toHaveBeenCalled();
	});

	it('fills a default selected item when a later load brings it', async () => {
		const onSelectedItemsChange = jest.fn();
		const requests = mockPendingRequests();

		const {rerender} = render(
			<FrontendDataSet
				apiURL="/o/products"
				defaultSelectedItems={[{id: 2}]}
				id={id}
				onSelectedItemsChange={onSelectedItemsChange}
				selectionType="multiple"
				views={VIEWS}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(1));

		act(() => requests[0].resolve(itemsResponse(['first'])));

		expect(await screen.findByText('first')).toBeInTheDocument();

		expect(onSelectedItemsChange).not.toHaveBeenCalled();

		rerender(
			<FrontendDataSet
				apiURL="/o/products?page=2"
				defaultSelectedItems={[{id: 2}]}
				id={id}
				onSelectedItemsChange={onSelectedItemsChange}
				selectionType="multiple"
				views={VIEWS}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(2));

		act(() => requests[1].resolve(itemsResponse(['first', 'second'])));

		await waitFor(() =>
			expect(onSelectedItemsChange).toHaveBeenCalledWith([
				expect.objectContaining({id: 2, name: 'second'}),
			])
		);
	});

	it('does not fill the default selected items again on reload', async () => {
		const onSelectedItemsChange = jest.fn();
		const requests = mockPendingRequests();

		const {rerender} = render(
			<FrontendDataSet
				apiURL="/o/products"
				defaultSelectedItems={[{id: 2}]}
				id={id}
				onSelectedItemsChange={onSelectedItemsChange}
				selectionType="multiple"
				views={VIEWS}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(1));

		act(() => requests[0].resolve(itemsResponse(['first', 'second'])));

		await waitFor(() =>
			expect(onSelectedItemsChange).toHaveBeenCalledTimes(1)
		);

		rerender(
			<FrontendDataSet
				apiURL="/o/products?reload=true"
				defaultSelectedItems={[{id: 2}]}
				id={id}
				onSelectedItemsChange={onSelectedItemsChange}
				selectionType="multiple"
				views={VIEWS}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(2));

		act(() => requests[1].resolve(itemsResponse(['first', 'second'])));

		await settle();

		expect(onSelectedItemsChange).toHaveBeenCalledTimes(1);
	});

	it('does not change the default selected items passed as keys', async () => {
		const onSelectedItemsChange = jest.fn();
		const requests = mockPendingRequests();

		render(
			<FrontendDataSet
				apiURL="/o/products"
				defaultSelectedItems={[2]}
				id={id}
				onSelectedItemsChange={onSelectedItemsChange}
				selectionType="multiple"
				views={VIEWS}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(1));

		act(() => requests[0].resolve(itemsResponse(['first', 'second'])));

		expect(await screen.findByText('second')).toBeInTheDocument();

		await settle();

		expect(onSelectedItemsChange).not.toHaveBeenCalled();
	});

	it('does not request the items again when selecting one', async () => {
		const requests = mockPendingRequests();

		render(
			<FrontendDataSet
				apiURL="/o/products"
				defaultSelectedItems={[{id: 2}]}
				id={id}
				selectionType="multiple"
				views={VIEWS}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(1));

		act(() => requests[0].resolve(itemsResponse(['first', 'second'])));

		expect(await screen.findByText('first')).toBeInTheDocument();

		const checkboxes = screen.getAllByRole('checkbox');

		await userEvent.click(checkboxes[checkboxes.length - 2]);

		await settle();

		expect(requests).toHaveLength(1);
	});

	it('requests the initial delta items when the pagination is hidden', async () => {
		const requests = mockPendingRequests();

		const {container} = render(
			<FrontendDataSet
				apiURL="/o/products"
				id={id}
				pagination={{initialDelta: 7}}
				showPagination={false}
				views={VIEWS}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(1));

		expect(new URL(requests[0].url).searchParams.get('pageSize')).toBe('7');

		act(() => requests[0].resolve(itemsResponse(['first'])));

		expect(await screen.findByText('first')).toBeInTheDocument();

		expect(
			container.querySelector('.data-set-pagination-wrapper')
		).not.toBeInTheDocument();
	});

	it('ignores the page and the delta of the URL when the pagination is hidden', async () => {
		window.history.pushState({}, '', `/?${id}_fdsConfig=(delta:50,page:3)`);

		const requests = mockPendingRequests();

		render(
			<FrontendDataSet
				apiURL="/o/products"
				id={id}
				pagination={{initialDelta: 7}}
				showPagination={false}
				views={VIEWS}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(1));

		const {searchParams} = new URL(requests[0].url);

		expect(searchParams.get('page')).toBe('1');
		expect(searchParams.get('pageSize')).toBe('7');
	});

	it('requests the default page size when the pagination is hidden without an initial delta', async () => {
		const requests = mockPendingRequests();

		render(
			<FrontendDataSet
				apiURL="/o/products"
				id={id}
				showPagination={false}
				views={VIEWS}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(1));

		expect(new URL(requests[0].url).searchParams.get('pageSize')).toBe(
			'20'
		);
	});

	it('keeps the pagination hidden when a view shows it', async () => {
		const requests = mockPendingRequests();

		const {container} = render(
			<FrontendDataSet
				apiURL="/o/products"
				id={id}
				pagination={{initialDelta: 7}}
				showPagination={false}
				views={[{...VIEWS[0], showPagination: true}]}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(1));

		expect(new URL(requests[0].url).searchParams.get('pageSize')).toBe('7');

		act(() => requests[0].resolve(itemsResponse(['first'])));

		expect(await screen.findByText('first')).toBeInTheDocument();

		expect(
			container.querySelector('.data-set-pagination-wrapper')
		).not.toBeInTheDocument();
	});

	it('hides the pagination when a view hides it', async () => {
		const requests = mockPendingRequests();

		const {container} = render(
			<FrontendDataSet
				apiURL="/o/products"
				id={id}
				pagination={{initialDelta: 7}}
				views={[{...VIEWS[0], showPagination: false}]}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(1));

		act(() => requests[0].resolve(itemsResponse(['first'])));

		expect(await screen.findByText('first')).toBeInTheDocument();

		expect(
			container.querySelector('.data-set-pagination-wrapper')
		).not.toBeInTheDocument();
	});

	it('cancels a search request superseded by a newer one', async () => {
		const requests = mockPendingRequests();

		render(<FrontendDataSet apiURL="/o/products" id={id} views={VIEWS} />);

		await waitFor(() => expect(requests).toHaveLength(1));

		act(() => requests[0].resolve(itemsResponse(['unfiltered'])));

		expect(await screen.findByText('unfiltered')).toBeInTheDocument();

		const input = screen.getByRole('searchbox');

		await userEvent.type(input, 'a{Enter}');

		await waitFor(() => expect(requests).toHaveLength(2));

		await userEvent.type(input, 'b{Enter}');

		await waitFor(() => expect(requests).toHaveLength(3));

		expect(requests[1].signal?.aborted).toBe(true);
		expect(requests[2].signal?.aborted).toBe(false);
	});

	it('ignores a refresh response that lands after a newer search', async () => {
		const requests = mockPendingRequests();

		render(<FrontendDataSet apiURL="/o/products" id={id} views={VIEWS} />);

		await waitFor(() => expect(requests).toHaveLength(1));

		act(() => requests[0].resolve(itemsResponse(['unfiltered'])));

		expect(await screen.findByText('unfiltered')).toBeInTheDocument();

		// A refresh is never aborted, so only the sequence guards it

		refreshFromTheOutside(id);

		await waitFor(() => expect(requests).toHaveLength(2));

		await userEvent.type(screen.getByRole('searchbox'), 'a{Enter}');

		await waitFor(() => expect(requests).toHaveLength(3));

		act(() => requests[2].resolve(itemsResponse(['newer'])));

		expect(await screen.findByText('newer')).toBeInTheDocument();

		act(() => requests[1].resolve(itemsResponse(['stale-refresh'])));

		await settle();

		expect(screen.queryByText('stale-refresh')).not.toBeInTheDocument();
		expect(screen.getByText('newer')).toBeInTheDocument();
	});

	it('offers Select All while a view has more selectable items than the data set', async () => {
		fetch.mockResponse(itemsResponse(['Blue', 'Red']));

		function NestedRowsProbe({itemData}: {itemData: {name: string}}) {
			const {updateTotalSelectableItems} = useContext(
				FrontendDataSetContext
			);

			useEffect(() => {
				updateTotalSelectableItems(5);
			}, [updateTotalSelectableItems]);

			return <span>{itemData.name}</span>;
		}

		render(
			<FrontendDataSet
				apiURL="/o/products"
				bulkActions={[{data: {id: 'delete'}, label: 'Delete'}]}
				customDataRenderers={{default: NestedRowsProbe}}
				id={id}
				selectionType="multiple"
				showSelectAll
				views={VIEWS}
			/>
		);

		await screen.findByText('Red');

		await userEvent.click(screen.getByTitle('select-all-x-on-the-page'));

		expect(
			screen.getByRole('button', {name: 'select-all'})
		).toBeInTheDocument();
	});

	it('says what the selection checkbox does in its title', async () => {
		fetch.mockResponse(itemsResponse(['Blue', 'Red']));

		render(
			<FrontendDataSet
				apiURL="/o/products"
				bulkActions={[{data: {id: 'delete'}, label: 'Delete'}]}
				id={id}
				selectionType="multiple"
				views={VIEWS}
			/>
		);

		await screen.findByText('Red');

		await userEvent.click(screen.getByTitle('select-all-x-on-the-page'));

		expect(screen.getByTitle('clear-selection')).toBeInTheDocument();
	});

	it('renders client extension cells when a view without fields follows the table', async () => {
		fetch.mockResponse(itemsResponse(['Blue']));

		render(
			<FrontendDataSet
				apiURL="/o/products"
				id={id}
				views={[
					{
						...VIEWS[0],
						schema: {
							fields: [
								{
									contentRendererClientExtension: true,
									contentRendererModuleURL: `default from ${require.resolve('./__lib__/cellRenderer')}`,
									fieldName: 'name',
									label: 'Name',
								},
							],
						},
					},
					{
						contentRenderer: 'clientExtension',
						contentRendererClientExtension: true,
						label: 'Timeline',
						name: 'timeline',
					},
				]}
			/>
		);

		expect(await screen.findByText('Rendered Blue')).toBeInTheDocument();
	});

	it('keeps the two steps when the data set has pagination', async () => {
		fetch.mockResponse(
			JSON.stringify({
				items: [
					{id: 1, name: 'Blue'},
					{id: 2, name: 'Red'},
				],
				lastPage: 3,
				page: 1,
				pageSize: 2,
				totalCount: 5,
			})
		);

		render(
			<FrontendDataSet
				apiURL="/o/products"
				bulkActions={[{data: {id: 'delete'}, label: 'Delete'}]}
				id={id}
				selectionType="multiple"
				showSelectAll
				views={VIEWS}
			/>
		);

		await screen.findByText('Red');

		await userEvent.click(screen.getByTitle('select-all-x-on-the-page'));

		expect(screen.getByText('x-of-x-items-selected')).toBeInTheDocument();
		expect(
			screen.getByRole('button', {name: 'select-all'})
		).toBeInTheDocument();
	});

	it('selects every item at once when the data set has no pagination', async () => {
		fetch.mockResponse(
			JSON.stringify({
				items: [
					{id: 1, name: 'Blue'},
					{id: 2, name: 'Red'},
				],
				lastPage: 3,
				page: 1,
				pageSize: 2,
				totalCount: 5,
			})
		);

		render(
			<FrontendDataSet
				apiURL="/o/products"
				bulkActions={[{data: {id: 'delete'}, label: 'Delete'}]}
				id={id}
				selectionType="multiple"
				showPagination={false}
				showSelectAll
				views={VIEWS}
			/>
		);

		await screen.findByText('Red');

		await userEvent.click(screen.getByTitle('select-all'));

		expect(screen.getByTitle('clear-selection')).toBeInTheDocument();
		expect(
			screen.getByText('all-selected-x-of-x-items')
		).toBeInTheDocument();
		expect(
			screen.queryByRole('button', {name: 'select-all'})
		).not.toBeInTheDocument();
	});

	it('clears the selection when only an item loaded by the view is selected', async () => {
		fetch.mockResponse(nestedItemsResponse());

		render(
			<FrontendDataSet
				apiURL="/o/products"
				id={id}
				selectionType="multiple"
				showPagination={false}
				showSelectAll
				views={NESTED_ROWS_VIEWS}
			/>
		);

		await screen.findByLabelText('Red');

		await userEvent.click(screen.getByLabelText('Green'));
		await userEvent.click(screen.getByTitle('clear-selection'));

		expect(screen.getByLabelText('Green')).not.toBeChecked();
		expect(screen.getByTitle('select-all')).toBeInTheDocument();
	});

	it('tells the bulk actions how many items are selected after Select All', async () => {
		fetch.mockResponse(
			JSON.stringify({
				items: [
					{id: 1, name: 'Blue'},
					{id: 2, name: 'Red'},
				],
				lastPage: 3,
				page: 1,
				pageSize: 2,
				totalCount: 5,
			})
		);

		const onBulkActionItemClick = jest.fn();

		render(
			<FrontendDataSet
				apiURL="/o/products"
				bulkActions={[{data: {id: 'delete'}, label: 'Delete'}]}
				id={id}
				onBulkActionItemClick={onBulkActionItemClick}
				selectionType="multiple"
				showPagination={false}
				showSelectAll
				views={VIEWS}
			/>
		);

		await screen.findByText('Red');

		await userEvent.click(screen.getByTitle('select-all'));
		await userEvent.click(screen.getByRole('button', {name: 'actions'}));
		await userEvent.click(screen.getByRole('menuitem', {name: 'Delete'}));

		expect(onBulkActionItemClick).toHaveBeenCalledWith(
			expect.objectContaining({
				selectedData: expect.objectContaining({
					selectAll: true,
					selectedItemsCount: 5,
				}),
			})
		);
	});

	describe('Items unchecked after Select All', () => {
		beforeEach(() => {
			jest.spyOn(Liferay.Language, 'get').mockImplementation(
				(key: string) =>
					({
						'all-selected-x-of-x-items': '{0} of {1} selected',
						'clear-selection.-there-are-currently-x-of-x-x-selected':
							'Clear {0} of {1} {2}',
						'x-of-x-items-selected': '{0} of {1} selected',
					})[key] ?? key
			);
		});

		afterEach(() => {
			jest.restoreAllMocks();
		});

		it.each([
			[
				'the Clear button',
				() => screen.getByRole('button', {name: 'clear'}),
			],
			[
				'the selection checkbox',
				() => screen.getByTitle('clear-selection'),
			],
		])(
			'does not select the unchecked items again when %s leaves Select All',
			async (_, getControl) => {
				fetch.mockResponse(
					JSON.stringify({
						items: [
							{id: 1, name: 'Blue'},
							{id: 2, name: 'Red'},
						],
						lastPage: 3,
						page: 1,
						pageSize: 2,
						totalCount: 5,
					})
				);

				render(
					<FrontendDataSet
						apiURL="/o/products"
						bulkActions={[{data: {id: 'delete'}, label: 'Delete'}]}
						id={id}
						onBulkActionItemClick={jest.fn()}
						selectAllExclusionsEnabled
						selectionType="multiple"
						showSelectAll
						views={NESTED_ROWS_VIEWS}
					/>
				);

				await screen.findByLabelText('Red');

				await userEvent.click(screen.getByLabelText('Green'));
				await userEvent.click(
					screen.getByTitle('select-all-x-on-the-page')
				);
				await userEvent.click(
					screen.getByRole('button', {name: 'select-all'})
				);
				await userEvent.click(screen.getByLabelText('Green'));

				expect(screen.getByText('4 of 5 selected')).toBeInTheDocument();

				await userEvent.click(getControl());

				expect(
					screen.queryByText(/of 5 selected/)
				).not.toBeInTheDocument();
				expect(screen.getByLabelText('Green')).not.toBeChecked();
			}
		);

		it('hides the side panel bulk actions while items are unchecked', async () => {
			fetch.mockResponse(nestedItemsResponse());

			render(
				<FrontendDataSet
					apiURL="/o/products"
					bulkActions={[
						{data: {id: 'delete'}, label: 'Delete'},
						{
							data: {id: 'edit'},
							href: '/edit',
							label: 'Edit',
							target: 'sidePanel',
						},
					]}
					id={id}
					onBulkActionItemClick={jest.fn()}
					selectAllExclusionsEnabled
					selectionType="multiple"
					showPagination={false}
					showSelectAll
					views={NESTED_ROWS_VIEWS}
				/>
			);

			await screen.findByLabelText('Red');

			await userEvent.click(screen.getByTitle('select-all'));
			await userEvent.click(screen.getByLabelText('Blue'));
			await userEvent.click(
				screen.getByRole('button', {name: 'actions'})
			);

			expect(
				screen.getByRole('menuitem', {name: 'Delete'})
			).toBeInTheDocument();
			expect(
				screen.queryByRole('menuitem', {name: 'Edit'})
			).not.toBeInTheDocument();
		});

		it('keeps Select All when an item is unchecked in a data set with pagination', async () => {
			fetch.mockResponse(
				JSON.stringify({
					items: [
						{id: 1, name: 'Blue'},
						{id: 2, name: 'Red'},
					],
					lastPage: 3,
					page: 1,
					pageSize: 2,
					totalCount: 5,
				})
			);

			const onBulkActionItemClick = jest.fn();

			render(
				<FrontendDataSet
					apiURL="/o/products"
					bulkActions={[{data: {id: 'delete'}, label: 'Delete'}]}
					id={id}
					onBulkActionItemClick={onBulkActionItemClick}
					selectAllExclusionsEnabled
					selectionType="multiple"
					showSelectAll
					views={NESTED_ROWS_VIEWS}
				/>
			);

			await screen.findByLabelText('Red');

			await userEvent.click(
				screen.getByTitle('select-all-x-on-the-page')
			);
			await userEvent.click(
				screen.getByRole('button', {name: 'select-all'})
			);

			expect(screen.getByText('5 of 5 selected')).toBeInTheDocument();
			expect(
				screen.getByLabelText('Clear 5 of 5 items')
			).not.toBePartiallyChecked();

			await userEvent.click(screen.getByLabelText('Blue'));

			expect(screen.getByText('4 of 5 selected')).toBeInTheDocument();
			expect(
				screen.getByLabelText('Clear 4 of 5 items')
			).toBePartiallyChecked();

			await userEvent.click(
				screen.getByRole('button', {name: 'actions'})
			);
			await userEvent.click(
				screen.getByRole('menuitem', {name: 'Delete'})
			);

			expect(onBulkActionItemClick).toHaveBeenCalledWith(
				expect.objectContaining({
					selectedData: expect.objectContaining({
						excludedKeyValues: [1],
						keyValues: [],
						selectAll: true,
						selectedItemsCount: 4,
					}),
				})
			);
		});

		it('keeps Select All when items loaded by the data set or by the view are unchecked', async () => {
			fetch.mockResponse(nestedItemsResponse());

			const onBulkActionItemClick = jest.fn();

			render(
				<FrontendDataSet
					apiURL="/o/products"
					bulkActions={[{data: {id: 'delete'}, label: 'Delete'}]}
					id={id}
					onBulkActionItemClick={onBulkActionItemClick}
					selectAllExclusionsEnabled
					selectionType="multiple"
					showPagination={false}
					showSelectAll
					views={NESTED_ROWS_VIEWS}
				/>
			);

			await screen.findByLabelText('Red');

			await userEvent.click(screen.getByTitle('select-all'));

			expect(screen.getByText('3 of 3 selected')).toBeInTheDocument();

			await userEvent.click(screen.getByLabelText('Blue'));
			await userEvent.click(screen.getByLabelText('Green'));

			expect(screen.getByText('1 of 3 selected')).toBeInTheDocument();
			expect(screen.getByLabelText('Blue')).not.toBeChecked();
			expect(screen.getByLabelText('Green')).not.toBeChecked();
			expect(screen.getByLabelText('Red')).toBeChecked();

			await userEvent.click(
				screen.getByRole('button', {name: 'actions'})
			);
			await userEvent.click(
				screen.getByRole('menuitem', {name: 'Delete'})
			);

			expect(onBulkActionItemClick).toHaveBeenCalledWith(
				expect.objectContaining({
					selectedData: expect.objectContaining({
						excludedKeyValues: [1, 3],
						selectAll: true,
						selectedItemsCount: 1,
					}),
				})
			);
		});

		it('keeps the items unchecked when the search changes', async () => {
			fetch.mockResponse(nestedItemsResponse());

			render(
				<FrontendDataSet
					apiURL="/o/products"
					id={id}
					selectAllExclusionsEnabled
					selectionType="multiple"
					showNavBarWhenSelected
					showPagination={false}
					showSelectAll
					views={NESTED_ROWS_VIEWS}
				/>
			);

			await screen.findByLabelText('Red');

			await userEvent.click(screen.getByTitle('select-all'));
			await userEvent.click(screen.getByLabelText('Blue'));

			await userEvent.type(screen.getByRole('searchbox'), 'e{Enter}');

			await waitFor(() =>
				expect(fetch.mock.calls.at(-1)?.[0]).toContain('search=e')
			);

			expect(await screen.findByLabelText('Blue')).not.toBeChecked();
			expect(screen.getByLabelText('Red')).toBeChecked();
		});

		it('leaves Select All when an item is unchecked and the exclusions are not enabled', async () => {
			fetch.mockResponse(
				JSON.stringify({
					items: [
						{id: 1, name: 'Blue'},
						{id: 2, name: 'Red'},
					],
					lastPage: 3,
					page: 1,
					pageSize: 2,
					totalCount: 5,
				})
			);

			render(
				<FrontendDataSet
					apiURL="/o/products"
					bulkActions={[{data: {id: 'delete'}, label: 'Delete'}]}
					id={id}
					onBulkActionItemClick={jest.fn()}
					selectionType="multiple"
					showSelectAll
					views={NESTED_ROWS_VIEWS}
				/>
			);

			await screen.findByLabelText('Red');

			await userEvent.click(
				screen.getByTitle('select-all-x-on-the-page')
			);
			await userEvent.click(
				screen.getByRole('button', {name: 'select-all'})
			);

			expect(screen.getByText('5 of 5 selected')).toBeInTheDocument();

			await userEvent.click(screen.getByLabelText('Blue'));

			expect(screen.getByText('1 of 5 selected')).toBeInTheDocument();
			expect(screen.getByLabelText('Blue')).not.toBeChecked();
			expect(screen.getByLabelText('Red')).toBeChecked();
		});

		it('leaves Select All when only the unchecked items are left in the data set', async () => {
			fetch.mockResponse(nestedItemsResponse());

			render(
				<FrontendDataSet
					apiURL="/o/products"
					bulkActions={[{data: {id: 'delete'}, label: 'Delete'}]}
					id={id}
					selectAllExclusionsEnabled
					selectionType="multiple"
					showPagination={false}
					showSelectAll
					views={NESTED_ROWS_VIEWS}
				/>
			);

			await screen.findByLabelText('Red');

			await userEvent.click(screen.getByTitle('select-all'));
			await userEvent.click(screen.getByLabelText('Blue'));
			await userEvent.click(screen.getByLabelText('Green'));

			fetch.mockResponse(
				JSON.stringify({
					items: [{id: 1, name: 'Blue'}],
					lastPage: 1,
					page: 1,
					pageSize: 20,
					totalCount: 2,
				})
			);

			refreshFromTheOutside(id);

			expect(await screen.findByTitle('select-all')).toBeInTheDocument();
			expect(screen.getByLabelText('Blue')).not.toBeChecked();
			expect(
				screen.queryByRole('button', {name: 'actions'})
			).not.toBeInTheDocument();
		});

		it('leaves the unchecked items out of the form field', async () => {
			fetch.mockResponse(nestedItemsResponse());

			const {container} = render(
				<FrontendDataSet
					apiURL="/o/products"
					id={id}
					selectAllExclusionsEnabled
					selectionType="multiple"
					showPagination={false}
					showSelectAll
					views={NESTED_ROWS_VIEWS}
				/>
			);

			await screen.findByLabelText('Red');

			await userEvent.click(screen.getByTitle('select-all'));

			expect(
				container.querySelector(`input[name="${id}_id"]`)
			).toHaveValue('1,2');

			await userEvent.click(screen.getByLabelText('Blue'));

			expect(
				container.querySelector(`input[name="${id}_id"]`)
			).toHaveValue('2');
		});
	});

	it('shows an error when a visualization mode client extension fails to load', async () => {
		const consoleErrorSpy = jest
			.spyOn(console, 'error')
			.mockImplementation(() => {});

		fetch.mockResponse(itemsResponse(['Blue']));

		render(
			<FrontendDataSet
				apiURL="/o/products"
				id={id}
				views={[
					{
						contentRenderer: 'clientExtension',
						contentRendererClientExtension: true,
						contentRendererModuleURL:
							'default from ./__lib__/missingVisualizationMode',
						default: true,
						label: 'Timeline',
						name: 'timeline',
					},
				]}
			/>
		);

		expect(
			await screen.findByText(
				'this-visualization-mode-could-not-be-displayed'
			)
		).toBeInTheDocument();

		consoleErrorSpy.mockRestore();
	});

	it('keeps the rest of the data set usable when a view throws while rendering', async () => {
		const consoleErrorSpy = jest
			.spyOn(console, 'error')
			.mockImplementation(() => {});

		fetch.mockResponse(itemsResponse(['Blue']));

		render(
			<FrontendDataSet
				apiURL="/o/products"
				id={id}
				views={[
					{
						...VIEWS[0],
						component: () => {
							throw new Error('Broken');
						},
					},
				]}
			/>
		);

		expect(
			await screen.findByText(
				'this-visualization-mode-could-not-be-displayed'
			)
		).toBeInTheDocument();
		expect(screen.getByRole('searchbox')).toBeInTheDocument();

		consoleErrorSpy.mockRestore();
	});

	it('keeps a stable onSearch identity across renders', async () => {
		const requests = mockPendingRequests();

		const identities: Array<Function> = [];

		// A cell renderer is the closest consumer to MainSearch, which
		// debounces "onSearch" and goes stale when its identity changes

		function OnSearchProbe() {
			const {onSearch} = useContext(FrontendDataSetContext);

			identities.push(onSearch);

			return null;
		}

		render(
			<FrontendDataSet
				apiURL="/o/products"
				customDataRenderers={{default: OnSearchProbe}}
				id={ID}
				views={VIEWS}
			/>
		);

		await waitFor(() => expect(requests).toHaveLength(1));

		act(() => requests[0].resolve(itemsResponse(['unfiltered'])));

		await settle();

		await userEvent.type(screen.getByRole('searchbox'), 'a{Enter}');

		await waitFor(() => expect(requests).toHaveLength(2));

		act(() => requests[1].resolve(itemsResponse(['filtered'])));

		await settle();

		expect(identities.length).toBeGreaterThan(1);
		expect(new Set(identities).size).toBe(1);
	});

	describe('Search suggestions: recent searches', () => {
		async function typeAndSettle(
			requests: ReturnType<typeof mockPendingRequests>,
			keystrokes: string,
			names: Array<string>
		) {
			const requestCount = requests.length;

			await userEvent.type(screen.getByRole('searchbox'), keystrokes);

			await waitFor(() =>
				expect(requests).toHaveLength(requestCount + 1)
			);

			act(() => requests[requestCount].resolve(itemsResponse(names)));

			await settle();
		}

		async function search(
			requests: ReturnType<typeof mockPendingRequests>,
			query: string,
			names: Array<string>
		) {
			await typeAndSettle(requests, `${query}{Enter}`, names);
		}

		async function renderLoaded({
			searchAsYouType = false,
			searchSuggestionsEnabled = true,
		} = {}) {
			const requests = mockPendingRequests();

			render(
				<FrontendDataSet
					apiURL="/o/products"
					id={id}
					searchAsYouType={searchAsYouType}
					searchSuggestionsEnabled={searchSuggestionsEnabled}
					views={VIEWS}
				/>
			);

			await waitFor(() => expect(requests).toHaveLength(1));

			act(() => requests[0].resolve(itemsResponse(['unfiltered'])));

			expect(await screen.findByText('unfiltered')).toBeInTheDocument();

			return requests;
		}

		it('remembers a query that returned results', async () => {
			const requests = await renderLoaded();

			await search(requests, 'nike', ['nike air']);

			expect(recentSearches.get(id)).toEqual(['nike']);
		});

		it('remembers a query that arrived in the URL', async () => {
			window.history.pushState({}, '', `/?${id}_fdsConfig=(q:nike)`);

			const requests = mockPendingRequests();

			render(
				<FrontendDataSet
					apiURL="/o/products"
					id={id}
					searchSuggestionsEnabled={true}
					views={VIEWS}
				/>
			);

			await waitFor(() => expect(requests.length).toBeGreaterThan(0));

			act(() =>
				requests.forEach((request) =>
					request.resolve(itemsResponse(['nike air']))
				)
			);

			expect(await screen.findByText('nike air')).toBeInTheDocument();

			await settle();

			expect(recentSearches.get(id)).toEqual(['nike']);
		});

		it('remembers nothing when the Data Set does not ask for search suggestions', async () => {
			const requests = await renderLoaded({
				searchSuggestionsEnabled: false,
			});

			await search(requests, 'nike', ['hit']);

			expect(recentSearches.get(id)).toEqual([]);
		});

		it('does not remember a query that returned no results', async () => {
			const requests = await renderLoaded();

			await search(requests, 'reebok', []);

			expect(recentSearches.get(id)).toEqual([]);
		});

		it('remembers one query for a burst of keystrokes when searching as you type', async () => {
			const requests = await renderLoaded({searchAsYouType: true});

			await typeAndSettle(requests, 'lego star wars', ['hit']);

			expect(recentSearches.get(id)).toEqual(['lego star wars']);
		});

		it('keeps a remembered query when it is extended into one that finds nothing', async () => {
			const requests = await renderLoaded();

			await search(requests, 'nike', ['hit']);

			expect(recentSearches.get(id)).toEqual(['nike']);

			await search(requests, 'zzz', []);

			expect(recentSearches.get(id)).toEqual(['nike']);
		});

		it('forgets a remembered query once it stops returning results', async () => {
			const requests = await renderLoaded();

			await search(requests, 'nike', ['nike air']);

			expect(recentSearches.get(id)).toEqual(['nike']);

			// The same query returning nothing is what a filter narrowing the
			// results down to none looks like from here

			refreshFromTheOutside(id);

			await waitFor(() => expect(requests).toHaveLength(3));

			act(() => requests[2].resolve(itemsResponse([])));

			await settle();

			expect(recentSearches.get(id)).toEqual([]);
		});
	});

	describe('User views of a data set whose filtering is delegated', () => {
		const APP_ID = 'sampleCustomElement';

		const BLUE = "color eq 'Blue'";

		const CUSTOM_CONFIG = {selections: {color: ['Blue']}};

		const SAVED_VIEW = {
			configuration: JSON.stringify({
				activeView: VIEWS[0],
				customConfigs: {[APP_ID]: CUSTOM_CONFIG},
				filters: [],
				paginationDelta: 20,
				sorts: [],
				visibleFieldNames: {},
			}),
			erc: 'blue-things',
			id: 1,
			label: 'Blue things',
		};

		let connection: FDSConnection;
		let onApply: jest.Mock;

		beforeEach(() => {

			// The connection detaches this handle as it disconnects

			(Liferay.on as jest.Mock).mockReturnValue({detach: jest.fn()});
		});

		afterEach(() => {
			connection?.disconnect();

			(Liferay.on as jest.Mock).mockReturnValue(undefined);
		});

		async function renderWithSavedView() {
			const requests = mockPendingRequests();

			render(
				<FrontendDataSet
					apiURL="/o/products"
					id={id}
					snapshots={[
						{
							headerVisible: false,
							items: [SAVED_VIEW],
							label: 'owned',
						},
					]}
					snapshotsEnabled={true}
					views={VIEWS}
				/>
			);

			await waitFor(() => expect(requests.length).toBeGreaterThan(0));

			act(() =>
				requests.forEach((request) =>
					request.resolve(itemsResponse(['unfiltered']))
				)
			);

			expect(await screen.findByText('unfiltered')).toBeInTheDocument();

			return requests;
		}

		async function connectOwningFilters() {
			const onStatus = jest.fn();

			onApply = jest.fn((customConfig) =>
				customConfig === null
					? connection.clearFilters()
					: connection.setFilters(
							[{id: 'color', odataFilterString: BLUE}],
							customConfig
						)
			);

			connection = new FDSConnection(
				id,
				{apply: onApply, search: jest.fn()},
				onStatus,
				{appId: APP_ID, owns: ['filters', 'search']}
			);

			await waitFor(() =>
				expect(onStatus).toHaveBeenCalledWith(
					expect.objectContaining({status: 'ready'})
				)
			);
		}

		const lastRequestedFilter = (
			requests: ReturnType<typeof mockPendingRequests>
		) =>
			new URL(requests[requests.length - 1].url).searchParams.get(
				'filter'
			) ?? '';

		async function chooseView(label: string) {
			await userEvent.click(
				screen.getByRole('button', {name: 'views[saved]'})
			);

			await userEvent.click(await screen.findByText(label));
		}

		it('hands a restored view back to the connection that owns the filtering', async () => {
			await renderWithSavedView();
			await connectOwningFilters();

			await chooseView('Blue things');

			await waitFor(() =>
				expect(onApply).toHaveBeenCalledWith(CUSTOM_CONFIG)
			);
		});

		it('asks for what the restored view was showing', async () => {
			const requests = await renderWithSavedView();
			await connectOwningFilters();

			const requestCount = requests.length;

			await chooseView('Blue things');

			await waitFor(() =>
				expect(requests.length).toBeGreaterThan(requestCount)
			);

			expect(lastRequestedFilter(requests)).toContain(BLUE);
		});

		it('holds a restored view for a connection that has yet to arrive', async () => {
			await renderWithSavedView();

			await chooseView('Blue things');

			await connectOwningFilters();

			await waitFor(() =>
				expect(onApply).toHaveBeenCalledWith(CUSTOM_CONFIG)
			);
		});

		it('leaves the restored view in the address, so a reload brings it back', async () => {
			await renderWithSavedView();
			await connectOwningFilters();

			await chooseView('Blue things');

			await waitFor(() =>
				expect(
					readConfigFromURL(id)?.[EConfigInURLKeys.CUSTOM_CONFIGS]
				).toEqual({
					[APP_ID]: CUSTOM_CONFIG,
				})
			);
		});

		it('tells the owner to drop its filtering when the default view comes back', async () => {
			const requests = await renderWithSavedView();
			await connectOwningFilters();

			await chooseView('Blue things');

			await waitFor(() => expect(onApply).toHaveBeenCalled());

			const requestCount = requests.length;

			await chooseView('default-view');

			await waitFor(() => expect(onApply).toHaveBeenLastCalledWith(null));

			await waitFor(() =>
				expect(requests.length).toBeGreaterThan(requestCount)
			);

			expect(lastRequestedFilter(requests)).not.toContain(BLUE);
			expect(
				readConfigFromURL(id)?.[EConfigInURLKeys.CUSTOM_CONFIGS]
			).toBeUndefined();
		});
	});

	describe('Search in the browser history', () => {
		let pushState: jest.SpyInstance;
		let replaceState: jest.SpyInstance;

		beforeEach(() => {
			pushState = jest.spyOn(window.history, 'pushState');
			replaceState = jest.spyOn(window.history, 'replaceState');
		});

		afterEach(() => {
			jest.restoreAllMocks();
		});

		async function renderLoaded(searchAsYouType: boolean) {
			const requests = mockPendingRequests();

			render(
				<FrontendDataSet
					apiURL="/o/products"
					id={id}
					searchAsYouType={searchAsYouType}
					views={VIEWS}
				/>
			);

			await waitFor(() => expect(requests).toHaveLength(1));

			act(() => requests[0].resolve(itemsResponse(['unfiltered'])));

			expect(await screen.findByText('unfiltered')).toBeInTheDocument();

			return requests;
		}

		async function typeAndSettle(
			requests: ReturnType<typeof mockPendingRequests>,
			keystrokes: string
		) {
			const requestCount = requests.length;

			await userEvent.type(screen.getByRole('searchbox'), keystrokes);

			await waitFor(() =>
				expect(requests).toHaveLength(requestCount + 1)
			);

			act(() => requests[requestCount].resolve(itemsResponse(['hit'])));

			await settle();
		}

		function configInURL() {
			return new URLSearchParams(window.location.search).get(
				`${id}_fdsConfig`
			);
		}

		it('keeps one entry for the queries committed while typing', async () => {
			const requests = await renderLoaded(true);

			await typeAndSettle(requests, 'lego');
			await typeAndSettle(requests, 'land');

			expect(pushState).not.toHaveBeenCalled();
			expect(replaceState).toHaveBeenCalled();

			// The query is still shareable and survives a reload

			expect(configInURL()).toContain('q:legoland');
		});

		it('adds an entry for every query submitted with Enter', async () => {
			const requests = await renderLoaded(false);

			await typeAndSettle(requests, 'lego{Enter}');
			await typeAndSettle(requests, 'land{Enter}');

			expect(pushState).toHaveBeenCalledTimes(2);
			expect(configInURL()).toContain('q:legoland');
		});
	});
});

describe('FrontendDataSet pages and item updates for a view', () => {
	const UPDATE = {href: '/o/items/1', method: 'PATCH'};

	let id: string;
	const contexts: Array<any> = [];
	let patchBodies: Array<any>;
	let title: string;
	let patchStatus: number;
	let patchResponse: string;

	function EmbeddedItemsView({items}: {items: Array<any>}) {
		contexts.push(useContext(FrontendDataSetContext));

		return (
			<ul>
				{items.map((item) => (
					<li key={item.id}>{item.embedded.title}</li>
				))}
			</ul>
		);
	}

	// Like the items of a CMS data set: the fields live in "embedded"

	function listResponse() {
		return JSON.stringify({
			items: [
				{
					embedded: {actions: {update: UPDATE}, title},
					id: 1,
				},
			],
			lastPage: 3,
			page: 1,
			pageSize: 20,
			totalCount: 41,
		});
	}

	async function renderDataSet() {
		render(
			<FrontendDataSet
				apiURL="/o/items"
				id={id}
				views={[{...VIEWS[0], component: EmbeddedItemsView}]}
			/>
		);

		expect(await screen.findByText('Old')).toBeInTheDocument();
	}

	beforeEach(() => {
		jest.clearAllMocks();

		contexts.length = 0;

		id = `${ID}-pages-${++fdsCount}`;
		patchBodies = [];
		patchResponse = JSON.stringify({id: 1, title: 'New'});
		patchStatus = 200;
		title = 'Old';

		window.history.pushState({}, '', '/');

		fetch.mockResponse(async (request) => {
			if (request.method === 'PATCH') {
				patchBodies.push(await request.json());

				title = 'New';

				return {body: patchResponse, status: patchStatus};
			}

			return listResponse();
		});
	});

	// Toasts outlive the test that opened them, so tests count them

	function countSuccessToasts() {
		return screen.queryAllByText('item-was-successfully-updated').length;
	}

	function getContext() {
		return contexts[contexts.length - 1];
	}

	function getItem() {
		return {
			actions: {update: UPDATE},
			embedded: {title},
			id: 1,
		};
	}

	it('updates an item and resolves with the item as the list shows it', async () => {
		await renderDataSet();

		const toasts = countSuccessToasts();

		let updatedItem: any;

		await act(async () => {
			updatedItem = await getContext().patchItem(getItem(), {
				title: 'New',
			});
		});

		expect(patchBodies).toEqual([{title: 'New'}]);
		expect(updatedItem.embedded.title).toBe('New');
		expect(await screen.findByText('New')).toBeInTheDocument();
		await waitFor(() => expect(countSuccessToasts()).toBe(toasts + 1));
	});

	it('keeps the view mounted while it refreshes the data after an update', async () => {
		await renderDataSet();

		const list = screen.getByText('Old').closest('ul');

		await act(async () => {
			await getContext().patchItem(getItem(), {title: 'New'});
		});

		expect(screen.getByText('New').closest('ul')).toBe(list);
	});

	it('shows no toast when the update is silent', async () => {
		await renderDataSet();

		const toasts = countSuccessToasts();

		await act(async () => {
			await getContext().patchItem(
				getItem(),
				{title: 'New'},
				{silent: true}
			);
		});

		await settle();

		expect(countSuccessToasts()).toBe(toasts);
	});

	it('still resolves when the update answers without a body', async () => {
		patchResponse = '';

		await renderDataSet();

		let updatedItem: any;

		await act(async () => {
			updatedItem = await getContext().patchItem(getItem(), {
				title: 'New',
			});
		});

		expect(updatedItem.embedded.title).toBe('New');
	});

	it('rejects without a request when the item has no update action', async () => {
		await renderDataSet();

		await expect(
			getContext().patchItem({embedded: {title}, id: 1}, {title: 'New'})
		).rejects.toThrow();

		expect(patchBodies).toEqual([]);
	});

	it('rejects and shows an error toast when the update fails', async () => {
		patchResponse = JSON.stringify({title: 'Not allowed'});
		patchStatus = 403;

		await renderDataSet();

		await act(async () => {
			await expect(
				getContext().patchItem(getItem(), {title: 'New'})
			).rejects.toThrow('Not allowed');
		});

		expect(await screen.findByText('Not allowed')).toBeInTheDocument();
	});

	it('does not show an error toast for a silent update that fails', async () => {
		patchResponse = JSON.stringify({title: 'Silent failure'});
		patchStatus = 500;

		await renderDataSet();

		await act(async () => {
			await expect(
				getContext().patchItem(
					getItem(),
					{title: 'New'},
					{silent: true}
				)
			).rejects.toThrow();
		});

		await settle();

		expect(screen.queryByText('Silent failure')).not.toBeInTheDocument();
	});

	it('requests a page of the size the view asks for', async () => {
		await renderDataSet();

		fetch.mockClear();

		let page: any;

		await act(async () => {
			page = await getContext().requestPage(2, undefined, 100);
		});

		const url = new URL(fetch.mock.calls[0][0] as string, 'http://x');

		expect(url.searchParams.get('page')).toBe('2');
		expect(url.searchParams.get('pageSize')).toBe('100');
		expect(page.totalCount).toBe(41);
		expect(page.stale).toBe(false);
		expect(page.items[0].embedded.title).toBe('Old');
	});

	it.each([0, -1, 1.5, NaN])(
		'rejects the page size %p without a request',
		async (pageSize) => {
			await renderDataSet();

			fetch.mockClear();

			await expect(
				getContext().requestPage(1, undefined, pageSize)
			).rejects.toThrow();

			expect(fetch).not.toHaveBeenCalled();
		}
	);

	it('marks a page as stale when the data set reloads after it was requested', async () => {
		await renderDataSet();

		const requests = mockPendingRequests();

		let page: Promise<any>;

		act(() => {
			page = getContext().requestPage(2);
		});

		await waitFor(() => expect(requests).toHaveLength(1));

		await userEvent.type(screen.getByRole('searchbox'), 'a{Enter}');

		await waitFor(() => expect(requests).toHaveLength(2));

		act(() => requests[0].resolve(listResponse()));

		expect((await page!).stale).toBe(true);
	});
});
