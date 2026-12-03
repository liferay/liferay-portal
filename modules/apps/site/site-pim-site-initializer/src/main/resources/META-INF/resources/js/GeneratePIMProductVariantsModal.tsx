/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayAlert from '@clayui/alert';
import ClayButton from '@clayui/button';
import ClayModal, {useModal} from '@clayui/modal';
import {FrontendDataSet, IView} from '@liferay/frontend-data-set-web';
import {triggerAssetBulkAction} from '@liferay/site-cms-site-initializer';
import {escapeHTML, sub} from 'frontend-js-web';
import React, {useEffect, useState} from 'react';

import ProductVariantOptionValuesRenderer from './cell_renderers/ProductVariantOptionValuesRenderer';
import {
	ProductVariantOption,
	getProductVariantOptionsAPIURL,
	getProductVariantOptionsCount,
} from './services/ProductVariantOptionService';

const VALUES_TABLE_CELL_RENDERER = 'valuesTableCellRenderer';

function getCombinationsCount(productVariantOptions: ProductVariantOption[]) {
	return productVariantOptions.reduce(
		(count, productVariantOption) =>
			count * productVariantOption.productVariantOptionValues.length,
		1
	);
}

function getLabel(productVariantOption: ProductVariantOption) {
	return `${productVariantOption.label} (${productVariantOption.productVariantOptionValues.length})`;
}

function getProductVariantsCount(
	productVariantOptions: ProductVariantOption[]
) {
	const combinationsCount = getCombinationsCount(productVariantOptions);

	if (
		combinationsCount &&
		productVariantOptions.every(
			(productVariantOption) => productVariantOption.value
		)
	) {
		return combinationsCount - 1;
	}

	return combinationsCount;
}

function getViews(): IView[] {
	return [
		{
			contentRenderer: 'table',
			label: Liferay.Language.get('table'),
			name: 'table',
			schema: {
				fields: [
					{
						fieldName: 'label',
						label: Liferay.Language.get('fields'),
					},
					{
						contentRenderer: VALUES_TABLE_CELL_RENDERER,
						fieldName: 'productVariantOptionValues',
						label: Liferay.Language.get('values'),
					},
				],
			},
			thumbnail: 'table',
		},
	];
}

export default function GeneratePIMProductVariantsModal({
	className,
	dataSetId,
	externalReferenceCode,
	itemData,
	scopeKey,
	title,
}: {
	className: string;
	dataSetId?: string;
	externalReferenceCode: string;
	itemData: any;
	scopeKey: string;
	title: string;
}) {
	const [apiURL, setAPIURL] = useState('');
	const {observer, onOpenChange, open} = useModal();
	const [productVariantOptionsCount, setProductVariantOptionsCount] =
		useState(0);
	const [selectedItems, setSelectedItems] = useState<ProductVariantOption[]>(
		[]
	);

	useEffect(() => {
		const productVariantOptionsAPIURL = getProductVariantOptionsAPIURL({
			className,
			externalReferenceCode,
			scopeKey,
		});

		getProductVariantOptionsCount(productVariantOptionsAPIURL)
			.catch(() => 0)
			.then((count) => {
				setAPIURL(
					`${window.location.origin}${Liferay.ThemeDisplay.getPathContext()}${productVariantOptionsAPIURL}`
				);
				setProductVariantOptionsCount(count);

				onOpenChange(true);
			});
	}, [className, externalReferenceCode, onOpenChange, scopeKey]);

	if (!open) {
		return null;
	}

	const productVariantsCount = getProductVariantsCount(selectedItems);

	const generate = () => {
		triggerAssetBulkAction({
			additionalData: {targetName: title},
			dataSetId,
			keyValues: {
				objectFieldNames: selectedItems.map(
					(productVariantOption) => productVariantOption.name
				),
			},
			selectedData: {items: [itemData], selectAll: false},
			type: 'GeneratePIMProductVariantsBulkSelectionAction',
		});

		onOpenChange(false);
	};

	return (
		<ClayModal observer={observer} size="lg">
			<ClayModal.Header
				closeButtonAriaLabel={Liferay.Language.get('close')}
			>
				{Liferay.Language.get('generate-variants')}
			</ClayModal.Header>

			<ClayModal.Body>
				{productVariantOptionsCount ? (
					<>
						<p
							dangerouslySetInnerHTML={{
								__html: sub(
									Liferay.Language.get(
										'select-the-options-to-combine'
									),
									`<strong>${escapeHTML(title)}</strong>`
								),
							}}
						/>

						<h3 className="h4 mb-0 mt-4">
							{Liferay.Language.get('options')}
						</h3>

						<FrontendDataSet
							apiURL={apiURL}
							customRenderers={{
								tableCell: [
									{
										component:
											ProductVariantOptionValuesRenderer,
										name: VALUES_TABLE_CELL_RENDERER,
										type: 'internal',
									},
								],
							}}
							id="generatePIMProductVariants"
							onSelectedItemsChange={setSelectedItems}
							selectedItems={selectedItems}
							selectedItemsKey="name"
							selectionType="multiple"
							style="fluid"
							views={getViews()}
						/>

						<p className="mb-0 mt-3">
							{selectedItems.length
								? sub(
										Liferay.Language.get(
											'x-equals-x-combinations-x-new-variants'
										),
										selectedItems.map(getLabel).join(' × '),
										getCombinationsCount(selectedItems),
										productVariantsCount
									)
								: Liferay.Language.get(
										'select-at-least-one-option'
									)}
						</p>
					</>
				) : (
					<ClayAlert
						className="mb-0"
						displayType="warning"
						title={Liferay.Language.get('warning')}
					>
						{Liferay.Language.get('there-are-no-options-available')}
					</ClayAlert>
				)}
			</ClayModal.Body>

			<ClayModal.Footer
				last={
					<ClayButton.Group spaced>
						<ClayButton
							displayType="secondary"
							onClick={() => onOpenChange(false)}
						>
							{Liferay.Language.get('cancel')}
						</ClayButton>

						<ClayButton
							disabled={
								!selectedItems.length || !productVariantsCount
							}
							onClick={generate}
						>
							{selectedItems.length
								? sub(
										Liferay.Language.get(
											'generate-x-variants'
										),
										productVariantsCount
									)
								: Liferay.Language.get('generate-variants')}
						</ClayButton>
					</ClayButton.Group>
				}
			/>
		</ClayModal>
	);
}
