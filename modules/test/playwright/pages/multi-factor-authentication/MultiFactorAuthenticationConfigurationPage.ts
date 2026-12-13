/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page, expect} from '@playwright/test';

import {clickAndExpectToBeVisible} from '../../utils/clickAndExpectToBeVisible';
import {InstanceSettingsPage} from '../configuration-admin-web/InstanceSettingsPage';

export class MultiFactorAuthenticationConfigurationPage {
	readonly actions: Locator;
	readonly enabledCheckBox: Locator;
	readonly instanceSettingsPage: InstanceSettingsPage;
	readonly page: Page;
	readonly resetDefaultValues: Locator;

	constructor(page: Page) {
		this.actions = page.getByRole('button', {name: 'Actions'});
		this.enabledCheckBox = page.getByLabel('Enabled');
		this.instanceSettingsPage = new InstanceSettingsPage(page);
		this.page = page;
		this.resetDefaultValues = page.getByText('Reset Default Values');
	}

	async enable() {
		await expect(this.enabledCheckBox).toBeVisible();

		await expect(async () => {
			await this.enabledCheckBox.check();

			await expect(this.enabledCheckBox).toBeChecked();
		}).toPass();

		await this.instanceSettingsPage.saveAndWaitForAlert();
	}

	async goto() {
		await this.instanceSettingsPage.goToInstanceSetting(
			'Multi-Factor Authentication',
			'Multi-Factor Authentication Configuration'
		);

		await expect(this.enabledCheckBox).toBeVisible();
	}

	async resetConfiguration() {
		if (await this.actions.isVisible()) {
			await clickAndExpectToBeVisible({
				autoClick: true,
				target: this.resetDefaultValues,
				trigger: this.actions,
			});

			await this.page
				.getByText('Success:Your request completed successfully.')
				.waitFor();
		}
	}
}
