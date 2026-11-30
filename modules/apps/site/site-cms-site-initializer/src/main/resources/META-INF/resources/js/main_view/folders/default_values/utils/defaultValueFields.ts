/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

export type DefaultValueField = {
	component: 'input' | 'textarea';
	label: string;
	name: string;
	type: string;
};

export function getDefaultValueFields(): DefaultValueField[] {
	return [
		{
			component: 'input',
			label: Liferay.Language.get('title'),
			name: 'title',
			type: 'Text',
		},
		{
			component: 'textarea',
			label: Liferay.Language.get('description'),
			name: 'description',
			type: 'RichText',
		},
	];
}

export function getDefaultValueFieldLabel(name: string): string {
	const defaultValueField = getDefaultValueFields().find(
		(field) => field.name === name
	);

	return defaultValueField?.label ?? name;
}
