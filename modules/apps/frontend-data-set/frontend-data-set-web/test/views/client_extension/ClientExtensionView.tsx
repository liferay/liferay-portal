/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import FrontendDataSetContext from '../../../src/main/resources/META-INF/resources/FrontendDataSetContext';
import {getClientExtensionViewComponent} from '../../../src/main/resources/META-INF/resources/views/client_extension/ClientExtensionView';

import type {
	FDSVisualizationMode,
	FDSVisualizationModeArgs,
} from '@liferay/js-api/data-set';

const MODULE_URL = 'http://localhost/o/cx/index.js';

const ITEMS = [
	{id: 1, name: 'Sample1'},
	{id: 2, name: 'Sample2'},
];

const destroy = jest.fn();

const checklistVisualizationMode: FDSVisualizationMode = (container) => {
	const draw = ({items, schema, selection}: FDSVisualizationModeArgs) => {
		container.replaceChildren(
			...items.map((item) => {
				const label = document.createElement('label');

				if (selection) {
					const checkbox = document.createElement('input');

					checkbox.checked = selection.selectedValues.includes(
						item[selection.itemsKey]
					);
					checkbox.type = 'checkbox';

					checkbox.addEventListener('change', () =>
						selection.toggleItem(item)
					);

					label.append(checkbox);
				}

				label.append(String(item[schema?.title ?? 'title']));

				return label;
			})
		);
	};

	return {destroy, update: draw};
};

const renderClientExtensionView = ({
	items = ITEMS,
	onItemSelectionChange = jest.fn(),
	selectedItemsValue = [],
	selectionType,
	visualizationMode = checklistVisualizationMode,
}: {
	items?: typeof ITEMS;
	onItemSelectionChange?: jest.Mock;
	selectedItemsValue?: Array<unknown>;
	selectionType?: 'multiple' | 'single';
	visualizationMode?: FDSVisualizationMode;
}) => {
	const ClientExtensionView = getClientExtensionViewComponent(
		visualizationMode,
		`default from ${MODULE_URL}`
	);

	const getElement = (
		selectedItemsValue: Array<unknown>,
		currentItems = items
	) => (
		<FrontendDataSetContext.Provider
			value={
				{
					loadData: jest.fn(),
					selectable: !!selectionType,
					selectedItemsKey: 'id',
					selectedItemsValue,
					selectionType,
				} as any
			}
		>
			<ClientExtensionView
				items={currentItems}
				onItemSelectionChange={onItemSelectionChange}
				schema={{title: 'name'}}
			/>
		</FrontendDataSetContext.Provider>
	);

	const {rerender, unmount} = render(getElement(selectedItemsValue));

	return {
		rerenderWithItems: (items: typeof ITEMS) =>
			rerender(getElement(selectedItemsValue, items)),
		rerenderWithSelection: (selectedItemsValue: Array<unknown>) =>
			rerender(getElement(selectedItemsValue)),
		unmount,
	};
};

