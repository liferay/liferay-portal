/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import {pageViewModePagesTest} from '../../../fixtures/pageViewModePagesTest';
import getRandomString from '../../../utils/getRandomString';
import {waitForAlert} from '../../../utils/waitForAlert';
import getPageDefinition from '../../layout-content-page-editor-web/main/utils/getPageDefinition';

const test = mergeTests(
	apiHelpersTest,
	featureFlagsTest({
		'LPS-178052': {enabled: true},
	}),
	isolatedSiteTest,
	loginTest(),
	pageViewModePagesTest
);

test(
	'Verifying js prototype pollution vulnerability in IFrame widget',
	{
		tag: '@LPS-171989',
	},
	async ({apiHelpers, context, page, site, widgetPagePage}) => {

		// Add listener with expect so it fails when a browser dialog is shown

		page.on('dialog', async (dialog) => {
			await dialog.accept();

			expect(
				dialog.message(),
				'This alert should not be shown'
			).toBeNull();
		});

		// Add widget page and navigate to view

		const layout = await apiHelpers.jsonWebServicesLayout.addLayout({
			groupId: site.id,
			title: getRandomString(),
		});

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyURL}`);

		// Add iframe widget and configure it to show the home page of guest site

		await widgetPagePage.addPortlet('IFrame');

		await widgetPagePage.clickOnAction('IFrame', 'Configuration');

		const configurationIFrame = page.frameLocator(
			'iframe[title*="IFrame"]'
		);

		await configurationIFrame.getByLabel('Source URL').waitFor();

		await configurationIFrame.getByLabel('Source URL').fill('/');

		await configurationIFrame.getByRole('button', {name: 'Save'}).click();

		await waitForAlert(
			configurationIFrame,
			'Success:You have successfully updated the setup.'
		);

		// Navigate to a new page and assert alert is not shown

		const newPage = await context.newPage();

		await newPage.goto(
			`/web${site.friendlyUrlPath}${layout.friendlyURL}#constructor[prototype][comboBase]=data%3A%2Calert%281%29`
		);

		const viewIFrame = newPage.frameLocator('iframe[name*="IFrame"]');

		await expect(viewIFrame.getByText('Welcome to Liferay')).toBeVisible();
	}
);

