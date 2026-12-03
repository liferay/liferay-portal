/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {loginTest} from '../../../fixtures/loginTest';
import {clickAndExpectToBeVisible} from '../../../utils/clickAndExpectToBeVisible';
import {getRandomInt} from '../../../utils/getRandomInt';
import getRandomString from '../../../utils/getRandomString';
import {waitForAlert} from '../../../utils/waitForAlert';
import {cmsPagesTest} from '../../site-cms-site-initializer/main/fixtures/cmsPagesTest';
import {structureBuilderPagesTest} from '../../site-cms-site-initializer/structure-builder/fixtures/structureBuilderPagesTest';
import {pimPagesTest} from './fixtures/pimPagesTest';
import {ProductPage} from './pages/ProductPage';
import {ProductRelationshipsPage} from './pages/ProductRelationshipsPage';
import {ProductsPage} from './pages/ProductsPage';

const RELATIONSHIPS_TAB = 'Relationships';

const test = mergeTests(
	cmsPagesTest,
	loginTest(),
	pimPagesTest,
	structureBuilderPagesTest
);

async function createProduct(
	title: string,
	productPage: ProductPage,
	productsPage: ProductsPage,
	type?: string
) {
	await productsPage.goto();

	await productsPage.openNewProductEditor('Default', type);

	if (type) {
		await clickAndExpectToBeVisible({
			target: productPage.sku,
			trigger: productPage.getTab('Details'),
		});
	}

	const sku = getRandomString();

	await productPage.sku.fill(sku);
	await productPage.title.fill(title);

	await productPage.save();

	await expect(productsPage.getProduct(title)).toBeVisible();

	return sku;
}

async function openRelationships(
	title: string,
	productPage: ProductPage,
	productRelationshipsPage: ProductRelationshipsPage,
	productsPage: ProductsPage,
	filter: string = title
) {
	await productsPage.goto();

	await productsPage.openProductEditor(title, filter);

	await clickAndExpectToBeVisible({
		target: productRelationshipsPage.addRelationshipButton,
		trigger: productPage.getTab(RELATIONSHIPS_TAB),
	});
}

test(
	'Relate a product to another one',
	{tag: ['@LPD-105923', '@LPD-110088']},
	async ({productPage, productRelationshipsPage, productsPage}) => {
		const productTitle1 = getRandomString();
		const productTitle2 = getRandomString();

		try {
			await createProduct(productTitle1, productPage, productsPage);
			await createProduct(productTitle2, productPage, productsPage);

			await openRelationships(
				productTitle1,
				productPage,
				productRelationshipsPage,
				productsPage
			);

			await productRelationshipsPage.addRelationships([productTitle2]);

			await test.step('Both products list each other', async () => {
				await expect(productRelationshipsPage.rows).toHaveCount(2);
				await expect(
					productRelationshipsPage.getViewingLabel(productTitle1)
				).toBeVisible();

				await openRelationships(
					productTitle2,
					productPage,
					productRelationshipsPage,
					productsPage
				);

				await expect(productRelationshipsPage.rows).toHaveCount(2);
				await expect(
					productRelationshipsPage.getRelatedProduct(productTitle1)
				).toBeVisible();
			});

			await test.step('Set a product as primary', async () => {
				await productRelationshipsPage.clickItemAction(
					'Set as Primary',
					productTitle1
				);

				await expect(
					productRelationshipsPage.getPrimaryCell(productTitle1)
				).toHaveText('Yes');
			});
		}
		finally {
			await productsPage.goto();

			await productsPage.deleteProduct(productTitle1);
			await productsPage.deleteProduct(productTitle2);
		}
	}
);

test(
	'The relationship selector lists products but not product folders',
	{tag: ['@LPD-118010']},
	async ({
		productFolderPage,
		productPage,
		productRelationshipsPage,
		productsPage,
	}) => {
		const folderTitle = getRandomString();
		const productTitle1 = getRandomString();
		const productTitle2 = getRandomString();

		try {
			await productsPage.goto();

			await productFolderPage.createFolder(folderTitle, 'Default');

			await createProduct(productTitle1, productPage, productsPage);
			await createProduct(productTitle2, productPage, productsPage);

			await openRelationships(
				productTitle1,
				productPage,
				productRelationshipsPage,
				productsPage
			);

			await productRelationshipsPage.openSelector();

			await expect(
				productRelationshipsPage.getSelectorCheckbox(productTitle2)
			).toBeVisible();
			await expect(
				productRelationshipsPage.getSelectorCheckbox(folderTitle)
			).toBeHidden();
		}
		finally {
			await productsPage.goto();

			await productsPage.deleteProduct(productTitle1);
			await productsPage.deleteProduct(productTitle2);
			await productsPage.deleteProduct(folderTitle);
		}
	}
);

