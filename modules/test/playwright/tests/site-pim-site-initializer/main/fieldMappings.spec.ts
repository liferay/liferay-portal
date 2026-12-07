/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {getRandomInt} from '../../../utils/getRandomInt';
import getRandomString from '../../../utils/getRandomString';
import {pimPagesTest} from './fixtures/pimPagesTest';

const test = mergeTests(dataApiHelpersTest, pimPagesTest);

test.afterEach(async ({apiHelpers}) => {
	const {items} =
		await apiHelpers.objectEntry.getObjectDefinitionObjectEntries(
			'pim/connectors',
			new URLSearchParams({pageSize: '-1'})
		);

	for (const {id} of items) {
		await apiHelpers.objectEntry.deleteObjectEntry('pim/connectors', id);
	}
});

test(
	'List the channel fields of a connector and their mapping status',
	{tag: ['@LPD-106220', '@LPD-115359']},
	async ({connectorsPage, fieldMappingsPage, page}) => {
		const connectorName = getRandomString();

		await test.step('Create a connector', async () => {
			await connectorsPage.createConnector({
				connector: 'Liferay Commerce',
				name: connectorName,
			});
		});

		await test.step('Reach the field mappings from the connector name', async () => {
			await connectorsPage.getConnector(connectorName).click();

			await expect(page).toHaveURL(/\/field-mappings\?/);

			await expect(
				fieldMappingsPage.dataSetFragmentPage.table.bodyRows
			).toHaveCount(20);
		});

		await test.step('Every channel field of a new connector is unmapped', async () => {
			await expect(fieldMappingsPage.status('Attachment')).toHaveText(
				'Not Mapped'
			);
			await expect(
				fieldMappingsPage.status('Attachment Title')
			).toHaveText('Not Mapped');
			await expect(
				fieldMappingsPage.status('Catalog External Reference Code')
			).toHaveText('Required - Not Mapped');
			await expect(fieldMappingsPage.status('Categories[]')).toHaveText(
				'Not Mapped'
			);
			await expect(fieldMappingsPage.status('Description')).toHaveText(
				'Not Mapped'
			);
			await expect(fieldMappingsPage.status('Image')).toHaveText(
				'Not Mapped'
			);
			await expect(fieldMappingsPage.status('Image Title')).toHaveText(
				'Not Mapped'
			);
			await expect(fieldMappingsPage.status('Name')).toHaveText(
				'Required - Not Mapped'
			);
			await expect(
				fieldMappingsPage.status('Product Options[]')
			).toHaveText('Not Mapped');
			await expect(fieldMappingsPage.status('Product Type')).toHaveText(
				'Required - Not Mapped'
			);
			await expect(fieldMappingsPage.status('SKU')).toHaveText(
				'Required - Not Mapped'
			);
			await expect(fieldMappingsPage.status('Tags[]')).toHaveText(
				'Not Mapped'
			);
			await expect(
				fieldMappingsPage.status('Unit of Measure Name')
			).toHaveText('Not Mapped');
		});

		await test.step('Search the channel fields', async () => {
			await fieldMappingsPage.dataSetFragmentPage.search('SKU');

			await expect(
				fieldMappingsPage.dataSetFragmentPage.table.bodyRows
			).toHaveCount(1);

			await expect(fieldMappingsPage.channelField('SKU')).toBeVisible();
		});
	}
);

