/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page, expect} from '@playwright/test';

import {clickAndExpectToBeVisible} from '../../../../utils/clickAndExpectToBeVisible';
import {waitForAlert} from '../../../../utils/waitForAlert';
import {SegmentConditions} from './selectors';
import {searchByTerm} from './utils';

export async function addNestedSegmentField({
	criterionName,
	criterionType,
	nestedSegmentField,
	page,
}: {
	criterionName: string;
	criterionType: string;
	nestedSegmentField: string;
	page: Page;
}) {
	await clickAndExpectToBeVisible({
		autoClick: true,
		target: page.getByRole('option', {name: criterionType}),
		trigger: page.getByRole('combobox', {name: 'Condition Type'}),
	});

	await dragAndDropCriteriaItem({
		nestedSegmentField,
		page,
		segmentField: criterionName,
	});
}

export async function addSegmentField({
	criterionName,
	criterionType,
	customField = false,
	page,
}: {
	criterionName: string;
	criterionType: string;
	customField?: boolean;
	page: Page;
}) {
	await clickAndExpectToBeVisible({
		autoClick: true,
		target: page.getByRole('option', {name: criterionType}),
		trigger: page.getByRole('combobox', {name: 'Condition Type'}),
	});

	if (customField) {
		await page.getByRole('tab', {name: 'Custom'}).click();
	}

	await dragAndDropCriteriaItem({
		page,
		segmentField: criterionName,
	});
}

export async function createBatchSegment(page: Page) {
	await createSegment({page, type: 'batch'});
}

export async function createSegment({
	page,
	type,
}: {
	page: Page;
	type: 'account-batch' | 'batch' | 'real-time';
}) {
	await clickAndExpectToBeVisible({
		autoClick: true,
		target: page.getByTestId(`${type}-segment-dropdown-item`),
		timeout: 2000,
		trigger: page.getByRole('button', {name: 'New Segment'}),
	});
}

export async function deleteSegment({
	page,
	segmentName,
}: {
	page: Page;
	segmentName: string;
}) {
	await searchByTerm({
		page,
		searchTerm: segmentName,
	});

	await page.locator('.dropdown-action').click();
	await page.locator('button.dropdown-item:has-text("Delete")').click();
	await page.getByRole('button', {name: 'Delete'}).click();
}

export async function dragAndDropCriteriaItem({
	nestedSegmentField,
	page,
	segmentField,
}: {
	nestedSegmentField?: string;
	page: Page;
	segmentField: string;
}) {
	const source = page
		.locator(`[data-testid*="criteria-item-"]`)
		.getByText(segmentField, {exact: true});

	let target: Locator;
	if (nestedSegmentField) {
		target = page.locator('.display-value').getByText(nestedSegmentField);
	}
	else {
		target = page
			.locator('.empty-drop-zone-target, div.drop-zone-target')
			.last();
	}

	return await source.dragTo(target);
}

export async function editCriteriaAttributeValue({
	attributeValue,
	index = 0,
	page,
}: {
	attributeValue: string;
	index?: number;
	page: Page;
}) {
	await page
		.locator('input[data-testid="attribute-value-string-input"]')
		.nth(index)
		.click();

	await page
		.locator('input[data-testid="attribute-value-string-input"]')
		.nth(index)
		.fill(attributeValue);
}

export async function editCriteriaConjunction({
	index = 0,
	page,
}: {
	index?: number;
	page: Page;
}) {
	await page
		.getByRole('combobox', {name: 'All of these criteria are met.'})
		.nth(index)
		.click();

	await page.getByRole('option', {name: 'Any'}).click();
}

export async function editSegment(page: Page) {
	await openSegmentHeaderMenuItem({name: 'Edit Segment', page});

	await expect(
		page.getByRole('heading', {level: 1, name: 'Edit Segment'})
	).toBeVisible();
}

export async function includeAnonymousToggle({
	enable,
	page,
}: {
	enable: boolean;
	page: Page;
}) {
	const toggle = page.getByRole('switch', {name: 'Include Anonymous'});

	if (enable) {
		await toggle.check();
	}
	else {
		await toggle.uncheck();
	}
}

export async function openSegmentHeaderMenuItem({
	name,
	page,
}: {
	name: string;
	page: Page;
}) {
	await clickAndExpectToBeVisible({
		autoClick: true,
		target: page.getByRole('menuitem', {name}),
		timeout: 2000,
		trigger: page
			.locator('.page-actions-toolbar')
			.getByRole('button', {name: 'Menu'}),
	});
}

