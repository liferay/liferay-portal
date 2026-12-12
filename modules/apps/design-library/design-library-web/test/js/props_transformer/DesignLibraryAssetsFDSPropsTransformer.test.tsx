/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen} from '@testing-library/react';
import fetch from 'jest-fetch-mock';
import React from 'react';

import {TableCellContentType} from '../../../src/main/resources/META-INF/resources/js/constants';
import DesignLibraryAssetsFDSPropsTransformer from '../../../src/main/resources/META-INF/resources/js/props_transformer/DesignLibraryAssetsFDSPropsTransformer';

const mockOpenModal = jest.fn();
const mockOpenModuleModal = jest.fn();
const mockOpenToast = jest.fn();

jest.mock('frontend-js-components-web', () => ({
	openModal: (...args: any[]) => mockOpenModal(...args),
	openToast: (...args: any[]) => mockOpenToast(...args),
}));

jest.mock(
	'../../../src/main/resources/META-INF/resources/js/openModuleModal',
	() => ({
		__esModule: true,
		default: (props: unknown) => mockOpenModuleModal(props),
	})
);

const BASE_PROPS = {
	bulkActions: [
		{data: {id: 'delete'}, icon: 'trash', label: 'delete'},
		{data: {id: 'export'}, icon: 'export', label: 'export'},
	],
	id: 'fds-design-library-resources',
	items: [],
	itemsActions: [
		{
			data: {
				id: 'delete',
				method: 'delete',
			},
			icon: 'trash',
			label: 'delete',
		},
		{
			data: {id: 'permissions'},
			href: '{actions.permissions.href}',
			label: 'permissions',
			target: 'modal-permissions',
		},
	],
} as any;

const DELETABLE_ITEM = {
	actions: {
		delete: {
			href: '/o/headless-admin-site/v1.0/design-libraries/library-erc/style-books/style-book-erc',
			method: 'DELETE',
		},
	},
	embedded: {externalReferenceCode: 'style-book-erc', name: 'Style Book'},
	entryClassName: 'com.liferay.style.book.model.StyleBookEntry',
};

const DISPLAY_PAGE_TEMPLATE_RESOURCE_TYPE = {
	color: 'blue',
	defaultActionId: 'edit',
	entryClassName:
		'com.liferay.layout.page.template.model.LayoutPageTemplateEntry',
	key: 'display-page-template',
	label: 'Display Page Template',
	symbol: 'page',
};

const FRAGMENT_RESOURCE_TYPE = {
	color: 'pink',
	defaultActionId: 'view',
	entryClassName: 'com.liferay.fragment.model.FragmentCollection',
	key: 'fragment',
	label: 'Fragment Set',
	symbol: 'cards2',
};

const MASTER_PAGE_RESOURCE_TYPE = {
	color: 'blue',
	defaultActionId: 'edit',
	entryClassName:
		'com.liferay.layout.page.template.model.LayoutPageTemplateEntry',
	key: 'master-page',
	label: 'Master Page',
	symbol: 'page',
};

const READ_ONLY_ITEM = {
	actions: {},
	embedded: {externalReferenceCode: 'read-only-erc', name: 'Read Only'},
};

const STYLE_BOOK_RESOURCE_TYPE = {
	color: 'purple',
	defaultActionId: 'edit',
	entryClassName: 'com.liferay.style.book.model.StyleBookEntry',
	key: 'style-book',
	label: 'Style Book',
	symbol: 'book',
};

function creationItem(id: string, label: string) {
	return {
		id,
		label,
		module: `http://localhost/${id}`,
		moduleProps: {},
	};
}

function getBulkAction(id: string) {
	const {bulkActions} = DesignLibraryAssetsFDSPropsTransformer(BASE_PROPS);

	return (bulkActions as Array<any>).find(
		(bulkAction) => bulkAction.data.id === id
	);
}

function getItemAction(id: string) {
	const {itemsActions} = DesignLibraryAssetsFDSPropsTransformer(BASE_PROPS);

	return (itemsActions as Array<any>).find(
		(itemAction) => itemAction.data.id === id
	);
}

function renderTitleCell(itemData: any) {
	const {customRenderers} =
		DesignLibraryAssetsFDSPropsTransformer(BASE_PROPS);

	const TitleCell = (customRenderers?.tableCell as Array<any>).find(
		(tableCell) =>
			tableCell.name === TableCellContentType.DESIGN_LIBRARY_LINK
	).component;

	return render(
		<TitleCell
			actions={[]}
			itemData={itemData}
			value={itemData.embedded.name}
		/>
	);
}

