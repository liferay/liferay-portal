/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import {pageEditorPagesTest} from '../../../fixtures/pageEditorPagesTest';
import {pageManagementSiteTest} from '../../../fixtures/pageManagementSiteTest';
import {clickAndExpectToBeVisible} from '../../../utils/clickAndExpectToBeVisible';
import getRandomString from '../../../utils/getRandomString';
import getBasicWebContentStructureId from '../../../utils/structured-content/getBasicWebContentStructureId';
import chooseFileFromDocumentLibrary from './utils/chooseFileFromDocumentLibrary';
import getFragmentDefinition from './utils/getFragmentDefinition';
import getPageDefinition from './utils/getPageDefinition';

const test = mergeTests(
	apiHelpersTest,
	featureFlagsTest({
		'LPD-11235': {enabled: false},
		'LPS-178052': {enabled: true},
	}),
	isolatedSiteTest,
	loginTest(),
	pageEditorPagesTest,
	pageManagementSiteTest
);

const testWithCKEditor4 = mergeTests(
	test,
	featureFlagsTest({
		'LPD-11235': {enabled: true},
		'LPS-178052': {enabled: true},
	})
);

// Remove when the feature flag LPD-11235 is removed

testWithCKEditor4(
	'Saves edited content when leaving page while editing with CKEditor 4',
	{
		tag: ['@LPD-40982', '@LPD-48256'],
	},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Create a page with a Paragraph fragment and go to view mode

		const paragraphId = getRandomString();
		const paragraphDefinition = getFragmentDefinition({
			id: paragraphId,
			key: 'BASIC_COMPONENT-paragraph',
		});

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([paragraphDefinition]),
			siteId: site.id,
			title: getRandomString(),
		});

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`);

		// Go to edit mode

		await page
			.getByLabel('Control Menu')
			.getByTitle('Edit', {exact: true})
			.click();

		await page.locator('.page-editor').waitFor();

		// Write text in editable

		await pageEditorPage.selectFragment(paragraphId);

		await pageEditorPage.selectEditable(paragraphId, 'element-text');

		const editable = pageEditorPage.getEditable({
			editableId: 'element-text',
			fragmentId: paragraphId,
		});

		await editable.click();

		await editable.locator('.cke_editable_inline').waitFor();

		await editable.locator('.cke_editable_inline').click();

		// Clear current content and fill with new one

		await page.keyboard.press('ControlOrMeta+KeyA');

		// Check toolbar appears

		await page.locator('.ae-toolbar-styles').waitFor();

		await page.keyboard.press('Backspace');

		await page.keyboard.type('Papa');

		// Leave page while editing

		await page.getByLabel('Control Menu').locator('.lfr-back-link').click();

		// Go back to edit mode and check value was saved

		const editButton = page
			.getByLabel('Control Menu')
			.getByTitle('Edit', {exact: true});

		await editButton.waitFor();
		await editButton.click();

		await expect(page.getByText('Papa')).toBeVisible();
	}
);

testWithCKEditor4(
	'Checks the functionality of splitting table cells in CKEditor 4',
	{tag: ['@LPD-65783']},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Create a page with a Paragraph fragment containing a 1-cell table and go to edit mode

		const paragraphId = getRandomString();
		const paragraphDefinition = getFragmentDefinition({
			fragmentFields: [
				{
					id: 'element-text',
					value: {
						fragmentLink: {},
						text: {
							value_i18n: {
								en_US: '<table border="1" style="width: 100%;"><tbody><tr><td><br></td></tr></tbody></table>',
							},
						},
					},
				},
			],
			id: paragraphId,
			key: 'BASIC_COMPONENT-paragraph',
		});

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([paragraphDefinition]),
			siteId: site.id,
			title: getRandomString(),
		});

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`);

		await page
			.getByLabel('Control Menu')
			.getByTitle('Edit', {exact: true})
			.click();

		await page.locator('.page-editor').waitFor();

		// Edit the table and split the cell horizontally

		await pageEditorPage.selectFragment(paragraphId);

		await pageEditorPage.selectEditable(paragraphId, 'element-text');

		const editable = pageEditorPage.getEditable({
			editableId: 'element-text',
			fragmentId: paragraphId,
		});

		await editable.click();

		await editable.locator('.cke_editable_inline').waitFor();

		await editable.locator('.cke_editable_inline').click();

		await page.getByLabel('Cell').click();

		await page.getByLabel('Split Cell Horizontally').click();

		const html = await page.locator('.cke_editable table').innerHTML();

		expect(html).toContain(
			'<tbody><tr><td><br></td><td><br></td></tr></tbody>'
		);
	}
);

