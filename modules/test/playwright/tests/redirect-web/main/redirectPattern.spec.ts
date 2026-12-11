/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import {redirectPagesTest} from '../../../fixtures/redirectPagesTest';
import {liferayConfig} from '../../../liferay.config';
import {waitForAlert} from '../../../utils/waitForAlert';

export const test = mergeTests(
	apiHelpersTest,
	isolatedSiteTest,
	loginTest(),
	redirectPagesTest
);

test('Ensure that a redirect alias will override a redirect pattern', async ({
	apiHelpers,
	page,
	redirectPage,
	site,
}) => {
	const aliasPage = await apiHelpers.jsonWebServicesLayout.addLayout({
		groupId: site.id,
		title: 'Alias Page',
	});

	const patternPage = await apiHelpers.jsonWebServicesLayout.addLayout({
		groupId: site.id,
		title: 'Pattern Page',
	});

	await redirectPage.goto(site.friendlyUrlPath);

	await redirectPage.addRedirect(
		'test/source/url',
		`${liferayConfig.environment.baseUrl}/web/${site.name}${aliasPage.friendlyURL}`,
		false
	);

	await redirectPage.addRedirectPattern(
		'(.*)/source/url$',
		`${liferayConfig.environment.baseUrl}/web/${site.name}${patternPage.friendlyURL}`
	);

	await page.goto(`/web/${site.name}/test/source/url`);

	await expect(page.url()).toContain(aliasPage.friendlyURL);

	await redirectPage.goto(site.friendlyUrlPath);

	await redirectPage.deleteRedirect('test/source/url');

	await page.goto(`/web/${site.name}/test/source/url`);

	await expect(page.url()).toContain(patternPage.friendlyURL);
});

test(
	'Ensure that a redirect pattern can be permanent or temporary',
	{tag: '@LPD-120768'},
	async ({page, redirectPage, site}) => {
		await redirectPage.goto(site.friendlyUrlPath);

		await redirectPage.openAddRedirectPattern();

		await redirectPage.fillRedirectPatternDetails(
			'(.*)/source/url$',
			`${liferayConfig.environment.baseUrl}/web/${site.name}`
		);

		await redirectPage.type.selectOption('true');

		await redirectPage.createButton.click();

		const dialog = page.getByRole('dialog');

		await expect(
			dialog.getByText(
				'Browsers and search engines cache permanent redirects'
			)
		).toBeVisible();

		await dialog.getByRole('button', {name: 'Cancel'}).click();

		await expect(dialog).toBeHidden();

		await expect(redirectPage.pattern).toHaveValue('(.*)/source/url$');

		await redirectPage.createButton.click();

		await dialog.getByRole('button', {name: 'Create'}).click();

		await waitForAlert(page);

		await expect(
			page.getByRole('row', {name: '(.*)/source/url$'})
		).toContainText('Permanent (301)');

		let response = await page.request.get(
			`/web/${site.name}/test/source/url`,
			{maxRedirects: 0}
		);

		expect(response.status()).toBe(301);

		await redirectPage.clickRowAction('(.*)/source/url$', 'Edit');

		await redirectPage.type.selectOption('false');

		await redirectPage.saveButton.click();

		await waitForAlert(page);

		await expect(
			page.getByRole('row', {name: '(.*)/source/url$'})
		).toContainText('Temporary (302)');

		response = await page.request.get(`/web/${site.name}/test/source/url`, {
			maxRedirects: 0,
		});

		expect(response.status()).toBe(302);
	}
);

test('Ensure that a redirect pattern can be updated', async ({
	apiHelpers,
	page,
	redirectPage,
	site,
}) => {
	const destinationPage = await apiHelpers.jsonWebServicesLayout.addLayout({
		groupId: site.id,
		title: 'Destination Page',
	});

	await redirectPage.goto(site.friendlyUrlPath);

	await redirectPage.addRedirectPattern(
		'(.*)/source/url$',
		`${liferayConfig.environment.baseUrl}/web/${site.name}/invalid-page`
	);

	await redirectPage.editRedirectPattern(
		'(.*)/source/url$',
		'(.*)/source/url$',
		`${liferayConfig.environment.baseUrl}/web/${site.name}${destinationPage.friendlyURL}`
	);

	await page.goto(`/web/${site.name}/test/source/url`);

	await expect(page.url()).toContain(destinationPage.friendlyURL);
});

