/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import {pageEditorPagesTest} from '../../../fixtures/pageEditorPagesTest';
import {productMenuPageTest} from '../../../fixtures/productMenuPageTest';
import {liferayConfig} from '../../../liferay.config';
import {clickAndExpectToBeVisible} from '../../../utils/clickAndExpectToBeVisible';
import getRandomString from '../../../utils/getRandomString';
import {PORTLET_URLS} from '../../../utils/portletUrls';
import {
	closeProductMenu,
	expectTogglerToKeepItsBox,
	getSidebarToggler,
	openProductMenu,
} from '../../../utils/productMenu';
import getPageDefinition from '../../layout-content-page-editor-web/main/utils/getPageDefinition';
import getWidgetDefinition from '../../layout-content-page-editor-web/main/utils/getWidgetDefinition';

const test = mergeTests(loginTest(), productMenuPageTest);

const scopeTest = mergeTests(
	test,
	apiHelpersTest,
	featureFlagsTest({
		'LPD-11131': {enabled: true},
		'LPS-178052': {enabled: true},
	}),
	isolatedSiteTest,
	pageEditorPagesTest
);

const siteMenuTest = mergeTests(
	featureFlagsTest({'LPD-88120': {enabled: true}}),
	isolatedSiteTest,
	loginTest()
);

test('The Product Menu panel should be focused when Product menu is opened', async ({
	page,
	productMenuPage,
}) => {
	await page.goto('/');

	await closeProductMenu(page);

	try {
		await productMenuPage.openProductMenuButton.press('Enter');

		await expect(
			page.getByLabel('Product Menu', {exact: true})
		).toBeFocused();
	}
	finally {
		await closeProductMenu(page);
	}
});

function expectPropertyToBeGreaterThan(property: string, threshold: number) {
	expect(parseFloat(property.replace('px', ''))).toBeGreaterThan(threshold);
}

async function getComputedStyle(locator: Locator) {
	return await locator.evaluate((element) => {
		return window.getComputedStyle(element);
	});
}

test(
	'The Product Menu displays correct spacing for categories and portlets and the company logo in the sticker',
	{tag: '@LPD-66981'},
	async ({page, productMenuPage}) => {
		await test.step('Open Product Menu', async () => {
			await page.goto('/');

			await productMenuPage.openProductMenuIfClosed();
		});

		await test.step('View the company logo is displayed in sticker', async () => {
			await expect(
				page
					.getByRole('navigation', {name: 'Product Menu'})
					.locator('div.sticker')
			).toHaveCSS('background-image', /company_logo|layout_set_logo/);
		});

		const category = page.getByRole('menuitem', {
			exact: true,
			expanded: false,
			name: 'Design',
		});

		await test.step('Assert the padding settings of a category', async () => {
			const {paddingBottom, paddingLeft, paddingRight, paddingTop} =
				await getComputedStyle(category);

			const horizontalThreshold = 20;

			expectPropertyToBeGreaterThan(paddingLeft, horizontalThreshold);
			expectPropertyToBeGreaterThan(paddingRight, horizontalThreshold);

			const verticalThreshold = 10;

			expectPropertyToBeGreaterThan(paddingTop, verticalThreshold);
			expectPropertyToBeGreaterThan(paddingBottom, verticalThreshold);
		});

		const portlet = page.getByRole('menuitem', {
			exact: true,
			name: 'Style Books',
		});

		await test.step('Expand the test category', async () => {
			await clickAndExpectToBeVisible({
				target: portlet,
				trigger: category,
			});
		});

		await test.step('Assert the padding settings of a portlet', async () => {
			const {paddingBottom, paddingLeft, paddingRight, paddingTop} =
				await getComputedStyle(portlet);

			const horizontalThreshold = 14;

			expectPropertyToBeGreaterThan(paddingLeft, horizontalThreshold);
			expectPropertyToBeGreaterThan(paddingRight, horizontalThreshold);

			const verticalThreshold = 8;

			expectPropertyToBeGreaterThan(paddingTop, verticalThreshold);
			expectPropertyToBeGreaterThan(paddingBottom, verticalThreshold);
		});
	}
);

test('Control menu on home page is styled correctly after refreshing page.', async ({
	page,
}) => {
	const expectControlMenuStyles = async () => {
		const controlMenu = page.locator('#controlMenu');
		await expect(controlMenu).toHaveCSS('display', 'flex');
		await expect(controlMenu).toHaveCSS('list-style', 'outside none none');
	};

	await test.step('Navigate to home page and close product menu', async () => {
		await page.goto(liferayConfig.environment.baseUrl);
		await closeProductMenu(page);
	});

	await test.step('Verify styles after refresh with menu closed', async () => {
		await page.reload();
		await expectControlMenuStyles();
	});

	await test.step('Open product menu and verify styles after refresh', async () => {
		await openProductMenu(page);
		await page.reload();
		await expectControlMenuStyles();
	});
});