describe('ClientExtensionView', () => {
	beforeEach(() => {
		jest.clearAllMocks();
	});

	afterEach(() => {
		jest.restoreAllMocks();
	});

	it('draws the items with the client extension through the field mapping', () => {
		renderClientExtensionView({});

		expect(screen.getByText('Sample1')).toBeInTheDocument();
		expect(screen.getByText('Sample2')).toBeInTheDocument();
		expect(screen.queryByRole('checkbox')).not.toBeInTheDocument();
	});

	it('lets the client extension select items', async () => {
		const onItemSelectionChange = jest.fn();

		const {rerenderWithSelection} = renderClientExtensionView({
			onItemSelectionChange,
			selectionType: 'multiple',
		});

		await userEvent.click(screen.getByRole('checkbox', {name: 'Sample1'}));

		expect(onItemSelectionChange).toHaveBeenCalledWith(ITEMS[0], false);

		rerenderWithSelection([1]);

		expect(screen.getByRole('checkbox', {name: 'Sample1'})).toBeChecked();
		expect(
			screen.getByRole('checkbox', {name: 'Sample2'})
		).not.toBeChecked();
	});

	it('lets the client extension select a single item', async () => {
		const onItemSelectionChange = jest.fn();

		renderClientExtensionView({
			onItemSelectionChange,
			selectionType: 'single',
		});

		await userEvent.click(screen.getByRole('checkbox', {name: 'Sample2'}));

		expect(onItemSelectionChange).toHaveBeenCalledWith(ITEMS[1], true);
	});

	it('destroys the client extension when the view goes away', () => {
		const {unmount} = renderClientExtensionView({});

		unmount();

		expect(destroy).toHaveBeenCalledTimes(1);
	});

	it('shows an error when the client extension breaks', () => {
		const consoleErrorSpy = jest
			.spyOn(console, 'error')
			.mockImplementation(() => {});

		renderClientExtensionView({
			visualizationMode: () => {
				throw new Error('Broken');
			},
		});

		expect(
			screen.getByText('this-visualization-mode-could-not-be-displayed')
		).toBeInTheDocument();
		expect(consoleErrorSpy).toHaveBeenCalled();
	});

	it('shows an error and destroys the client extension when it fails to draw', () => {
		jest.spyOn(console, 'error').mockImplementation(() => {});

		const destroy = jest.fn();

		renderClientExtensionView({
			visualizationMode: () => ({
				destroy,
				update: () => {
					throw new Error('Broken');
				},
			}),
		});

		expect(
			screen.getByText('this-visualization-mode-could-not-be-displayed')
		).toBeInTheDocument();
		expect(destroy).toHaveBeenCalledTimes(1);
	});

	it('shows an error when the client extension exports no visualization mode', () => {
		jest.spyOn(console, 'error').mockImplementation(() => {});

		renderClientExtensionView({
			visualizationMode: null as unknown as FDSVisualizationMode,
		});

		expect(
			screen.getByText('this-visualization-mode-could-not-be-displayed')
		).toBeInTheDocument();
	});

	it('draws again when new items arrive after the client extension failed', () => {
		jest.spyOn(console, 'error').mockImplementation(() => {});

		const {rerenderWithItems} = renderClientExtensionView({
			items: [{id: 1, name: 'Broken'}],
			visualizationMode: (container) => ({
				destroy: () => {},
				update: ({items}) => {
					if (items[0].name === 'Broken') {
						throw new Error('Broken');
					}

					container.replaceChildren(String(items[0].name));
				},
			}),
		});

		expect(
			screen.getByText('this-visualization-mode-could-not-be-displayed')
		).toBeInTheDocument();

		rerenderWithItems([{id: 2, name: 'Working'}]);

		expect(
			screen.queryByText('this-visualization-mode-could-not-be-displayed')
		).not.toBeInTheDocument();
		expect(screen.getByText('Working')).toBeInTheDocument();
	});

	describe('when an error escapes the client extension try/catch', () => {
		const ERROR_MESSAGE = 'this-visualization-mode-could-not-be-displayed';

		const dispatchError = (filename: string, error: Error) =>
			act(() => {
				window.dispatchEvent(
					new ErrorEvent('error', {
						error,
						filename,
						message: error.message,
					})
				);
			});

		const dispatchRejection = (reason: unknown) => {
			const event: any = new Event('unhandledrejection');

			event.reason = reason;

			act(() => {
				window.dispatchEvent(event);
			});
		};

		beforeEach(() => {
			jest.spyOn(console, 'error').mockImplementation(() => {});
		});

		it('shows an error and destroys the client extension on an uncaught error thrown by its module', () => {
			renderClientExtensionView({});

			dispatchError(MODULE_URL, new Error('Broken'));

			expect(screen.getByText(ERROR_MESSAGE)).toBeInTheDocument();
			expect(destroy).toHaveBeenCalledTimes(1);
		});

		it('shows an error on an unhandled rejection coming from its module', () => {
			renderClientExtensionView({});

			const reason = new Error('Broken');

			reason.stack = `Error: Broken\n    at run (${MODULE_URL}:1:1)`;

			dispatchRejection(reason);

			expect(screen.getByText(ERROR_MESSAGE)).toBeInTheDocument();
		});

		it('shows an error on an uncaught error thrown by a chunk next to its module', () => {
			renderClientExtensionView({});

			dispatchError(
				'http://localhost/o/cx/chunk.123.js',
				new Error('Broken')
			);

			expect(screen.getByText(ERROR_MESSAGE)).toBeInTheDocument();
		});

		it('ignores an unhandled rejection that has no stack', () => {
			renderClientExtensionView({});

			const reason = new Error('Broken');

			reason.stack = '';

			dispatchRejection(reason);
			dispatchRejection('Broken');

			expect(screen.queryByText(ERROR_MESSAGE)).not.toBeInTheDocument();
		});

		it('ignores errors that do not come from its module', () => {
			renderClientExtensionView({});

			dispatchError('http://localhost/other.js', new Error('Other'));
			dispatchRejection(new Error('Other'));
			dispatchRejection('Not an error');

			expect(screen.queryByText(ERROR_MESSAGE)).not.toBeInTheDocument();
			expect(screen.getByText('Sample1')).toBeInTheDocument();
		});

		it('removes its listeners when the view goes away', () => {
			const removeEventListenerSpy = jest.spyOn(
				window,
				'removeEventListener'
			);

			const {unmount} = renderClientExtensionView({});

			unmount();

			expect(removeEventListenerSpy).toHaveBeenCalledWith(
				'error',
				expect.any(Function)
			);
			expect(removeEventListenerSpy).toHaveBeenCalledWith(
				'unhandledrejection',
				expect.any(Function)
			);
		});
	});
});