test(
	'Ensure that an expired redirect pattern does not redirect',
	{tag: '@LPD-120767'},
	async ({apiHelpers, page, redirectPage, site}) => {
		const destinationPage =
			await apiHelpers.jsonWebServicesLayout.addLayout({
				groupId: site.id,
				title: 'Destination Page',
			});

		await redirectPage.goto(site.friendlyUrlPath);

		await redirectPage.addRedirectPattern(
			'(.*)/source/url$',
			`${liferayConfig.environment.baseUrl}/web/${site.name}${destinationPage.friendlyURL}`,
			false,
			'2020-01-01'
		);

		await expect(
			page.getByText('Expiration date must be a future date.')
		).toBeVisible();

		await redirectPage.fillRedirectPatternDetails(
			'(.*)/source/url$',
			`${liferayConfig.environment.baseUrl}/web/${site.name}${destinationPage.friendlyURL}`,
			'2099-01-01'
		);

		await redirectPage.createButton.click();

		await waitForAlert(page);

		await redirectPage.editRedirectPattern(
			'(.*)/source/url$',
			'(.*)/source/url$',
			`${liferayConfig.environment.baseUrl}/web/${site.name}${destinationPage.friendlyURL}`,
			'2020-01-01'
		);

		await expect(
			page.getByRole('row', {name: '(.*)/source/url$'})
		).toContainText('Expired');

		const response = await page.request.get(
			`/web/${site.name}/test/source/url`,
			{maxRedirects: 0}
		);

		expect(response.status()).toBe(404);
	}
);

test(
	'Ensure that the first matching redirect pattern is used',
	{tag: '@LPD-120767'},
	async ({apiHelpers, page, redirectPage, site}) => {
		const firstPage = await apiHelpers.jsonWebServicesLayout.addLayout({
			groupId: site.id,
			title: 'First Page',
		});

		const secondPage = await apiHelpers.jsonWebServicesLayout.addLayout({
			groupId: site.id,
			title: 'Second Page',
		});

		await redirectPage.goto(site.friendlyUrlPath);

		await redirectPage.addRedirectPattern(
			'(.*)/source/url$',
			`${liferayConfig.environment.baseUrl}/web/${site.name}${firstPage.friendlyURL}`
		);

		await redirectPage.addRedirectPattern(
			'test/(.*)$',
			`${liferayConfig.environment.baseUrl}/web/${site.name}${secondPage.friendlyURL}`
		);

		await redirectPage.addRedirectPattern(
			'test/(.*)$',
			`${liferayConfig.environment.baseUrl}/web/${site.name}${secondPage.friendlyURL}`,
			false
		);

		await expect(
			page.getByText(
				'A pattern with the same regular expression and user agent already exists.'
			)
		).toBeVisible();

		await page.goto(`/web/${site.name}/test/source/url`);

		await expect(page.url()).toContain(firstPage.friendlyURL);

		await redirectPage.goto(site.friendlyUrlPath);

		await redirectPage.patternLink.click();

		await redirectPage.clickRowAction('test/(.*)$', 'Move Up');

		await waitForAlert(page);

		await page.goto(`/web/${site.name}/test/source/url`);

		await expect(page.url()).toContain(secondPage.friendlyURL);

		await redirectPage.goto(site.friendlyUrlPath);

		await redirectPage.patternLink.click();

		await redirectPage.clickRowAction('test/(.*)$', 'Delete');

		await waitForAlert(page);

		await page.goto(`/web/${site.name}/test/source/url`);

		await expect(page.url()).toContain(firstPage.friendlyURL);
	}
);

test('Ensure that a long destination URL is persisted and truncated by ellipsis', async ({
	page,
	redirectPage,
	site,
}) => {
	await redirectPage.goto(site.friendlyUrlPath);

	await redirectPage.addRedirectPattern(
		'(.*)/source/url$',
		'/web/test-site/$1/000000000000000000000000000000000'
	);

	await expect(
		page.getByRole('cell', {
			exact: true,
			name: '/web/test-site/$1/000000000000000000000000000000000',
		})
	).toHaveCSS('text-overflow', 'ellipsis');
});

test('Ensure that an error displays when entering an invalid destination URL', async ({
	page,
	redirectPage,
	site,
}) => {
	await redirectPage.goto(site.friendlyUrlPath);

	await redirectPage.addRedirectPattern('(.*)/source/url$', '(', false);

	await expect(page.getByText('Please enter a valid URL.')).toBeVisible();
});

test('Ensure that an error displays when entering an invalid pattern', async ({
	page,
	redirectPage,
	site,
}) => {
	await redirectPage.goto(site.friendlyUrlPath);

	await redirectPage.addRedirectPattern('(', '/web/guest/home', false);

	await expect(
		page.getByText('Please enter a valid regular expression.')
	).toBeVisible();
});
