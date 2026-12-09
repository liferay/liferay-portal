/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {loginTest} from '../../../fixtures/loginTest';
import {ApiHelpers} from '../../../helpers/ApiHelpers';
import {getRandomInt} from '../../../utils/getRandomInt';
import getRandomString from '../../../utils/getRandomString';
import {waitForAlert} from '../../../utils/waitForAlert';
import {structureBuilderPagesTest} from '../structure-builder/fixtures/structureBuilderPagesTest';
import {editFolderDefaultValuesPagesTest} from './fixtures/editFolderDefaultValuesPagesTest';

const BASIC_WEB_CONTENT_APPLICATION_NAME = 'cms/basic-web-contents';

const SPANISH = {label: 'es-ES', name: 'español (España)'};

const test = mergeTests(
	dataApiHelpersTest,
	editFolderDefaultValuesPagesTest,
	featureFlagsTest({'LPD-112761': {enabled: true}}),
	loginTest(),
	structureBuilderPagesTest
);

async function addFolder({
	apiHelpers,
	defaultValues = [],
	parentObjectEntryFolderExternalReferenceCode = 'L_CONTENTS',
	title = getRandomString(),
}: {
	apiHelpers: ApiHelpers;
	defaultValues?: {name: string; type: string; value: object}[];
	parentObjectEntryFolderExternalReferenceCode?: string;
	title?: string;
}) {
	const folder = await apiHelpers.objectFolder.createObjectEntryFolder({
		parentObjectEntryFolderExternalReferenceCode,
		scopeKey: 'Default',
		title,
	});

	if (defaultValues.length) {
		await apiHelpers.post('/o/cms/default-values/scopes/Default', {
			data: JSON.stringify({
				classExternalReferenceCode: folder.externalReferenceCode,
				className: 'com.liferay.object.model.ObjectEntryFolder',
				defaultValues: JSON.stringify(defaultValues),
			}),
		});
	}

	return folder;
}

test(
	'Apply the default values of a folder to the entries inside',
	{tag: '@LPD-117082'},
	async ({apiHelpers, editFolderDefaultValuesPage, page}) => {
		const folder = await addFolder({
			apiHelpers,
			defaultValues: [
				{name: 'title', type: 'Text', value: {en_US: 'Default title'}},
			],
		});

		const objectEntries = await Promise.all(
			['Default title', 'Custom title'].map((title) =>
				apiHelpers.objectEntry.postObjectEntry(
					{
						objectEntryFolderExternalReferenceCode:
							folder.externalReferenceCode,
						title,
					},
					BASIC_WEB_CONTENT_APPLICATION_NAME,
					'Default'
				)
			)
		);

		const {titleInput} = editFolderDefaultValuesPage;

		for (const {overrideAll, title, titles} of [
			{
				overrideAll: false,
				title: 'New title',
				titles: ['New title', 'Custom title'],
			},
			{
				overrideAll: true,
				title: 'Newest title',
				titles: ['Newest title', 'Newest title'],
			},
		]) {
			await test.step(`Apply ${title} to ${overrideAll ? 'all the values' : 'the matching values'}`, async () => {
				await editFolderDefaultValuesPage.goto(folder.title);

				await editFolderDefaultValuesPage.gotoDefaultValues();

				await titleInput.fill(title);

				await editFolderDefaultValuesPage.applyToItems({overrideAll});

				await waitForAlert(
					page,
					`Success:${folder.title} was updated successfully.`
				);

				await expect(async () => {
					const objectEntryTitles = await Promise.all(
						objectEntries.map(async ({id}) => {
							const {title: objectEntryTitle} =
								await apiHelpers.objectEntry.getObjectEntryById(
									BASIC_WEB_CONTENT_APPLICATION_NAME,
									String(id)
								);

							return objectEntryTitle;
						})
					);

					expect(objectEntryTitles).toEqual(titles);
				}).toPass({timeout: 60000});
			});
		}
	}
);