test(
	'Declare where a channel field takes its value from',
	{tag: ['@LPD-106221', '@LPD-114544']},
	async ({
		connectorsPage,
		editFieldMappingsPage,
		fieldMappingsPage,
		page,
	}) => {
		const connectorName = getRandomString();

		await test.step('Create a connector', async () => {
			await connectorsPage.createConnector({
				connector: 'Liferay Commerce',
				name: connectorName,
			});
		});

		await test.step('Open a channel field from the field mappings', async () => {
			await connectorsPage.getConnector(connectorName).click();

			await expect(fieldMappingsPage.status('SKU')).toHaveText(
				'Required - Not Mapped'
			);

			await fieldMappingsPage.channelField('SKU').click();

			await expect(page).toHaveURL(/\/edit-field-mappings\?/);
			await expect(
				editFieldMappingsPage.destinationHeading
			).toBeVisible();
		});

		await test.step('Map the channel field to a source attribute', async () => {
			await editFieldMappingsPage.mapToSourceAttribute('SKU (sku)');

			await editFieldMappingsPage.saveButton.click();

			await expect(page).toHaveURL(/\/field-mappings\?/);
			await expect(fieldMappingsPage.status('SKU')).toHaveText('Mapped');
			await expect(fieldMappingsPage.sourceAttributes('SKU')).toHaveText(
				'SKU'
			);
		});

		await test.step('The mapping comes back on reopening', async () => {
			await fieldMappingsPage.channelField('SKU').click();

			await expect(editFieldMappingsPage.sourceAttribute(0)).toHaveValue(
				'sku'
			);
		});

		await test.step('Narrow the mapping to one structure', async () => {
			await editFieldMappingsPage.source(0).selectOption({
				label: 'PIM Basic Product',
			});
			await editFieldMappingsPage.mapToSourceAttribute('SKU (sku)');

			await editFieldMappingsPage.saveButton.click();

			await expect(page).toHaveURL(/\/field-mappings\?/);
			await expect(fieldMappingsPage.sourceAttributes('SKU')).toHaveText(
				'PIM Basic Product/SKU'
			);
		});

		await test.step('Add a fixed value as a second source', async () => {
			await fieldMappingsPage.channelField('SKU').click();

			await editFieldMappingsPage.addRowButton.click();

			await editFieldMappingsPage.mapToValue('ABC-1', 1);

			await editFieldMappingsPage.saveButton.click();

			await expect(page).toHaveURL(/\/field-mappings\?/);
			await expect(fieldMappingsPage.sourceAttributes('SKU')).toHaveText(
				'PIM Basic Product/SKUABC-1'
			);
		});

		await test.step('Unmap the channel field', async () => {
			await fieldMappingsPage.channelField('SKU').click();

			await editFieldMappingsPage.deleteRowButton.click();

			await editFieldMappingsPage.unmap();

			await editFieldMappingsPage.saveButton.click();

			await expect(page).toHaveURL(/\/field-mappings\?/);
			await expect(fieldMappingsPage.status('SKU')).toHaveText(
				'Required - Not Mapped'
			);
		});

		await test.step('Map the categories next to an attribute', async () => {
			await fieldMappingsPage.channelField('Categories[]').click();

			await editFieldMappingsPage.mapToSourceAttribute('Categories');

			await editFieldMappingsPage.addRowButton.click();

			await editFieldMappingsPage.mapToSourceAttribute('SKU (sku)', 1);

			await editFieldMappingsPage.saveButton.click();

			await expect(page).toHaveURL(/\/field-mappings\?/);
			await expect(fieldMappingsPage.status('Categories[]')).toHaveText(
				'Mapped'
			);
			await expect(
				fieldMappingsPage.sourceAttributes('Categories[]')
			).toHaveText('CategoriesSKU');
		});

		await test.step('Map the tags next to a fixed value', async () => {
			await fieldMappingsPage.channelField('Tags[]').click();

			await editFieldMappingsPage.mapToSourceAttribute('Tags');

			await editFieldMappingsPage.addRowButton.click();

			const value = getRandomString();

			await editFieldMappingsPage.mapToValue(value, 1);

			await editFieldMappingsPage.saveButton.click();

			await expect(page).toHaveURL(/\/field-mappings\?/);
			await expect(fieldMappingsPage.status('Tags[]')).toHaveText(
				'Mapped'
			);
			await expect(
				fieldMappingsPage.sourceAttributes('Tags[]')
			).toHaveText(`Tags${value}`);
		});

		await test.step('The tags mapping comes back on reopening', async () => {
			await fieldMappingsPage.channelField('Tags[]').click();

			await expect(editFieldMappingsPage.sourceAttribute(0)).toHaveValue(
				'tags'
			);
		});
	}
);

