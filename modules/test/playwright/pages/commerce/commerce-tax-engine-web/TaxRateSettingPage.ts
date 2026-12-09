/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {FrameLocator, Locator, Page} from '@playwright/test';

export class TaxRateSettingPage {
	readonly amountSuffix: Locator;
	readonly frame: FrameLocator;
	readonly page: Page;

	constructor(page: Page) {
		this.frame = page
			.locator('div.fds-modal-body.modal-body-iframe')
			.frameLocator('iframe');
		this.amountSuffix = this.frame
			.locator('.input-group', {has: this.frame.getByLabel('Amount')})
			.locator('.input-group-text');
		this.page = page;
	}
}
