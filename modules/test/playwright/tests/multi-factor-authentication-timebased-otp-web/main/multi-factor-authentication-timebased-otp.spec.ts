/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page, expect, mergeTests} from '@playwright/test';

import {accountSettingsPagesTest} from '../../../fixtures/accountSettingsPagesTest';
import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {loginTest} from '../../../fixtures/loginTest';
import {multiFactorAuthenticationPagesTest} from '../../../fixtures/multiFactorAuthenticationPagesTest';
import {AccountSettingsPage} from '../../../pages/users-admin-web/AccountSettingsPage';
import {generateTimeBasedOTP} from '../../../utils/generateTimeBasedOTP';
import {performLoginViaApi, performLogout} from '../../../utils/performLogin';
import signInAndReachMFAChallenge from '../../../utils/signInAndReachMFAChallenge';

export const test = mergeTests(
	accountSettingsPagesTest,
	dataApiHelpersTest,
	loginTest(),
	multiFactorAuthenticationPagesTest
);

async function setUpTimeBasedOTP(page: Page) {
	const accountSettingsPage = new AccountSettingsPage(page);

	await accountSettingsPage.goToMultiFactorAuthenticationSettings();

	const sharedSecret = await page.getByLabel('Shared Secret').inputValue();

	await expect(async () => {
		const removeButton = page.getByRole('button', {
			name: 'Remove Configured Time-Based One-Time Password',
		});

		if (await removeButton.isVisible()) {
			return;
		}

		await page
			.getByLabel('Time-Based One-Time Password')
			.fill(generateTimeBasedOTP(sharedSecret), {timeout: 5000});

		await page.getByRole('button', {name: 'Submit'}).click({timeout: 5000});

		await expect(removeButton).toBeVisible({timeout: 5000});
	}).toPass({timeout: 30000});

	return sharedSecret;
}

test('LPD-48214 verify that QR code is visible', async ({
	accountSettingsPage,
	multiFactorAuthenticationConfigurationPage,
	page,
	timeBasedOneTimePasswordConfigurationPage,
}) => {
	await multiFactorAuthenticationConfigurationPage.goto();

	await multiFactorAuthenticationConfigurationPage.enable();

	await timeBasedOneTimePasswordConfigurationPage.goto();

	await timeBasedOneTimePasswordConfigurationPage.enable();

	await accountSettingsPage.goToMultiFactorAuthenticationSettings();

	await expect(
		await page.getByAltText('otp-configuration-qrcode').getAttribute('src')
	).not.toBeNull();

	await timeBasedOneTimePasswordConfigurationPage.goto();

	await timeBasedOneTimePasswordConfigurationPage.resetConfiguration();

	await multiFactorAuthenticationConfigurationPage.goto();

	await multiFactorAuthenticationConfigurationPage.resetConfiguration();
});

