/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';
import {randomUUID} from 'crypto';

import {dataSetManagerApiHelpersTest} from '../../../fixtures/dataSetManagerApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {loginTest} from '../../../fixtures/loginTest';
import {picklistApiHelpersTest} from '../../../fixtures/picklistApiHelpersTest';
import {clickAndExpectToBeVisible} from '../../../utils/clickAndExpectToBeVisible';
import getRandomString from '../../../utils/getRandomString';
import {waitForModal} from '../../../utils/waitFor';
import {waitForAlert} from '../../../utils/waitForAlert';
import {dataSetManagerSetupTest} from './fixtures/dataSetManagerSetupTest';
import {filtersPageTest} from './fixtures/filtersPageTest';
import {API_ENDPOINT_PATH} from './utils/constants';

const SELECTION_API_HEADLESS_FILTER_NAME = 'Selection API Headless filter';
const SELECTION_DISPLAY_TYPE = 'Selection Filter';
const SELECTION_PICKLIST_FILTER_NAME = 'Selection Picklist filter';
const SELECTION_PICKLIST_NO_PRESELECTED_VALUES_FILTER_NAME =
	'Selection Picklist filter without preselected values';

// @ts-ignore

const PICKLIST_VALUE_KEY = randomUUID().replaceAll('-', '');
const PICKLIST_VALUE_NAME = getRandomString();

const test = mergeTests(
	dataSetManagerApiHelpersTest,
	featureFlagsTest({
		'LPS-178052': {enabled: true},
	}),
	filtersPageTest,
	loginTest(),
	picklistApiHelpersTest,
	dataSetManagerSetupTest
);

let dataSetERC: string;
let dataSetLabel: string;
let picklistName: string;
let picklistERC: string;

test.beforeEach(
	async ({dataSetManagerApiHelpers, filtersPage, picklistApiHelpers}) => {
		dataSetERC = getRandomString();
		dataSetLabel = getRandomString();
		picklistName = getRandomString();

		await dataSetManagerApiHelpers.createDataSet({
			erc: dataSetERC,
			label: dataSetLabel,
		});

		const picklist = await picklistApiHelpers.createPicklist({
			name: picklistName,
		});

		picklistERC = picklist.externalReferenceCode;

		await picklistApiHelpers.editPicklist({
			externalReferenceCode: picklistERC,
			key: PICKLIST_VALUE_KEY,
			value: PICKLIST_VALUE_NAME,
		});

		await test.step('Navigate to the Filters tab', async () => {
			await filtersPage.goto({
				dataSetLabel,
			});
		});
	}
);

test.afterEach(async ({dataSetManagerApiHelpers, picklistApiHelpers}) => {
	await dataSetManagerApiHelpers.deleteDataSet({erc: dataSetERC});

	await picklistApiHelpers.deletePicklist(picklistERC);
});