test(
	'Add and remove the fields of a folder',
	{tag: '@LPD-118576'},
	async ({apiHelpers, editFolderDefaultValuesPage, page}) => {
		const parentFolder = await addFolder({
			apiHelpers,
			defaultValues: [
				{name: 'title', type: 'Text', value: {en_US: 'Parent title'}},
			],
		});
		const folder = await addFolder({
			apiHelpers,
			parentObjectEntryFolderExternalReferenceCode:
				parentFolder.externalReferenceCode,
		});

		const {
			addFieldButton,
			addFieldsModal,
			removeFieldModal,
			saveButton,
			subtitleInput,
			titleInput,
			unsavedChanges,
		} = editFolderDefaultValuesPage;

		const inheritedRow =
			editFolderDefaultValuesPage.inheritedRow('Parent title');

		await test.step('Add two fields', async () => {
			await editFolderDefaultValuesPage.goto(folder.title, {
				parentFolderTitle: parentFolder.title,
			});

			await editFolderDefaultValuesPage.gotoDefaultValues();

			await expect(titleInput).toBeHidden();
			await expect(subtitleInput).toBeHidden();

			await editFolderDefaultValuesPage.addFields(['Subtitle', 'Title']);

			await waitForAlert(
				page,
				`Success:2 fields were added to ${folder.title}.`
			);

			await expect(titleInput).toHaveValue('Parent title');
			await expect(subtitleInput).toHaveValue('');
			await expect(inheritedRow).toBeHidden();
		});

		await test.step('Check the added fields in the Add Fields modal', async () => {
			await addFieldButton.click();

			const titleCheckbox = addFieldsModal.getByRole('checkbox', {
				exact: true,
				name: 'Title',
			});

			await expect(titleCheckbox).toBeChecked();
			await expect(titleCheckbox).toBeDisabled();
			await expect(
				addFieldsModal.getByRole('row', {name: /^Title /})
			).toContainText('Already Added');

			await addFieldsModal
				.getByRole('button', {exact: true, name: 'Cancel'})
				.click();

			await addFieldsModal.waitFor({state: 'hidden'});
		});

		await test.step('Save the fields', async () => {
			await subtitleInput.fill('Folder subtitle');

			await saveButton.click();

			await waitForAlert(
				page,
				`Success:${folder.title} was updated successfully.`
			);

			await editFolderDefaultValuesPage.goto(folder.title, {
				parentFolderTitle: parentFolder.title,
			});

			await editFolderDefaultValuesPage.gotoDefaultValues();

			await expect(titleInput).toHaveValue('Parent title');
			await expect(subtitleInput).toHaveValue('Folder subtitle');
		});

		await test.step('Remove a field that a parent folder sets', async () => {
			await editFolderDefaultValuesPage.removeButton('Title').click();

			await expect(removeFieldModal).toContainText('Remove Title Field?');
			await expect(removeFieldModal).toContainText(
				`New entries will get the default of ${parentFolder.title}.`
			);

			await removeFieldModal
				.getByRole('button', {exact: true, name: 'Remove'})
				.click();

			await expect(titleInput).toBeHidden();
			await expect(inheritedRow).toBeVisible();
			await expect(unsavedChanges).toContainText('Title: Removed');
		});

		await test.step('Remove a field that no parent folder sets', async () => {
			await editFolderDefaultValuesPage.removeButton('Subtitle').click();

			await expect(removeFieldModal).toContainText(
				'New entries will not get a default Subtitle.'
			);

			await removeFieldModal
				.getByRole('button', {exact: true, name: 'Remove'})
				.click();

			await expect(subtitleInput).toBeHidden();
			await expect(unsavedChanges).toContainText('Subtitle: Removed');
		});
	}
);