test(
	'signs in with a time-based one-time password and falls back to email OTP once it is removed',
	{tag: ['@LPS-98267', '@LPS-101744']},
	async ({
		apiHelpers,
		browser,
		emailOneTimePasswordConfigurationPage,
		multiFactorAuthenticationConfigurationPage,
		timeBasedOneTimePasswordConfigurationPage,
	}) => {
		test.setTimeout(120000);

		const user = await apiHelpers.headlessAdminUser.postUserAccount();

		// Sign the user in while multi-factor authentication is still
		// disabled, so the session can reach the setup page without a code

		let userContext = await browser.newContext();

		let userPage = await userContext.newPage();

		await performLoginViaApi({
			page: userPage,
			password: 'test',
			screenName: user.alternateName,
		});

		try {

			// Enable multi-factor authentication, email OTP, and time-based OTP

			await multiFactorAuthenticationConfigurationPage.goto();

			await multiFactorAuthenticationConfigurationPage.enable();

			await emailOneTimePasswordConfigurationPage.goto();

			await emailOneTimePasswordConfigurationPage.enable();

			await timeBasedOneTimePasswordConfigurationPage.goto();

			await timeBasedOneTimePasswordConfigurationPage.enable();

			// Set up the time-based OTP from Account Settings

			const sharedSecret = await setUpTimeBasedOTP(userPage);

			// Sign in again with a code generated from the same shared secret

			await performLogout(userPage);

			await userContext.close();

			({userContext, userPage} = await signInAndReachMFAChallenge(
				browser,
				user.emailAddress
			));

			const timeBasedOTPInput = userPage.getByLabel(
				'Time-Based One-Time Password'
			);

			await expect(timeBasedOTPInput).toBeVisible();

			const userProfileMenuButton =
				userPage.getByTitle('User Profile Menu');

			await expect(async () => {
				await timeBasedOTPInput.fill(
					generateTimeBasedOTP(sharedSecret),
					{timeout: 5000}
				);

				await userPage
					.getByRole('button', {name: 'Submit'})
					.click({timeout: 5000});

				await expect(userProfileMenuButton).toBeVisible({
					timeout: 5000,
				});
			}).toPass({timeout: 30000});

			// Remove the time-based OTP, which brings back the setup form

			const accountSettingsPage = new AccountSettingsPage(userPage);

			await accountSettingsPage.goToMultiFactorAuthenticationSettings();

			await userPage
				.getByRole('button', {
					name: 'Remove Configured Time-Based One-Time Password',
				})
				.click();

			await expect(userPage.getByLabel('Shared Secret')).toBeVisible();

			// Without a time-based OTP, sign in falls back to email OTP

			await performLogout(userPage);

			await userContext.close();

			({userContext, userPage} = await signInAndReachMFAChallenge(
				browser,
				user.emailAddress
			));

			await expect(
				userPage.locator('[id$="sendEmailButton"]')
			).toBeVisible();
			await expect(
				userPage.getByLabel('Time-Based One-Time Password')
			).toBeHidden();
		}
		finally {
			await userContext.close();

			await timeBasedOneTimePasswordConfigurationPage.goto();

			await timeBasedOneTimePasswordConfigurationPage.resetConfiguration();

			await emailOneTimePasswordConfigurationPage.goto();

			await emailOneTimePasswordConfigurationPage.resetConfiguration();

			await multiFactorAuthenticationConfigurationPage.goto();

			await multiFactorAuthenticationConfigurationPage.resetConfiguration();
		}
	}
);

test(
	'shows the checker with the higher order first',
	{tag: ['@LPS-86515']},
	async ({
		apiHelpers,
		browser,
		emailOneTimePasswordConfigurationPage,
		multiFactorAuthenticationConfigurationPage,
		timeBasedOneTimePasswordConfigurationPage,
	}) => {
		test.setTimeout(120000);

		const user = await apiHelpers.headlessAdminUser.postUserAccount();

		let userContext = await browser.newContext();

		let userPage = await userContext.newPage();

		await performLoginViaApi({
			page: userPage,
			password: 'test',
			screenName: user.alternateName,
		});

		try {

			// Give email OTP a higher order than time-based OTP, which comes
			// first by default

			await multiFactorAuthenticationConfigurationPage.goto();

			await multiFactorAuthenticationConfigurationPage.enable();

			await emailOneTimePasswordConfigurationPage.goto();

			await emailOneTimePasswordConfigurationPage.enable({order: 100});

			await timeBasedOneTimePasswordConfigurationPage.goto();

			await timeBasedOneTimePasswordConfigurationPage.enable({order: 10});

			await setUpTimeBasedOTP(userPage);

			await performLogout(userPage);

			await userContext.close();

			({userContext, userPage} = await signInAndReachMFAChallenge(
				browser,
				user.emailAddress
			));

			await expect(
				userPage.locator('[id$="sendEmailButton"]')
			).toBeVisible();
			await expect(
				userPage.getByLabel('Time-Based One-Time Password')
			).toBeHidden();
		}
		finally {
			await userContext.close();

			await timeBasedOneTimePasswordConfigurationPage.goto();

			await timeBasedOneTimePasswordConfigurationPage.resetConfiguration();

			await emailOneTimePasswordConfigurationPage.goto();

			await emailOneTimePasswordConfigurationPage.resetConfiguration();

			await multiFactorAuthenticationConfigurationPage.goto();

			await multiFactorAuthenticationConfigurationPage.resetConfiguration();
		}
	}
);
