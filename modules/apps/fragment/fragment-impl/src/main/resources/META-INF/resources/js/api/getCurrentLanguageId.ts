/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {getSelectedLanguageId} from './LocalizationSelect';

/**
 * Returns the language the form of `inputElement` is being edited in, which
 * is the user's language when the form offers it, and the default language
 * otherwise.
 */
export function getCurrentLanguageId({
	availableLanguageIds,
	defaultLanguageId,
	inputElement,
}: {
	availableLanguageIds?: string[];
	defaultLanguageId: Liferay.Language.Locale;
	inputElement?: HTMLElement;
}): Liferay.Language.Locale {
	const form = inputElement?.closest('.lfr-layout-structure-item-form');

	return (
		getSelectedLanguageId(form?.id) ||
		(availableLanguageIds?.includes(Liferay.ThemeDisplay.getLanguageId())
			? Liferay.ThemeDisplay.getLanguageId()
			: defaultLanguageId)
	);
}