test(
	'Apply the default values of the folders to new entries',
	{tag: '@LPD-117081'},
	async ({apiHelpers, editFolderDefaultValuesPage, structureBuilderPage}) => {
		const structureLabel = `Structure${getRandomInt()}`;

		await test.step('Create a structure with a rich text description', async () => {
			await structureBuilderPage.goToCreateStructure();

			await structureBuilderPage.changeStructureSettings({
				label: structureLabel,
				name: structureLabel,
			});

			await structureBuilderPage.addField('Rich Text');

			await structureBuilderPage.changeFieldSettings({
				label: 'Description',
				name: 'description',
			});

			await structureBuilderPage.saveStructure();

			await structureBuilderPage.publishStructure();
		});

		const folder1 = await addFolder({
			apiHelpers,
			defaultValues: [
				{name: 'title', type: 'Text', value: {en_US: 'Folder 1 title'}},
			],
		});
		const folder2 = await addFolder({
			apiHelpers,
			defaultValues: [
				{
					name: 'description',
					type: 'RichText',
					value: {en_US: 'Folder 2 description'},
				},
			],
			parentObjectEntryFolderExternalReferenceCode:
				folder1.externalReferenceCode,
		});
		const folder3 = await addFolder({
			apiHelpers,
			defaultValues: [
				{
					name: 'description',
					type: 'RichText',
					value: {en_US: 'Folder 3 description'},
				},
				{name: 'title', type: 'Text', value: {en_US: 'Folder 3 title'}},
			],
			parentObjectEntryFolderExternalReferenceCode:
				folder1.externalReferenceCode,
		});

		const {contentDescriptionEditor, contentTitleInput} =
			editFolderDefaultValuesPage;

		for (const {description, folderTitles, title} of [
			{
				description: '',
				folderTitles: [folder1.title],
				title: 'Folder 1 title',
			},
			{
				description: 'Folder 2 description',
				folderTitles: [folder1.title, folder2.title],
				title: 'Folder 1 title',
			},
			{
				description: 'Folder 3 description',
				folderTitles: [folder1.title, folder3.title],
				title: 'Folder 3 title',
			},
		]) {
			await test.step(`Create an entry in ${folderTitles.at(-1)}`, async () => {
				await editFolderDefaultValuesPage.gotoFolder(folderTitles);

				await editFolderDefaultValuesPage.assetsPage.createContent(
					structureLabel
				);

				await expect(contentTitleInput).toHaveValue(title);
				await expect(contentDescriptionEditor).toHaveText(description);
			});
		}
	}
);

test(
	'Inherit the default values of a parent folder',
	{tag: '@LPD-117081'},
	async ({apiHelpers, editFolderDefaultValuesPage}) => {
		const parentFolder = await addFolder({
			apiHelpers,
			defaultValues: [
				{name: 'title', type: 'Text', value: {en_US: 'Parent title'}},
			],
		});
		const folder = await addFolder({
			apiHelpers,
			parentObjectEntryFolderExternalReferenceCode:
				parentFolder.externalReferenceCode,
		});

		const {titleInput, unsavedChanges} = editFolderDefaultValuesPage;

		const inheritedRow =
			editFolderDefaultValuesPage.inheritedRow('Parent title');

		await test.step('Check the inherited default value', async () => {
			await editFolderDefaultValuesPage.goto(folder.title, {
				parentFolderTitle: parentFolder.title,
			});

			await editFolderDefaultValuesPage.gotoDefaultValues();

			await expect(inheritedRow).toContainText('Title');
			await expect(inheritedRow).toContainText(parentFolder.title);
			await expect(titleInput).toBeHidden();
		});

		await test.step('Open the parent folder and go back', async () => {
			await editFolderDefaultValuesPage
				.inheritedSourceLink('Parent title', parentFolder.title)
				.click();

			await editFolderDefaultValuesPage
				.editFolderHeading(parentFolder.title)
				.waitFor();

			await expect(titleInput).toHaveValue('Parent title');

			await editFolderDefaultValuesPage.backButton.click();

			await editFolderDefaultValuesPage
				.editFolderHeading(folder.title)
				.waitFor();

			await expect(inheritedRow).toBeVisible();
		});

		await test.step('Add the inherited default value to the folder', async () => {
			await editFolderDefaultValuesPage
				.addToThisFolderButton('Parent title')
				.click();

			await expect(inheritedRow).toBeHidden();
			await expect(titleInput).toHaveValue('Parent title');
			await expect(unsavedChanges).toContainText('Title: Added');

			await titleInput.fill('');

			await expect(titleInput).toBeVisible();
			await expect(inheritedRow).toBeHidden();
		});

		await test.step('Remove it from the folder', async () => {
			await editFolderDefaultValuesPage.removeField('Title');

			await expect(inheritedRow).toBeVisible();
			await expect(titleInput).toBeHidden();
			await expect(unsavedChanges).toContainText('Nothing changed yet.');
		});
	}
);