describe('DesignLibraryAssetsFDSPropsTransformer', () => {
	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('builds the creation menu from the contributed creation items', () => {
		const {creationMenu} = DesignLibraryAssetsFDSPropsTransformer({
			...BASE_PROPS,
			additionalProps: {
				resourceTypes: [
					{
						...STYLE_BOOK_RESOURCE_TYPE,
						creationItems: [
							creationItem('add-style-book', 'new-style-book'),
						],
					},
				],
			},
		});

		expect(
			creationMenu?.primaryItems.map((item) =>
				item.items?.map((nestedItem) => nestedItem.label)
			)
		).toEqual([['new-style-book']]);
	});

	it('orders the creation menu by contributor', () => {
		const {creationMenu} = DesignLibraryAssetsFDSPropsTransformer({
			...BASE_PROPS,
			additionalProps: {
				resourceTypes: [
					{
						...STYLE_BOOK_RESOURCE_TYPE,
						creationItems: [
							creationItem('add-style-book', 'new-style-book'),
						],
					},
					{
						...FRAGMENT_RESOURCE_TYPE,
						creationItems: [
							creationItem(
								'add-basic-fragment',
								'new-basic-fragment'
							),
							creationItem(
								'add-fragment-set',
								'new-fragment-set'
							),
						],
					},
				],
			},
		});

		expect(
			creationMenu?.primaryItems.map((item) =>
				item.items?.map((nestedItem) => nestedItem.label)
			)
		).toEqual([
			['new-style-book'],
			['new-basic-fragment', 'new-fragment-set'],
		]);
	});

	it('groups the creation items in sections and in a submenu per type', () => {
		const {creationMenu} = DesignLibraryAssetsFDSPropsTransformer({
			...BASE_PROPS,
			additionalProps: {
				resourceTypes: [
					{
						...STYLE_BOOK_RESOURCE_TYPE,
						creationItems: [
							creationItem('add-style-book', 'new-style-book'),
						],
						creationItemsCategoryKey: 'style-book',
						creationItemsSubmenuLabel: 'Style Books',
					},
					{
						...MASTER_PAGE_RESOURCE_TYPE,
						creationItems: [
							creationItem('add-master-page', 'new-master-page'),
						],
						creationItemsCategoryKey: 'pages',
						creationItemsSubmenuLabel: 'Master Pages',
					},
					{
						...FRAGMENT_RESOURCE_TYPE,
						creationItems: [
							creationItem(
								'add-basic-fragment',
								'new-basic-fragment'
							),
							creationItem(
								'add-fragment-set',
								'new-fragment-set'
							),
						],
						creationItemsCategoryKey: 'fragment',
						creationItemsSubmenuLabel: 'Fragments',
					},
					{
						...DISPLAY_PAGE_TEMPLATE_RESOURCE_TYPE,
						creationItems: [
							creationItem(
								'add-display-page-template',
								'new-display-page-template'
							),
						],
						creationItemsCategoryKey: 'pages',
						creationItemsSubmenuLabel: 'Display Page Templates',
					},
				],
			},
		});

		expect(
			creationMenu?.primaryItems.map((section) => ({
				items: section.items?.map((item) => ({
					items: item.items?.map((nestedItem) => nestedItem.label),
					label: item.label,
					type: item.type,
				})),
				label: section.label,
				separator: section.separator,
				type: section.type,
			}))
		).toEqual([
			{
				items: [
					{
						items: undefined,
						label: 'new-style-book',
						type: undefined,
					},
				],
				label: '',
				separator: true,
				type: 'group',
			},
			{
				items: [
					{
						items: undefined,
						label: 'new-master-page',
						type: undefined,
					},
					{
						items: undefined,
						label: 'new-display-page-template',
						type: undefined,
					},
				],
				label: '',
				separator: true,
				type: 'group',
			},
			{
				items: [
					{
						items: ['new-basic-fragment', 'new-fragment-set'],
						label: 'Fragments',
						type: 'contextual',
					},
				],
				label: '',
				separator: true,
				type: 'group',
			},
		]);
	});

	it('omits the creation menu when no type contributes creation items', () => {
		expect(
			DesignLibraryAssetsFDSPropsTransformer({
				...BASE_PROPS,
				additionalProps: {
					resourceTypes: [STYLE_BOOK_RESOURCE_TYPE],
				},
			}).creationMenu
		).toBeUndefined();
	});

	it('omits the creation menu when there are no resource types', () => {
		expect(
			DesignLibraryAssetsFDSPropsTransformer(BASE_PROPS).creationMenu
		).toBeUndefined();
	});

	it('exposes the table view', () => {
		expect(
			DesignLibraryAssetsFDSPropsTransformer(BASE_PROPS).views?.map(
				(view) => view.name
			)
		).toEqual(['table']);
	});

	it('shows the default icon in the title of a design asset marked as default', () => {
		renderTitleCell({
			...DELETABLE_ITEM,
			embedded: {...DELETABLE_ITEM.embedded, markedAsDefault: true},
		});

		expect(screen.getByText('default')).toBeInTheDocument();
	});

	it('does not show the default icon in the title of the other design assets', () => {
		renderTitleCell(DELETABLE_ITEM);

		expect(screen.getByText('Style Book')).toBeInTheDocument();
		expect(screen.queryByText('default')).not.toBeInTheDocument();
	});

	it('shows the Draft label in the title of a draft design asset', () => {
		renderTitleCell({
			...DELETABLE_ITEM,
			embedded: {...DELETABLE_ITEM.embedded, status: 'Draft'},
		});

		expect(screen.getByText('draft')).toBeInTheDocument();
	});

	it.each([['Approved'], [undefined]])(
		'does not show the Draft label in the title when the status is %s',
		(status) => {
			renderTitleCell({
				...DELETABLE_ITEM,
				embedded: {...DELETABLE_ITEM.embedded, status},
			});

			expect(screen.getByText('Style Book')).toBeInTheDocument();
			expect(screen.queryByText('draft')).not.toBeInTheDocument();
		}
	);

	it('shows the default icon and the Draft label in the title of a default design asset with unpublished changes', () => {
		renderTitleCell({
			...DELETABLE_ITEM,
			embedded: {
				...DELETABLE_ITEM.embedded,
				markedAsDefault: true,
				status: 'Draft',
			},
		});

		expect(screen.getByText('default')).toBeInTheDocument();
		expect(screen.getByText('draft')).toBeInTheDocument();
	});

	it('enables the delete bulk action when every selected asset can be deleted', () => {
		expect(
			getBulkAction('delete').isDisabled({
				allItemsSelectedActive: false,
				selectedItems: [DELETABLE_ITEM, DELETABLE_ITEM],
			})
		).toBe(false);
	});

	it('disables the delete bulk action when a selected asset cannot be deleted', () => {
		expect(
			getBulkAction('delete').isDisabled({
				allItemsSelectedActive: false,
				selectedItems: [DELETABLE_ITEM, READ_ONLY_ITEM],
			})
		).toBe(true);
	});

	it('disables the delete bulk action when nothing is selected', () => {
		expect(
			getBulkAction('delete').isDisabled({
				allItemsSelectedActive: false,
				selectedItems: [],
			})
		).toBe(true);
	});

	it('disables the delete bulk action when the cross page selection is active', () => {
		expect(
			getBulkAction('delete').isDisabled({
				allItemsSelectedActive: true,
				selectedItems: [DELETABLE_ITEM],
			})
		).toBe(true);
	});

	it('leaves the other bulk actions untouched', () => {
		expect(getBulkAction('export').isDisabled).toBeUndefined();
	});

	it('confirms the deletion of the selected design assets', () => {
		DesignLibraryAssetsFDSPropsTransformer(
			BASE_PROPS
		).onBulkActionItemClick({
			action: {data: {id: 'delete'}},
			loadData: jest.fn(),
			selectedData: {items: [DELETABLE_ITEM, DELETABLE_ITEM]},
		});

		expect(mockOpenModal).toHaveBeenCalledTimes(1);
	});

	it('ignores bulk actions other than delete', () => {
		DesignLibraryAssetsFDSPropsTransformer(
			BASE_PROPS
		).onBulkActionItemClick({
			action: {data: {id: 'export'}},
			loadData: jest.fn(),
			selectedData: {items: [DELETABLE_ITEM]},
		});

		expect(mockOpenModal).not.toHaveBeenCalled();
	});

	it('opens the module modal of a row action that declares a module', () => {
		const loadData = jest.fn();
		const {onActionDropdownItemClick} =
			DesignLibraryAssetsFDSPropsTransformer(BASE_PROPS);
		const preventDefault = jest.fn();

		onActionDropdownItemClick({
			action: {data: {id: 'edit'}},
			event: {preventDefault},
			itemData: DELETABLE_ITEM,
			loadData,
		});

		expect(mockOpenModuleModal).not.toHaveBeenCalled();
		expect(preventDefault).not.toHaveBeenCalled();

		onActionDropdownItemClick({
			action: {
				data: {
					id: 'rename',
					module: '{RenameFoo} from foo-web',
					moduleProps: {title: 'rename-foo'},
				},
			},
			event: {preventDefault},
			itemData: DELETABLE_ITEM,
			loadData,
		});

		expect(preventDefault).toHaveBeenCalledTimes(1);
		expect(mockOpenModuleModal).toHaveBeenCalledWith({
			module: '{RenameFoo} from foo-web',
			moduleProps: {
				itemData: DELETABLE_ITEM,
				loadData,
				title: 'rename-foo',
			},
		});
	});

	it('confirms the deletion of the design asset of a row', () => {
		DesignLibraryAssetsFDSPropsTransformer(
			BASE_PROPS
		).onActionDropdownItemClick({
			action: getItemAction('delete'),
			event: {preventDefault: jest.fn()},
			itemData: DELETABLE_ITEM,
			loadData: jest.fn(),
		});

		expect(mockOpenModal).toHaveBeenCalledTimes(1);
		expect(mockOpenModal.mock.calls[0][0].title).toBe(
			'delete-design-asset-confirmation-title'
		);
		expect(fetch).not.toHaveBeenCalled();
	});

	it('offers to cancel the deletion of the design asset of a row', () => {
		DesignLibraryAssetsFDSPropsTransformer(
			BASE_PROPS
		).onActionDropdownItemClick({
			action: getItemAction('delete'),
			event: {preventDefault: jest.fn()},
			itemData: DELETABLE_ITEM,
			loadData: jest.fn(),
		});

		const [cancelButton] = mockOpenModal.mock.calls[0][0].buttons;

		expect(cancelButton.type).toBe('cancel');
		expect(fetch).not.toHaveBeenCalled();
		expect(mockOpenToast).not.toHaveBeenCalled();
	});

	it('deletes the design asset of a row and reloads the list when the user confirms', async () => {
		fetch.mockResponse('{}');

		const loadData = jest.fn();

		DesignLibraryAssetsFDSPropsTransformer(
			BASE_PROPS
		).onActionDropdownItemClick({
			action: getItemAction('delete'),
			event: {preventDefault: jest.fn()},
			itemData: DELETABLE_ITEM,
			loadData,
		});

		const [, deleteButton] = mockOpenModal.mock.calls[0][0].buttons;

		await deleteButton.onClick({processClose: jest.fn()});

		expect(fetch).toHaveBeenCalledWith(
			DELETABLE_ITEM.actions.delete.href,
			expect.objectContaining({method: 'DELETE'})
		);
		expect(mockOpenToast).toHaveBeenCalledWith({
			message: 'x-was-successfully-deleted',
			type: 'success',
		});
		expect(loadData).toHaveBeenCalledTimes(1);
	});

	it.each([
		[409, 'It is in use.'],
		[404, 'an-unexpected-error-occurred'],
	])(
		'shows the error message of the resource type for the status %s when the deletion of a row fails',
		async (status, message) => {
			fetch.mockResponse('{}', {status});

			const loadData = jest.fn();

			DesignLibraryAssetsFDSPropsTransformer({
				...BASE_PROPS,
				additionalProps: {
					resourceTypes: [
						{
							...STYLE_BOOK_RESOURCE_TYPE,
							deleteErrorMessages: {409: 'It is in use.'},
						},
					],
				},
			}).onActionDropdownItemClick({
				action: getItemAction('delete'),
				event: {preventDefault: jest.fn()},
				itemData: DELETABLE_ITEM,
				loadData,
			});

			const [, deleteButton] = mockOpenModal.mock.calls[0][0].buttons;

			await deleteButton.onClick({processClose: jest.fn()});

			expect(mockOpenToast).toHaveBeenCalledWith({
				message,
				type: 'danger',
			});
			expect(loadData).not.toHaveBeenCalled();
		}
	);

	it('shows the error message of the resource type when the deletion of the selected design assets fails', async () => {
		fetch.mockResponse('{}', {status: 409});

		DesignLibraryAssetsFDSPropsTransformer({
			...BASE_PROPS,
			additionalProps: {
				resourceTypes: [
					{
						...STYLE_BOOK_RESOURCE_TYPE,
						deleteErrorMessages: {409: 'It is in use.'},
					},
				],
			},
		}).onBulkActionItemClick({
			action: {data: {id: 'delete'}},
			loadData: jest.fn(),
			selectedData: {items: [DELETABLE_ITEM, DELETABLE_ITEM]},
		});

		const [, deleteButton] = mockOpenModal.mock.calls[0][0].buttons;

		await deleteButton.onClick({processClose: jest.fn()});

		expect(mockOpenToast).toHaveBeenCalledWith({
			message: 'It is in use.',
			type: 'danger',
		});
	});
});