test('Can create and delete a selection filter from picklist source', async ({
	filtersPage,
	page,
}) => {
	await test.step('Can not create a selection filter without filling mandatory fields', async () => {
		await filtersPage.openNewFilterForm({
			dropdownItemLabel: 'Selection',
		});

		await filtersPage.saveAddFilterForm();

		await expect(page.getByText('This field is required.')).toHaveCount(3);

		await filtersPage.cancelAddFilterForm();
	});

	await test.step('Create a selection filter from picklist source', async () => {
		await filtersPage.createSelectionFilterPicklist({
			filterBy: 'externalReferenceCode',
			filterMode: 'Include',
			name: SELECTION_PICKLIST_FILTER_NAME,
			preselectedValues: [PICKLIST_VALUE_NAME],
			selectionType: 'Single',
			source: picklistName,
			sourceType: 'Object Picklist',
		});

		await filtersPage.saveAddFilterForm();
	});

	await test.step('Check that the selection filter is in the list', async () => {
		await expect(
			page.getByRole('cell', {
				exact: true,
				name: SELECTION_PICKLIST_FILTER_NAME,
			})
		).toBeVisible();
	});

	await test.step('Create a selection filter from picklist source without preselected values', async () => {
		await filtersPage.createSelectionFilterPicklist({
			filterBy: 'fieldName',
			name: SELECTION_PICKLIST_NO_PRESELECTED_VALUES_FILTER_NAME,
			preselectedValues: [],
			selectionType: 'Single',
			source: picklistName,
			sourceType: 'Object Picklist',
		});

		await filtersPage.saveAddFilterForm();
	});

	await test.step('Check that the selection filter is also the list', async () => {
		await expect(
			page.getByRole('cell', {
				exact: true,
				name: SELECTION_PICKLIST_NO_PRESELECTED_VALUES_FILTER_NAME,
			})
		).toBeVisible();
	});

	await test.step('Can search for a filter', async () => {
		await filtersPage.searchInput.click();
		await filtersPage.searchInput.fill(
			SELECTION_PICKLIST_NO_PRESELECTED_VALUES_FILTER_NAME
		);

		await expect(
			page.getByRole('cell', {
				exact: true,
				name: SELECTION_PICKLIST_FILTER_NAME,
			})
		).not.toBeVisible();

		await expect(
			page.getByRole('cell', {
				exact: true,
				name: SELECTION_PICKLIST_NO_PRESELECTED_VALUES_FILTER_NAME,
			})
		).toBeVisible();

		await filtersPage.searchInput.click();
		await filtersPage.searchInput.fill('');
	});

	await test.step('Delete the filter, but cancel action', async () => {
		await filtersPage
			.getRowByText(SELECTION_PICKLIST_FILTER_NAME)
			.locator('.actions-cell button')
			.click();

		const deleteButton = filtersPage.page.getByRole('menuitem', {
			name: 'Delete',
		});

		await expect(deleteButton).toBeInViewport();

		await deleteButton.click();

		const cancelDeleteButton = page.getByRole('button', {
			name: 'Cancel',
		});

		await cancelDeleteButton.waitFor();

		await cancelDeleteButton.click();
	});

	await test.step('Check that the selection filter is still in the list', async () => {
		await expect(
			page.getByRole('cell', {
				exact: true,
				name: SELECTION_PICKLIST_FILTER_NAME,
			})
		).toBeVisible();
	});

	await test.step('Delete the filter', async () => {
		await filtersPage
			.getRowByText(SELECTION_PICKLIST_FILTER_NAME)
			.locator('.actions-cell button')
			.click();

		const deleteButton = filtersPage.page.getByRole('menuitem', {
			name: 'Delete',
		});

		await expect(deleteButton).toBeInViewport();

		await deleteButton.click();

		const modalContainer = page.locator('.liferay-modal');

		const confirmDeleteButton = modalContainer.getByRole('button', {
			name: 'Delete',
		});

		await waitForModal({
			page,
		});

		await confirmDeleteButton.click();
	});

	await test.step('Check that the selection filter is no longer in the list', async () => {
		await expect(
			page.getByRole('cell', {
				exact: true,
				name: SELECTION_PICKLIST_FILTER_NAME,
			})
		).not.toBeVisible();
	});
});

test('Can create a selection filter with API Headless source', async ({
	filtersPage,
	page,
}) => {
	await test.step('Create a selection filter from API Headless source', async () => {
		await filtersPage.createSelectionFilterApiHeadless({
			filterBy: 'externalReferenceCode',
			filterMode: 'Include',
			itemKey: 'id',
			itemLabel: 'label',
			name: SELECTION_API_HEADLESS_FILTER_NAME,
			preselectedValues: [dataSetLabel],
			restApplication: `${API_ENDPOINT_PATH}`,
			restEndpoint: '/',
			restSchema: 'DataSet',
			selectionType: 'Single',
			sourceType: 'API REST Application',
		});

		await filtersPage.saveAddFilterForm();
	});

	await test.step('Check that the selection filter is in the list', async () => {
		await expect(
			page.getByRole('cell', {
				exact: true,
				name: SELECTION_API_HEADLESS_FILTER_NAME,
			})
		).toBeVisible();
	});
});

