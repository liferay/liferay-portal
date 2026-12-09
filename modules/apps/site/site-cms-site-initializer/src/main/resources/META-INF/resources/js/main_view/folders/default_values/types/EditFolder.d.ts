/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {LiferayEditorConfig} from 'frontend-editor-ckeditor-web';

import {ObjectFieldInputOption} from '../../../../common/components/forms/ObjectFieldInput';

export type AvailableField = {
	label: string;
	listTypeDefinitionERC?: string;
	listTypeDefinitionName?: string;
	localized: boolean;
	maxLength?: number;
	name: string;
	options?: ObjectFieldInputOption[];
	type: string;
	typeLabel: string;
};

export type DefaultValue = {
	listTypeDefinitionERC?: string;
	name: string;
	type: string;
	value: unknown;
};

export type DefaultValuesProps = {
	availableFields: AvailableField[];
	editorConfig?: LiferayEditorConfig;
	entriesCount: number;
	externalReferenceCode: string | null;
	folderExternalReferenceCode: string;
	groupId: number;
	inheritedItems: InheritedDefaultValue[];
	items: DefaultValue[];
	subfoldersCount: number;
};

export type EditFolderNavigation = 'default-values' | 'general';

export type EditFolderValues = {
	defaultValues: DefaultValue[];
	description: string;
	name: Liferay.Language.LocalizedValue<string>;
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
	key?: string;
	label?: string;
	navigation: EditFolderNavigation;
	type: 'added' | 'changed' | 'removed';
};
