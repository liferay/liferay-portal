/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page, expect, mergeTests} from '@playwright/test';
import {createReadStream} from 'fs';
import path from 'path';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import {pageEditorPagesTest} from '../../../fixtures/pageEditorPagesTest';
import {pageManagementSiteTest} from '../../../fixtures/pageManagementSiteTest';
import getRandomString from '../../../utils/getRandomString';
import getFragmentDefinition from './utils/getFragmentDefinition';
import getPageDefinition from './utils/getPageDefinition';

const test = mergeTests(
	apiHelpersTest,
	featureFlagsTest({
		'LPS-178052': {enabled: true},
	}),
	isolatedSiteTest,
	loginTest(),
	pageEditorPagesTest,
	pageManagementSiteTest
);

function getImageWidth(page: Page) {
	return page
		.locator('[data-lfr-editable-id="image-square"]')
		.evaluate((element: HTMLImageElement) => element.naturalWidth);
}

test('Allow changing image resolution with direct selection', async ({
	apiHelpers,
	page,
	pageEditorPage,
	pageManagementSite,
}) => {

	// Create a page with a image fragment

	const imageId = getRandomString();

	const imageFragment = getFragmentDefinition({
		id: imageId,
		key: 'BASIC_COMPONENT-image',
	});

	const layout = await apiHelpers.headlessDelivery.createSitePage({
		pageDefinition: getPageDefinition([imageFragment]),
		siteId: pageManagementSite.id,
		title: getRandomString(),
	});

	await pageEditorPage.goto(layout, pageManagementSite.friendlyUrlPath);

	// Select the image directly

	await pageEditorPage.selectDirectImage(
		'high_resolution_photo.jpg',
		imageId
	);

	// Check that all the options are available

	expect(page.getByText('Auto', {exact: true})).toBeAttached();
	expect(page.getByText('Preview-1000x0')).toBeAttached();
	expect(page.getByText('Thumbnail-300x300')).toBeAttached();

	// Change the resolution in another viewport

	const autoWidth = await getImageWidth(page);

	await page.getByLabel('Resolution').selectOption('Thumbnail-300x300');

	await pageEditorPage.waitForChangesSaved();

	const nextWidth = await getImageWidth(page);

	// Check that the width is lower in smaller viewports and that it is the size of the thumbnail

	expect(autoWidth).toBeGreaterThan(nextWidth);
	expect(nextWidth).toBe(300);
});

test('Allow changing image resolution with mapping selection', async ({
	apiHelpers,
	page,
	pageEditorPage,
	pageManagementSite,
}) => {

	// Create a page with a image fragment

	const imageId = getRandomString();

	const imageFragment = getFragmentDefinition({
		id: imageId,
		key: 'BASIC_COMPONENT-image',
	});

	const layout = await apiHelpers.headlessDelivery.createSitePage({
		pageDefinition: getPageDefinition([imageFragment]),
		siteId: pageManagementSite.id,
		title: getRandomString(),
	});

	await pageEditorPage.goto(layout, pageManagementSite.friendlyUrlPath);

	// Map the editable to a document

	await pageEditorPage.selectEditable(imageId, 'image-square');

	await page.getByLabel('Source Selection').selectOption('Mapping');

	await pageEditorPage.setMappingConfiguration({
		mapping: {
			entity: 'Documents and Media',
			entry: 'high_resolution_photo.jpg',
			entryLocator: page
				.frameLocator('iframe[title="Select"]')
				.getByText('high_resolution_photo.jpg', {exact: false}),
			field: 'File URL',
		},
	});

	// Check that all the options are available

	expect(page.getByText('Auto', {exact: true})).toBeAttached();
	expect(page.getByText('Preview-1000x0')).toBeAttached();
	expect(page.getByText('Thumbnail-300x300')).toBeAttached();
});

