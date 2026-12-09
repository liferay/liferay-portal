/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page, expect} from '@playwright/test';

import {AssetsPage} from '../../main/pages/AssetsPage';
import {FolderPage} from '../../main/pages/FolderPage';

export class EditFolderDefaultValuesPage {
	readonly addFieldButton: Locator;
	readonly addFieldsModal: Locator;
	readonly applyModal: Locator;
	readonly assetsPage: AssetsPage;
	readonly backButton: Locator;
	readonly contentDescriptionEditor: Locator;
	readonly contentTitleInput: Locator;
	readonly folderPage: FolderPage;
	readonly folderSummary: Locator;
	readonly languagePicker: Locator;
	readonly nameInput: Locator;
	readonly page: Page;
	readonly removeFieldModal: Locator;
	readonly saveButton: Locator;
	readonly subtitleInput: Locator;
	readonly titleInput: Locator;
	readonly unsavedChanges: Locator;
	readonly verticalNav: Locator;

	constructor(page: Page) {
		this.addFieldButton = page.getByRole('button', {
			exact: true,
			name: 'Add Field',
		});
		this.addFieldsModal = page.getByRole('dialog', {name: 'Add Fields'});
		this.applyModal = page.getByRole('dialog');
		this.assetsPage = new AssetsPage(page);
		this.backButton = page.getByRole('button', {exact: true, name: 'Back'});
		this.contentDescriptionEditor = page.getByRole('textbox', {
			name: /^Description/,
		});
		this.contentTitleInput = page.getByRole('textbox', {
			exact: true,
			name: 'Title',
		});
		this.folderPage = new FolderPage(page);
		this.folderSummary = page.locator('section', {
			has: page.getByRole('heading', {name: 'Inside This Folder'}),
		});
		this.languagePicker = page.getByRole('combobox');
		this.nameInput = page.getByRole('textbox', {name: /^Name/});
		this.page = page;
		this.removeFieldModal = page.getByRole('alertdialog');
		this.saveButton = page.getByRole('button', {exact: true, name: 'Save'});
		this.subtitleInput = page.getByLabel('Subtitle', {exact: true});
		this.titleInput = page.getByLabel('Title', {exact: true});
		this.unsavedChanges = page.locator('section', {
			has: page.getByRole('heading', {name: 'Unsaved Changes'}),
		});
		this.verticalNav = page.getByTestId('cms-vertical-nav');
	}

	async addFields(fieldLabels: string[]) {
		await expect(async () => {
			await this.addFieldButton.click({timeout: 2000});

			await this.addFieldsModal.waitFor({timeout: 2000});
		}).toPass({timeout: 10000});

		for (const fieldLabel of fieldLabels) {
			await this.addFieldsModal
				.getByRole('checkbox', {exact: true, name: fieldLabel})
				.check();
		}

		await this.addFieldsModal
			.getByRole('button', {name: /^Add (Field|\d+ Fields)$/})
			.click();

		await this.addFieldsModal.waitFor({state: 'hidden'});
	}

	addToThisFolderButton(value: string) {
		return this.inheritedRow(value).getByRole('button', {
			name: 'Add to This Folder',
		});
	}

	async applyToItems({overrideAll}: {overrideAll: boolean}) {
		await this.openApplyModal();

		if (overrideAll) {
			await this.applyModal
				.getByLabel('All Values, Including Overridden Ones')
				.check();
		}

		await this.applyModal
			.getByRole('button', {name: /^Apply to \d+ Items?$/})
			.click();
	}

	editFolderHeading(folderTitle: string) {
		return this.page.getByRole('heading', {name: `Edit ${folderTitle}`});
	}

	async openApplyModal() {
		await expect(async () => {
			await this.page
				.getByRole('button', {exact: true, name: 'More Options'})
				.click({timeout: 2000});

			await this.page
				.getByRole('menuitem', {name: 'Save and Apply to Items'})
				.click({timeout: 2000});

			await this.applyModal.waitFor({timeout: 2000});
		}).toPass({timeout: 10000});
	}

	async goto(
		folderTitle: string,
		{
			parentFolderTitle,
			spaceName = 'Default',
		}: {parentFolderTitle?: string; spaceName?: string} = {}
	) {
		await this.gotoFolder(
			parentFolderTitle ? [parentFolderTitle] : [],
			spaceName
		);

		await this.folderPage.clickOption(folderTitle, 'Edit');

		await this.editFolderHeading(folderTitle).waitFor();
	}

	async gotoDefaultValues() {
		await expect(async () => {
			await this.verticalNav
				.getByText('Default Values', {exact: true})
				.click({timeout: 2000});

			await this.page
				.getByRole('heading', {exact: true, name: 'Default Values'})
				.waitFor({timeout: 2000});
		}).toPass({timeout: 10000});
	}

	async gotoFolder(folderTitles: string[], spaceName: string = 'Default') {
		await this.assetsPage.gotoSpaceContents(spaceName);

		for (const folderTitle of folderTitles) {
			const folderRow = this.page.getByRole('row', {name: folderTitle});

			await expect(async () => {
				await folderRow
					.getByRole('link', {name: folderTitle})
					.click({timeout: 2000});

				await expect(folderRow).toBeHidden({timeout: 2000});
			}).toPass({timeout: 10000});
		}
	}

	async gotoGeneral() {
		await expect(async () => {
			await this.verticalNav
				.getByText('General', {exact: true})
				.click({timeout: 2000});

			await this.nameInput.waitFor({timeout: 2000});
		}).toPass({timeout: 10000});
	}

	inheritedRow(value: string) {
		return this.page.getByRole('row', {name: value});
	}

	inheritedSourceLink(value: string, folderTitle: string) {
		return this.inheritedRow(value).getByRole('link', {name: folderTitle});
	}

	removeButton(fieldLabel: string) {
		return this.page.getByRole('button', {name: `Remove ${fieldLabel}`});
	}

	async removeField(fieldLabel: string) {
		await this.removeButton(fieldLabel).click();

		await this.removeFieldModal
			.getByRole('button', {exact: true, name: 'Remove'})
			.click();

		await this.removeFieldModal.waitFor({state: 'hidden'});
	}

	async selectLanguage({label, name}: {label: string; name: string}) {
		await expect(async () => {
			await this.languagePicker.click({timeout: 2000});

			await this.page
				.getByRole('option', {name: `${name} language:`})
				.click({timeout: 2000});

			await expect(this.languagePicker).toContainText(label, {
				timeout: 2000,
			});
		}).toPass({timeout: 10000});
	}
}