scopeTest(
	'The Content & Data panel shows the page scope name as text',
	{tag: '@LPD-118251'},
	async ({apiHelpers, page, pageEditorPage, productMenuPage, site}) => {
		const name = getRandomString();
		const widgetId = getRandomString();

		const layoutTitle = `<b>${name}</b>`;

		const layout =
			await test.step('Create a content page with a Web Content Display widget', async () => {
				return await apiHelpers.headlessDelivery.createSitePage({
					pageDefinition: getPageDefinition([
						getWidgetDefinition({
							id: widgetId,
							widgetName:
								'com_liferay_journal_content_web_portlet_JournalContentPortlet',
						}),
					]),
					siteId: site.id,
					title: layoutTitle,
				});
			});

		await test.step('Set the widget scope to the page and publish', async () => {
			await pageEditorPage.goto(layout, site.friendlyUrlPath);

			await pageEditorPage.goToWidgetConfiguration(widgetId);

			const configurationIFrame = page.frameLocator(
				'iframe[title="Configuration"]'
			);

			await configurationIFrame
				.getByRole('link', {name: 'Scope'})
				.click();

			const scopeSelect = configurationIFrame.getByLabel('Scope', {
				exact: true,
			});

			await scopeSelect.selectOption(
				(await scopeSelect
					.locator('option', {hasText: name})
					.getAttribute('value')) as string
			);

			await configurationIFrame
				.getByRole('button', {name: 'Save'})
				.click();

			await page
				.locator('.modal-header')
				.getByLabel('Close', {exact: true})
				.click();

			await pageEditorPage.publishPage();
		});

		await test.step('Select the page scope in the Content & Data panel', async () => {
			await page.goto(
				`/group${site.friendlyUrlPath}/~/control_panel/manage?p_p_id=com_liferay_journal_web_portlet_JournalPortlet`
			);

			await productMenuPage.openProductMenuIfClosed();

			const dropdownButton = page.getByLabel('Choose Scope');

			await clickAndExpectToBeVisible({
				target: dropdownButton,
				trigger: productMenuPage.contentAndDataButton,
			});

			await expect(productMenuPage.productMenuWrapper).not.toHaveClass(
				/sidenav-transition/
			);

			await dropdownButton.click();

			await page
				.locator('.dropdown-menu')
				.getByRole('menuitem', {name})
				.click();
		});

		await test.step('Check the scope name shows as text', async () => {
			const scopeName = page.locator('.scope-name');

			await expect(scopeName).toBeVisible();

			await expect
				.soft(scopeName)
				.toContainText(`${layoutTitle} (Scope)`);

			await expect
				.soft(scopeName.locator('b', {hasText: name}))
				.toHaveCount(0);
		});
	}
);

siteMenuTest(
	'The toggle stays in the same place when the Site Menu is closed, peeking and pinned',
	{tag: '@LPD-118568'},
	async ({page, site}) => {
		await page.goto(
			`/group${site.friendlyUrlPath}${PORTLET_URLS.fragments}`
		);

		try {
			await expectTogglerToKeepItsBox(page);
		}
		finally {
			await closeProductMenu(page);
		}
	}
);

siteMenuTest(
	'The Page Tree header places Back between the toggle and the title',
	{tag: '@LPD-118567'},
	async ({page, site}) => {
		await page.goto(
			`/group${site.friendlyUrlPath}${PORTLET_URLS.fragments}`
		);

		await openProductMenu(page);

		try {
			const toggler = getSidebarToggler(page);

			const togglerBox = (await toggler.boundingBox())!;

			const panel = page.getByTestId('sideNavigation');

			await panel.getByText('Page Tree', {exact: true}).click();

			const label = panel.locator('[data-qa-id="unifiedSidebarLabel"]');

			await expect(label).toHaveText('Page Tree');

			const back = page.getByRole('button', {
				exact: true,
				name: 'Go Back',
			});

			await expect
				.poll(async () => (await back.boundingBox())?.x)
				.toBeGreaterThanOrEqual(togglerBox.x + togglerBox.width);

			const backBox = (await back.boundingBox())!;

			expect((await label.boundingBox())!.x).toBeGreaterThanOrEqual(
				backBox.x + backBox.width
			);
			expect(await toggler.boundingBox()).toEqual(togglerBox);
		}
		finally {
			await closeProductMenu(page);
		}
	}
);
