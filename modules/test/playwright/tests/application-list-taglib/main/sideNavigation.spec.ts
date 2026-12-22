/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page, expect, mergeTests} from '@playwright/test';

import {globalMenuPagesTest} from '../../../fixtures/globalMenuPagesTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import {hoverAndExpectToBeVisible} from '../../../utils/hoverAndExpectToBeVisible';
import {
	closeProductMenu,
	expectTogglerToKeepItsBox,
	getSidebarToggler,
	openProductMenu,
} from '../../../utils/productMenu';
import {waitForPageToBeLoaded} from '../../../utils/waitForPageToBeLoaded';
import {contentDashboardPagesTest} from '../../content-dashboard-web/main/fixtures/contentDashboardPagesTest';

const test = mergeTests(
	contentDashboardPagesTest,
	globalMenuPagesTest,
	isolatedSiteTest,
	loginTest()
);

test(
	'The navigation item links have active state based on the current page',
	{tag: '@LPD-73706'},
	async ({globalMenuPage, page}) => {
		await test.step('Click on a navigation item and check if it navigates to the correct page', async () => {
			await globalMenuPage.goToControlPanel();

			const homeItem = page.getByRole('menuitem', {
				name: 'Home',
			});

			await expect(homeItem).toHaveClass(/active/);

			const userGroupsItem = page.getByRole('menuitem', {
				name: 'User Groups',
			});

			await expect(userGroupsItem).not.toHaveClass(/active/);

			await userGroupsItem.click();

			await expect(
				page.getByRole('heading', {name: 'User Groups'})
			).toBeAttached();
			await expect(homeItem).not.toHaveClass(/active/);
			await expect(userGroupsItem).toHaveClass(/active/);
		});
	}
);

test(
	'The toggle button opens/hides the side navigation menu',
	{tag: '@LPD-73706'},
	async ({globalMenuPage, page}) => {
		await test.step('Go to an Applications Panel page', async () => {
			await globalMenuPage.goToApplications();
		});

		await test.step('Click the toggle button and check if navigation is open/hidden', async () => {
			const menu = page.getByLabel('Applications Menu', {exact: true});

			await openProductMenu(page);

			await expect(menu).toBeVisible();

			await closeProductMenu(page);

			await expect(menu).not.toBeVisible();
		});
	}
);

test(
	'The side navigation menu visibility persists across page reloads',
	{tag: '@LPD-73706'},
	async ({globalMenuPage, page}) => {
		await test.step('Go to an Applications Panel page', async () => {
			await globalMenuPage.goToApplications();
		});

		const menu = page.getByLabel('Applications Menu', {exact: true});

		const testCases = [
			{expectedState: false, initialState: true},
			{expectedState: true, initialState: false},
		];

		for (const {expectedState, initialState} of testCases) {
			await test.step(`Set the navigation visibility to ${expectedState} and assert after reload`, async () => {
				await expect(menu).toBeVisible({
					visible: initialState,
				});

				if (expectedState) {
					await openProductMenu(page);
				}
				else {
					await closeProductMenu(page);
				}

				await expect(menu).toBeVisible({
					visible: expectedState,
				});

				await page.reload();

				await waitForPageToBeLoaded(page);

				await expect(menu).toBeVisible({
					visible: expectedState,
				});
			});
		}
	}
);

test(
	'Navigation item groups maintain their state when the page reloads',
	{tag: '@LPD-79369'},
	async ({globalMenuPage, page}) => {
		await globalMenuPage.goToApplications();

		const workflowItem = page.getByRole('menuitem', {
			exact: true,
			name: 'Workflow',
		});

		try {
			const categories = page.locator('button.collapse-icon');

			const categoriesExpanded = page.locator(
				'button.collapse-icon[aria-expanded="true"]'
			);

			await expect(categories).toHaveCount(
				await categoriesExpanded.count()
			);

			await workflowItem.click();

			await page.reload();

			await waitForPageToBeLoaded(page);

			await expect(workflowItem).toHaveAttribute(
				'aria-expanded',
				'false'
			);
		}
		finally {

			// Reset the state of the navigation item

			await expect(async () => {
				await workflowItem.click();

				await expect(workflowItem).toHaveAttribute(
					'aria-expanded',
					'true'
				);
			}).toPass();
		}
	}
);

test(
	'Escape key does not close the side navigation menu',
	{tag: '@LPD-79543'},
	async ({globalMenuPage, page}) => {
		const menu = page.getByLabel('Applications Menu', {exact: true});

		await test.step('Go to an Applications Panel page', async () => {
			await globalMenuPage.goToApplications();

			await expect(menu).toBeVisible();
		});

		await test.step('Press the Escape key and check if the navigation menu is still visible', async () => {
			await page.keyboard.press('Escape');

			await page.reload();

			await expect(menu).toBeVisible();
		});
	}
);

