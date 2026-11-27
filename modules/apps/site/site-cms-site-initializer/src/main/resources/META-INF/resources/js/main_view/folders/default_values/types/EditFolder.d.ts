/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

export type DefaultValue = {
	listTypeDefinitionERC?: string;
	name: string;
	type: string;
	value: unknown;
};

export type DefaultValuesProps = {
	externalReferenceCode: string | null;
	folderExternalReferenceCode: string;
	groupId: number;
	inheritedItems: InheritedDefaultValue[];
	items: DefaultValue[];
};

export type EditFolderNavigation = 'default-values' | 'general';

export type EditFolderValues = {
	defaultValues: DefaultValue[];
	description: string;
	name: string;
};

export type InheritedDefaultValue = DefaultValue & {
	source: {
		className: string;
		editFolderURL?: string;
		externalReferenceCode: string;
		name?: string;
	};
};

export type UnsavedChange = {
	field: string;
	navigation: EditFolderNavigation;
	type: 'added' | 'changed' | 'removed';
};
