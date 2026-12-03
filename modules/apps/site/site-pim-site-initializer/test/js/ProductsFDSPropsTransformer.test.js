/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import GeneratePIMProductVariantsModal from '../../src/main/resources/META-INF/resources/js/GeneratePIMProductVariantsModal';
import propsTransformer from '../../src/main/resources/META-INF/resources/js/ProductsFDSPropsTransformer';

const mockDeleteAssetEntriesBulkAction = jest.fn();
const mockDeleteItemAction = jest.fn();
const mockExecuteBulkDeleteAction = jest.fn();
const mockOpenAssetUsageListModal = jest.fn();
const mockRender = jest.fn();

jest.mock('@liferay/frontend-js-react-web', () => ({
	render: (...args) => mockRender(...args),
}));

jest.mock(
	'../../src/main/resources/META-INF/resources/js/GeneratePIMProductVariantsModal',
	() => ({
		__esModule: true,
		default: () => null,
	})
);

jest.mock('@liferay/site-cms-site-initializer', () => ({
	ACTIONS: {},
	AuthorRenderer: () => null,
	OBJECT_ENTRY_FOLDER_CLASS_NAME:
		'com.liferay.object.model.ObjectEntryFolder',
	SpaceRendererWithCache: () => null,
	StatusLabel: () => null,
	addOnClickToCreationMenuItems: (primaryItems) => primaryItems,
	additionalAPIURLParametersTransformer: () => undefined,
	deleteAssetEntriesBulkAction: (...args) =>
		mockDeleteAssetEntriesBulkAction(...args),
	deleteItemAction: (...args) => mockDeleteItemAction(...args),
	executeBulkDeleteAction: (...args) => mockExecuteBulkDeleteAction(...args),
	getFormattedLabel: (label) => `<strong>${label}</strong>`,
	getScopeExternalReferenceCode: () => '',
	openAssetUsageListModal: (...args) => mockOpenAssetUsageListModal(...args),
	styleDeleteAction: (action) =>
		action?.data?.id === 'delete'
			? {...action, className: 'text-danger'}
			: action,
	transformFDSBulkActions: (bulkActions) =>
		bulkActions.map((bulkAction) => ({...bulkAction, transformed: true})),
}));

jest.mock('frontend-js-web', () => ({
	sub: (template, value) => `${template}:${value}`,
}));