test(
	'The side navigation shows a visible divider separating it from the content',
	{tag: '@LPD-93647'},
	async ({globalMenuPage, page}) => {
		await test.step('Go to an Applications Panel page', async () => {
			await globalMenuPage.goToApplications();

			await expect(
				page.getByLabel('Applications Menu', {exact: true})
			).toBeVisible();
		});

		await test.step('Assert the divider border is actually rendered', async () => {
			const {borderRightColor, borderRightStyle, borderRightWidth} =
				await page.getByTestId('sideNavigation').evaluate((element) => {
					const computedStyle = window.getComputedStyle(element);

					return {
						borderRightColor: computedStyle.borderRightColor,
						borderRightStyle: computedStyle.borderRightStyle,
						borderRightWidth: computedStyle.borderRightWidth,
					};
				});

			expect(borderRightStyle).toBe('solid');

			expect(parseFloat(borderRightWidth)).toBeGreaterThan(0);

			expect(borderRightColor).not.toBe('rgba(0, 0, 0, 0)');
		});
	}
);

test(
	'Side navigation remains visible after Liferay.Portlet.refresh call',
	{tag: '@LPD-86410'},
	async ({contentDashboardPage, page, site}) => {
		async function expectSideNavigationToBeRendered() {
			const sideNavigation = page.getByLabel('Applications Menu', {
				exact: true,
			});
			const toggler = page.getByTestId('sideNavigationToggler');

			await expect(sideNavigation).toBeVisible();

			await closeProductMenu(page);

			await expect(sideNavigation).toBeHidden();
			await expect(toggler).toBeVisible();

			await openProductMenu(page);

			await expect(sideNavigation).toBeVisible();
		}

		await test.step('Go to Applications > Content Dashboard', async () => {
			await contentDashboardPage.goto(site.friendlyUrlPath);

			await waitForPageToBeLoaded(page);

			await openProductMenu(page);

			await expectSideNavigationToBeRendered();
		});

		const modalTitle = page.getByRole('heading', {
			exact: true,
			name: 'Configuration',
		});

		await test.step('Click on the settings (cog) icon to open the modal', async () => {
			await page
				.locator('button', {
					has: page.locator('svg.lexicon-icon-cog'),
				})
				.click();

			await expect(modalTitle).toBeVisible();
		});

		await test.step('Close the modal and verify side navigation visibility', async () => {
			await page
				.getByRole('button', {exact: true, name: 'Close'})
				.click();

			await expect(modalTitle).toBeHidden();

			await expectSideNavigationToBeRendered();
		});
	}
);

test(
	'The filter finds a screen inside an application',
	{tag: '@LPD-103691'},
	async ({globalMenuPage, page}) => {
		const sideNavigation = page.getByLabel('Control Panel Menu', {
			exact: true,
		});

		const fileStorageItem = page.getByRole('menuitem', {
			name: 'File Storage',
		});

		await test.step('Go to the Control Panel', async () => {
			await globalMenuPage.goToControlPanel();

			await expect(sideNavigation).toBeVisible();
			await expect(fileStorageItem).toBeHidden();
		});

		await test.step('Filter for a screen inside an application', async () => {
			await sideNavigation.getByRole('searchbox').fill('File Storage');

			await expect(fileStorageItem).toBeVisible();
		});

		await test.step('Follow the screen', async () => {
			await fileStorageItem.click();

			await waitForPageToBeLoaded(page);

			await expect(
				page.getByRole('heading', {name: 'File Storage'})
			).toBeAttached();
		});
	}
);

test(
	'The filter finds a screen inside a permission filtered application',
	{tag: '@LPD-103691'},
	async ({globalMenuPage, page}) => {
		const sideNavigation = page.getByLabel('Control Panel Menu', {
			exact: true,
		});

		const regularRolesItem = page.getByRole('menuitem', {
			name: 'Regular Roles',
		});

		await test.step('Go to the Control Panel', async () => {
			await globalMenuPage.goToControlPanel();

			await expect(sideNavigation).toBeVisible();
			await expect(regularRolesItem).toBeHidden();
		});

		await test.step('Filter for a screen inside an application', async () => {
			await sideNavigation.getByRole('searchbox').fill('Regular Roles');

			await expect(regularRolesItem).toBeVisible();
		});

		await test.step('Follow the screen', async () => {
			await regularRolesItem.click();

			await waitForPageToBeLoaded(page);

			await expect(
				page.getByRole('heading', {name: 'Roles'})
			).toBeAttached();
		});
	}
);

