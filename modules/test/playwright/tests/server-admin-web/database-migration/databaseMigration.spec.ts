/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {loginTest} from '../../../fixtures/loginTest';
import {getRandomInt} from '../../../utils/getRandomInt';
import {databaseMigrationPagesTest} from './fixtures/databaseMigrationPagesTest';

export const test = mergeTests(databaseMigrationPagesTest, loginTest());

test(
	'LPD-102471 - The database migration section states what the export produces.',
	{tag: '@LPD-102471'},
	async ({databaseMigrationPage}) => {
		await databaseMigrationPage.goto();

		await expect(databaseMigrationPage.description).toContainText(
			'Exports the current database schema as SQL files for use with the DB Migration Importer Tool.'
		);
	}
);

test(
	'LPD-92611 - Exporting the database schema to a writable path shows a success message.',
	{tag: '@LPD-92611'},
	async ({databaseMigrationPage}) => {
		const exportFilesPath = `${await databaseMigrationPage.getLiferayHome()}/db-migration-schema-export-${getRandomInt()}`;

		await databaseMigrationPage.goto();

		await expect(databaseMigrationPage.tabLink).toBeVisible();

		try {
			await databaseMigrationPage.exportSchema(exportFilesPath);

			await expect(databaseMigrationPage.successToast).toContainText(
				`The database schema was exported successfully to ${exportFilesPath}`
			);
		}
		finally {
			await databaseMigrationPage.deleteExportedFiles(exportFilesPath);
		}
	}
);

test(
	'LPD-92611 - Exporting the database schema to an unwritable path shows an error message.',
	{tag: '@LPD-92611'},
	async ({databaseMigrationPage}) => {
		const liferayHome = await databaseMigrationPage.getLiferayHome();

		await databaseMigrationPage.goto();

		// A path segment longer than the file system limit cannot be created,
		// so the export fails regardless of the process privileges.

		await databaseMigrationPage.exportSchema(
			`${liferayHome}/${'a'.repeat(300)}`
		);

		await expect(databaseMigrationPage.errorAlert).toContainText(
			'Unable to export the database schema'
		);
	}
);

test(
	'LPD-119992 - Exporting the database schema outside the Liferay home shows an error message.',
	{tag: '@LPD-119992'},
	async ({databaseMigrationPage}) => {
		await databaseMigrationPage.goto();

		await databaseMigrationPage.exportSchema(
			`/tmp/db-migration-schema-export-${getRandomInt()}`
		);

		await expect(databaseMigrationPage.errorAlert).toContainText(
			'Unable to export the database schema. Verify the directory is writable and inside the Liferay home directory.'
		);
	}
);
