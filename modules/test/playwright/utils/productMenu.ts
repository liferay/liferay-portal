/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page, expect} from '@playwright/test';

type ProductMenuState = ReturnType<typeof getProductMenuState>;

function getProductMenuState(element: Element) {
	if (element.classList.contains('sidenav-transition')) {
		return 'changing';
	}

	if (element.classList.contains('open')) {
		return 'pinned';
	}

	if (!element.classList.contains('c-slideout-show')) {
		return 'closed';
	}

	const state = document.querySelector<HTMLElement>(
		'.unified-sidebar-toggler[data-state]'
	)?.dataset.state;

	return state === 'peek' || state === 'pinned' ? state : 'changing';
}

async function isProductMenuState(
	productMenu: Locator,
	expectedState: ProductMenuState
) {
	return (await productMenu.evaluate(getProductMenuState)) === expectedState;
}

function getGlobalMenuButton(page: Page) {
	return page.locator('[data-qa-id="globalMenu"]');
}

function getProductMenu(page: Page) {
	return page
		.getByLabel('Product Menu', {exact: true})
		.or(page.locator('[data-qa-id="sideNavigation"]'));
}

export function getSidebarToggler(page: Page) {
	return page.locator('[data-qa-id="sideNavigationToggler"]');
}

export async function openProductMenu(page: Page) {
	const productMenu = getProductMenu(page);

	if (await isProductMenuState(productMenu, 'pinned')) {
		return;
	}

	const openButton = page
		.getByLabel('Open Product Menu')
		.or(getSidebarToggler(page));
	const pinButton = page.getByRole('button', {
		exact: true,
		name: 'Pin Menu',
	});

	await expect(async () => {
		const state = await productMenu.evaluate(getProductMenuState);

		if (state === 'pinned') {
			return;
		}

		if (state === 'peek') {
			await pinButton.click({timeout: 2000});
		}
		else {
			await openButton.click({timeout: 2000});
		}

		await expect
			.poll(() => isProductMenuState(productMenu, 'pinned'), {
				timeout: 2000,
			})
			.toBe(true);
	}).toPass();
}

export async function closeProductMenu(page: Page) {
	const productMenu = getProductMenu(page);

	if (await isProductMenuState(productMenu, 'closed')) {
		return;
	}

	const closeButton = page.getByRole('tab', {name: 'Close Product Menu'}).or(
		page.getByRole('button', {
			exact: true,
			expanded: true,
			name: 'Close Menu',
		})
	);

	await expect(async () => {
		if (await isProductMenuState(productMenu, 'pinned')) {
			await closeButton.click({timeout: 2000});
		}

		await page.mouse.move(800, 500);

		await expect
			.poll(() => isProductMenuState(productMenu, 'closed'), {
				timeout: 2000,
			})
			.toBe(true);
	}).toPass({
		timeout: 5000,
	});
}

export async function expectTogglerToKeepItsBox(page: Page) {
	const toggler = getSidebarToggler(page);

	await openProductMenu(page);

	const pinnedBox = await toggler.boundingBox();

	await closeProductMenu(page);

	await expect.poll(() => toggler.boundingBox()).toEqual(pinnedBox);

	await toggler.hover();

	await expect(page.getByTestId('sideNavigation')).toHaveClass(
		/c-slideout-show/
	);

	await expect.poll(() => toggler.boundingBox()).toEqual(pinnedBox);
}

export async function expectNavigationMenusToBeHidden(page: Page) {
	await expect(getProductMenu(page)).toBeHidden();
	await expect(getSidebarToggler(page)).toBeHidden();
	await expect(page.getByLabel('Open Product Menu')).toBeHidden();
	await expect(getGlobalMenuButton(page)).toBeHidden();
}

export async function expectNavigationMenusToBePinned(page: Page) {
	await expect
		.poll(() => isProductMenuState(getProductMenu(page), 'pinned'))
		.toBe(true);
	await expect(getGlobalMenuButton(page)).toBeVisible();
}
