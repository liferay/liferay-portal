/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page} from '@playwright/test';

import {liferayConfig} from '../../../../../liferay.config';

const NAMESPACE = '_com_liferay_item_selector_web_portlet_ItemSelectorPortlet_';

export class CommerceAccountGroupItemSelectorPage {
	readonly page: Page;

	constructor(page: Page) {
		this.page = page;
	}

	accountGroupCell(name: string): Locator {
		return this.page.getByRole('cell', {exact: true, name});
	}

	async goto(keywords: string) {
		const searchParams = new URLSearchParams({
			[`${NAMESPACE}0_json`]: JSON.stringify({
				desiredItemSelectorReturnTypes: 'uuid',
			}),
			[`${NAMESPACE}criteria`]: 'commerceaccountgroup',
			[`${NAMESPACE}itemSelectedEventName`]: 'selectAccountGroup',
			[`${NAMESPACE}keywords`]: keywords,
			p_p_id: 'com_liferay_item_selector_web_portlet_ItemSelectorPortlet',
			p_p_lifecycle: '0',
			p_p_state: 'pop_up',
		});

		await this.page.goto(
			`${liferayConfig.environment.baseUrl}/group/guest/~/control_panel/manage?${searchParams}`
		);
	}
}
