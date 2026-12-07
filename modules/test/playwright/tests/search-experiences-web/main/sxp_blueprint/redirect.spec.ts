/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page, expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../../fixtures/dataApiHelpersTest';
import {loginTest} from '../../../../fixtures/loginTest';
import getRandomString from '../../../../utils/getRandomString';

export const test = mergeTests(dataApiHelpersTest, loginTest());

const PORTLET_ID =
	'com_liferay_search_experiences_web_internal_blueprint_admin_portlet_SXPBlueprintAdminPortlet';

async function assertRedirectStaysOnPortal(
	page: Page,
	mvcRenderCommandName: string,
	parameters: Record<string, string>
) {
	const host = `${getRandomString()}.example.com`;

	const namespace = `_${PORTLET_ID}_`;

	const searchParams = new URLSearchParams({
		[`${namespace}mvcRenderCommandName`]: mvcRenderCommandName,
		[`${namespace}redirect`]: `https://${host}`,
		p_p_id: PORTLET_ID,
	});

	for (const [name, value] of Object.entries(parameters)) {
		searchParams.set(`${namespace}${name}`, value);
	}

	await page.goto(
		`/group/guest/~/control_panel/manage?${searchParams.toString()}`
	);

	const cancelLink = page.getByRole('link', {
		exact: true,
		name: 'Cancel',
	});

	await expect(cancelLink).toBeVisible();

	const href = await cancelLink.getAttribute('href');

	expect(href).not.toContain(host);

	expect(new URL(href!, page.url()).origin).toBe(new URL(page.url()).origin);
}

test(
	'Edit blueprint cancel link stays on the portal',
	{tag: '@LPD-118313'},
	async ({apiHelpers, page}) => {
		const sxpBlueprint =
			await apiHelpers.searchExperiences.createSXPBlueprint();

		await assertRedirectStaysOnPortal(
			page,
			'/sxp_blueprint_admin/edit_sxp_blueprint',
			{sxpBlueprintId: String(sxpBlueprint.id)}
		);
	}
);

test(
	'Edit element cancel link stays on the portal',
	{tag: '@LPD-118315'},
	async ({apiHelpers, page}) => {
		const sxpElement =
			await apiHelpers.searchExperiences.createSXPElement();

		await assertRedirectStaysOnPortal(
			page,
			'/sxp_blueprint_admin/edit_sxp_element',
			{sxpElementId: String(sxpElement.id)}
		);
	}
);