test(
	'Relate a product to two others',
	{tag: ['@LPD-105923']},
	async ({productPage, productRelationshipsPage, productsPage}) => {
		const productTitle1 = getRandomString();
		const productTitle2 = getRandomString();
		const productTitle3 = getRandomString();

		try {
			await createProduct(productTitle1, productPage, productsPage);
			await createProduct(productTitle2, productPage, productsPage);
			await createProduct(productTitle3, productPage, productsPage);

			await openRelationships(
				productTitle1,
				productPage,
				productRelationshipsPage,
				productsPage
			);

			await productRelationshipsPage.addRelationships([
				productTitle2,
				productTitle3,
			]);

			await test.step('Every product lists the other two', async () => {
				await expect(productRelationshipsPage.rows).toHaveCount(3);

				await openRelationships(
					productTitle2,
					productPage,
					productRelationshipsPage,
					productsPage
				);

				await expect(productRelationshipsPage.rows).toHaveCount(3);
				await expect(
					productRelationshipsPage.getRelatedProduct(productTitle1)
				).toBeVisible();
				await expect(
					productRelationshipsPage.getRelatedProduct(productTitle3)
				).toBeVisible();

				await openRelationships(
					productTitle3,
					productPage,
					productRelationshipsPage,
					productsPage
				);

				await expect(productRelationshipsPage.rows).toHaveCount(3);
				await expect(
					productRelationshipsPage.getRelatedProduct(productTitle1)
				).toBeVisible();
				await expect(
					productRelationshipsPage.getRelatedProduct(productTitle2)
				).toBeVisible();
			});
		}
		finally {
			await productsPage.goto();

			await productsPage.deleteProduct(productTitle1);
			await productsPage.deleteProduct(productTitle2);
			await productsPage.deleteProduct(productTitle3);
		}
	}
);

test(
	'Relate products of different product types',
	{tag: ['@LPD-109595']},
	async ({
		productPage,
		productRelationshipsPage,
		productStructuresPage,
		productsPage,
		structureBuilderPage,
	}) => {
		const productTitle1 = getRandomString();
		const productTitle2 = getRandomString();
		const structureLabel = `ProductType${getRandomInt()}`;

		try {
			await createProduct(productTitle1, productPage, productsPage);

			await productStructuresPage.goto();

			await structureBuilderPage.selectStructure();

			await structureBuilderPage.changeStructureSettings({
				label: structureLabel,
			});

			await structureBuilderPage.saveStructure({timeout: 20000});

			await structureBuilderPage.publishStructure();

			await createProduct(
				productTitle2,
				productPage,
				productsPage,
				structureLabel
			);

			await openRelationships(
				productTitle1,
				productPage,
				productRelationshipsPage,
				productsPage
			);

			await productRelationshipsPage.addRelationships([productTitle2]);

			await test.step('Both products list each other', async () => {
				await expect(productRelationshipsPage.rows).toHaveCount(2);

				await openRelationships(
					productTitle2,
					productPage,
					productRelationshipsPage,
					productsPage
				);

				await expect(productRelationshipsPage.rows).toHaveCount(2);
				await expect(
					productRelationshipsPage.getRelatedProduct(productTitle1)
				).toBeVisible();
			});
		}
		finally {
			await productsPage.goto();

			await productsPage.deleteProduct(productTitle1);
			await productsPage.deleteProduct(productTitle2);
		}
	}
);

