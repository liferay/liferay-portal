/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React from 'react';

import {
	EConfigInURLKeys,
	IConfigInURLUpdaterThunk,
	IDataSetData,
	IDataSetPageData,
	IFDSState,
	IInlineEditingSettings,
	IInternalRenderer,
	IItemsActions,
	TRenderer,
	TSort,
} from './utils/types';
import {IUserConfiguration} from './views/ViewsContext';

export interface IFrontendDataSetContext {
	actionParameterName?: string | null;
	allItemsSelectedActive: boolean;
	apiURL?: string;
	appURL?: string;
	applyItemInlineUpdates: Function;
	createInlineItem: Function;
	customDataRenderers?: Array<any>;
	customRenderers?: {
		listSection?: Array<IInternalRenderer>;
		tableCell?: Array<TRenderer>;
	};
	executeAsyncItemAction: ({
		errorMessage,
		method,
		requestBody,
		setActionItemLoading,
		successMessage,
		url,
	}: {
		errorMessage?: string;
		method?: string;
		requestBody?: string;
		setActionItemLoading?: (loading: boolean) => void;
		successMessage?: string;
		url: string;
	}) => Promise<void>;
	forceSortsUpdate: (sorts: TSort[]) => void;
	formId?: string;
	formName?: string;
	getItemActionsHelpText?: (itemData: any) => React.ReactNode;
	globalFDSState: IFDSState;
	hideManagementBarInEmptyState?: boolean;
	highlightItems: Function;
	highlightedItemsValue?: Array<string>;
	id: string;
	infoPanelId?: string;
	infoPanelOpen?: boolean;
	inlineAddingSettings?: {
		apiURL?: string;
		defaultBodyContent?: object;
	};
	inlineEditingSettings?: IInlineEditingSettings;
	isItemSelected: (value: any) => boolean;
	itemsActions?: Array<IItemsActions>;
	itemsChanges?: {[key: string]: any};
	loadData: Function;
	modalId?: string;
	namespace?: string;
	nestedItemsKey?: string;
	nestedItemsReferenceKey?: string;
	onActionDropdownItemClick: Function;
	onBulkActionItemClick: Function;
	onClearResultsBar: () => void;
	onClearSearch: () => void;
	onFilterChange: Function;
	onInfoPanelToggleButtonClick: Function;
	onItemsChange: ({itemKey, items}: {itemKey: string; items: any}) => void;
	onSearch: ({query}: {query: string}) => void;
	onSnapshotChange: Function;
	onViewChange: (viewName: string) => void;
	openModal: Function;
	openSidePanel: Function;
	patchItem: (
		item: any,
		patch: object,
		options?: {silent?: boolean}
	) => Promise<any>;
	portletId?: string;
	requestPage?: (
		page: number,
		signal?: AbortSignal,
		pageSize?: number
	) => Promise<IDataSetPageData>;
	saveDataSetUserConfigurationURL?: string;
	searchAsYouType: boolean;
	searchParam?: string;
	searchSuggestionsEnabled: boolean;
	searching: boolean;
	selectItems: (
		value: any,
		forceSingleSelection?: boolean,
		selectedItem?: any
	) => void;
	selectable?: boolean;
	selectedItems?: Array<any>;
	selectedItemsKey: string;
	selectedItemsValue?: Array<any>;
	selectionType?: 'single' | 'multiple';
	showBulkActionsManagementBar: boolean;
	showBulkActionsManagementBarActions: boolean;
	showColumnsVisibility: boolean;
	showInfoPanel: boolean;
	sidePanelId?: string;
	sorts?: Array<TSort>;
	style?: string;
	toggleItemInlineEdit: Function;
	total?: number;
	uniformActionsDisplay?: boolean;
	updateActiveSorts: IConfigInURLUpdaterThunk<EConfigInURLKeys.ACTIVE_SORTS>;
	updateAdditionalAPIURLParameters: (parameters: string) => void;
	updateDataSetItems: ({
		items,
		lastPage,
		page,
		pageSize,
		totalCount,
	}: IDataSetData) => void;
	updateFilters: IConfigInURLUpdaterThunk<EConfigInURLKeys.ACTIVE_FILTERS>;
	updateItem: Function;
	updateTotalSelectableItems: (totalSelectableItems?: number) => void;
	updateUserConfiguration: (
		configuration: IUserConfiguration
	) => Promise<void>;
	updateView: IConfigInURLUpdaterThunk<EConfigInURLKeys.VIEW_NAME>;
	updateVisibleFields: IConfigInURLUpdaterThunk<EConfigInURLKeys.VISIBLE_FIELDS>;
}

const FrontendDataSetContext = React.createContext({
	allItemsSelectedActive: false,
	applyItemInlineUpdates: () => {},
	createInlineItem: () => {},
	executeAsyncItemAction: () => {},
	forceSortsUpdate: () => {},
	hideManagementBarInEmptyState: false,
	highlightItems: () => {},
	id: '',
	isItemSelected: () => false,
	loadData: () => {},
	onActionDropdownItemClick: () => {},
	onBulkActionItemClick: () => {},
	onFilterChange: () => {},
	onInfoPanelToggleButtonClick: () => {},
	onItemsChange: () => {},
	onSearch: () => {},
	onSnapshotChange: () => {},
	openModal: () => {},
	openSidePanel: () => {},
	searchAsYouType: false,
	searchSuggestionsEnabled: false,
	selectItems: () => {},
	selectable: false,
	selectedItems: [],
	selectedItemsValue: [],
	showColumnsVisibility: true,
	toggleItemInlineEdit: () => {},
	updateAdditionalAPIURLParameters: () => {},
	updateDataSetItems: () => {},
	updateItem: () => {},
	updateTotalSelectableItems: () => {},
} as unknown as IFrontendDataSetContext);

export default FrontendDataSetContext;