test('Preselected filter values are checked in the multiSelect', async ({
	filtersPage,
	page,
}) => {
	await test.step('Create a selection filter', async () => {
		await filtersPage.createSelectionFilterPicklist({
			filterBy: 'externalReferenceCode',
			filterMode: 'Include',
			name: 'Selection Filter',
			preselectedValues: [PICKLIST_VALUE_NAME],
			selectionType: 'Single',
			source: picklistName,
			sourceType: 'Object Picklist',
		});

		await filtersPage.saveAddFilterForm();
	});

	await test.step('Open the edit filter form', async () => {
		await filtersPage.goto({
			dataSetLabel,
		});

		const filterActionsButton = page
			.getByRole('cell', {name: 'Actions'})
			.getByRole('button');

		await expect(filterActionsButton).toBeVisible();

		await clickAndExpectToBeVisible({
			autoClick: true,
			target: page.getByRole('menuitem', {name: 'Edit'}),
			trigger: filterActionsButton,
		});

		const dialogFilterSourceSubtitle = page.getByRole('heading', {
			name: 'Filter Source',
		});

		await expect(dialogFilterSourceSubtitle).toBeVisible();

		const dialogFilterOptionsSubtitle = page.getByRole('heading', {
			name: 'Filter Options',
		});

		await expect(dialogFilterOptionsSubtitle).toBeVisible();
	});

	await test.step('Check that the preselected value is checked', async () => {
		await page.getByLabel('Preselected Values').click();

		await expect(
			page.getByLabel(PICKLIST_VALUE_NAME, {exact: true})
		).toBeChecked();
	});
});

test(
	'Can create and edit a selection filter with API Headless source using composed/complex fields',
	{tag: '@LPD-25905'},
	async ({filtersPage, page}) => {
		const composedFieldName = 'dataSetToDataSetTableSections/keywords';

		await test.step('Create a selection filter from API Headless source', async () => {
			await filtersPage.createSelectionFilterApiHeadless({
				filterBy: 'externalReferenceCode',
				filterMode: 'Include',
				itemKey: 'id',
				itemLabel: 'label',
				name: SELECTION_API_HEADLESS_FILTER_NAME,
				preselectedValues: [dataSetLabel],
				restApplication: `${API_ENDPOINT_PATH}`,
				restEndpoint: '/',
				restSchema: 'DataSet',
				selectionType: 'Single',
				sourceType: 'API REST Application',
			});

			await filtersPage.newSelectionFilterForm.filterBySelectButton.click();
			await filtersPage.fieldSelectModalPage.searchAndSelectField(
				composedFieldName
			);
			await filtersPage.fieldSelectModalPage.saveAddFieldsModal();
			await filtersPage.saveAddFilterForm();
		});

		await test.step('Check that the selection filter is in the list', async () => {
			await expect(
				page.getByRole('cell', {
					exact: true,
					name: SELECTION_API_HEADLESS_FILTER_NAME,
				})
			).toBeVisible();
		});

		await test.step('Open the edit filter form', async () => {
			const filterActionsButton = page
				.getByRole('cell', {name: 'Actions'})
				.getByRole('button');

			await expect(filterActionsButton).toBeVisible();

			await clickAndExpectToBeVisible({
				autoClick: true,
				target: page.getByRole('menuitem', {name: 'Edit'}),
				trigger: filterActionsButton,
			});

			const dialogFilterSourceSubtitle = page.getByRole('heading', {
				name: 'Filter Source',
			});

			await expect(dialogFilterSourceSubtitle).toBeVisible();

			const dialogFilterOptionsSubtitle = page.getByRole('heading', {
				name: 'Filter Options',
			});

			await expect(dialogFilterOptionsSubtitle).toBeVisible();
		});

		await test.step('Change the filter name', async () => {
			await filtersPage.newSelectionFilterForm.nameInput.clear();

			await filtersPage.saveAddFilterForm();
		});

		await test.step('Confirm that a "This field is required." message appears in the form', async () => {
			await filtersPage.page
				.getByText('This field is required.')
				.isVisible();
		});

		await test.step('Save filter form without errors', async () => {
			await filtersPage.newSelectionFilterForm.nameInput.fill(
				SELECTION_API_HEADLESS_FILTER_NAME
			);

			await filtersPage.saveAddFilterForm();
		});

		await test.step('Check that the selection filter is in the list', async () => {
			await expect(
				page.getByRole('cell', {
					exact: true,
					name: SELECTION_API_HEADLESS_FILTER_NAME,
				})
			).toBeVisible();

			await expect(
				page.getByRole('cell', {
					exact: true,
					name: SELECTION_DISPLAY_TYPE,
				})
			).toBeVisible();
		});
	}
);