export async function openSegmentRowMenuItem({
	name,
	page,
	segmentName,
}: {
	name: string;
	page: Page;
	segmentName: string;
}) {
	await clickAndExpectToBeVisible({
		autoClick: true,
		target: page.getByRole('menuitem', {name}),
		timeout: 2000,
		trigger: page
			.getByRole('row', {name: segmentName})
			.getByRole('button', {name: 'Menu'}),
	});
}

export async function saveSegment(page: Page) {
	await page.getByRole('button', {name: 'Save Segment'}).click();

	await waitForAlert(page, 'Success:Changes to segment saved.', {
		autoClose: false,
	});
}

export async function selectAsset({
	assetName,
	index = 0,
	page,
}: {
	assetName: string;
	index?: number;
	page: Page;
}) {
	await page.getByRole('button', {name: 'Select'}).nth(index).click();

	await page.getByRole('dialog').getByPlaceholder('Search').click();
	await page.getByRole('dialog').getByPlaceholder('Search').fill(assetName);
	await page.getByRole('dialog').getByPlaceholder('Search').press('Enter');

	await page.locator('.table-title').getByText(assetName).click();

	await page.getByRole('button', {name: 'Add'}).click();
}

export async function selectBehaviorAsset({
	assetName,
	assetType,
	page,
}: {
	assetName: string;
	assetType: string;
	page: Page;
}) {
	await clickAndExpectToBeVisible({
		autoClick: true,
		target: page.getByRole('option', {name: assetType}),
		trigger: page.getByRole('combobox', {exact: true, name: 'Asset Type'}),
	});

	await page.getByRole('button', {name: 'Add Assets'}).click();

	await page
		.getByRole('dialog')
		.getByRole('row', {name: assetName})
		.getByRole('checkbox')
		.check();

	await page
		.getByRole('dialog')
		.getByRole('button', {exact: true, name: 'Add'})
		.click();
}

export async function selectBehaviorPage({
	page,
	pageName,
}: {
	page: Page;
	pageName: string;
}) {
	await clickAndExpectToBeVisible({
		autoClick: true,
		target: page.getByRole('option', {exact: true, name: 'Page'}),
		trigger: page.getByRole('combobox', {name: 'Page or Asset Type'}),
	});

	await page.getByRole('button', {name: 'Add Pages'}).click();

	await page
		.getByRole('dialog')
		.getByRole('row', {name: pageName})
		.getByRole('checkbox')
		.check();

	await page
		.getByRole('dialog')
		.getByRole('button', {exact: true, name: 'Add'})
		.click();
}

export async function selectOperator({
	index = 0,
	operator,
	operatorField,
	page,
}: {
	index?: number;
	operator: string;
	operatorField: SegmentConditions;
	page: Page;
}) {
	await page.locator(operatorField).nth(index).click();
	await page.getByRole('option', {name: operator}).click();
}

export async function setSegmentName({
	page,
	segmentName,
}: {
	page: Page;
	segmentName: string;
}) {
	const input = page.getByLabel('Title', {exact: true});

	await input.fill(segmentName);

	await expect(input).toHaveValue(segmentName);

	await page.keyboard.press('Tab');
}

export async function viewSegmentCriteriaCard({
	criteriaRowIndex,
	criteriaRowValue,
	page,
	parent,
}: {
	criteriaRowIndex: number;
	criteriaRowValue: string;
	page: Page;
	parent?: Locator;
}) {
	let criteriaRowText;

	if (parent) {
		criteriaRowText = parent.locator('.criteria-row').nth(criteriaRowIndex);
	}
	else {
		criteriaRowText = page.locator('.criteria-row').nth(criteriaRowIndex);
	}

	criteriaRowText = await criteriaRowText.textContent();
	criteriaRowText = criteriaRowText.replace(/\s/g, '');

	criteriaRowValue = criteriaRowValue.replace(/\s/g, '');

	expect(criteriaRowText).toEqual(criteriaRowValue);
}

export async function viewSegmentMembershipCount({
	anonymousMemberCount,
	knownMemberCount,
	page,
	totalMemberCount,
}: {
	anonymousMemberCount: string;
	knownMemberCount: string;
	page: Page;
	totalMemberCount: string;
}) {
	await expect(
		page.locator('li').filter({hasText: 'Known Members:'}).locator('b')
	).toHaveText(knownMemberCount);

	await expect(
		page.locator('li').filter({hasText: 'Anonymous Members:'}).locator('b')
	).toHaveText(anonymousMemberCount);

	await expect(
		page.locator('li').filter({hasText: 'Total Members:'}).locator('b')
	).toHaveText(totalMemberCount);
}