test(
	'Keep the general and default values changes together',
	{tag: '@LPD-117081'},
	async ({apiHelpers, editFolderDefaultValuesPage, page}) => {
		const folder = await addFolder({apiHelpers});

		const {nameInput, titleInput, unsavedChanges} =
			editFolderDefaultValuesPage;

		const newFolderTitle = getRandomString();

		await test.step('Change the name and a default value', async () => {
			await editFolderDefaultValuesPage.goto(folder.title);

			await nameInput.fill(newFolderTitle);

			await editFolderDefaultValuesPage.gotoDefaultValues();

			await editFolderDefaultValuesPage.addFields(['Title']);

			await titleInput.fill('Default title');

			await expect(unsavedChanges).toContainText('Name: Value Changed');
			await expect(unsavedChanges).toContainText('Title: Added');
		});

		await test.step('Check the name after switching back', async () => {
			await editFolderDefaultValuesPage.gotoGeneral();

			await expect(nameInput).toHaveValue(newFolderTitle);
		});

		await test.step('Save both', async () => {
			await editFolderDefaultValuesPage.saveButton.click();

			await waitForAlert(
				page,
				`Success:${newFolderTitle} was updated successfully.`
			);

			await editFolderDefaultValuesPage.goto(newFolderTitle);

			await editFolderDefaultValuesPage.gotoDefaultValues();

			await expect(titleInput).toHaveValue('Default title');
		});
	}
);

test(
	'Set the default values of a folder in two languages',
	{tag: '@LPD-117081'},
	async ({apiHelpers, editFolderDefaultValuesPage, page}) => {
		const folder = await addFolder({apiHelpers});

		const {subtitleInput, titleInput, unsavedChanges} =
			editFolderDefaultValuesPage;

		await test.step('Set the default values in the default language', async () => {
			await editFolderDefaultValuesPage.goto(folder.title);

			await editFolderDefaultValuesPage.gotoDefaultValues();

			await expect(unsavedChanges).toContainText('Nothing changed yet.');

			await editFolderDefaultValuesPage.addFields(['Subtitle', 'Title']);

			await titleInput.fill('Default title');
			await subtitleInput.fill('Default subtitle');
		});

		await test.step('Set the title in a second language', async () => {
			await editFolderDefaultValuesPage.selectLanguage(SPANISH);

			await expect(titleInput).toHaveValue('');
			await expect(titleInput).toHaveAttribute(
				'placeholder',
				'Default title'
			);

			await titleInput.fill('Título predeterminado');

			await expect(unsavedChanges).toContainText('Title: Added');
			await expect(unsavedChanges).toContainText('Subtitle: Added');
		});

		await test.step('Save', async () => {
			await editFolderDefaultValuesPage.saveButton.click();

			await waitForAlert(
				page,
				`Success:${folder.title} was updated successfully.`
			);
		});

		await test.step('Check the saved default values', async () => {
			await editFolderDefaultValuesPage.goto(folder.title);

			await editFolderDefaultValuesPage.gotoDefaultValues();

			await expect(titleInput).toHaveValue('Default title');
			await expect(subtitleInput).toHaveValue('Default subtitle');
			await expect(unsavedChanges).toContainText('Nothing changed yet.');

			await editFolderDefaultValuesPage.selectLanguage(SPANISH);

			await expect(titleInput).toHaveValue('Título predeterminado');
		});
	}
);

