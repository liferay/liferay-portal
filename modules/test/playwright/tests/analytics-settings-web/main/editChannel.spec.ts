/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {loginTest} from '../../../fixtures/loginTest';

const test = mergeTests(loginTest());

test(
	'Sites to sync heading shows the channel name as text',
	{tag: '@LPD-119241'},
	async ({page}) => {
		const channelName = '<i>Channel</i>';

		const namespace =
			'_com_liferay_configuration_admin_web_portlet_InstanceSettingsPortlet_';

		const searchParams = new URLSearchParams({
			[namespace + 'channelId']: '0',
			[namespace + 'channelName']: channelName,
			[namespace + 'mvcRenderCommandName']:
				'/analytics_settings/edit_channel',
			p_p_id: 'com_liferay_configuration_admin_web_portlet_InstanceSettingsPortlet',
			p_p_lifecycle: '0',
			p_p_mode: 'view',
			p_p_state: 'maximized',
		});

		await page.goto('/group/control_panel/manage?' + searchParams);

		await expect(
			page.getByRole('heading', {name: 'Sites to Sync - ' + channelName})
		).toBeVisible();
	}
);