test(
	'The Control Panel root shows the System and Instance scopes',
	{tag: '@LPD-100172'},
	async ({globalMenuPage, page}) => {
		const sideNavigation = page.getByLabel('Control Panel Menu', {
			exact: true,
		});

		await test.step('Go to the Control Panel', async () => {
			await globalMenuPage.goToControlPanel();

			await expect(sideNavigation).toBeVisible();
		});

		await test.step('Both scopes mark the start of a zone', async () => {
			const scopeItems = sideNavigation.getByTestId(
				'sideNavigationScopeItem'
			);

			await expect(scopeItems).toHaveCount(2);
			await expect(scopeItems.first()).toHaveText('System');
			await expect(scopeItems.last()).toContainText('Instance:');
		});

		await test.step('Neither scope is collapsible', async () => {
			await expect(
				sideNavigation
					.getByTestId('sideNavigationScopeItem')
					.getByRole('button')
			).toHaveCount(0);
		});

		await test.step('An application of a scope sits at the root', async () => {
			await expect(
				sideNavigation.getByRole('menuitem', {
					exact: true,
					name: 'Server Administration',
				})
			).not.toHaveAttribute('aria-expanded');
		});

		await test.step('A category below a scope still collapses', async () => {
			await expect(
				sideNavigation.getByRole('menuitem', {
					exact: true,
					name: 'Users',
				})
			).toHaveAttribute('aria-expanded');
		});
	}
);

test(
	'Hovering the toggle makes the hidden side navigation peek without moving the page',
	{tag: '@LPD-110660'},
	async ({globalMenuPage, page}) => {
		const menu = page.getByLabel('Control Panel Menu', {exact: true});
		const pageBody = page.locator('.portlet-boundary').first();
		const toggler = page.getByTestId('sideNavigationToggler');

		try {
			await test.step('Go to the Control Panel and hide the menu', async () => {
				await globalMenuPage.goToControlPanel();

				await closeProductMenu(page);

				await expect(menu).toBeHidden();
			});

			const pageBodyBox = await pageBody.boundingBox();

			await test.step('Hover the toggle and wait for the slide in to end', async () => {
				await hoverAndExpectToBeVisible({
					target: menu,
					trigger: toggler,
				});

				await expect(menu).toBeInViewport({ratio: 1});
			});

			await test.step('The page did not move', async () => {
				expect(await pageBody.boundingBox()).toEqual(pageBodyBox);
			});
		}
		finally {
			await openProductMenu(page);
		}
	}
);

test(
	'The toggle stays in the same place when the side navigation is closed, peeking and pinned',
	{tag: '@LPD-118568'},
	async ({globalMenuPage, page}) => {
		await globalMenuPage.goToControlPanel();

		try {
			await expectTogglerToKeepItsBox(page);
		}
		finally {
			await openProductMenu(page);
		}
	}
);

async function expectFocusWithin(locator: Locator) {
	await expect
		.poll(() =>
			locator.evaluate((element) =>
				element.contains(document.activeElement)
			)
		)
		.toBe(true);
}

async function expectSkipLinksAboveToggler(page: Page) {
	const skipLink = page.getByRole('link', {name: 'Skip to Main Content'});

	await skipLink.focus();

	const skipLinkBox = await skipLink.boundingBox();
	const togglerBox = await getSidebarToggler(page).boundingBox();

	if (!skipLinkBox || !togglerBox) {
		throw new Error('The skip link and the toggle must both be visible');
	}

	const left = Math.max(skipLinkBox.x, togglerBox.x);
	const right = Math.min(
		skipLinkBox.x + skipLinkBox.width,
		togglerBox.x + togglerBox.width
	);
	const top = Math.max(skipLinkBox.y, togglerBox.y);
	const bottom = Math.min(
		skipLinkBox.y + skipLinkBox.height,
		togglerBox.y + togglerBox.height
	);

	expect(right - left).toBeGreaterThan(0);
	expect(bottom - top).toBeGreaterThan(0);

	await expect
		.poll(() =>
			page.evaluate(
				([x, y]) =>
					!!document
						.elementFromPoint(x, y)
						?.closest('.quick-access-nav'),
				[(left + right) / 2, (top + bottom) / 2]
			)
		)
		.toBe(true);
}

test(
	'The toggle comes first in tab order, right before the pinned side navigation',
	{tag: ['@LPD-118568', '@LPD-122982']},
	async ({globalMenuPage, page}) => {
		await globalMenuPage.goToControlPanel();

		await closeProductMenu(page);

		const toggler = page.getByTestId('sideNavigationToggler');

		await toggler.focus();

		await page.keyboard.press('Enter');

		const sideNavigation = page.getByTestId('sideNavigation');

		await expect(sideNavigation).toHaveClass(/c-slideout-show/);

		await expect(sideNavigation).not.toHaveClass(/c-slideout-transition/);

		await expect(toggler).toBeFocused();

		await page.keyboard.press('Shift+Tab');

		await expectFocusWithin(page.locator('nav.quick-access-nav'));

		await toggler.focus();

		await page.keyboard.press('Tab');

		await expectFocusWithin(page.getByTestId('sideNavigation'));
	}
);

test(
	'The skip links stay above the sidebar toggle',
	{tag: '@LPD-118568'},
	async ({globalMenuPage, page}) => {
		await globalMenuPage.goToControlPanel();

		await expectSkipLinksAboveToggler(page);
	}
);