describe('ClientExtensionView page loading', () => {
	const PAGE = {
		items: [{id: 3, name: 'Sample3'}],
		lastPage: 2,
		page: 2,
		stale: false,
		totalCount: 3,
	};

	const renderPageView = ({
		requestPage,
	}: {
		requestPage?: (
			page: number,
			signal?: AbortSignal,
			pageSize?: number
		) => Promise<typeof PAGE>;
	}) => {
		const update = jest.fn();
		const visualizationMode = jest.fn(() => ({destroy, update}));

		const ClientExtensionView = getClientExtensionViewComponent(
			visualizationMode,
			`default from ${MODULE_URL}`
		);

		const getElement = (items: typeof ITEMS) => (
			<FrontendDataSetContext.Provider
				value={
					{
						loadData: jest.fn(),
						requestPage,
						selectedItemsKey: 'id',
						selectedItemsValue: [],
						total: 3,
					} as any
				}
			>
				<ClientExtensionView
					items={items}
					onItemSelectionChange={jest.fn()}
				/>
			</FrontendDataSetContext.Provider>
		);

		const {rerender} = render(getElement(ITEMS));

		return {
			rerenderWithItems: (items: typeof ITEMS) =>
				rerender(getElement(items)),
			update,
			visualizationMode,
		};
	};

	const getLastArgs = (update: jest.Mock): FDSVisualizationModeArgs =>
		update.mock.calls[update.mock.calls.length - 1][0];

	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('tells the client extension how many items the data set matches', () => {
		const {update} = renderPageView({});

		expect(getLastArgs(update).total).toBe(3);
	});

	it('lets the client extension load a page without changing the items', async () => {
		const requestPage = jest.fn().mockResolvedValue(PAGE);

		const {update} = renderPageView({requestPage});

		const page = await getLastArgs(update).loadPage(2);

		expect(requestPage).toHaveBeenCalledWith(2, undefined, undefined);
		expect(page).toEqual({
			items: PAGE.items,
			lastPage: 2,
			page: 2,
			stale: false,
			total: 3,
		});
		expect(getLastArgs(update).items).toEqual(ITEMS);
	});

	it('tells the client extension when a page is stale', async () => {
		const requestPage = jest.fn().mockResolvedValue({...PAGE, stale: true});

		const {update} = renderPageView({requestPage});

		const page = await getLastArgs(update).loadPage(2);

		expect(page.stale).toBe(true);
	});

	it('lets the client extension ask for a page size of its own', async () => {
		const requestPage = jest.fn().mockResolvedValue(PAGE);

		const {update} = renderPageView({requestPage});

		await getLastArgs(update).loadPage(1, {pageSize: 100});

		expect(requestPage).toHaveBeenCalledWith(1, undefined, 100);
	});

	it('rejects when the data set cannot load pages', async () => {
		const {update} = renderPageView({});

		await expect(getLastArgs(update).loadPage(2)).rejects.toThrow();
	});

	it('rejects when the page request fails', async () => {
		const {update} = renderPageView({
			requestPage: jest.fn().mockRejectedValue(new Error('Failed')),
		});

		await expect(getLastArgs(update).loadPage(2)).rejects.toThrow('Failed');
	});

	it('keeps the same instance when the items change', () => {
		const {rerenderWithItems, visualizationMode} = renderPageView({
			requestPage: jest.fn().mockResolvedValue(PAGE),
		});

		rerenderWithItems([...ITEMS, {id: 3, name: 'Sample3'}]);

		expect(visualizationMode).toHaveBeenCalledTimes(1);
		expect(destroy).not.toHaveBeenCalled();
	});
});