testWithCKEditor4(
	'Checks table-layout style is not removed when editing',
	{tag: '@LPD-71383'},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Create a page with a Paragraph fragment containing a table with correct styles

		const paragraphId = getRandomString();
		const paragraphDefinition = getFragmentDefinition({
			fragmentFields: [
				{
					id: 'element-text',
					value: {
						fragmentLink: {},
						text: {
							value_i18n: {
								en_US: '<table class="my-table" border="1" style="table-layout: fixed; width: 100%;"><tbody><tr><td><br></td></tr></tbody></table>',
							},
						},
					},
				},
			],
			id: paragraphId,
			key: 'BASIC_COMPONENT-paragraph',
		});

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([paragraphDefinition]),
			siteId: site.id,
			title: getRandomString(),
		});

		// Go to edit mode

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		// Edit the editable and blur

		await pageEditorPage.selectFragment(paragraphId);

		await pageEditorPage.selectEditable(paragraphId, 'element-text');

		const editable = pageEditorPage.getEditable({
			editableId: 'element-text',
			fragmentId: paragraphId,
		});

		await editable.click();

		await editable.locator('.cke_editable_inline').waitFor();

		await expect(async () => {
			await page.keyboard.press('Escape');

			await pageEditorPage.waitForChangesSaved({timeout: 1000});
		}).toPass();

		// Check table-layout style persists

		const html = await page.locator('.component-paragraph').innerHTML();

		expect(html).toContain('table-layout:fixed');
	}
);

