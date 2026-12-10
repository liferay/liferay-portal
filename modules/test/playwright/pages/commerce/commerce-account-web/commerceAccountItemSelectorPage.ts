/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page} from '@playwright/test';

import {liferayConfig} from '../../../liferay.config';

const ITEM_SELECTOR_NAMESPACE =
	'_com_liferay_item_selector_web_portlet_ItemSelectorPortlet_';

export class CommerceAccountItemSelectorPage {
	readonly nameCell: (name: string) => Locator;
	readonly page: Page;

	constructor(page: Page) {
		this.nameCell = (name: string) =>
			page.locator('td.lfr-name-column').filter({hasText: name});
		this.page = page;
	}

	async goto() {
		const searchParams = new URLSearchParams({
			[`${ITEM_SELECTOR_NAMESPACE}0_json`]: JSON.stringify({
				desiredItemSelectorReturnTypes: 'uuid',
			}),
			[`${ITEM_SELECTOR_NAMESPACE}criteria`]: 'commerceaccount',
			[`${ITEM_SELECTOR_NAMESPACE}itemSelectedEventName`]:
				'selectAccount',
			p_p_id: 'com_liferay_item_selector_web_portlet_ItemSelectorPortlet',
			p_p_lifecycle: '0',
			p_p_state: 'pop_up',
		});

		await this.page.goto(
			`${liferayConfig.environment.baseUrl}/group/guest/~/control_panel/manage?${searchParams}`
		);
	}
}
