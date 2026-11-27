/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {SpaceSettings} from '../../../../common/types/Space';

export type Locale = {
	id: string;
	label: string;
	name: string;
	symbol: string;
};

export default function getLocales(spaceSettings?: SpaceSettings): {
	defaultLanguageId: string;
	locales: Locale[];
} {
	const availableLanguages = Liferay.Language.available as Record<
		string,
		string
	>;

	const languageIds = spaceSettings?.availableLanguageIds?.length
		? spaceSettings.availableLanguageIds
		: Object.keys(availableLanguages);

	return {
		defaultLanguageId:
			spaceSettings?.defaultLanguageId ||
			Liferay.ThemeDisplay.getDefaultLanguageId(),
		locales: languageIds.map((languageId) => {
			const label = languageId.replace('_', '-');

			return {
				id: languageId,
				label,
				name: availableLanguages[languageId] ?? label,
				symbol: label.toLowerCase(),
			};
		}),
	};
}