test(
	'Generate the variants of a product from the products list',
	{tag: ['@LPD-115757']},
	async ({
		page,
		picklistBuilderPage,
		productPage,
		productRelationshipsPage,
		productStructuresPage,
		productsPage,
		structureBuilderPage,
	}) => {
		const productTitle = `Product${getRandomInt()}`;
		const structureLabel = `ProductType${getRandomInt()}`;

		try {
			await test.step('Create a product type with two lists', async () => {
				const fields = [
					{
						label: 'Color',
						options: ['Black', 'White'],
						picklist: getRandomString(),
					},
					{
						label: 'Size',
						options: ['S', 'M'],
						picklist: getRandomString(),
					},
				];

				for (const {options, picklist} of fields) {
					await picklistBuilderPage.goto();

					await picklistBuilderPage.nameInput.fill(picklist);

					for (const option of options) {
						await picklistBuilderPage.addOption(option);
					}

					await picklistBuilderPage.savePicklist();
				}

				await productStructuresPage.goto();

				await structureBuilderPage.selectStructure();

				await structureBuilderPage.changeStructureSettings({
					label: structureLabel,
				});

				for (const {label, picklist} of fields) {
					await structureBuilderPage.addField('Select from List');

					await structureBuilderPage.changeFieldSettings({
						label,
						picklist,
					});
				}

				await structureBuilderPage.saveStructure({timeout: 20000});

				await structureBuilderPage.publishStructure();
			});

			const sku = await createProduct(
				productTitle,
				productPage,
				productsPage,
				structureLabel
			);

			await test.step('Generate the variants of every combination', async () => {
				await productsPage.goto();

				await productsPage.openGenerateVariants({
					filter: productTitle,
					optionLabels: ['Color', 'Size'],
				});

				await expect(productsPage.generateVariantsDialog).toContainText(
					'Color (2) × Size (2) = 4 combinations: 4 new variants.'
				);

				await expect(productsPage.generateVariantsButton).toHaveText(
					'Generate 4 Variants'
				);

				await productsPage.generateVariantsButton.click();

				await waitForAlert(
					page,
					`Success:4 variants of ${productTitle} were generated.`
				);
			});

			await test.step('The variants are related to the product', async () => {
				await openRelationships(
					productTitle,
					productPage,
					productRelationshipsPage,
					productsPage,
					sku
				);

				await expect(productRelationshipsPage.rows).toHaveCount(5);
			});
		}
		finally {
			await productsPage.goto();

			await productsPage.deleteProducts(productTitle);
		}
	}
);

test(
	'Remove one relationship from a group of three products',
	{tag: ['@LPD-105923']},
	async ({productPage, productRelationshipsPage, productsPage}) => {
		const productTitle1 = getRandomString();
		const productTitle2 = getRandomString();
		const productTitle3 = getRandomString();

		try {
			await createProduct(productTitle1, productPage, productsPage);
			await createProduct(productTitle2, productPage, productsPage);
			await createProduct(productTitle3, productPage, productsPage);

			await openRelationships(
				productTitle1,
				productPage,
				productRelationshipsPage,
				productsPage
			);

			await productRelationshipsPage.addRelationships([
				productTitle2,
				productTitle3,
			]);

			await productRelationshipsPage.removeRelationship(productTitle3);

			await test.step('The removed product keeps no relationship', async () => {
				await expect(productRelationshipsPage.rows).toHaveCount(2);
				await expect(
					productRelationshipsPage.getRelatedProduct(productTitle2)
				).toBeVisible();

				await openRelationships(
					productTitle2,
					productPage,
					productRelationshipsPage,
					productsPage
				);

				await expect(productRelationshipsPage.rows).toHaveCount(2);
				await expect(
					productRelationshipsPage.getRelatedProduct(productTitle1)
				).toBeVisible();

				await openRelationships(
					productTitle3,
					productPage,
					productRelationshipsPage,
					productsPage
				);

				await expect(productRelationshipsPage.rows).toHaveCount(0);
			});
		}
		finally {
			await productsPage.goto();

			await productsPage.deleteProduct(productTitle1);
			await productsPage.deleteProduct(productTitle2);
			await productsPage.deleteProduct(productTitle3);
		}
	}
);

test(
	'Edit and view a related product from the row menu',
	{tag: ['@LPD-109721', '@LPD-109922']},
	async ({productPage, productRelationshipsPage, productsPage}) => {
		const productTitle1 = getRandomString();
		const productTitle2 = getRandomString();

		try {
			await createProduct(productTitle1, productPage, productsPage);
			await createProduct(productTitle2, productPage, productsPage);

			await openRelationships(
				productTitle1,
				productPage,
				productRelationshipsPage,
				productsPage
			);

			await productRelationshipsPage.addRelationships([productTitle2]);

			await test.step('View the related product as read only in a modal', async () => {
				await productRelationshipsPage.clickItemAction(
					'View',
					productTitle2
				);

				await expect(productRelationshipsPage.viewModal).toBeVisible();

				const titleInput =
					productRelationshipsPage.viewModalFrame.locator(
						'[name="ObjectField_title"]'
					);

				await expect(titleInput).toHaveValue(productTitle2);
				await expect(titleInput).not.toBeEditable();

				await productRelationshipsPage.viewModalCloseButton.click();

				await expect(productRelationshipsPage.viewModal).toBeHidden();
			});

			await test.step('Edit the related product from the row menu', async () => {
				await productRelationshipsPage.clickItemAction(
					'Edit',
					productTitle2
				);

				await expect(productPage.title).toHaveValue(productTitle2);
				await expect(productPage.title).toBeEditable();
			});
		}
		finally {
			await productsPage.goto();

			await productsPage.deleteProduct(productTitle1);
			await productsPage.deleteProduct(productTitle2);
		}
	}
);
