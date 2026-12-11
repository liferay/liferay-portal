/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import getFieldControls from './getFieldControls';

const LANGUAGE_ID_SUFFIX = /_([a-z]{2}_[A-Z]{2})$/;

export default function getLocalizedValues(
	form: Element,
	objectFields: Array<{localized?: boolean; name: string}>
): Record<string, Record<string, string>> {
	const localizedValues: Record<string, Record<string, string>> = {};

	objectFields.forEach(({localized, name}) => {
		if (!localized) {
			return;
		}

		const values: Record<string, string> = {};

		getFieldControls(form, name).forEach((control) => {
			const languageId = control
				.getAttribute('name')
				?.match(LANGUAGE_ID_SUFFIX)?.[1];

			if (
				languageId &&
				(control instanceof HTMLInputElement ||
					control instanceof HTMLTextAreaElement) &&
				control.value.trim()
			) {
				values[languageId] = control.value;
			}
		});

		localizedValues[`${name}_i18n`] = values;
	});

	return localizedValues;
}