test(
	'Can deactivate and activate Selection filters',
	{tag: '@LPD-39965'},
	async ({filtersPage, page}) => {
		await test.step('Create a selection filter from API Headless source', async () => {
			await filtersPage.createSelectionFilterApiHeadless({
				filterBy: 'externalReferenceCode',
				filterMode: 'Include',
				itemKey: 'id',
				itemLabel: 'label',
				name: SELECTION_API_HEADLESS_FILTER_NAME,
				preselectedValues: [dataSetLabel],
				restApplication: `${API_ENDPOINT_PATH}`,
				restEndpoint: '/',
				restSchema: 'DataSet',
				selectionType: 'Single',
				sourceType: 'API REST Application',
			});

			await filtersPage.saveAddFilterForm();

			await waitForAlert(page);
		});

		await test.step('Check that the selection filter is in the list and is "Active" by default', async () => {
			await expect(
				page.getByRole('cell', {
					exact: true,
					name: SELECTION_API_HEADLESS_FILTER_NAME,
				})
			).toBeVisible();

			await expect(filtersPage.activeToggle.first()).toBeVisible();
		});

		await test.step('Deactivate selection filter', async () => {
			await filtersPage.activeToggle.first().click();

			await waitForAlert(page);

			await expect(filtersPage.inactiveToggle.first()).toBeVisible();
		});

		await test.step('Activate selection filter', async () => {
			await filtersPage.inactiveToggle.first().click();

			await waitForAlert(page);

			await expect(filtersPage.activeToggle.first()).toBeVisible();
		});
	}
);

test(
	'Can create a filter for a boolean field',
	{tag: '@LPD-56706'},
	async ({filtersPage, page, picklistApiHelpers}) => {
		const fieldName = 'active';
		const picklistEntryKey = '0';

		await picklistApiHelpers.editPicklist({
			externalReferenceCode: picklistERC,
			key: picklistEntryKey,
			value: fieldName,
		});

		await test.step('Create a selection filter from API Headless source', async () => {
			await filtersPage.createSelectionFilterPicklist({
				filterBy: 'externalReferenceCode',
				filterMode: 'Include',
				name: SELECTION_PICKLIST_FILTER_NAME,
				preselectedValues: [fieldName],
				selectionType: 'Single',
				source: picklistName,
				sourceType: 'Object Picklist',
			});

			await filtersPage.newSelectionFilterForm.filterBySelectButton.click();
			await filtersPage.fieldSelectModalPage.searchAndSelectField(
				fieldName
			);
			await filtersPage.fieldSelectModalPage.saveAddFieldsModal();
			await filtersPage.saveAddFilterForm();
		});

		await test.step('Check that the selection filter is in the list', async () => {
			await expect(
				page.getByRole('cell', {
					exact: true,
					name: SELECTION_PICKLIST_FILTER_NAME,
				})
			).toBeVisible();
		});

		await test.step('Open the edit filter form', async () => {
			const filterActionsButton = page
				.getByRole('cell', {name: 'Actions'})
				.getByRole('button');

			await expect(filterActionsButton).toBeVisible();

			await clickAndExpectToBeVisible({
				autoClick: true,
				target: page.getByRole('menuitem', {name: 'Edit'}),
				trigger: filterActionsButton,
			});

			const dialogFilterSourceSubtitle = page.getByRole('heading', {
				name: 'Filter Source',
			});

			await expect(dialogFilterSourceSubtitle).toBeVisible();

			const dialogFilterOptionsSubtitle = page.getByRole('heading', {
				name: 'Filter Options',
			});

			await expect(dialogFilterOptionsSubtitle).toBeVisible();
		});

		await test.step('Change the filter name', async () => {
			await filtersPage.newSelectionFilterForm.nameInput.clear();

			await filtersPage.saveAddFilterForm();
		});

		await test.step('Confirm that a "This field is required." message appears in the form', async () => {
			await filtersPage.page
				.getByText('This field is required.')
				.isVisible();
		});

		await test.step('Save filter form without errors', async () => {
			await filtersPage.newSelectionFilterForm.nameInput.fill(
				SELECTION_PICKLIST_FILTER_NAME
			);

			await filtersPage.saveAddFilterForm();
		});

		await test.step('Check that the selection filter is in the list', async () => {
			await expect(
				page.getByRole('cell', {
					exact: true,
					name: SELECTION_PICKLIST_FILTER_NAME,
				})
			).toBeVisible();

			await expect(
				page.getByRole('cell', {
					exact: true,
					name: SELECTION_DISPLAY_TYPE,
				})
			).toBeVisible();
		});
	}
);

