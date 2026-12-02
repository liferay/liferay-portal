/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page, expect} from '@playwright/test';

import {liferayConfig} from '../../../../liferay.config';
import POM from '../../../../utils/POM';
import {clickAndExpectToBeVisible} from '../../../../utils/clickAndExpectToBeVisible';
import {hoverAndExpectToBeVisible} from '../../../../utils/hoverAndExpectToBeVisible';
import {waitForAlert} from '../../../../utils/waitForAlert';

const PORTLET_NAME =
	'com_liferay_design_library_web_internal_portlet_DesignLibraryAdminPortlet';

const PORTLET_URL =
	`${liferayConfig.environment.baseUrl}/group/guest/~/control_panel/manage` +
	`?p_p_id=${PORTLET_NAME}`;

export class DesignLibrariesPage extends POM {
	readonly emptyStateContainer: Locator;
	readonly portletName = PORTLET_NAME;
	readonly resourcesTable: Locator;

	constructor(page: Page) {
		super(page, PORTLET_URL);

		this.emptyStateContainer = page.locator('.fds .c-empty-state');
		this.resourcesTable = page.locator(
			'.design-library-fds-wrapper--resources table'
		);
	}

	async addDesignLibrary({
		description,
		name,
	}: {
		description?: string;
		name: string;
	}) {
		await this.goto();

		await this.create({description, name});

		await waitForAlert(
			this.page,
			`Success:${name} was created successfully.`
		);

		await this.assertDesignLibraryBreadcrumb(name);
	}

	async assertDesignLibraryBreadcrumb(name: string) {
		const breadcrumb = this.page.getByRole('navigation', {
			name: 'Breadcrumb',
		});

		await expect(breadcrumb).toBeVisible();

		const links = breadcrumb.getByRole('link');

		await expect(links).toHaveCount(2);

		await expect(links.first()).toHaveText('Design Libraries');
		await expect(links.last()).toHaveText(name);
	}

	async clickAddAssetMenuItem(name: string) {
		await clickAndExpectToBeVisible({
			autoClick: true,
			target: this.page
				.locator('.dropdown-menu')
				.getByRole('menuitem', {name}),
			trigger: this.page.getByRole('button', {name: 'Add Asset'}),
		});
	}

	async clickAddAssetSubmenuItem(parentName: string, name: string) {
		const parentMenuItem = this.page.getByRole('menuitem', {
			exact: true,
			name: parentName,
		});

		await clickAndExpectToBeVisible({
			target: parentMenuItem,
			trigger: this.page.getByRole('button', {name: 'Add Asset'}),
		});

		await hoverAndExpectToBeVisible({
			autoClick: true,
			target: this.page
				.locator('.dropdown-menu')
				.getByRole('menuitem', {name}),
			trigger: parentMenuItem,
		});
	}

	async clickMoreActionsMenuItem(name: string) {
		await clickAndExpectToBeVisible({
			autoClick: true,
			target: this.page
				.locator('.dropdown-menu')
				.getByRole('menuitem', {name}),
			trigger: this.page.getByRole('button', {name: 'More Actions'}),
		});
	}

	async clickNewMenuItem(name: string) {
		await clickAndExpectToBeVisible({
			autoClick: true,
			target: this.page
				.locator('.dropdown-menu')
				.getByRole('menuitem', {name}),
			trigger: this.page.getByRole('button', {exact: true, name: 'New'}),
		});
	}

	async clickNewSubmenuItem({
		menuItem,
		submenuItem,
	}: {
		menuItem: string;
		submenuItem: string;
	}) {
		const parentMenuItem = this.page.getByRole('menuitem', {
			exact: true,
			name: menuItem,
		});

		await clickAndExpectToBeVisible({
			target: parentMenuItem,
			trigger: this.page.getByRole('button', {exact: true, name: 'New'}),
		});

		await hoverAndExpectToBeVisible({
			autoClick: true,
			target: this.page
				.locator('.dropdown-menu')
				.getByRole('menuitem', {name: submenuItem}),
			trigger: parentMenuItem,
		});
	}

	async clickRowActionsMenuItem(designLibraryName: string, name: string) {
		await clickAndExpectToBeVisible({
			autoClick: true,
			target: this.page
				.locator('.dropdown-menu')
				.getByRole('menuitem', {exact: true, name}),
			trigger: this.page
				.locator('table.table tbody tr', {hasText: designLibraryName})
				.first()
				.getByRole('button', {name: 'Actions'}),
		});
	}

	async create({
		description = '',
		name,
	}: {
		description?: string;
		name: string;
	}) {
		const creationModal = this.page.getByRole('dialog');

		await this.page
			.getByRole('button', {name: 'New Design Library'})
			.or(this.page.getByRole('button', {name: 'New'}))
			.click();

		await expect(creationModal).toBeVisible();

		await creationModal.getByLabel('Name').fill(name);

		await creationModal.getByLabel('Description').fill(description);

		const saveButton = creationModal.getByRole('button', {name: 'Save'});

		if (await saveButton.isEnabled()) {
			await saveButton.click();
		}
	}

	async createStyleBook(
		designLibraryName: string,
		styleBookName: string,
		baseThemeName?: string
	) {
		await this.goToDesignLibrary(designLibraryName);

		await this.clickAddAssetMenuItem('New Style Book');

		const modal = this.page.getByRole('dialog');

		await expect(modal).toBeVisible();

		if (baseThemeName) {
			await modal.getByLabel('Create Style Book For').click();

			const option = this.page.getByRole('option', {
				name: baseThemeName,
			});

			if ((await option.getAttribute('aria-selected')) === 'true') {
				await this.page.keyboard.press('Escape');
			}
			else {
				await option.click();
			}
		}

		await modal.getByLabel('Name').fill(styleBookName);

		await modal.getByRole('button', {name: 'Save'}).click();

		await expect(modal).toBeHidden();
		await expect(this.page).toHaveURL(/style_book.+edit/);

		await this.goToDesignLibrary(designLibraryName);
	}

	async delete(name: string) {
		await this.clickRowActionsMenuItem(name, 'Delete');

		await this.page.getByRole('button', {name: 'Delete'}).click();

		await waitForAlert(this.page, `${name} was successfully deleted.`);
	}

	async goToDesignLibrary(designLibraryName: string) {
		await this.goto();

		const designLibraryLink = this.page.getByRole('link', {
			name: designLibraryName,
		});

		await expect(designLibraryLink).toBeVisible();

		await designLibraryLink.click();
	}

	async goToPageTemplate(
		designLibraryName: string,
		pageTemplateCollectionName: string,
		pageTemplateName: string
	) {
		await this.goToPageTemplateCollection(
			designLibraryName,
			pageTemplateCollectionName
		);

		await this.page
			.locator('.card-type-asset')
			.filter({hasText: pageTemplateName})
			.locator('.card-title')
			.click();
	}

	async goToPageTemplateCollection(
		designLibraryName: string,
		pageTemplateCollectionName: string
	) {
		await this.goToDesignLibrary(designLibraryName);

		await this.page
			.getByRole('link', {exact: true, name: pageTemplateCollectionName})
			.click();
	}

	override async waitFor() {
		await this.page
			.locator('.data-set-content-wrapper')
			.waitFor({state: 'visible'});
	}
}
