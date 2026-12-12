/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

export interface ActionItem {
	data: {
		id: string;
		module?: string;
		moduleProps?: Record<string, unknown>;
	};
	href?: string;
}

export interface ConfirmationMessage {
	bodyHTML: string;
	partialSuccessMessage: string;
	successMessage: string;
	title: string;
}

interface Creator {
	additionalName: string;
	contentType: string;
	externalReferenceCode: string;
	familyName: string;
	givenName: string;
	id: number;
	name: string;
}

interface DeleteAction {
	href: string;
	method: string;
}

export interface DesignAsset {
	actions?: EntryActions;
	dateModified: string;
	embedded: {
		externalReferenceCode: string;
		markedAsDefault?: boolean;
		name: string;
		status?: 'Approved' | 'Draft';
	};
	entryClassName: string;
}

export interface DesignLibrary {
	actions?: EntryActions;
	assetLibraryKey: string;
	creator: Creator;
	dateModified: string;
	description: string;
	externalReferenceCode: string;
	id: number;
	name: string;
	siteId: number;
}

export interface DesignLibraryItemData {
	entryClassName?: string;
	type?: string | number;
}

export type DesignLibraryResourceCreationItem =
	| LinkDesignLibraryResourceCreationItem
	| ModalDesignLibraryResourceCreationItem;

export interface DesignLibraryResourceType {
	color: string;
	creationItems?: DesignLibraryResourceCreationItem[];
	creationItemsCategoryKey?: string;
	creationItemsSubmenuLabel?: string;
	defaultActionId: string;
	deleteErrorMessages?: Record<string, string>;
	entryClassName: string;
	key: string;
	label: string;
	symbol: string;
	type?: string | null;
}

export interface EntryActions {
	delete?: DeleteAction;
}

interface LinkDesignLibraryResourceCreationItem {
	href: string;
	id: string;
	label: string;
}

interface ModalDesignLibraryResourceCreationItem {
	id: string;
	label: string;
	module: string;
	moduleProps: Record<string, unknown>;
}

export interface Site {
	descriptiveName: string;
	externalReferenceCode: string;
	id: string;
	logo: string;
	name: string;
	searchable: boolean;
}
