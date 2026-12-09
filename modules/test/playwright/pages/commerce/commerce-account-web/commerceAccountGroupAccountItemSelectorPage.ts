/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page} from '@playwright/test';

const PORTLET_ID = 'com_liferay_item_selector_web_portlet_ItemSelectorPortlet';

export class CommerceAccountGroupAccountItemSelectorPage {
	readonly image: (id: string) => Locator;
	readonly nameCells: Locator;
	readonly page: Page;

	constructor(page: Page) {
		this.image = (id: string) => page.locator(`img#${id}`);
		this.nameCells = page.locator('td.lfr-name-column');
		this.page = page;
	}

	async goto() {
		const urlSearchParams = new URLSearchParams();

		urlSearchParams.append('p_p_id', PORTLET_ID);
		urlSearchParams.append('p_p_lifecycle', '0');
		urlSearchParams.append('p_p_state', 'pop_up');
		urlSearchParams.append(
			`_${PORTLET_ID}_0_json`,
			JSON.stringify({desiredItemSelectorReturnTypes: 'uuid'})
		);
		urlSearchParams.append(
			`_${PORTLET_ID}_criteria`,
			'commerceaccountgroupaccount'
		);
		urlSearchParams.append(
			`_${PORTLET_ID}_itemSelectedEventName`,
			'selectAccount'
		);

		await this.page.goto(
			`/group/guest/~/control_panel/manage?${urlSearchParams.toString()}`
		);
	}
}