test('Allow changing image resolution in other viewports', async ({
	apiHelpers,
	page,
	pageEditorPage,
	pageManagementSite,
}) => {

	// Create a page with a image fragment

	const imageId = getRandomString();

	const imageFragment = getFragmentDefinition({
		id: imageId,
		key: 'BASIC_COMPONENT-image',
	});

	const layout = await apiHelpers.headlessDelivery.createSitePage({
		pageDefinition: getPageDefinition([imageFragment]),
		siteId: pageManagementSite.id,
		title: getRandomString(),
	});

	await pageEditorPage.goto(layout, pageManagementSite.friendlyUrlPath);

	// Select the image directly

	await pageEditorPage.selectDirectImage(
		'high_resolution_photo.jpg',
		imageId
	);

	// Check that the resolution can be changed independenly in each viewport

	await pageEditorPage.switchViewport('Tablet');

	await page.getByLabel('Resolution').selectOption('Preview-1000x0');

	await pageEditorPage.waitForChangesSaved();

	expect(page.getByLabel('Resolution')).toHaveValue('Preview-1000x0');

	await pageEditorPage.switchViewport('Desktop');

	expect(page.getByLabel('Resolution')).toHaveValue('auto');
});

test(
	'Allow rotating and resizing an image via Page Content panel',
	{tag: ['@LPS-133933']},
	async ({apiHelpers, page, pageEditorPage, pageManagementSite}) => {

		// Create a page with a image fragment

		const imageId = getRandomString();

		const imageFragment = getFragmentDefinition({
			id: imageId,
			key: 'BASIC_COMPONENT-image',
		});

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([imageFragment]),
			siteId: pageManagementSite.id,
			title: getRandomString(),
		});

		await pageEditorPage.goto(layout, pageManagementSite.friendlyUrlPath);

		// Select the image directly

		await pageEditorPage.selectDirectImage('orange.jpg', imageId);

		// Check current width

		await page
			.getByLabel('Configuration Panel')
			.getByText('355px')
			.waitFor();

		// Go to page contents panel and edit image

		await pageEditorPage.goToSidebarTab('Page Content');

		await pageEditorPage.clickPageContentAction('Edit Image', 'orange');

		// Check image is not rotated

		await page
			.locator(
				'img[alt="The image to preview"][style*="transform: none"]'
			)
			.waitFor();

		// Rotate image

		await expect(async () => {
			await page.locator('.lexicon-icon-rotate').click();

			await expect(
				page.locator(
					'img[alt="The image to preview"][style*="transform: translate"]'
				)
			).toBeVisible({timeout: 1000});
		}).toPass();

		// Resize image

		const resizer = page.locator('.cropper-point.point-w');

		const x = await resizer.evaluate(
			(element) => element.getBoundingClientRect().x
		);

		await resizer.hover();
		await page.mouse.down();
		await page.mouse.move(x + 20, 0);
		await page.mouse.up();

		// Save

		await page.getByRole('button', {name: 'Save'}).click();

		// Check version of image

		await expect(
			page.locator('.page-editor__editable[src*="version=2.0"]')
		).toBeVisible();

		// Check width is not 355 anymore

		await pageEditorPage.deselectItem();

		await page.getByText('Select a Page Element', {exact: true}).waitFor();

		await pageEditorPage.selectEditable(imageId, 'image-square');

		await page
			.getByLabel('Configuration Panel')
			.getByText('Width:')
			.waitFor();

		await expect(
			page.getByLabel('Configuration Panel').getByText('355px')
		).not.toBeVisible();
	}
);

test(
	'Render the image description from a field',
	{tag: '@LPD-117619'},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Add a document and a page with an image

		const document = {
			description: getRandomString(),
			title: getRandomString(),
		};

		await apiHelpers.headlessDelivery.postDocument(
			site.id,
			createReadStream(
				path.join(__dirname, '/dependencies/file_upload_image_1.jpg')
			),
			document
		);

		const imageId = getRandomString();

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				getFragmentDefinition({
					id: imageId,
					key: 'BASIC_COMPONENT-image',
				}),
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		// Use the description of the document

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		await pageEditorPage.selectDirectImage(document.title, imageId);

		await page
			.getByRole('combobox', {name: 'Image Description'})
			.selectOption('field');

		await expect(page.getByRole('combobox', {name: 'Field'})).toHaveValue(
			'FileEntry_description'
		);

		await pageEditorPage.waitForChangesSaved();

		await pageEditorPage.publishPage();

		// Check the alt of the published image

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`);

		await expect(
			page.locator(
				`[data-lfr-editable-id="image-square"][alt="${document.description}"]`
			)
		).toBeVisible();
	}
);