test(
	'Saves edited content when leaving page while editing',
	{
		tag: ['@LPD-40982', '@LPD-48256'],
	},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Create a page with a Paragraph fragment and go to view mode

		const paragraphId = getRandomString();
		const paragraphDefinition = getFragmentDefinition({
			id: paragraphId,
			key: 'BASIC_COMPONENT-paragraph',
		});

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([paragraphDefinition]),
			siteId: site.id,
			title: getRandomString(),
		});

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`);

		// Go to edit mode

		await page
			.getByLabel('Control Menu')
			.getByTitle('Edit', {exact: true})
			.click();

		await page.locator('.page-editor').waitFor();

		// Write text in editable

		await pageEditorPage.selectFragment(paragraphId);

		await pageEditorPage.selectEditable(paragraphId, 'element-text');

		const editable = pageEditorPage.getEditable({
			editableId: 'element-text',
			fragmentId: paragraphId,
		});

		await editable.click();

		const editor = editable.locator('[contenteditable="true"]');

		await editor.waitFor();

		await editor.click();

		// Clear current content and fill with new one

		await page.keyboard.press('ControlOrMeta+KeyA');

		// Check toolbar appears

		const toolbar = page.locator('.ck-toolbar', {
			hasText: 'Text alignment',
		});

		await toolbar.waitFor();

		await page.keyboard.press('Backspace');

		await page.keyboard.type('Papa');

		// Leave page while editing

		await page.getByLabel('Control Menu').locator('.lfr-back-link').click();

		// Go back to edit mode and check value was saved

		const editButton = page
			.getByLabel('Control Menu')
			.getByTitle('Edit', {exact: true});

		await editButton.waitFor();
		await editButton.click();

		await expect(page.getByText('Papa')).toBeVisible();
	}
);

test(
	'Font colors are kept when saving a rich text editable',
	{tag: ['@LPD-107921']},
	async ({apiHelpers, page, pageEditorPage, site}) => {
		const fragmentId = getRandomString();

		const editable = pageEditorPage.getEditable({
			editableId: 'element-text',
			fragmentId,
		});

		await test.step('Create a page with a paragraph fragment and go to edit mode', async () => {
			const fragment = getFragmentDefinition({
				id: fragmentId,
				key: 'BASIC_COMPONENT-paragraph',
			});

			const layout = await apiHelpers.headlessDelivery.createSitePage({
				pageDefinition: getPageDefinition([fragment]),
				siteId: site.id,
				title: getRandomString(),
			});

			await pageEditorPage.goto(layout, site.friendlyUrlPath);
		});

		await test.step('Apply a font color and a font background color to the text', async () => {
			await pageEditorPage.selectEditable(fragmentId, 'element-text');

			await editable.click();

			await editable.locator('[contenteditable="true"]').click();

			await page.keyboard.press('ControlOrMeta+KeyA');

			const toolbar = page.locator('.ck-toolbar', {
				hasText: 'Font Color',
			});

			await toolbar.waitFor();

			await toolbar.getByLabel('Font Color', {exact: true}).click();
			await page
				.locator('.ck-dropdown__panel-visible .ck-color-grid')
				.getByLabel('Red', {exact: true})
				.click();

			await toolbar
				.getByLabel('Font Background Color', {exact: true})
				.click();
			await page
				.locator('.ck-dropdown__panel-visible .ck-color-grid')
				.getByLabel('Yellow', {exact: true})
				.click();

			await page.keyboard.press('Escape');

			await pageEditorPage.waitForChangesSaved();
		});

		await test.step('Check that both colors survive the sanitization after a reload', async () => {
			await page.reload();

			const span = editable.locator('span[style]').first();

			await expect(span).toHaveCSS('color', 'rgb(230, 76, 76)');
			await expect(span).toHaveCSS(
				'background-color',
				'rgb(230, 230, 76)'
			);
		});
	}
);

test(
	'Value of editable field should be reset when the mapped content is missing',
	{
		tag: '@LPS-110462',
	},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Add web content

		const basicWebContentStructureId =
			await getBasicWebContentStructureId(apiHelpers);

		const basicWebContentTitle = getRandomString();

		const {articleId: basicWebContentId} =
			await apiHelpers.jsonWebServicesJournal.addWebContent({
				ddmStructureId: basicWebContentStructureId,
				groupId: site.id,
				titleMap: {en_US: basicWebContentTitle},
			});

		// Add content page

		const headingId = getRandomString();

		const headingDefinition = getFragmentDefinition({
			id: headingId,
			key: 'BASIC_COMPONENT-heading',
		});

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([headingDefinition]),
			siteId: site.id,
			title: getRandomString(),
		});

		// Go to edit mode and map web content

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		await pageEditorPage.selectEditable(headingId, 'element-text');

		await pageEditorPage.setMappedItem({
			entity: 'Web Content',
			entry: basicWebContentTitle,
			field: 'Title',
		});

		await expect(page.locator('.component-heading')).toHaveText(
			basicWebContentTitle
		);

		// Delete web content

		expect(
			await apiHelpers.jsonWebServicesJournal.moveArticleToTrash(
				site.id,
				basicWebContentId
			)
		).toHaveProperty('articleId');

		// Reload edit mode and assert

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		await expect(page.locator('.component-heading')).not.toHaveText(
			basicWebContentTitle
		);

		await expect(page.locator('.component-heading')).toHaveText(
			'Heading Example'
		);
	}
);

test(
	'It is not possible to select editables when multiselect is enabled',
	{
		tag: '@LPD-47348',
	},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Create a page with a Heading and a Card fragment

		const headingId = getRandomString();
		const headingDefinition = getFragmentDefinition({
			id: headingId,
			key: 'BASIC_COMPONENT-heading',
		});

		const cardId = getRandomString();
		const cardDefinition = getFragmentDefinition({
			id: cardId,
			key: 'BASIC_COMPONENT-card',
		});

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				headingDefinition,
				cardDefinition,
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		// Go to edit mode of page

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		// Go to Browser panel and expand Card

		await pageEditorPage.goToSidebarTab('Browser');

		await clickAndExpectToBeVisible({
			target: page.locator('.page-editor__page-structure__tree-node', {
				hasText: '02-title',
			}),
			trigger: page.locator('.page-editor__page-structure__tree-node', {
				hasText: 'Card',
			}),
		});

		// Select editable

		await clickAndExpectToBeVisible({
			target: page.locator('.breadcrumb-link', {
				hasText: '02-title',
			}),
			trigger: page.locator('.page-editor__page-structure__tree-node', {
				hasText: '02-title',
			}),
		});

		// Enable multiselect

		await page.keyboard.down('ControlOrMeta');

		// Check editable is deselected if we select the heading

		await clickAndExpectToBeVisible({
			target: page.locator('.page-editor__topper__title', {
				hasText: 'Heading',
			}),
			trigger: page.locator('.page-editor__page-structure__tree-node', {
				hasText: 'Heading',
			}),
		});

		await expect(
			page.locator('.breadcrumb-link', {hasText: '02-title'})
		).toBeHidden();

		await expect(page.getByText('2 Items Selected')).not.toBeVisible();

		// Now check parent is selected if trying to multiselect the editable

		await clickAndExpectToBeVisible({
			target: page.locator('.page-editor__topper__title', {
				hasText: 'Card',
			}),
			trigger: page.locator('.page-editor__page-structure__tree-node', {
				hasText: '02-title',
			}),
		});

		await expect(page.getByText('2 Items Selected')).toBeVisible();
	}
);

test(
	'Add an image to an editable and check that by default the image has the alt attribute empty',
	{
		tag: '@LPD-56399',
	},
	async ({apiHelpers, page, pageEditorPage, pageManagementSite}) => {

		// Create a page with a Paragraph fragment

		const paragraphId = getRandomString();
		const paragraphDefinition = getFragmentDefinition({
			id: paragraphId,
			key: 'BASIC_COMPONENT-paragraph',
		});

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([paragraphDefinition]),
			siteId: pageManagementSite.id,
			title: getRandomString(),
		});

		// Go to edit mode and add an image inside the paragraph

		await pageEditorPage.goto(layout, pageManagementSite.friendlyUrlPath);

		await pageEditorPage.selectEditable(paragraphId, 'element-text');

		const editable = pageEditorPage.getEditable({
			editableId: 'element-text',
			fragmentId: paragraphId,
		});

		await editable.click();

		await editable.locator('[contenteditable="true"]').click();

		const blockToolbarButton = page.locator('.ck-block-toolbar-button', {
			hasText: 'Add',
		});

		await blockToolbarButton.waitFor();

		await expect(blockToolbarButton).toHaveAttribute('draggable', 'false');

		await blockToolbarButton.click();

		const blockToolbar = page.locator('.ck-toolbar');

		await blockToolbar.waitFor();

		await chooseFileFromDocumentLibrary({
			fileName: 'balinese.jpg',
			page,
			trigger: blockToolbar.getByLabel('Image', {exact: true}),
			type: 'image',
		});

		// Check that the image has an empty alt

		const image = page.locator('.component-paragraph img');

		await expect(image).toHaveAttribute('alt', '');
	}
);

test(
	'Check the keyboard interactions inside the editor and the blur behavior',
	{
		tag: '@LPD-56399',
	},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Create a page with a Paragraph and Heading fragments

		const headingId = getRandomString();
		const headingDefinition = getFragmentDefinition({
			id: headingId,
			key: 'BASIC_COMPONENT-heading',
		});

		const paragraphId = getRandomString();
		const paragraphDefinition = getFragmentDefinition({
			id: paragraphId,
			key: 'BASIC_COMPONENT-paragraph',
		});

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				headingDefinition,
				paragraphDefinition,
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		// Pressing the key introduces line breaks and the escape key destroys
		// the editor for a rich text editable

		await pageEditorPage.selectEditable(paragraphId, 'element-text');

		const richTexteditable = pageEditorPage.getEditable({
			editableId: 'element-text',
			fragmentId: paragraphId,
		});

		await expect(richTexteditable.locator('p')).toHaveCount(1);

		await richTexteditable.click();

		let editor = richTexteditable.locator('[contenteditable="true"]');

		await editor.click();

		await page.keyboard.press('Enter');
		await page.keyboard.press('Enter');
		await page.keyboard.press('Escape');

		await expect(editor).not.toBeAttached();

		await expect(page.locator('.component-paragraph p')).toHaveCount(3);

		// Pressing the key does not introduce line breaks and clicking outside
		// the editor destroys the editor for a text editable

		await pageEditorPage.selectEditable(headingId, 'element-text');

		const texteditable = pageEditorPage.getEditable({
			editableId: 'element-text',
			fragmentId: headingId,
		});

		await expect(texteditable.locator('p')).toHaveCount(0);

		await texteditable.click();

		editor = texteditable.locator('[contenteditable="true"]');

		await editor.click();

		await page.keyboard.press('Enter');
		await page.keyboard.press('Enter');
		await page
			.locator('header.page-editor__disabled-area')
			.click({force: true});

		await expect(editor).not.toBeAttached();

		await expect(page.locator('.component-heading p')).toHaveCount(0);
	}
);

test(
	'Prevent the drag preview from appearing when dragging text inside the editor',
	{
		tag: '@LPD-56399',
	},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Create a page with a Paragraph fragment and select it

		const html =
			'<p><strong>List:</strong></p><ul><li><a href="option1Link">option1</a></li><li>option2</li><li>option3</li></ul>';

		const paragraphId = getRandomString();
		const paragraphDefinition = getFragmentDefinition({
			fragmentFields: [
				{
					id: 'element-text',
					value: {
						fragmentLink: {},
						text: {
							value_i18n: {
								en_US: html,
							},
						},
					},
				},
			],
			id: paragraphId,
			key: 'BASIC_COMPONENT-paragraph',
		});

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([paragraphDefinition]),
			siteId: site.id,
			title: getRandomString(),
		});

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		const editable = pageEditorPage.getEditable({
			editableId: 'element-text',
			fragmentId: paragraphId,
		});

		await editable.waitFor();

		const sidebarHeader = page
			.getByLabel('Components Panel')
			.locator('header');

		await expect(async () => {
			await page.keyboard.press('Escape');
			await page.mouse.up();
			await sidebarHeader.click({timeout: 1000});

			// Edit the editable

			await pageEditorPage.selectEditable(paragraphId, 'element-text');

			await editable.click({timeout: 1000});

			const editor = editable.locator('[contenteditable="true"]');

			await editor.waitFor({timeout: 2000});

			await editor.click({timeout: 1000});

			const paragraphFragment = page.locator('.component-paragraph');

			await expect(paragraphFragment).toHaveText(
				'List:option1option2option3',
				{timeout: 1000}
			);

			// Drag the selected text

			const option3 = page.getByText('option3');

			await option3.selectText({timeout: 1000});

			await expect(
				page.getByLabel('Editor contextual toolbar')
			).toBeVisible({
				timeout: 2000,
			});

			await option3.hover({timeout: 1000});

			await page.mouse.down();

			await sidebarHeader.hover({timeout: 1000});

			await page.waitForTimeout(3000);

			await expect(page.locator('.drag-preview')).not.toBeAttached({
				timeout: 1000,
			});
		}).toPass();
	}
);

test(
	'Mapping a link to an image editable does not shift it past its sibling',
	{tag: '@LPD-90335'},
	async ({apiHelpers, page, site}) => {

		// Create a custom fragment with an image editable followed by a sibling

		const customFragmentHtml = `
			<div class="link-mapping-order-fragment">
				<img 
					data-lfr-editable-id="link_editable" 
					data-lfr-editable-type="image" 
					src="data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII=" 
				/>
				<p class="sibling-paragraph">Sibling Element</p>
			</div>`;

		const {fragmentCollectionId} =
			await apiHelpers.jsonWebServicesFragmentCollection.addFragmentCollection(
				{
					groupId: site.id,
					name: getRandomString(),
				}
			);

		const fragmentEntryName = getRandomString();

		await apiHelpers.jsonWebServicesFragmentEntry.addFragmentEntry({
			fragmentCollectionId,
			groupId: site.id,
			html: customFragmentHtml,
			name: fragmentEntryName,
		});

		// Add a page that uses the fragment and maps the link

		const fragmentDefinition = getFragmentDefinition({
			fragmentFields: [
				{
					id: 'link_editable',
					value: {
						fragmentLink: {
							value: {
								href: {value: 'https://www.liferay.com'},
							},
						},
					},
				} as any,
			],
			id: getRandomString(),
			key: fragmentEntryName,
		});

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([fragmentDefinition]),
			siteId: site.id,
			title: getRandomString(),
		});

		// View the rendered page

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`);

		// The sibling paragraph must remain the last child of the fragment root

		const lastChildClass = await page
			.locator('.link-mapping-order-fragment')
			.evaluate((element) => element.lastElementChild?.className);

		expect(lastChildClass).toBe('sibling-paragraph');
	}
);

test(
	'Editing the title of a Card fragment does not add a paragraph inside the heading',
	{
		tag: '@LPD-116302',
	},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Create a content page with a Card fragment

		const cardId = getRandomString();

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				getFragmentDefinition({
					id: cardId,
					key: 'BASIC_COMPONENT-card',
				}),
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		// Edit the title

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		const title = getRandomString();

		await pageEditorPage.editTextEditable(cardId, '02-title', title);

		// Check the heading keeps the text without a paragraph

		const heading = page.locator('.component-card h2');

		await expect(heading).toHaveText(title);

		await expect(heading.locator('p')).toHaveCount(0);

		// Check the published page renders the same

		await pageEditorPage.publishPage();

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`);

		await expect(heading).toHaveText(title);

		await expect(heading.locator('p')).toHaveCount(0);
	}
);
