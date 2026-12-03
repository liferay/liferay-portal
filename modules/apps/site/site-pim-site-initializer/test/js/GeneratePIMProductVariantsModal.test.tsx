/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import GeneratePIMProductVariantsModal from '../../src/main/resources/META-INF/resources/js/GeneratePIMProductVariantsModal';

const mockFetch = fetch as jest.MockedFunction<typeof fetch>;

const mockFrontendDataSet = jest.fn();
const mockTriggerAssetBulkAction = jest.fn();

const PRODUCT_VARIANT_OPTIONS = [
	{
		label: 'Color',
		name: 'color',
		productVariantOptionValues: [
			{key: 'black', label: 'Black'},
			{key: 'blue', label: 'Blue'},
			{key: 'red', label: 'Red'},
		],
		value: 'blue',
	},
	{
		label: 'Fit',
		name: 'fit',
		productVariantOptionValues: [{key: 'regular', label: 'Regular'}],
		value: 'regular',
	},
	{
		label: 'Size',
		name: 'size',
		productVariantOptionValues: [
			{key: 's', label: 'S'},
			{key: 'm', label: 'M'},
		],
	},
];

jest.mock('@liferay/frontend-data-set-web', () => ({
	FrontendDataSet: (props: any) => {
		mockFrontendDataSet(props);

		const {onSelectedItemsChange, selectedItems} = props;

		return PRODUCT_VARIANT_OPTIONS.map((productVariantOption) => (
			<label key={productVariantOption.name}>
				<input
					checked={selectedItems.includes(productVariantOption)}
					onChange={() =>
						onSelectedItemsChange([
							...selectedItems,
							productVariantOption,
						])
					}
					type="checkbox"
				/>

				{productVariantOption.label}
			</label>
		));
	},
}));

jest.mock('@liferay/site-cms-site-initializer', () => ({
	triggerAssetBulkAction: (...args: any[]) =>
		mockTriggerAssetBulkAction(...args),
}));

jest.mock('frontend-js-web', () => ({
	...jest.requireActual('frontend-js-web'),
	sub: (template: string, ...args: any[]) => `${template}:${args.join('|')}`,
}));

const ITEM_DATA = {
	embedded: {externalReferenceCode: 'erc-source', id: 1, title: 'Shorts'},
	entryClassName: 'com.liferay.object.model.ObjectDefinition#P',
	title: 'Shorts',
};

const PROPS = {
	className: 'com.liferay.object.model.ObjectDefinition#P',
	dataSetId: 'products',
	externalReferenceCode: 'erc-source',
	itemData: ITEM_DATA,
	scopeKey: '123',
	title: 'Shorts',
};

function mockProductVariantOptionsCount(totalCount: number) {
	mockFetch.mockResolvedValueOnce({
		json: () => Promise.resolve({totalCount}),
		ok: true,
	} as Response);
}

describe('GeneratePIMProductVariantsModal', () => {
	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('lists the options of the product with nothing selected', async () => {
		mockProductVariantOptionsCount(3);

		render(<GeneratePIMProductVariantsModal {...PROPS} />);

		expect(
			await screen.findByText('select-at-least-one-option')
		).toBeInTheDocument();
		expect(
			screen.getByRole('button', {name: 'generate-variants'})
		).toBeDisabled();

		expect(mockFetch.mock.calls[0][0]).toBe(
			'/o/headless-pim/v1.0/scopes/123/product-variant-options?className=com.liferay.object.model.ObjectDefinition%23P&externalReferenceCode=erc-source&pageSize=1'
		);

		const {apiURL, selectionType} = mockFrontendDataSet.mock.calls[0][0];

		expect(apiURL).toContain(
			'/o/headless-pim/v1.0/scopes/123/product-variant-options?className=com.liferay.object.model.ObjectDefinition%23P&externalReferenceCode=erc-source'
		);
		expect(selectionType).toBe('multiple');
	});

	it('does not count the combination of the product itself', async () => {
		mockProductVariantOptionsCount(3);

		render(<GeneratePIMProductVariantsModal {...PROPS} />);

		await userEvent.click(await screen.findByLabelText('Color'));
		await userEvent.click(screen.getByLabelText('Fit'));

		expect(
			screen.getByText(
				'x-equals-x-combinations-x-new-variants:Color (3) × Fit (1)|3|2'
			)
		).toBeInTheDocument();
		expect(
			screen.getByRole('button', {name: 'generate-x-variants:2'})
		).toBeEnabled();
	});

	it('counts every combination when the product has no value for a selected option', async () => {
		mockProductVariantOptionsCount(3);

		render(<GeneratePIMProductVariantsModal {...PROPS} />);

		await userEvent.click(await screen.findByLabelText('Color'));
		await userEvent.click(screen.getByLabelText('Size'));

		expect(
			screen.getByText(
				'x-equals-x-combinations-x-new-variants:Color (3) × Size (2)|6|6'
			)
		).toBeInTheDocument();
	});

	it('disables the generation when there is no new variant', async () => {
		mockProductVariantOptionsCount(3);

		render(<GeneratePIMProductVariantsModal {...PROPS} />);

		await userEvent.click(await screen.findByLabelText('Fit'));

		expect(
			screen.getByRole('button', {name: 'generate-x-variants:0'})
		).toBeDisabled();
	});

	it('generates the variants of the selected options through a bulk action', async () => {
		mockProductVariantOptionsCount(3);

		render(<GeneratePIMProductVariantsModal {...PROPS} />);

		await userEvent.click(await screen.findByLabelText('Color'));
		await userEvent.click(screen.getByLabelText('Size'));
		await userEvent.click(
			screen.getByRole('button', {name: 'generate-x-variants:6'})
		);

		expect(mockTriggerAssetBulkAction).toHaveBeenCalledWith({
			additionalData: {targetName: 'Shorts'},
			dataSetId: 'products',
			keyValues: {objectFieldNames: ['color', 'size']},
			selectedData: {items: [ITEM_DATA], selectAll: false},
			type: 'GeneratePIMProductVariantsBulkSelectionAction',
		});
	});

	it('shows an empty state when the structure of the product has no options', async () => {
		mockProductVariantOptionsCount(0);

		render(<GeneratePIMProductVariantsModal {...PROPS} />);

		expect(
			await screen.findByText('there-are-no-options-available')
		).toBeInTheDocument();
		expect(
			screen.getByRole('button', {name: 'generate-variants'})
		).toBeDisabled();
		expect(mockFrontendDataSet).not.toHaveBeenCalled();
	});
});