test(
	'Map a channel field to two fixed values at once',
	{tag: ['@LPD-107968', '@LPD-112214']},
	async ({
		connectorsPage,
		editFieldMappingsPage,
		fieldMappingsPage,
		page,
	}) => {
		const connectorName = getRandomString();

		await connectorsPage.createConnector({
			connector: 'Liferay Commerce',
			name: connectorName,
		});

		await connectorsPage.getConnector(connectorName).click();

		await fieldMappingsPage.channelField('SKU').click();

		await expect(editFieldMappingsPage.destinationHeading).toBeVisible();

		await editFieldMappingsPage.mapToValue('ABC-1');

		await editFieldMappingsPage.addRowButton.click();

		await editFieldMappingsPage.mapToValue('ABC-2', 1);

		await editFieldMappingsPage.saveButton.click();

		await expect(page).toHaveURL(/\/field-mappings\?/);
		await expect(fieldMappingsPage.status('SKU')).toHaveText('Mapped');
		await expect(fieldMappingsPage.sourceAttributes('SKU')).toHaveText(
			'ABC-1ABC-2'
		);

		await fieldMappingsPage.channelField('SKU').click();

		await editFieldMappingsPage.openMappingRules();

		await editFieldMappingsPage.fallbackLogic.selectOption({
			label: 'First Nonempty Source',
		});

		await editFieldMappingsPage.saveButton.click();

		await expect(page).toHaveURL(/\/field-mappings\?/);
		await expect(fieldMappingsPage.sourceAttributes('SKU')).toHaveText(
			'ABC-1+1'
		);
	}
);

test(
	'Edit and clear a channel field mapping from its row actions',
	{tag: ['@LPD-106221', '@LPD-112214']},
	async ({
		connectorsPage,
		editFieldMappingsPage,
		fieldMappingsPage,
		page,
	}) => {
		const connectorName = getRandomString();

		await test.step('Create a connector', async () => {
			await connectorsPage.createConnector({
				connector: 'Liferay Commerce',
				name: connectorName,
			});
		});

		await test.step('An unmapped channel field still offers the clear action', async () => {
			await connectorsPage.getConnector(connectorName).click();

			await expect(fieldMappingsPage.status('SKU')).toHaveText(
				'Required - Not Mapped'
			);

			await fieldMappingsPage.expectClearVisible('SKU');
		});

		await test.step('Edit the channel field from its row actions', async () => {
			await fieldMappingsPage.editMapping('SKU');

			await expect(page).toHaveURL(/\/edit-field-mappings\?/);

			await editFieldMappingsPage.mapToSourceAttribute('SKU (sku)');

			await editFieldMappingsPage.openMappingRules();

			await editFieldMappingsPage.stripHTMLTags.check();

			await editFieldMappingsPage.truncate.selectOption('80');

			await editFieldMappingsPage.saveButton.click();

			await expect(page).toHaveURL(/\/field-mappings\?/);
			await expect(fieldMappingsPage.status('SKU')).toHaveText('Mapped');
			await expect(
				fieldMappingsPage.transformationRules('SKU')
			).toHaveText('Strip HTML TagsTruncate 80 Characters');
		});

		await test.step('Reopen the channel field with its mapping rules', async () => {
			await fieldMappingsPage.channelField('SKU').click();

			await editFieldMappingsPage.openMappingRules();

			await expect(editFieldMappingsPage.stripHTMLTags).toBeChecked();
			await expect(editFieldMappingsPage.truncate).toHaveValue('80');

			await editFieldMappingsPage.cancelButton.click();

			await expect(page).toHaveURL(/\/field-mappings\?/);
		});

		await test.step('Clear the mapping from the row actions', async () => {
			await fieldMappingsPage.clearMapping('SKU');

			await expect(fieldMappingsPage.status('SKU')).toHaveText(
				'Required - Not Mapped'
			);
			await expect(fieldMappingsPage.sourceAttributes('SKU')).toBeEmpty();
			await expect(
				fieldMappingsPage.transformationRules('SKU')
			).toBeEmpty();
		});
	}
);

