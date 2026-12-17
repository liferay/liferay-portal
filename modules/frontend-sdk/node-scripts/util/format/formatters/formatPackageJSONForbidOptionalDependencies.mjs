/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import print from '../../print.mjs';

export default async function formatPackageJSONForbidOptionalDependencies(
	packageJSONs
) {
	let checksPassed = true;

	print(
		1,
		print.subTitle(
			`> Checking 'package.json' files do not declare 'optionalDependencies'...\n`
		)
	);

	const offendingFiles = [];

	for (const {pkg, relPath} of packageJSONs) {
		if (pkg.optionalDependencies) {
			offendingFiles.push(relPath);
		}
	}

	if (offendingFiles.length) {
		print(
			2,
			print.error('ERROR:'),
			'Section',
			print.underline('optionalDependencies'),
			'must not be declared in:'
		);

		for (const file of offendingFiles.sort()) {
			print(3, file);
		}

		print(2, '');

		checksPassed = false;
	}

	return checksPassed;
}