describe('ClientExtensionView item updates and actions', () => {
	const UPDATABLE_ITEM = {
		actions: {update: {href: '/o/items/1', method: 'PATCH'}},
		id: 1,
		name: 'Sample1',
	};

	const READ_ONLY_ITEM = {actions: {}, id: 2, name: 'Sample2'};

	const onClick = jest.fn();

	const renderItemsView = ({
		patchItem = jest.fn(),
	}: {
		patchItem?: jest.Mock;
	} = {}) => {
		const update = jest.fn();
		const visualizationMode = jest.fn(() => ({destroy, update}));

		const ClientExtensionView = getClientExtensionViewComponent(
			visualizationMode,
			`default from ${MODULE_URL}`
		);

		render(
			<FrontendDataSetContext.Provider
				value={
					{
						itemsActions: [
							{icon: 'pencil', label: 'Edit', onClick},
							{
								items: [
									{
										icon: 'trash',
										isVisible: (item: any) => item.id === 1,
										label: 'Delete',
									},
								],
								label: 'More',
								type: 'group',
							},
						],
						loadData: jest.fn(),
						onActionDropdownItemClick: jest.fn(),
						patchItem,
						selectedItemsKey: 'id',
						selectedItemsValue: [],
					} as any
				}
			>
				<ClientExtensionView
					items={[UPDATABLE_ITEM, READ_ONLY_ITEM]}
					onItemSelectionChange={jest.fn()}
				/>
			</FrontendDataSetContext.Provider>
		);

		const args: FDSVisualizationModeArgs =
			update.mock.calls[update.mock.calls.length - 1][0];

		return args;
	};

	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('tells which items the user can update', () => {
		const args = renderItemsView();

		expect(args.canUpdateItem(UPDATABLE_ITEM)).toBe(true);
		expect(args.canUpdateItem(READ_ONLY_ITEM)).toBe(false);
	});

	it('updates an item through the data set and resolves with its result', async () => {
		const patchItem = jest
			.fn()
			.mockResolvedValue({...UPDATABLE_ITEM, name: 'Renamed'});

		const args = renderItemsView({patchItem});

		await expect(
			args.updateItem(UPDATABLE_ITEM, {name: 'Renamed'})
		).resolves.toEqual({...UPDATABLE_ITEM, name: 'Renamed'});

		expect(patchItem).toHaveBeenCalledWith(
			UPDATABLE_ITEM,
			{name: 'Renamed'},
			undefined
		);
	});

	it('lets the client extension update an item silently', async () => {
		const patchItem = jest.fn().mockResolvedValue(UPDATABLE_ITEM);

		const args = renderItemsView({patchItem});

		await args.updateItem(
			UPDATABLE_ITEM,
			{name: 'Renamed'},
			{silent: true}
		);

		expect(patchItem).toHaveBeenCalledWith(
			UPDATABLE_ITEM,
			{name: 'Renamed'},
			{silent: true}
		);
	});

	it('rejects when the data set cannot update the item', async () => {
		const args = renderItemsView({
			patchItem: jest.fn().mockRejectedValue(new Error('Failed')),
		});

		await expect(
			args.updateItem(READ_ONLY_ITEM, {name: 'Renamed'})
		).rejects.toThrow('Failed');
	});

	it('lists the actions of an item as a flat list, without the ones hidden for it', () => {
		const args = renderItemsView();

		expect(
			args
				.getItemActions(UPDATABLE_ITEM)
				.map(({icon, label}) => ({icon, label}))
		).toEqual([
			{icon: 'pencil', label: 'Edit'},
			{icon: 'trash', label: 'Delete'},
		]);

		expect(
			args.getItemActions(READ_ONLY_ITEM).map(({label}) => label)
		).toEqual(['Edit']);
	});

	it('runs an action for its item', () => {
		const args = renderItemsView();

		args.getItemActions(UPDATABLE_ITEM)[0].execute();

		expect(onClick).toHaveBeenCalledWith(
			expect.objectContaining({itemData: UPDATABLE_ITEM})
		);
	});

	describe('the info panel action', () => {
		const renderInfoPanelView = (selectedItemsValue: Array<unknown>) => {
			const onItemSelectionChange = jest.fn();
			const update = jest.fn();

			const ClientExtensionView = getClientExtensionViewComponent(
				jest.fn(() => ({destroy, update})),
				`default from ${MODULE_URL}`
			);

			render(
				<FrontendDataSetContext.Provider
					value={
						{
							infoPanelOpen: false,
							itemsActions: [
								{label: 'View info', target: 'infoPanel'},
							],
							loadData: jest.fn(),
							onInfoPanelToggleButtonClick: jest.fn(),
							selectable: true,
							selectedItemsKey: 'id',
							selectedItemsValue,
						} as any
					}
				>
					<ClientExtensionView
						items={[UPDATABLE_ITEM]}
						onItemSelectionChange={onItemSelectionChange}
					/>
				</FrontendDataSetContext.Provider>
			);

			const args: FDSVisualizationModeArgs =
				update.mock.calls[update.mock.calls.length - 1][0];

			args.getItemActions(UPDATABLE_ITEM)[0].execute();

			return onItemSelectionChange;
		};

		it('selects the item when it is not selected', () => {
			const onItemSelectionChange = renderInfoPanelView([]);

			expect(onItemSelectionChange).toHaveBeenCalledWith(UPDATABLE_ITEM);
		});

		it('keeps the item selected when it already is', () => {
			const onItemSelectionChange = renderInfoPanelView([1]);

			expect(onItemSelectionChange).not.toHaveBeenCalled();
		});
	});
});