test(
	'Verifying reflected XSS vulnerability in IFrame widget src request parameter',
	{
		tag: '@LPD-105732',
	},
	async ({apiHelpers, context, page, site, widgetPagePage}) => {

		// Add widget page and navigate to view

		const layout = await apiHelpers.jsonWebServicesLayout.addLayout({
			groupId: site.id,
			title: getRandomString(),
		});

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyURL}`);

		// Add iframe widget and configure it to show the home page of guest
		// site, so the widget renders and exposes its instance id

		await widgetPagePage.addPortlet('IFrame');

		await widgetPagePage.clickOnAction('IFrame', 'Configuration');

		const configurationIFrame = page.frameLocator(
			'iframe[title*="IFrame"]'
		);

		await configurationIFrame.getByLabel('Source URL').waitFor();

		await configurationIFrame.getByLabel('Source URL').fill('/');

		await configurationIFrame.getByRole('button', {name: 'Save'}).click();

		await waitForAlert(
			configurationIFrame,
			'Success:You have successfully updated the setup.'
		);

		// Read the rendered iframe name to derive the portlet instance id

		const iframeName = await page
			.locator('iframe[name*="IFramePortlet_INSTANCE"]')
			.getAttribute('name');

		const portletId = iframeName.replace(/^_/, '').replace(/_iframe$/, '');

		// Replay the page with a javascript: value in the src request
		// parameter, which overrides the configured source

		const newPage = await context.newPage();

		// Fail the test if the injected javascript: value executes

		newPage.on('dialog', async (dialog) => {
			await dialog.dismiss();

			expect(
				dialog.message(),
				'The javascript: src must not execute'
			).toBeNull();
		});

		await newPage.goto(
			`/web${site.friendlyUrlPath}${layout.friendlyURL}?p_p_id=${portletId}&p_p_lifecycle=0&_${portletId}_src=javascript%3Aalert%281%29`
		);

		// The widget still renders, but the scheme colon must be encoded so the
		// javascript: value can never execute as an iframe src

		const viewIframe = newPage.locator(
			'iframe[name*="IFramePortlet_INSTANCE"]'
		);

		await expect(viewIframe).toHaveAttribute('src', /^javascript%3a/);
	}
);

test(
	'Verifying IFrame widget view and proxy view with stored Basic configuration values',
	{
		tag: '@LPD-116200',
	},
	async ({apiHelpers, browser, site}) => {

		// Add a content page with an IFrame widget that has stored Basic
		// authentication values

		const password = getRandomString();
		const userName = getRandomString();

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				{
					definition: {
						widgetInstance: {
							widgetConfig: {
								auth: 'true',
								authType: 'basic',
								basicPassword: password,
								basicUserName: userName,
								src: '/',
							},
							widgetInstanceId: 'iframe',
							widgetName:
								'com_liferay_iframe_web_portlet_IFramePortlet',
						},
					},
					id: getRandomString(),
					type: 'Widget',
				},
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		const url = `/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`;

		// Check the page as a guest

		const guestContext = await browser.newContext({
			storageState: {cookies: [], origins: []},
		});

		try {
			const response = await guestContext.request.get(url);

			expect(response.ok()).toBe(true);

			const responseText = await response.text();

			expect(responseText).not.toContain(password);
			expect(responseText).not.toContain(userName);

			// Check the proxy view

			const portletId =
				'com_liferay_iframe_web_portlet_IFramePortlet_INSTANCE_iframe';

			const proxyResponse = await guestContext.request.get(
				`${url}?p_p_id=${portletId}&p_p_lifecycle=0&_${portletId}_mvcPath=%2Fproxy.jsp`
			);

			const proxyResponseText = await proxyResponse.text();

			expect(proxyResponseText).toContain('name="fm"');
			expect(proxyResponseText).not.toContain(password);
			expect(proxyResponseText).not.toContain(userName);
		}
		finally {
			await guestContext.close();
		}
	}
);

test(
	'Verifying IFrame proxy view renders form authentication fields only with authentication',
	{
		tag: '@LPD-116200',
	},
	async ({apiHelpers, browser, site}) => {

		// Add a content page with two IFrame widgets that have form
		// authentication fields

		const password = getRandomString();
		const passwordField = getRandomString();
		const userName = getRandomString();
		const userNameField = getRandomString();

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				{
					definition: {
						widgetInstance: {
							widgetConfig: {
								auth: 'true',
								passwordField,
								src: '/',
								userNameField,
							},
							widgetInstanceId: 'iframeWithAuth',
							widgetName:
								'com_liferay_iframe_web_portlet_IFramePortlet',
						},
					},
					id: getRandomString(),
					type: 'Widget',
				},
				{
					definition: {
						widgetInstance: {
							widgetConfig: {
								auth: 'false',
								formPassword: password,
								formUserName: userName,
								passwordField,
								src: '/',
								userNameField,
							},
							widgetInstanceId: 'iframeWithoutAuth',
							widgetName:
								'com_liferay_iframe_web_portlet_IFramePortlet',
						},
					},
					id: getRandomString(),
					type: 'Widget',
				},
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		const url = `/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`;

		// Check the proxy views as a guest

		const guestContext = await browser.newContext({
			storageState: {cookies: [], origins: []},
		});

		try {
			const authPortletId =
				'com_liferay_iframe_web_portlet_IFramePortlet_INSTANCE_iframeWithAuth';

			const authResponse = await guestContext.request.get(
				`${url}?p_p_id=${authPortletId}&p_p_lifecycle=0&_${authPortletId}_mvcPath=%2Fproxy.jsp`
			);

			const authResponseText = await authResponse.text();

			expect(authResponseText).toContain(`name="${passwordField}"`);
			expect(authResponseText).toContain(`name="${userNameField}"`);

			const noAuthPortletId =
				'com_liferay_iframe_web_portlet_IFramePortlet_INSTANCE_iframeWithoutAuth';

			const noAuthResponse = await guestContext.request.get(
				`${url}?p_p_id=${noAuthPortletId}&p_p_lifecycle=0&_${noAuthPortletId}_mvcPath=%2Fproxy.jsp`
			);

			const noAuthResponseText = await noAuthResponse.text();

			expect(noAuthResponseText).toContain('name="fm"');
			expect(noAuthResponseText).not.toContain(password);
			expect(noAuthResponseText).not.toContain(userName);
		}
		finally {
			await guestContext.close();
		}
	}
);