test(
	'Choosing an endpoint with tokens clears the preselected values',
	{tag: '@LPD-105344'},
	async ({dataSetManagerApiHelpers, filtersPage, page}) => {
		await test.step('Create a selection filter with a preselected value', async () => {
			await filtersPage.createSelectionFilterApiHeadless({
				filterBy: 'externalReferenceCode',
				filterMode: 'Include',
				itemKey: 'id',
				itemLabel: 'label',
				name: SELECTION_API_HEADLESS_FILTER_NAME,
				preselectedValues: [dataSetLabel],
				restApplication: `${API_ENDPOINT_PATH}`,
				restEndpoint: '/',
				restSchema: 'DataSet',
				selectionType: 'Single',
				sourceType: 'API REST Application',
			});

			await expect(
				page.locator('.form-control-tag-group .label', {
					hasText: dataSetLabel,
				})
			).toBeVisible();
		});

		await test.step('Choose an endpoint with tokens', async () => {
			const endpointWithTokensOption =
				filtersPage.newSelectionFilterForm.restEndpointOptions.getByRole(
					'option',
					{
						exact: true,
						name: '/by-external-reference-code/{externalReferenceCode}/versions',
					}
				);

			await clickAndExpectToBeVisible({
				autoClick: true,
				target: endpointWithTokensOption,
				timeout: 1000,
				trigger: filtersPage.newSelectionFilterForm.restEndpointField,
			});
		});

		await test.step('Check that the preselected value is cleared', async () => {
			await expect(
				page.locator('.form-control-tag-group .label', {
					hasText: dataSetLabel,
				})
			).toHaveCount(0);

			await expect(
				filtersPage.newSelectionFilterForm.preselectedValuesMultiSelect
			).toBeDisabled();
		});

		await test.step('Save the filter and check that it has no preselected values', async () => {
			await filtersPage.newSelectionFilterForm.itemKey.click();
			await page.getByRole('option', {exact: true, name: 'id'}).click();
			await filtersPage.newSelectionFilterForm.itemKey.click();

			await filtersPage.newSelectionFilterForm.itemLabel.click();
			await page
				.getByRole('option', {exact: true, name: 'label'})
				.click();
			await filtersPage.newSelectionFilterForm.itemLabel.click();

			await filtersPage.saveAddFilterForm();

			await waitForAlert(page);

			const {items} =
				await dataSetManagerApiHelpers.getDataSetSelectionFilters({
					dataSetERC,
				});

			expect(items).toHaveLength(1);
			expect(JSON.parse(items[0].preselectedValues)).toEqual([]);
		});
	}
);

test(
	'Can create a selection filter with API Headless source using an endpoint with tokens',
	{tag: '@LPD-105344'},
	async ({filtersPage, page}) => {
		await test.step('Create a selection filter from an endpoint with tokens', async () => {
			await filtersPage.createSelectionFilterApiHeadless({
				filterBy: 'externalReferenceCode',
				filterMode: 'Include',
				itemKey: 'id',
				itemLabel: 'label',
				name: SELECTION_API_HEADLESS_FILTER_NAME,
				preselectedValues: [],
				restApplication: `${API_ENDPOINT_PATH}`,
				restEndpoint:
					'/by-external-reference-code/{externalReferenceCode}/versions',
				restSchema: 'DataSet',
				selectionType: 'Single',
				sourceType: 'API REST Application',
			});
		});

		await test.step('Check that values cannot be preselected', async () => {
			await expect(
				page.getByText(
					'Unable to preselect values for an endpoint with tokens.'
				)
			).toBeVisible();

			await expect(
				filtersPage.newSelectionFilterForm.preselectedValuesMultiSelect
			).toBeDisabled();
		});

		await test.step('Save the filter and check that it is in the list', async () => {
			await filtersPage.saveAddFilterForm();

			await waitForAlert(page);

			await expect(
				page.getByRole('cell', {
					exact: true,
					name: SELECTION_API_HEADLESS_FILTER_NAME,
				})
			).toBeVisible();
		});
	}
);