describe('ClientExtensionView item identity, values and configuration', () => {
	const renderArgsView = ({
		allItemsSelectedActive = false,
		configuration,
		selectable = true,
		selectedItemsValue = [],
	}: {
		allItemsSelectedActive?: boolean;
		configuration?: Record<string, unknown>;
		selectable?: boolean;
		selectedItemsValue?: Array<unknown>;
	} = {}) => {
		const update = jest.fn();
		const visualizationMode = jest.fn(() => ({destroy, update}));

		const ClientExtensionView = getClientExtensionViewComponent(
			visualizationMode,
			`default from ${MODULE_URL}`
		);

		render(
			<FrontendDataSetContext.Provider
				value={
					{
						allItemsSelectedActive,
						loadData: jest.fn(),
						selectable,
						selectedItemsKey: 'id',
						selectedItemsValue,
						selectionType: 'multiple',
					} as any
				}
			>
				<ClientExtensionView
					configuration={configuration}
					items={[]}
					onItemSelectionChange={jest.fn()}
					schema={{
						owner: 'author.name',
						title: 'title',
					}}
				/>
			</FrontendDataSetContext.Provider>
		);

		const args: FDSVisualizationModeArgs =
			update.mock.calls[update.mock.calls.length - 1][0];

		return args;
	};

	it('gives the key of an item even when the items cannot be selected', () => {
		const args = renderArgsView({selectable: false});

		expect(args.selection).toBeUndefined();
		expect(args.getItemKey({id: 7})).toBe(7);
	});

	it('tells which items are selected', () => {
		const args = renderArgsView({selectedItemsValue: [1, '2']});

		expect(args.selection?.isSelected({id: 1})).toBe(true);
		expect(args.selection?.isSelected({id: 2})).toBe(true);
		expect(args.selection?.isSelected({id: 3})).toBe(false);
	});

	it('reads the value of a section of the schema, nested or localized', () => {
		const args = renderArgsView();

		expect(
			args.getItemValue(
				{
					author: {name: 'Ana'},
					title: 'Hello',
				},
				'owner'
			)
		).toBe('Ana');

		expect(args.getItemValue({title: 'Hello'}, 'title')).toBe('Hello');
		expect(args.getItemValue({title: 'Hello'}, 'unmapped')).toBeUndefined();
		expect(args.getItemValue({}, 'owner')).toBeUndefined();
	});

	it('hands the configuration and the language of the user', () => {
		const args = renderArgsView({
			configuration: {
				columns: ['Todo', 'Done'],
				sectionFields: {title: 'name'},
			},
		});

		expect(args.config).toEqual({columns: ['Todo', 'Done']});
		expect(args.locale).toBe(Liferay.ThemeDisplay.getBCP47LanguageId());
	});

	it('has no configuration when the view only maps its sections', () => {
		const args = renderArgsView({
			configuration: {sectionFields: {title: 'name'}},
		});

		expect(args.config).toBeUndefined();
	});

	it('tells every item is selected when all of them are', () => {
		const args = renderArgsView({allItemsSelectedActive: true});

		expect(args.selection?.isSelected({id: 99})).toBe(true);
	});
});
