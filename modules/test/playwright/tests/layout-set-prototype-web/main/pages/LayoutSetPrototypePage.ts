/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page, expect} from '@playwright/test';

import {liferayConfig} from '../../../../liferay.config';
import {clickAndExpectToBeVisible} from '../../../../utils/clickAndExpectToBeVisible';
import {reloadUntilVisible} from '../../../../utils/reloadUntilVisible';
import {waitForAlert} from '../../../../utils/waitForAlert';

export class LayoutSetPrototypePage {
	readonly activateMenuItem: Locator;
	readonly addLink: Locator;
	readonly deactivateMenuItem: Locator;
	readonly deleteMenuItem: Locator;
	readonly descriptionBox: Locator;
	readonly executeSyncMenuItem: Locator;
	readonly homePageLink: Locator;
	readonly nameBox: Locator;
	readonly notificationsButton: Locator;
	readonly page: Page;
	readonly saveButton: Locator;

	constructor(page: Page) {
		this.page = page;

		this.activateMenuItem = page.getByRole('menuitem', {name: 'Activate'});
		this.addLink = page.getByRole('link', {name: 'Add'});
		this.deactivateMenuItem = page.getByRole('menuitem', {
			name: 'Deactivate',
		});
		this.deleteMenuItem = page.getByRole('menuitem', {name: 'Delete'});
		this.descriptionBox = page.getByPlaceholder('Description');
		this.executeSyncMenuItem = page.getByRole('menuitem', {
			name: 'Execute Site Template Sync',
		});
		this.homePageLink = page.getByLabel('Home', {exact: true});
		this.nameBox = page.getByPlaceholder('Name');
		this.notificationsButton = page.getByLabel('New Notification');
		this.saveButton = page.getByRole('button', {name: 'Save'});
	}

	async activateSiteTemplate(templateName: string) {
		await clickAndExpectToBeVisible({
			target: this.activateMenuItem,
			trigger: this.rowActions(templateName),
		});

		await this.activateMenuItem.click();
	}

	async addSiteTemplate(templateName: string, description?: string) {
		await this.addLink.click();
		await this.nameBox.click();
		await this.nameBox.fill(templateName);

		if (description) {
			await this.descriptionBox.fill(description);
		}

		await this.saveButton.click();
	}

	async checkIfWebContentAddedToHome(
		siteName: string,
		webContentBody: string
	) {
		await this.page.goto(
			liferayConfig.environment.baseUrl + `/web/${siteName}`
		);
		const myLocator = this.page.getByRole('link', {
			name: `Go to ${siteName}`,
		});
		await reloadUntilVisible({
			myLocator,
			page: this.page,
		});
		await this.page
			.getByText(webContentBody)
			.waitFor({state: 'visible', timeout: 3000});
		await this.page.getByText(webContentBody).isVisible();
	}

	async checkIfWebContentAdded(
		siteName: string,
		webContentName: string,
		webContentBody: string
	) {
		await this.page.goto(
			liferayConfig.environment.baseUrl + `/group/${siteName}`
		);
		const myLocator = this.page.getByText(webContentName);
		await reloadUntilVisible({
			myLocator,
			page: this.page,
		});
		await this.page
			.getByRole('menuitem', {name: webContentName})
			.waitFor({state: 'visible'});
		await this.page.getByRole('menuitem', {name: webContentName}).click();
		await this.page.getByText(webContentBody).waitFor({state: 'visible'});
		await this.page.getByText(webContentBody).isVisible();
	}

	async deactivateSiteTemplate(templateName: string) {
		await clickAndExpectToBeVisible({
			target: this.deactivateMenuItem,
			trigger: this.rowActions(templateName),
		});

		this.page.once('dialog', (dialog) => dialog.accept());

		await this.deactivateMenuItem.click();
	}

	async deleteSiteTemplate(templateName: string) {
		await clickAndExpectToBeVisible({
			target: this.deleteMenuItem,
			trigger: this.rowActions(templateName),
		});

		this.page.once('dialog', (dialog) => dialog.accept());

		await this.deleteMenuItem.click();
	}

	async deleteSiteTemplatesInBulk(templateNames: string[]) {
		for (const templateName of templateNames) {
			await this.page
				.locator('tr', {hasText: templateName})
				.getByRole('checkbox')
				.check();
		}

		this.page.once('dialog', (dialog) => dialog.accept());

		await this.page.getByRole('button', {name: 'Delete'}).click();
	}

	async editSiteTemplateSettings(
		layoutSetPrototypeId: string,
		{
			active,
			description,
			name,
		}: {active?: boolean; description?: string; name?: string}
	) {
		await this.page.goto(
			`/group/template-${layoutSetPrototypeId}/~/control_panel/manage?p_p_id=com_liferay_layout_set_prototype_web_portlet_SiteTemplateSettingsPortlet`
		);

		if (active !== undefined) {
			const activeCheckbox = this.page.locator('input[name$="_active"]');

			if ((await activeCheckbox.isChecked()) !== active) {
				await this.page.locator('label', {has: activeCheckbox}).click();
			}

			await expect(activeCheckbox).toBeChecked({checked: active});
		}

		if (description !== undefined) {
			await this.descriptionBox.fill(description);
		}

		if (name !== undefined) {
			await this.nameBox.fill(name);
		}

		await this.saveButton.click();

		await waitForAlert(this.page);
	}

	async executeSync(templateName: string) {
		await clickAndExpectToBeVisible({
			target: this.executeSyncMenuItem,
			trigger: this.rowActions(templateName),
		});

		await this.executeSyncMenuItem.click();

		await this.page
			.getByRole('button', {exact: true, name: 'Sync'})
			.click();

		await this.page
			.getByRole('dialog')
			.getByRole('button', {name: 'Sync Sites'})
			.click();

		await expect(
			this.page.getByText(
				`The sync of the site template ${templateName} started. You will receive a notification when the process is complete.`
			)
		).toBeVisible();
	}

	async executeSyncAndWaitForSuccess(templateName: string) {
		await this.executeSync(templateName);

		await this.waitForSyncSuccessNotification(templateName);
	}

	async getSiteTemplateUrl(templateName: string) {
		return await this.page.getByText(templateName).getAttribute('href');
	}

	async goto() {
		await this.page.goto(
			'/group/guest/~/control_panel/manage?p_p_id=com_liferay_layout_set_prototype_web_portlet_LayoutSetPrototypePortlet&_com_liferay_layout_set_prototype_web_portlet_LayoutSetPrototypePortlet_displayStyle=list'
		);
	}

	rowActions(templateName: string): Locator {
		return this.page
			.locator('tr', {hasText: templateName})
			.getByLabel('Actions');
	}

	async waitForSyncSuccessNotification(templateName: string) {
		await expect(async () => {
			await this.page.reload();

			await this.notificationsButton.click({timeout: 100});

			await expect(
				this.page.getByText(
					`The sync of the site template ${templateName} finished successfully.`,
					{exact: true}
				)
			).toBeVisible({timeout: 100});
		}).toPass();
	}
}