test(
	'Clearing a required channel field mapping hides execute',
	{tag: ['@LPD-109731']},
	async ({connectorsPage, fieldMappingsPage, page}) => {
		const connectorName = getRandomString();

		await test.step('Create an active connector with a complete mapping', async () => {
			await connectorsPage.createConnector({
				active: true,
				connector: 'Liferay Commerce',
				name: connectorName,
			});

			await connectorsPage.getConnector(connectorName).click();

			await fieldMappingsPage.mapRequiredChannelFields();

			await fieldMappingsPage.expectMoreActionsMenuItems({
				visible: ['Execute', 'Schedule'],
			});
		});

		await test.step('Clear a required mapping without reloading the page', async () => {
			let loads = 0;

			page.on('load', () => loads++);

			await fieldMappingsPage.clearMapping('SKU');

			await expect(fieldMappingsPage.status('SKU')).toHaveText(
				'Required - Not Mapped'
			);

			await fieldMappingsPage.expectMoreActionsMenuItems({
				hidden: ['Execute'],
				visible: ['Schedule'],
			});

			expect(loads).toBe(0);
		});

		await test.step('The connector stays active with an incomplete mapping', async () => {
			await connectorsPage.goto();

			await expect(
				connectorsPage.getConnectorStatus(connectorName)
			).toHaveText('Active');
			await expect(
				connectorsPage.getConnectorMappingStatus(connectorName)
			).toHaveText('Incomplete');
		});
	}
);

test(
	'Map a channel field to a field inside a repeatable group',
	{tag: ['@LPD-114146']},
	async ({
		apiHelpers,
		connectorsPage,
		editFieldMappingsPage,
		fieldMappingsPage,
		page,
	}) => {
		const repeatableGroupLabel = `Images${getRandomInt()}`;
		const structureLabel = `ProductType${getRandomInt()}`;

		const structureObjectDefinition =
			await apiHelpers.objectAdmin.postRandomObjectDefinition({
				enableObjectEntryDraft: true,
				objectDefinitionExternalReferenceCode: structureLabel,
				objectFolderExternalReferenceCode: 'L_PIM_PRODUCT_TYPES',
				scope: 'depot',
				status: {code: 0},
			});

		const repeatableGroupObjectDefinition =
			await apiHelpers.objectAdmin.postRandomObjectDefinition({
				objectDefinitionExternalReferenceCode: repeatableGroupLabel,
				objectFields: [
					{
						DBType: 'String',
						businessType: 'Text',
						indexed: false,
						label: {en_US: 'Caption'},
						name: 'caption',
						required: false,
						type: 'String',
					},
				],
				objectFolderExternalReferenceCode:
					'L_CMS_STRUCTURE_REPEATABLE_GROUPS',
				scope: 'depot',
				status: {code: 0},
			});

		try {
			const objectRelationship =
				await apiHelpers.objectAdmin.postObjectDefinitionInheritanceRelationship(
					structureObjectDefinition,
					repeatableGroupObjectDefinition
				);

			const connectorName = getRandomString();

			await test.step('Create a connector', async () => {
				await connectorsPage.createConnector({
					connector: 'Liferay Commerce',
					name: connectorName,
				});
			});

			await test.step('Map a channel field to a repeatable group field', async () => {
				await connectorsPage.getConnector(connectorName).click();

				await fieldMappingsPage.channelField('Tags[]').click();

				await expect(
					editFieldMappingsPage.destinationHeading
				).toBeVisible();

				await editFieldMappingsPage.source(0).selectOption({
					label: structureLabel,
				});

				await editFieldMappingsPage.mapToRepeatableGroupField({
					objectFieldLabel: 'Caption (caption)',
					repeatableGroupLabel,
				});

				await editFieldMappingsPage.saveButton.click();

				await expect(page).toHaveURL(/\/field-mappings\?/);
				await expect(fieldMappingsPage.status('Tags[]')).toHaveText(
					'Mapped'
				);
				await expect(
					fieldMappingsPage.sourceAttributes('Tags[]')
				).toHaveText(
					`${structureLabel}/${repeatableGroupLabel} \u203A Caption`
				);
			});

			await test.step('The mapping comes back on reopening', async () => {
				await fieldMappingsPage.channelField('Tags[]').click();

				await expect(
					editFieldMappingsPage.sourceAttribute(0)
				).toHaveValue(objectRelationship.name!);
				await expect(
					editFieldMappingsPage.repeatableGroup(repeatableGroupLabel)
				).toHaveValue('caption');
			});
		}
		finally {
			await apiHelpers.deleteObjectDefinition(
				structureObjectDefinition.id!
			);
		}
	}
);