describe('ProductsFDSPropsTransformer', () => {
	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('forces hideManagementBarInEmptyState to true and preserves the other props', () => {
		const result = propsTransformer({
			apiURL: '/o/search/v1.0/search',
			hideManagementBarInEmptyState: false,
			id: 'products',
		});

		expect(result.apiURL).toBe('/o/search/v1.0/search');
		expect(result.hideManagementBarInEmptyState).toBe(true);
		expect(result.id).toBe('products');
	});

	it('marks the delete action as text-danger and leaves the other actions unchanged', () => {
		const result = propsTransformer({
			itemsActions: [
				{data: {id: 'edit'}, icon: 'pencil'},
				{data: {id: 'delete'}, icon: 'trash'},
			],
		});

		expect(result.itemsActions[0].className).toBeUndefined();
		expect(result.itemsActions[1].className).toBe('text-danger');
	});

	it('hides the product edit and generate variants actions on folder rows', () => {
		const result = propsTransformer({
			itemsActions: [
				{data: {id: 'edit'}, icon: 'pencil'},
				{data: {id: 'generateVariants'}, icon: 'plus'},
			],
		});

		result.itemsActions.forEach((itemsAction) => {
			expect(
				itemsAction.isVisible({
					entryClassName:
						'com.liferay.object.model.ObjectEntryFolder',
				})
			).toBe(false);
			expect(
				itemsAction.isVisible({
					entryClassName: 'com.liferay.object.model.ObjectEntry',
				})
			).toBe(true);
		});
	});

	it('hides the generate variants action while several products are selected', () => {
		const result = propsTransformer({
			itemsActions: [{data: {id: 'generateVariants'}, icon: 'plus'}],
		});

		const item = {entryClassName: 'com.liferay.object.model.ObjectEntry'};

		result.onSelectedItemsChange([{}, {}]);

		expect(result.itemsActions[0].isVisible(item)).toBe(false);

		result.onSelectedItemsChange([{}]);

		expect(result.itemsActions[0].isVisible(item)).toBe(true);
	});

	it('scopes the bulk delete to the folder when the folder page passes its filter', () => {
		const result = propsTransformer({
			additionalProps: {
				additionalAPIURLParameters: 'filter=folderId eq 42',
			},
			apiURL: '/o/search/v1.0/search',
			id: 'products',
		});

		expect(result.additionalAPIURLParameters).toBe('filter=folderId eq 42');
		expect(result.additionalProps).toEqual({});

		const selectedData = {items: [{embedded: {id: 1}}], selectAll: true};

		result.onBulkActionItemClick({
			action: {data: {id: 'delete'}},
			selectedData,
		});

		expect(mockDeleteAssetEntriesBulkAction).toHaveBeenCalledWith({
			apiURL: '/o/search/v1.0/search?filter=folderId eq 42',
			dataSetId: 'products',
			selectedData,
		});
	});

	it('gates the bulk actions behind the shared permission transform', () => {
		const result = propsTransformer({
			bulkActions: [{data: {id: 'delete'}, icon: 'trash'}],
		});

		expect(result.bulkActions).toEqual([
			{data: {id: 'delete'}, icon: 'trash', transformed: true},
		]);
	});

	it('deletes the selected products when the delete bulk action is clicked', () => {
		const result = propsTransformer({
			apiURL: '/o/search/v1.0/search',
			id: 'products',
		});

		const selectedData = {items: [{embedded: {id: 1}}], selectAll: false};

		result.onBulkActionItemClick({
			action: {data: {id: 'delete'}},
			selectedData,
		});

		expect(mockDeleteAssetEntriesBulkAction).toHaveBeenCalledWith({
			apiURL: '/o/search/v1.0/search',
			dataSetId: 'products',
			selectedData,
		});
		expect(mockOpenAssetUsageListModal).not.toHaveBeenCalled();
	});

	it('checks the usages of the selected products before deleting them when the broken links checker is enabled', () => {
		const result = propsTransformer({
			additionalProps: {brokenLinksCheckerEnabled: true},
			apiURL: '/o/search/v1.0/search',
			id: 'products',
		});

		const selectedData = {items: [{embedded: {id: 1}}], selectAll: false};

		result.onBulkActionItemClick({
			action: {data: {id: 'delete'}},
			selectedData,
		});

		expect(mockDeleteAssetEntriesBulkAction).not.toHaveBeenCalled();
		expect(mockOpenAssetUsageListModal).toHaveBeenCalledWith(
			expect.objectContaining({
				apiURL: '/o/search/v1.0/search',
				itemsData: selectedData.items,
				selectAll: false,
			})
		);

		const {onDelete, onSkip} = mockOpenAssetUsageListModal.mock.calls[0][0];

		onDelete();

		expect(mockExecuteBulkDeleteAction).toHaveBeenCalledWith(
			'/o/search/v1.0/search',
			'products',
			selectedData
		);

		onSkip();

		expect(mockDeleteAssetEntriesBulkAction).toHaveBeenCalledWith({
			apiURL: '/o/search/v1.0/search',
			dataSetId: 'products',
			selectedData,
		});
	});

	it('deletes the product through the CMS delete action when the delete item action is clicked', async () => {
		const event = {preventDefault: jest.fn()};
		const itemData = {
			actions: {delete: {href: '/delete', method: 'delete'}},
			embedded: {id: 1, title: 'Shirt'},
		};
		const loadData = jest.fn();

		await propsTransformer({}).onActionDropdownItemClick({
			action: {data: {id: 'delete'}},
			event,
			itemData,
			loadData,
		});

		expect(event.preventDefault).toHaveBeenCalled();
		expect(mockDeleteItemAction).toHaveBeenCalledWith(
			'delete-asset-confirmation-body:<strong>Shirt</strong>',
			itemData,
			loadData
		);
		expect(mockOpenAssetUsageListModal).not.toHaveBeenCalled();
	});

	it('opens the generate variants modal when the generate variants item action is clicked', async () => {
		const event = {preventDefault: jest.fn()};
		const itemData = {
			embedded: {
				externalReferenceCode: 'erc-1',
				id: 1,
				scopeKey: '123',
				title: 'Shirt',
			},
			entryClassName: 'com.liferay.object.model.ObjectDefinition#P',
		};

		await propsTransformer({id: 'products'}).onActionDropdownItemClick({
			action: {data: {id: 'generateVariants'}},
			event,
			itemData,
			loadData: jest.fn(),
		});

		expect(event.preventDefault).toHaveBeenCalled();
		expect(mockRender).toHaveBeenCalledWith(
			GeneratePIMProductVariantsModal,
			{
				className: 'com.liferay.object.model.ObjectDefinition#P',
				dataSetId: 'products',
				externalReferenceCode: 'erc-1',
				itemData,
				scopeKey: '123',
				title: 'Shirt',
			},
			expect.any(HTMLDivElement)
		);
		expect(mockDeleteItemAction).not.toHaveBeenCalled();
	});

	it('asks to confirm the deletion of a folder with the folder message', async () => {
		const itemData = {
			embedded: {id: 7, title: 'Shoes'},
			entryClassName: 'com.liferay.object.model.ObjectEntryFolder',
		};
		const loadData = jest.fn();

		await propsTransformer({}).onActionDropdownItemClick({
			action: {data: {id: 'delete'}},
			event: {preventDefault: jest.fn()},
			itemData,
			loadData,
		});

		expect(mockDeleteItemAction).toHaveBeenCalledWith(
			'delete-folder-confirmation-body:<strong>Shoes</strong>',
			itemData,
			loadData
		);
	});

	it('checks the usages of the product before deleting it when the broken links checker is enabled', async () => {
		const event = {preventDefault: jest.fn()};
		const itemData = {
			actions: {delete: {href: '/delete', method: 'delete'}},
			embedded: {id: 1, title: 'Shirt'},
		};
		const loadData = jest.fn();

		await propsTransformer({
			additionalProps: {brokenLinksCheckerEnabled: true},
		}).onActionDropdownItemClick({
			action: {data: {id: 'delete'}},
			event,
			itemData,
			loadData,
		});

		expect(event.preventDefault).toHaveBeenCalled();
		expect(mockDeleteItemAction).not.toHaveBeenCalled();
		expect(mockOpenAssetUsageListModal).toHaveBeenCalledWith(
			expect.objectContaining({itemsData: [itemData], selectAll: false})
		);

		const {onDelete} = mockOpenAssetUsageListModal.mock.calls[0][0];

		await onDelete();

		expect(mockDeleteItemAction).toHaveBeenCalledWith(
			'delete-asset-confirmation-body:<strong>Shirt</strong>',
			itemData,
			loadData
		);
	});

	it('ignores bulk actions other than delete', () => {
		const result = propsTransformer({
			apiURL: '/o/search/v1.0/search',
			id: 'products',
		});

		result.onBulkActionItemClick({
			action: {data: {id: 'expire'}},
			selectedData: {items: [], selectAll: false},
		});

		expect(mockDeleteAssetEntriesBulkAction).not.toHaveBeenCalled();
	});
});
