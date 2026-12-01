/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import './loadEnv';

import {defineConfig, devices} from '@playwright/test';
import {existsSync} from 'fs';
import {basename, dirname, join} from 'path';

import {liferayConfig} from './core/liferayConfig';

const {baseUrl} = liferayConfig.environment;

const customConfigPath = join(
	__dirname,
	'..',
	'playwright-custom',
	'playwright.config.ts'
);

const customConfig = existsSync(customConfigPath)
	? require('../playwright-custom/playwright.config').default
	: {};

const outputDir = join(__dirname, 'test-results');

export default defineConfig(
	{
		expect: {
			timeout: 15 * 1000,
		},
		forbidOnly: !!process.env.CI,
		globalSetup: join(__dirname, 'globalSetup.ts'),
		outputDir,
		projects: [{name: basename(dirname(__dirname))}],
		reporter: [
			[
				'html',
				{
					open: 'never',
					outputFolder: join(__dirname, 'playwright-report'),
				},
			],
			['junit', {outputFile: join(outputDir, 'TEST-playwright.xml')}],
			['list'],
		],
		retries: process.env.CI ? 1 : 0,
		testDir: join(__dirname, '..', 'playwright-custom', 'tests'),
		timeout: 90 * 1000,
		use: {
			...devices['Desktop Chrome'],
			baseURL: baseUrl,
			screenshot: 'only-on-failure',
			trace: 'retain-on-failure',
		},
		workers: 1,
	},
	customConfig
);