test(
	'Update the default values of a parent folder from a subfolder',
	{tag: '@LPD-117081'},
	async ({apiHelpers, editFolderDefaultValuesPage, page}) => {
		const parentFolder = await addFolder({
			apiHelpers,
			defaultValues: [
				{name: 'title', type: 'Text', value: {en_US: 'Parent title'}},
			],
		});
		const folder = await addFolder({
			apiHelpers,
			parentObjectEntryFolderExternalReferenceCode:
				parentFolder.externalReferenceCode,
		});

		const {saveButton, titleInput, unsavedChanges} =
			editFolderDefaultValuesPage;

		await test.step('Change the default value in the parent folder', async () => {
			await editFolderDefaultValuesPage.goto(folder.title, {
				parentFolderTitle: parentFolder.title,
			});

			await editFolderDefaultValuesPage.gotoDefaultValues();

			await editFolderDefaultValuesPage
				.inheritedSourceLink('Parent title', parentFolder.title)
				.click();

			await editFolderDefaultValuesPage
				.editFolderHeading(parentFolder.title)
				.waitFor();

			await titleInput.fill('Updated parent title');

			await expect(unsavedChanges).toContainText('Title: Value Changed');

			await saveButton.click();

			await waitForAlert(
				page,
				`Success:${parentFolder.title} was updated successfully.`
			);
		});

		await test.step('Check the updated value in the subfolder and save it', async () => {
			await editFolderDefaultValuesPage
				.editFolderHeading(folder.title)
				.waitFor();

			await expect(
				editFolderDefaultValuesPage.inheritedRow('Updated parent title')
			).toContainText(parentFolder.title);

			await saveButton.click();

			await waitForAlert(
				page,
				`Success:${folder.title} was updated successfully.`
			);
		});
	}
);

test(
	'Show the subfolders and entries inside a folder',
	{tag: '@LPD-118575'},
	async ({apiHelpers, editFolderDefaultValuesPage}) => {
		const folder = await addFolder({
			apiHelpers,
			defaultValues: [
				{name: 'title', type: 'Text', value: {en_US: 'Default title'}},
			],
		});
		const subfolder = await addFolder({
			apiHelpers,
			parentObjectEntryFolderExternalReferenceCode:
				folder.externalReferenceCode,
		});
		const nestedSubfolder = await addFolder({
			apiHelpers,
			parentObjectEntryFolderExternalReferenceCode:
				subfolder.externalReferenceCode,
		});

		for (const {externalReferenceCode} of [
			folder,
			subfolder,
			nestedSubfolder,
		]) {
			await apiHelpers.objectEntry.postObjectEntry(
				{
					objectEntryFolderExternalReferenceCode:
						externalReferenceCode,
					title: getRandomString(),
				},
				BASIC_WEB_CONTENT_APPLICATION_NAME,
				'Default'
			);
		}

		const {applyModal, folderSummary} = editFolderDefaultValuesPage;

		await test.step('Check the counts in the folder summary', async () => {
			await editFolderDefaultValuesPage.goto(folder.title);

			await expect(folderSummary).toContainText(/Subfolders\s*2/);
			await expect(folderSummary).toContainText(/Entries\s*3/);
		});

		await test.step('Check the count in the apply button', async () => {
			await editFolderDefaultValuesPage.openApplyModal();

			await expect(
				applyModal.getByRole('button', {name: 'Apply to 3 Items'})
			).toBeEnabled();
		});
	}
);
