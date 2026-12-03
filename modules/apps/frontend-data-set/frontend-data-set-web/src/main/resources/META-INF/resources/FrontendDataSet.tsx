/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayLoadingIndicator from '@clayui/loading-indicator';
import {ClayPaginationBarWithBasicItems} from '@clayui/pagination-bar';
import {useControlledState} from '@clayui/shared';
import {useIsMounted, useThunk} from '@liferay/frontend-js-react-web';
import {useLiferayState} from '@liferay/frontend-js-state-web/react';
import classNames from 'classnames';
import {openToast, useStableCallback} from 'frontend-js-components-web';
import {
	ClientExtensionDefinition,
	ClientExtensionResolution,
	deepClone,
	escapeHTML,
	fetch,
	getObjectValueFromPath,
	loadClientExtensions,
	loadModule,
} from 'frontend-js-web';
import React, {
	RefObject,
	useCallback,
	useContext,
	useEffect,
	useLayoutEffect,
	useMemo,
	useReducer,
	useRef,
	useState,
} from 'react';

import DragLayer from './dnd/DragLayer';
import FDSDndProvider from './dnd/FDSDndProvider';
import isFileDropEnabled from './utils/isFileDropEnabled';

import './styles/main.scss';
import DnDContext from './DnDContext';
import FrontendDataSetContext from './FrontendDataSetContext';
import useFDSDrop from './dnd/useFDSDrop';
import useFileUploader from './dnd/useFileUploader';
import EmptyState from './empty_state/EmptyState';
import {InfoPanel} from './info_panel/InfoPanel';
import {
	IInlineNotificationComponent,
	InlineNotification,
} from './inline_notification/InlineNotification';
import ManagementBar from './management_bar/ManagementBar';

// @ts-ignore

import Modal from './modal/Modal';

// @ts-ignore

import SidePanel from './side_panel/SidePanel';
import filterCreationActions from './utils/actionItems/filterCreationActions';
import canUpdateItem from './utils/canUpdateItem';
import {readConfigFromURL} from './utils/configInURL';
import {IConnectedFDSState} from './utils/connection/types';
import {useOfferedCustomConfigs} from './utils/connection/useOfferedCustomConfigs';
import EVENTS from './utils/eventsDefinitions';
import {activateFilter} from './utils/filters/activateFilter';
import {deactivateFilter} from './utils/filters/deactivateFilter';
import {getOdataFiltersStrings} from './utils/filters/getOdataFiltersStrings';
import {getOrCreateFDSAtom} from './utils/getOrCreateFDSAtom';
import getRandomId from './utils/getRandomId';

// @ts-ignore

import {formatItemChanges, getCurrentItemUpdates} from './utils/index';
import {loadData} from './utils/loadData';

// @ts-ignore

import {logError} from './utils/logError';
import recentSearches from './utils/recentSearches';
import {transformAdditionalAPIURLParameters} from './utils/transformAdditionalAPIURLParameters';
import transformDataSetItems from './utils/transformDataSetItems';
import {
	EConfigInURLBehavior,
	EConfigInURLKeys,
	IBaseFilterState,
	IConfigInURL,
	IDataSetData,
	IDataSetPageData,
	IFDSState,
	IField,
	IFrontendDataSetProps,
	IModalConfig,
	IRequestOptions,
	ISelectionFilterState,
	ISelectionFilterStateItem,
	ISuccessNotification,
	ITableSchema,
	IView,
	TSort,
	VisibleFieldNames,
} from './utils/types';
import useConfigInURL, {useUpdateConfig} from './utils/useConfigInURL';
import ViewErrorAlert from './views/ViewErrorAlert';
import ViewErrorBoundary from './views/ViewErrorBoundary';
import ViewsContext, {
	ISnapshot,
	ISnapshots,
	IUserConfiguration,
} from './views/ViewsContext';
import {getClientExtensionViewComponent} from './views/client_extension/ClientExtensionView';
import getViewComponent from './views/getViewComponent';
import viewsReducer, {EViewsActionTypes} from './views/viewsReducer';

import type {FDSVisualizationMode} from '@liferay/js-api/data-set';

const DEFAULT_PAGINATION_DELTA = 20;
const DEFAULT_PAGINATION_PAGE_NUMBER = 1;

const getTableFields = (
	views: Array<IView>
): Array<IField & {fieldName: string}> | undefined => {
	const view = views.find(
		({name}) => name && name.toLowerCase().includes('table')
	);

	if (!view) {
		return undefined;
	}

	const fields = (view.schema as ITableSchema | undefined)?.fields ?? [];

	return fields.map((field: IField) => ({
		...field,
		fieldName: String(field.fieldName).replaceAll('.', ','),
	}));
};

const getDefaultVisibleFieldNames = (
	views: Array<IView>
): VisibleFieldNames => {
	const defaultVisibleFieldNames: VisibleFieldNames = {};

	const fields = getTableFields(views) ?? [];

	if (!fields.some(({hidden}) => hidden)) {
		return defaultVisibleFieldNames;
	}

	fields.forEach(({fieldName, hidden}) => {
		defaultVisibleFieldNames[fieldName] = !hidden;
	});

	return defaultVisibleFieldNames;
};

const getSnapshotByERC = (
	snapshots: Array<ISnapshots> | undefined,
	erc: string
): ISnapshot | undefined =>
	(snapshots ?? [])
		.flatMap((group: ISnapshots) => group.items)
		.find((snapshot: ISnapshot) => snapshot.erc === erc);

const hasItemValue = (values: Array<any>, value: any) =>
	values.some((element) => String(element) === String(value));

const FrontendDataSetContent = ({
	actionParameterName,
	additionalAPIURLParameters: initialAdditionalAPIURLParameters,
	additionalAPIURLParametersTransformer,
	apiURL,
	appURL,
	atom,
	bulkActions = [],
	configInURLBehavior = EConfigInURLBehavior.PUSH,
	creationMenu: initialCreationMenu,
	currentURL,
	customDataRenderers,
	customRenderers,
	defaultInfoPanelOpen = false,
	defaultSelectedItems,
	emptyState,
	filters: initialFilters,
	formId,
	formName,
	getItemActionsHelpText,
	groupedFilters,
	header,
	hideManagementBarInEmptyState = false,
	id,
	infoPanelComponent,
	infoPanelContainerRef,
	infoPanelPosition,
	inlineAddingSettings,
	inlineEditingSettings,
	inlineNotificationComponent,
	items: itemsProp,
	itemsActions,
	namespace,
	nestedItemsKey,
	nestedItemsReferenceKey,
	onActionDropdownItemClick,
	onBulkActionItemClick,
	onItemsPropSearch,
	onSelectedItemsChange,
	overrideEmptyResultView,
	pagination,
	portletId,
	saveDataSetUserConfigurationURL,
	searchAsYouType = false,
	searchSuggestionsEnabled = false,
	selectAllExclusionsEnabled = false,
	selectedItems: externalSelectedItems,
	selectedItemsKey = 'id',
	selectionType,
	showBulkActionsManagementBar = true,
	showBulkActionsManagementBarActions = true,
	showColumnsVisibility = true,
	showManagementBar = true,
	showNavBarWhenSelected = false,
	showPagination = true,
	showSearch = true,
	showSelectAll = false,
	sidePanelId,
	snapshots = [],
	snapshotsEnabled,
	sorts: sortsProp = [],
	style = 'default',
	uniformActionsDisplay,
	userConfiguration = null,
	views,
}: IFrontendDataSetProps) => {
	const {fileDropSettings} = useContext(DnDContext);

	const [getActiveSorts, updateActiveSorts] = useConfigInURL({
		configInURLBehavior,
		configReader: (sorts: Array<TSort> | undefined) => {
			return sorts;
		},
		configWriter: (
			sorts: Array<TSort> | undefined
		): Array<TSort> | undefined => {
			if (sorts?.every((sort: TSort) => !sort.active)) {
				return [];
			}

			return sorts
				?.filter((sort: TSort) => sort.active)
				.map((sort: TSort) => {
					return {
						direction: sort.direction,
						key: sort.key,
					};
				});
		},
		id,
		stateDispatcher: {
			key: EConfigInURLKeys.ACTIVE_SORTS,
			type: EViewsActionTypes.UPDATE_SORTING,
		},
	});

	const [getFilters, updateFilters] = useConfigInURL({
		configInURLBehavior,
		configReader: (filters: Array<any> | undefined) => {
			return filters;
		},
		configWriter: (
			filters: Array<any> | undefined
		): Array<any> | undefined => {
			if (filters?.every((filter) => !filter.active)) {
				return [];
			}

			return filters
				?.filter((filter: any) => filter.active)
				.map((filter: any) => {
					return {
						id: filter.id,
						selectedData:
							filter.type === 'selection'
								? {
										...filter.selectedData,
										selectedItems:
											filter.selectedData.selectedItems.map(
												(
													item: ISelectionFilterStateItem
												) => {
													if (filter.items?.length) {
														const newSelectedItem =
															{...item};

														delete newSelectedItem.label;

														return newSelectedItem;
													}

													return item;
												}
											),
									}
								: filter.selectedData,
					};
				});
		},
		id,
		stateDispatcher: {
			key: EConfigInURLKeys.ACTIVE_FILTERS,
			type: EViewsActionTypes.NOOP,
		},
	});

	const [getDelta, updateDelta] = useConfigInURL({
		additionalStateDispatchers: [
			{
				key: EConfigInURLKeys.PAGE_NUMBER,
				type: EViewsActionTypes.UPDATE_PAGE_NUMBER,
				value: 1,
			},
		],
		configInURLBehavior,
		configReader: (delta: number | undefined) => {
			if (!delta || isNaN(delta) || delta < 1) {
				return undefined;
			}

			return delta;
		},
		id,
		stateDispatcher: {
			key: EConfigInURLKeys.DELTA,
			type: EViewsActionTypes.UPDATE_PAGINATION_DELTA,
		},
	});

	const [getPageNumber, updatePageNumber] = useConfigInURL({
		configInURLBehavior,
		configReader: (pageNumber: number | undefined) => {
			if (!pageNumber || isNaN(pageNumber) || pageNumber < 1) {
				return 1;
			}

			return pageNumber;
		},
		id,
		stateDispatcher: {
			key: EConfigInURLKeys.PAGE_NUMBER,
			type: EViewsActionTypes.UPDATE_PAGE_NUMBER,
		},
	});

	const [getSearchParam] = useConfigInURL({
		configInURLBehavior,

		configReader: (searchParam: string | undefined) => {
			if (!searchParam) {
				return '';
			}

			return searchParam;
		},
		configWriter: (searchParam: string | undefined): string | undefined => {
			if (!searchParam || !searchParam.length) {
				return undefined;
			}

			return searchParam;
		},
		id,
		stateDispatcher: {
			key: EConfigInURLKeys.SEARCH_PARAM,
			type: EViewsActionTypes.UPDATE_SEARCH_PARAM,
		},
	});

	const [getView, updateView] = useConfigInURL({
		configInURLBehavior,
		configReader: (viewName: string | undefined) => {
			const view = views.find(({name}) => name === viewName);

			if (view) {
				return viewName;
			}

			return undefined;
		},
		id,
		stateDispatcher: {
			key: EConfigInURLKeys.VIEW_NAME,
			type: EViewsActionTypes.UPDATE_ACTIVE_VIEW,
		},
	});

	const [getVisibleFields, updateVisibleFields] = useConfigInURL({
		configInURLBehavior,
		configReader: (visibleFieldNames: VisibleFieldNames | undefined) => {
			const fields = getTableFields(views);

			if (fields && visibleFieldNames) {
				const updatedVisibleFieldNames: VisibleFieldNames = {};

				fields.forEach(({fieldName, hidden}) => {
					if (visibleFieldNames[fieldName] !== undefined) {
						updatedVisibleFieldNames[fieldName] =
							visibleFieldNames[fieldName];
					}
					else {
						updatedVisibleFieldNames[fieldName] = !hidden;
					}
				});

				return updatedVisibleFieldNames;
			}

			return undefined;
		},
		configWriter: (
			visibleFields: VisibleFieldNames | undefined
		): VisibleFieldNames | undefined => {
			return visibleFields;
		},
		id,
		stateDispatcher: {
			key: EConfigInURLKeys.VISIBLE_FIELDS,
			type: EViewsActionTypes.UPDATE_VISIBLE_FIELD_NAMES,
		},
	});

	const updateConfigInURL = useUpdateConfig({
		configInURLBehavior,
		id,
	});

	const memoizedAtom = useMemo(
		() => getOrCreateFDSAtom({atom, fdsName: id}),
		[atom, id]
	);

	const [additionalAPIURLParameters, setAdditionalAPIURLParameters] =
		useState(initialAdditionalAPIURLParameters);
	const [globalFDSState, setGlobalFDSState] =
		useLiferayState<IFDSState>(memoizedAtom);

	const {appliedCustomConfigs, connectionFilters, filteringOwnerAppId} =
		globalFDSState as IConnectedFDSState;

	const [customConfigsOffered, setCustomConfigsOffered] = useState(false);

	const {getCustomConfigs, settled: customConfigsSettled} =
		useOfferedCustomConfigs({
			configInURLBehavior,
			customConfigsOffered,
			filteringOwnerAppId,
			id,
			offeredCustomConfigs: globalFDSState.offeredCustomConfigs,
			onGiveUp: () => {
				const unfrozenGlobalFDSState: IFDSState =
					deepClone(globalFDSState);

				delete unfrozenGlobalFDSState.offeredCustomConfigs;

				setGlobalFDSState(unfrozenGlobalFDSState);
			},
		});

	const filteringDelegated =
		Boolean(filteringOwnerAppId) || !customConfigsSettled;

	const [globalFDSStateInitialized, setGlobalFDSStateInitialized] =
		useState(false);
	const [cellClientExtensionsLoaded, setCellClientExtensionsLoaded] =
		useState(false);
	const [cellClientExtensionsLoading, setCellClientExtensionsLoading] =
		useState(false);
	const [filterClientExtensionsLoaded, setFilterClientExtensionsLoaded] =
		useState(false);
	const [filterClientExtensionsLoading, setFilterClientExtensionsLoading] =
		useState(false);
	const [componentLoading, setComponentLoading] = useState(false);
	const [creationMenu, setCreationMenu] = useState(initialCreationMenu);
	const [dataLoading, setDataLoading] = useState(!!apiURL);
	const dataSetSupportInfoPanelIdRef = useRef(
		`support-info-panel-${getRandomId()}`
	);
	const dataSetSupportModalIdRef = useRef(`support-modal-${getRandomId()}`);
	const dataSetSupportSidePanelIdRef = useRef(
		sidePanelId || `support-side-panel-${getRandomId()}`
	);

	const [highlightedItemsValue, setHighlightedItemsValue] = useState([]);
	const [infoPanelOpen, setInfoPanelOpen] =
		useState<boolean>(defaultInfoPanelOpen);
	const [searching, setSearching] = useState(!!apiURL);
	const [items, setItems] = useState(itemsProp || []);
	const [itemsChanges, setItemsChanges] = useState<{[key: string]: any}>({});

	const [allItemsSelectedActive, setAllItemsSelectedActive] = useState(false);

	const [selectAllExclusionItemsValue, setSelectAllExclusionItemsValue] =
		useState<any[]>([]);

	const [selectedItems = [], setSelectedItems] = useControlledState({
		defaultName: 'selectedItems',
		defaultValue: defaultSelectedItems ?? undefined,
		handleName: 'onSelectedItemsChange',
		name: 'selectedItems',
		onChange: onSelectedItemsChange,
		value: externalSelectedItems,
	});

	let selectedItemsValue = selectedItems.map((item) =>
		getObjectValueFromPath({object: item, path: selectedItemsKey})
	);

	if (allItemsSelectedActive) {
		selectedItemsValue = items.map((item) =>
			getObjectValueFromPath({object: item, path: selectedItemsKey})
		);
	}

	const unloadedDefaultSelectedItemsRef = useRef<Array<any>>(
		defaultSelectedItems?.filter(
			(item) =>
				getObjectValueFromPath({
					object: item,
					path: selectedItemsKey,
				}) !== null
		) ?? []
	);

	const selectedItemsRef = useRef(selectedItems);

	selectedItemsRef.current = selectedItems;

	const setSelectedItemsRef = useRef(setSelectedItems);

	setSelectedItemsRef.current = setSelectedItems;

	const [total, setTotal] = useState(0);

	const [totalSelectableItems, setTotalSelectableItems] = useState<number>();

	const selectedItemsCount = allItemsSelectedActive
		? (totalSelectableItems ?? total) - selectAllExclusionItemsValue.length
		: selectedItemsValue.length;

	useEffect(() => {
		if (allItemsSelectedActive && !!total && !selectedItemsCount) {
			setAllItemsSelectedActive(false);
			setSelectedItems([]);
		}
	}, [allItemsSelectedActive, selectedItemsCount, setSelectedItems, total]);

	const isMounted = useIsMounted();

	const updateFilterActivation = ({
		newFilters,
		oldFilters,
	}: {
		newFilters: Array<IBaseFilterState> | undefined;
		oldFilters: Array<IBaseFilterState>;
	}): Array<IBaseFilterState> => {
		if (!newFilters) {
			return oldFilters;
		}

		return oldFilters.map((filter: IBaseFilterState): IBaseFilterState => {
			const newFilter = newFilters.find(
				(newFilter) => newFilter.id === filter.id
			);

			if (!newFilter) {
				return deactivateFilter(filter);
			}

			if (filter.type !== 'selection') {
				return activateFilter({
					filter,
					selectedData: {
						...filter.selectedData,
						...newFilter.selectedData,
					},
				});
			}

			const selectionFilter = filter as ISelectionFilterState;
			const newSelectionFilter = newFilter as ISelectionFilterState;

			return activateFilter({
				filter: selectionFilter,
				selectedData: {
					...selectionFilter.selectedData,
					...newSelectionFilter.selectedData,
					selectedItems:
						newSelectionFilter.selectedData?.selectedItems.map(
							(newItem) => {
								const selectedItem =
									selectionFilter.items?.find(
										(item: ISelectionFilterStateItem) =>
											item.value === newItem.value
									);

								if (selectedItem) {
									return selectedItem;
								}

								return newItem;
							}
						),
				},
			});
		});
	};

	const updateSortsActivation = ({
		newSorts,
		oldSorts,
	}: {
		newSorts: Array<TSort> | undefined;
		oldSorts: Array<TSort>;
	}): Array<TSort> => {
		if (!newSorts) {
			return oldSorts;
		}

		const remainingNewSorts = [...newSorts];

		return [
			...oldSorts.map((sort: TSort) => {
				const activeSortIndex = remainingNewSorts?.findIndex(
					(activeSort: TSort) => {
						return activeSort.key === sort.key;
					}
				);

				if (activeSortIndex !== -1) {
					const activeSort = remainingNewSorts[activeSortIndex];

					remainingNewSorts.splice(activeSortIndex, 1);

					return {
						...sort,
						active: true,
						direction: activeSort.direction,
					};
				}

				return {
					...sort,
					active: false,
				};
			}),
			...remainingNewSorts.map((sort: TSort) => {
				return {...sort, active: true};
			}),
		];
	};

	const hasURLState = () =>
		Boolean(
			getView() ||
				getDelta() ||
				getActiveSorts()?.length ||
				getFilters()?.length ||
				getSearchParam()
		);

	const getInitialViewsState = () => {
		const initialDelta = pagination?.initialDelta;

		const defaultSnapshot: any = {
			modifiedFields: {},
			paginationDelta:
				initialDelta || (showPagination && DEFAULT_PAGINATION_DELTA),
		};

		let initialActiveView =
			views.find(({default: defaultProp}) => defaultProp) || views[0];

		defaultSnapshot.activeView = {
			component: getViewComponent(initialActiveView as IView),
			...initialActiveView,
		};

		const defaultVisibleFieldNames = getDefaultVisibleFieldNames(views);

		defaultSnapshot.visibleFieldNames = defaultVisibleFieldNames;

		const initialVisibleFieldNames =
			getVisibleFields() || defaultVisibleFieldNames;

		const view = getView();

		if (view) {
			const activeView = views.find(({name}) => name === view);

			if (activeView) {
				initialActiveView = activeView;
			}
		}

		const activeView = {
			component: getViewComponent(initialActiveView as IView),
			...initialActiveView,
		};

		defaultSnapshot.filters = initialFilters
			? initialFilters.map((filter) => {
					const preloadedData = deepClone(filter.preloadedData);
					if (preloadedData) {
						filter = activateFilter({
							filter,
							selectedData: preloadedData,
						});
					}

					return filter;
				})
			: [];

		const paginationDelta: number =
			getDelta() ||
			activeView.initialPaginationDelta ||
			defaultSnapshot.paginationDelta;

		defaultSnapshot.paginationDelta = paginationDelta;

		const pageNumber =
			getPageNumber() ||
			pagination?.initialPageNumber ||
			DEFAULT_PAGINATION_PAGE_NUMBER;

		defaultSnapshot.sorts = sortsProp;

		const sorts = updateSortsActivation({
			newSorts: getActiveSorts(),
			oldSorts: sortsProp,
		});

		const parsedSnapshots = snapshots?.map((group: ISnapshots) => ({
			...group,
			items: group.items.map((snapshot: ISnapshot) => ({
				...snapshot,
				configuration: JSON.parse(snapshot.configuration),
			})),
		}));

		const initialViewsState: any = {
			activeView,
			defaultSnapshot,
			groupedFilters,
			modifiedFields: {},
			pageNumber,
			paginationDelta,
			snapshots: parsedSnapshots,
			snapshotsEnabled,
			sorts,
			userConfiguration: userConfiguration ?? null,
			views,
			visibleFieldNames: initialVisibleFieldNames,
		};

		const initialDataSetSnapshotERC =
			userConfiguration?.initialDataSetSnapshotERC;

		if (
			initialDataSetSnapshotERC &&
			getSnapshotByERC(parsedSnapshots, initialDataSetSnapshotERC) &&
			hasURLState()
		) {
			initialViewsState.activeSnapshotERC = initialDataSetSnapshotERC;
			initialViewsState.snapshotUpdated = true;
		}

		return initialViewsState;
	};

	const [viewsState, viewsDispatch] = useThunk(
		useReducer(viewsReducer, getInitialViewsState())
	);

	const {
		activeView,
		pageNumber: statePageNumber,
		paginationDelta: statePaginationDelta,
		sorts,
	} = viewsState;

	const handleDeltaChange = useCallback(
		(delta: number) => {
			viewsDispatch(updateDelta(delta));
		},
		[updateDelta, viewsDispatch]
	);

	const {
		component: View,
		contentRendererClientExtension,
		contentRendererModuleURL,
		name: activeViewName,
		...currentViewProps
	} = activeView;

	// The Data Set setting has the last word: a view can hide the pagination,
	// but it cannot show it again when the Data Set hides it.

	const paginationHidden =
		!showPagination || activeView.showPagination === false;

	// With hidden pagination, the Data Set always shows its first page with
	// the configured size, whatever the URL or a saved view say.

	const pageNumber = paginationHidden
		? DEFAULT_PAGINATION_PAGE_NUMBER
		: statePageNumber;
	const paginationDelta: number = paginationHidden
		? activeView.initialPaginationDelta ||
			pagination?.initialDelta ||
			DEFAULT_PAGINATION_DELTA
		: statePaginationDelta;

	const paginationEnabled =
		!paginationHidden && !!pagination && !!items?.length && !!total;

	const requestIdRef = useRef(0);
	const requestPageIdRef = useRef(0);

	const requestData = useCallback(
		(
			signal?: AbortSignal,
			page = pageNumber,
			trackedIdRef = requestIdRef,
			pageSize?: number
		) => {
			if (!apiURL) {
				return;
			}

			const unfrozenGlobalFDSState: IFDSState = deepClone(globalFDSState);

			const activeFiltersOdataStrings = getOdataFiltersStrings(
				unfrozenGlobalFDSState
			);

			const activeSorts =
				sorts.length > 1
					? sorts.filter((sort: TSort) => sort.active)
					: sorts;

			const loadDataArgs = {
				additionalAPIURLParameters,
				apiURL,
				currentURL,
				delta: pageSize ?? paginationDelta,
				odataFiltersStrings: activeFiltersOdataStrings,
				page,
				searchParam: unfrozenGlobalFDSState.search.query,
				sorts: activeSorts,
			};

			// Requests are tracked in two categories, so a page requested by a
			// view does not make a reload stale. A reload does make a page
			// stale, since the page was requested with the previous state.

			const requestId = ++trackedIdRef.current;
			const reloadId = requestIdRef.current;

			return loadData({
				...loadDataArgs,
				additionalAPIURLParameters: transformAdditionalAPIURLParameters(
					loadDataArgs,
					additionalAPIURLParametersTransformer
				),
				signal,
			}).then((response) => ({
				...response,
				stale:
					requestId !== trackedIdRef.current ||
					reloadId !== requestIdRef.current,
			}));
		},
		[
			additionalAPIURLParameters,
			additionalAPIURLParametersTransformer,
			apiURL,
			currentURL,
			globalFDSState,
			pageNumber,
			paginationDelta,
			sorts,
		]
	);

	const onClearFilters = useCallback(() => {
		const unfrozenGlobalFDSState: IFDSState = deepClone(globalFDSState);

		// Delegated filters must survive a clear: the user cannot see them, so
		// removing them would silently change the results.

		const filters = filteringDelegated
			? unfrozenGlobalFDSState.filters
			: unfrozenGlobalFDSState.filters.map((filter) =>
					deactivateFilter(filter)
				);

		setGlobalFDSState({
			...unfrozenGlobalFDSState,
			filters,
			search: {query: ''},
		});
	}, [filteringDelegated, globalFDSState, setGlobalFDSState]);

	const skipSnapshotsUpdatedChangeRef = useRef(true);

	useEffect(() => {
		if (
			globalFDSStateInitialized ||
			!customConfigsSettled ||
			!filterClientExtensionsLoaded ||
			!cellClientExtensionsLoaded
		) {
			return;
		}

		setGlobalFDSStateInitialized(true);
	}, [
		cellClientExtensionsLoaded,
		customConfigsSettled,
		filterClientExtensionsLoaded,
		globalFDSStateInitialized,
	]);

	useEffect(() => {
		if (!globalFDSStateInitialized) {
			return;
		}

		const configInURL: Partial<IConfigInURL> | null = readConfigFromURL(id);

		const hasActiveFilterInURL = Boolean(configInURL?.filters?.length);
		const hasActiveFilterInState = globalFDSState.filters.some(
			(filter: IBaseFilterState) => filter.active
		);

		const shouldUpdateFilters =
			(hasActiveFilterInURL && !hasActiveFilterInState) ||
			globalFDSState.filters.some((filter: IBaseFilterState) => {
				if (filter.preloadedData || filter.selectedData) {
					const preloadedData = JSON.stringify(filter.preloadedData);
					const selectedData = JSON.stringify(filter.selectedData);

					return (
						preloadedData !== selectedData || configInURL?.filters
					);
				}

				return false;
			});

		const updateConfig: Partial<IConfigInURL> = {};

		if (shouldUpdateFilters) {
			updateConfig[EConfigInURLKeys.ACTIVE_FILTERS] =
				globalFDSState.filters as Array<any>;
		}

		const filteredByConnection = Boolean(
			connectionFilters?.some(({odataFilterString}) => odataFilterString)
		);

		const shouldUpdateCustomConfigs =
			filteringOwnerAppId &&
			(filteredByConnection ||
				configInURL?.[EConfigInURLKeys.CUSTOM_CONFIGS] !== undefined);

		if (shouldUpdateCustomConfigs) {
			updateConfig[EConfigInURLKeys.CUSTOM_CONFIGS] = filteredByConnection
				? appliedCustomConfigs
				: undefined;
		}

		const globalFDSStateSearchQuery = globalFDSState.search.query;
		const urlSearchQuery = configInURL?.q;

		const shouldUpdateSearch =
			(urlSearchQuery ?? '') !== (globalFDSStateSearchQuery ?? '') &&
			(urlSearchQuery || globalFDSStateSearchQuery);

		const overrideConfigInURLBehaviorForSearch =
			searchAsYouType &&
			configInURLBehavior === EConfigInURLBehavior.PUSH;

		if (shouldUpdateSearch && !overrideConfigInURLBehaviorForSearch) {
			updateConfig[EConfigInURLKeys.SEARCH_PARAM] =
				globalFDSState.search.query;
		}

		if (Object.keys(updateConfig).length) {
			updateConfigInURL(updateConfig);
		}

		if (shouldUpdateSearch && overrideConfigInURLBehaviorForSearch) {
			updateConfigInURL(
				{
					[EConfigInURLKeys.SEARCH_PARAM]:
						globalFDSState.search.query,
				},
				EConfigInURLBehavior.REPLACE
			);
		}

		if (skipSnapshotsUpdatedChangeRef.current) {
			skipSnapshotsUpdatedChangeRef.current = false;
		}
		else {
			viewsDispatch({
				type: EViewsActionTypes.UPDATE_SNAPSHOT_UPDATED,
				value: true,
			});
		}
	}, [
		appliedCustomConfigs,
		configInURLBehavior,
		connectionFilters,
		filteringOwnerAppId,
		globalFDSState,
		globalFDSStateInitialized,
		id,
		searchAsYouType,
		updateConfigInURL,
		viewsDispatch,
	]);

	// A response is only ever applied when it is the newest one, so the query
	// held here is the one it answers

	const searchQueryRef = useRef<string>();

	searchQueryRef.current = globalFDSState.search.query;

	// A query is only worth remembering once its results are known, so the
	// history is written where a response is applied rather than when the user
	// submits. The count comes off that response, because reading it from state
	// would judge the query by the results of the one before it.

	const recordSearch = useCallback(
		(totalCount: number) => {
			if (!searchSuggestionsEnabled) {
				return;
			}

			const query = (searchQueryRef.current ?? '').trim();

			if (!query) {
				return;
			}

			if (totalCount) {
				recentSearches.add(id, query);
			}
			else {
				recentSearches.remove(id, query);
			}
		},
		[id, searchSuggestionsEnabled]
	);

	const updateDataSetItems = useCallback(
		(dataSetData: IDataSetData) => {
			const transformedItems = transformDataSetItems(dataSetData.items);

			setItems(transformedItems);

			const unloadedDefaultSelectedItems =
				unloadedDefaultSelectedItemsRef.current;

			if (unloadedDefaultSelectedItems.length) {
				const getKey = (item: any) =>
					getObjectValueFromPath({
						object: item,
						path: selectedItemsKey,
					});

				const nextSelectedItems = selectedItemsRef.current.map(
					(selectedItem) =>
						(unloadedDefaultSelectedItems.includes(selectedItem) &&
							transformedItems.find(
								(item: any) =>
									getKey(item) === getKey(selectedItem)
							)) ||
						selectedItem
				);

				unloadedDefaultSelectedItemsRef.current =
					unloadedDefaultSelectedItems.filter((item) =>
						nextSelectedItems.includes(item)
					);

				if (
					nextSelectedItems.some(
						(item, index) =>
							item !== selectedItemsRef.current[index]
					)
				) {
					setSelectedItemsRef.current(nextSelectedItems);
				}
			}

			setTotal(dataSetData.totalCount);

			recordSearch(dataSetData.totalCount);

			if (!dataSetData.items.length && dataSetData.totalCount > 0) {
				viewsDispatch(updatePageNumber(dataSetData.lastPage));
			}

			return transformedItems;
		},
		[recordSearch, selectedItemsKey, updatePageNumber, viewsDispatch]
	);

	useEffect(() => {
		if (
			globalFDSStateInitialized ||
			filterClientExtensionsLoading ||
			filterClientExtensionsLoaded ||
			cellClientExtensionsLoading ||
			cellClientExtensionsLoaded
		) {
			return;
		}

		const searchParam = getSearchParam();

		const offeredCustomConfigs = getCustomConfigs();

		const preloadFilters = (
			filters: Array<IBaseFilterState> | undefined
		): Array<IBaseFilterState> => {
			if (!filters) {
				return [];
			}

			const configInURL: Partial<IConfigInURL> | null =
				readConfigFromURL(id);

			const urlFilters = configInURL?.[EConfigInURLKeys.ACTIVE_FILTERS];

			if (urlFilters) {
				return updateFilterActivation({
					newFilters: urlFilters,
					oldFilters: filters,
				});
			}

			return (
				filters.map((filter) => {
					const preloadedData = filter.preloadedData;

					if (preloadedData) {
						filter = activateFilter({
							filter,
							selectedData: preloadedData,
						});
					}

					return filter;
				}) || []
			);
		};

		const filterClientExtensionDefinitions = initialFilters
			? initialFilters
					.filter((filter) => filter.clientExtensionFilterURL)
					.map((filter) => ({
						context: filter,
						importDeclaration: `default from ${filter.clientExtensionFilterURL}`,
					}))
			: [];

		if (filterClientExtensionDefinitions.length) {
			setFilterClientExtensionsLoading(true);
		}
		else {
			setFilterClientExtensionsLoaded(true);

			if (offeredCustomConfigs !== undefined) {
				setCustomConfigsOffered(true);
			}

			setGlobalFDSState({
				...globalFDSState,
				filters: preloadFilters(initialFilters),
				offeredCustomConfigs,
				search: {query: searchParam ?? ''},
			});
		}

		const cellClientExtensionDefinitions = views.reduce(
			(
				clientExtensionDefinitions: Array<
					ClientExtensionDefinition<any>
				>,
				view: IView
			) => {
				const fields =
					view.schema && 'fields' in view.schema
						? view.schema.fields
						: undefined;

				if (!Array.isArray(fields)) {
					return clientExtensionDefinitions;
				}

				const clientExtensionFields = fields.filter(
					(field: IField) => !!field.contentRendererClientExtension
				);

				for (const field of clientExtensionFields) {
					clientExtensionDefinitions.push({
						context: field,
						importDeclaration: field.contentRendererModuleURL,
					});
				}

				return clientExtensionDefinitions;
			},
			[]
		);

		if (cellClientExtensionDefinitions.length) {
			setCellClientExtensionsLoading(true);
		}
		else {
			setCellClientExtensionsLoaded(true);
		}

		if (
			!filterClientExtensionDefinitions.length &&
			!cellClientExtensionDefinitions.length
		) {
			return;
		}

		loadClientExtensions([
			{
				clientExtensionDefinitions: filterClientExtensionDefinitions,
				onLoad: (
					resolutions: Array<ClientExtensionResolution<any>>
				) => {
					const newFilters: Array<IBaseFilterState> =
						initialFilters?.map((filter) => {
							const resolution = resolutions.find(
								(resolution: ClientExtensionResolution<any>) =>
									resolution.context
										.clientExtensionFilterURL ===
									filter.clientExtensionFilterURL
							);

							if (resolution) {
								if (resolution.error) {
									return {
										...filter,
										clientExtensionResolutionError:
											resolution.error,
									};
								}

								return {
									...filter,
									clientExtensionFilterImplementation:
										resolution.binding,
								};
							}

							return filter;
						}) || [];

					if (offeredCustomConfigs !== undefined) {
						setCustomConfigsOffered(true);
					}

					setGlobalFDSState({
						...globalFDSState,
						filters: preloadFilters(newFilters),
						offeredCustomConfigs,
						search: {query: searchParam ?? ''},
					});

					setFilterClientExtensionsLoading(false);
					setFilterClientExtensionsLoaded(true);
				},
			},
			{
				clientExtensionDefinitions: cellClientExtensionDefinitions,
				onLoad: (
					resolutions: Array<ClientExtensionResolution<any>>
				) => {
					resolutions.forEach((resolution) => {
						const {binding, context: field, error} = resolution;

						if (error) {
							viewsDispatch({
								type: EViewsActionTypes.UPDATE_FIELD,
								value: {
									clientExtensionResolutionError: error,
									name: field.fieldName,
								},
							});

							return;
						}

						viewsDispatch({
							type: EViewsActionTypes.UPDATE_FIELD,
							value: {
								htmlElementBuilder: binding,
								name: field.fieldName,
							},
						});
					});

					setCellClientExtensionsLoading(false);
					setCellClientExtensionsLoaded(true);
				},
			},
		]);
	}, [
		cellClientExtensionsLoaded,
		cellClientExtensionsLoading,
		filterClientExtensionsLoaded,
		filterClientExtensionsLoading,
		getCustomConfigs,
		getSearchParam,
		globalFDSState,
		globalFDSStateInitialized,
		id,
		initialFilters,
		setGlobalFDSState,
		views,
		viewsDispatch,
	]);

	useEffect(() => {
		if (apiURL || !itemsProp) {
			return;
		}

		const searchQuery = globalFDSState.search.query || '';

		const filteredItems =
			searchQuery && onItemsPropSearch
				? itemsProp.filter((item) =>
						onItemsPropSearch(item, searchQuery)
					)
				: itemsProp;

		const start = (pageNumber - 1) * paginationDelta;
		const end = start + paginationDelta;

		updateDataSetItems({
			items: paginationEnabled
				? filteredItems.slice(start, end)
				: filteredItems,
			lastPage: paginationEnabled
				? Math.ceil(filteredItems.length / paginationDelta) || 1
				: 1,
			page: pageNumber,
			totalCount: filteredItems.length,
		});
	}, [
		apiURL,
		globalFDSState.search.query,
		itemsProp,
		onItemsPropSearch,
		pageNumber,
		paginationEnabled,
		paginationDelta,
		updateDataSetItems,
	]);

	function deselectItems(value: any) {
		const values = Array.isArray(value) ? value : [value];

		const newSelectedItems = selectedItems.filter((selectedItem) => {
			const selectedItemValue = getObjectValueFromPath({
				object: selectedItem,
				path: selectedItemsKey,
			});

			return !values.includes(selectedItemValue);
		});

		setSelectedItems(newSelectedItems);
	}

	function isItemSelected(value: any) {
		if (allItemsSelectedActive) {
			return !hasItemValue(selectAllExclusionItemsValue, value);
		}

		return hasItemValue(selectedItemsValue, value);
	}

	function selectItems(
		value: any,
		forceSingleSelection = false,
		selectedItem?: any
	) {
		const values = Array.isArray(value) ? value : [value];

		// A view can render rows that are not in the items, like the ones it
		// loaded by itself, so the clicked row is part of the lookup.

		const knownItems = selectedItem ? [...items, selectedItem] : items;

		if (forceSingleSelection) {
			setSelectedItems(
				selectedItemsValue.length === 1 &&
					selectedItemsValue.includes(value)
					? []
					: [
							knownItems.find(
								(item) =>
									getObjectValueFromPath({
										object: item,
										path: selectedItemsKey,
									}) === values[0]
							),
						]
			);

			return;
		}

		const nextSelectedValues =
			selectionType === 'single' ? [] : [...selectedItemsValue];

		values.forEach((val) => {
			const index = nextSelectedValues.indexOf(val);

			if (index > -1) {
				nextSelectedValues.splice(index, 1);
			}
			else {
				nextSelectedValues.push(val);
			}
		});

		const nextSelectedItems = nextSelectedValues
			.map((val) =>
				[...selectedItems, ...knownItems].find(
					(item) =>
						getObjectValueFromPath({
							object: item,
							path: selectedItemsKey,
						}) === val
				)
			)
			.filter(Boolean);

		setSelectedItems(nextSelectedItems);
	}

	function toggleSelectAllExclusionItem(value: any) {
		if (hasItemValue(selectAllExclusionItemsValue, value)) {
			setSelectAllExclusionItemsValue(
				selectAllExclusionItemsValue.filter(
					(selectAllExclusionItemValue) =>
						String(selectAllExclusionItemValue) !== String(value)
				)
			);

			return;
		}

		deselectItems(value);

		setSelectAllExclusionItemsValue([
			...selectAllExclusionItemsValue,
			value,
		]);
	}

	function highlightItems(value = []) {
		if (Array.isArray(value)) {
			return setHighlightedItemsValue(value);
		}

		const itemAdded = highlightedItemsValue.find((item) => item === value);

		if (!itemAdded) {
			setHighlightedItemsValue(highlightedItemsValue.concat(value));
		}
	}

	const dataSetWrapperRef: RefObject<HTMLDivElement> = useRef(null);

	useEffect(() => {
		if (dataSetWrapperRef.current) {
			const form = (dataSetWrapperRef.current as HTMLElement).closest(
				'form'
			);

			if (form?.dataset.sennaOff === null) {
				form.setAttribute('data-senna-off', 'true');
			}
		}
	}, [dataSetWrapperRef]);

	const mappedInitialFilters = useMemo(() => {
		return initialFilters
			?.filter((filter: any) => filter.preloadedData)
			.map((filter: any) => {
				return {
					id: filter.id,
					selectedData: filter.preloadedData
						? {...filter.preloadedData}
						: [],
				};
			});
	}, [initialFilters]);

	const handlePopState = useCallback(() => {
		const stateUpdates: Array<{
			type: EViewsActionTypes;
			value: IConfigInURL[keyof IConfigInURL];
		}> = [];

		const searchParam = getSearchParam();
		const urlFilters = getFilters();

		const activeFilters = [...(urlFilters || [])];

		const initialFiltersRemoved = urlFilters && !urlFilters.length;

		if (!initialFiltersRemoved) {
			mappedInitialFilters?.forEach((initialFilter) => {
				const isFilterInURL = urlFilters?.some(
					(urlFilter) => urlFilter.id === initialFilter.id
				);

				if (!isFilterInURL) {
					activeFilters.push(initialFilter);
				}
			});
		}

		const customConfigsInURL = getCustomConfigs();

		const offeredCustomConfigs =
			filteringOwnerAppId || customConfigsInURL !== undefined
				? customConfigsInURL ?? null
				: undefined;

		if (activeFilters || searchParam) {
			const unfrozenGlobalFDSState: IFDSState = deepClone(globalFDSState);

			if (offeredCustomConfigs !== undefined) {
				setCustomConfigsOffered(true);
			}

			setGlobalFDSState({
				...unfrozenGlobalFDSState,
				filters: updateFilterActivation({
					newFilters: activeFilters,
					oldFilters: unfrozenGlobalFDSState.filters,
				}),
				offeredCustomConfigs,
				search: {
					query: searchParam ?? '',
				},
			});
		}

		const activeSorts = getActiveSorts();

		if (activeSorts) {
			stateUpdates.push({
				type: EViewsActionTypes.UPDATE_SORTING,
				value: updateSortsActivation({
					newSorts: activeSorts,
					oldSorts: sorts,
				}),
			});
		}

		const delta = getDelta();

		if (!paginationHidden && delta && delta !== statePaginationDelta) {
			stateUpdates.push({
				type: EViewsActionTypes.UPDATE_PAGINATION_DELTA,
				value: delta,
			});
		}

		const view = getView();

		if (view) {
			stateUpdates.push({
				type: EViewsActionTypes.UPDATE_ACTIVE_VIEW,
				value: view,
			});
		}

		stateUpdates.push({
			type: EViewsActionTypes.UPDATE_PAGE_NUMBER,
			value: getPageNumber() || 1,
		});

		const visibleFields = getVisibleFields();

		if (visibleFields) {
			stateUpdates.push({
				type: EViewsActionTypes.UPDATE_VISIBLE_FIELD_NAMES,
				value: visibleFields,
			});
		}

		if (stateUpdates.length) {
			viewsDispatch({
				type: EViewsActionTypes.BATCH_UPDATE,
				value: stateUpdates,
			});
		}
	}, [
		filteringOwnerAppId,
		getActiveSorts,
		getCustomConfigs,
		getDelta,
		getFilters,
		getPageNumber,
		getSearchParam,
		getView,
		getVisibleFields,
		globalFDSState,
		mappedInitialFilters,
		paginationHidden,
		setGlobalFDSState,
		sorts,
		statePaginationDelta,
		viewsDispatch,
	]);

	// Fetches a page with the current search, filters and sorts, and changes
	// nothing in the Data Set: what to do with the page is up to the view,
	// which can also abort the request with its own signal, and knows from
	// stale whether a newer page request or a reload superseded the page.

	const requestPage = useCallback(
		(
			page: number,
			signal?: AbortSignal,
			pageSize?: number
		): Promise<IDataSetPageData> => {
			if (
				pageSize !== undefined &&
				(!Number.isInteger(pageSize) || pageSize < 1)
			) {
				return Promise.reject(
					new Error('The page size must be a positive integer')
				);
			}

			const request = requestData(
				signal,
				page,
				requestPageIdRef,
				pageSize
			);

			return request
				? request.then(({data, stale}) => ({
						...data,
						items: transformDataSetItems(data.items),
						stale,
					}))
				: Promise.reject(new Error('The Data Set has no API URL'));
		},
		[requestData]
	);

	const refreshData = useCallback(
		(
			successNotification?: ISuccessNotification,
			{background}: {background?: boolean} = {}
		) => {
			const request = requestData();

			if (!request) {
				return Promise.resolve();
			}

			if (!background) {
				setDataLoading(true);
			}

			return request
				.then(({data, stale}) => {
					if (successNotification?.showSuccessNotification) {
						openToast({
							message:
								successNotification.message ||
								Liferay.Language.get('table-data-updated'),
							type: 'success',
						});
					}

					if (isMounted() && !stale) {
						const updatedItems = updateDataSetItems(data);

						setSelectedItems(
							updatedItems.filter(
								(item: ISelectionFilterStateItem) => {
									const itemValue = getObjectValueFromPath({
										object: item,
										path: selectedItemsKey,
									});

									return selectedItemsValue.includes(
										itemValue
									);
								}
							)
						);

						setDataLoading(false);

						Liferay.fire(EVENTS.DISPLAY_UPDATED, {id});
					}

					return data;
				})
				.catch((error) => {
					if (!background) {
						setDataLoading(false);
					}

					throw error;
				});
		},
		[
			id,
			isMounted,
			requestData,
			selectedItemsKey,
			selectedItemsValue,
			setSelectedItems,
			updateDataSetItems,
		]
	);

	useEffect(() => {
		if (View || !contentRendererModuleURL) {
			return;
		}

		setComponentLoading(true);

		loadModule(contentRendererModuleURL)
			.then((binding: FDSVisualizationMode | IView['component']) => {
				if (isMounted()) {
					viewsDispatch({
						type: EViewsActionTypes.UPDATE_VIEW_COMPONENT,
						value: {
							component: contentRendererClientExtension
								? getClientExtensionViewComponent(
										binding as FDSVisualizationMode,
										contentRendererModuleURL
									)
								: binding,
							name: activeViewName,
						},
					});

					setComponentLoading(false);
				}
			})
			.catch((error: unknown) => {
				if (!contentRendererClientExtension) {
					openToast({
						message: Liferay.Language.get('unexpected-error'),
						type: 'danger',
					});

					return;
				}

				console.error(
					'The visualization mode client extension module',
					contentRendererModuleURL,
					'could not be loaded.',
					error
				);

				if (isMounted()) {
					viewsDispatch({
						type: EViewsActionTypes.UPDATE_VIEW_COMPONENT,
						value: {
							component: ViewErrorAlert,
							name: activeViewName,
						},
					});

					setComponentLoading(false);
				}
			});
	}, [
		View,
		activeViewName,
		contentRendererClientExtension,
		contentRendererModuleURL,
		viewsDispatch,
		isMounted,
		setComponentLoading,
	]);

	const handleApiError = ({
		data,
		statusCode,
	}: {
		data: {
			status: string;
			title: string;
			type?: string;
		};
		statusCode: number;
	}): void => {
		const apiErrorMessage = `${data.status}, ${data.title}`;

		logError(apiErrorMessage);

		openToast({
			message: escapeHTML(apiErrorMessage),
			title: escapeHTML(`${Liferay.Language.get('error')} ${statusCode}`),
			type: 'danger',
		});
	};

	useEffect(() => {
		if (!apiURL || !globalFDSStateInitialized) {
			return;
		}

		const abortController = new AbortController();

		setDataLoading(true);

		requestData(abortController.signal)!
			.then(({data, ok, stale, status: statusCode}) => {
				if (!isMounted() || stale) {
					return;
				}

				if (!ok) {
					handleApiError({data, statusCode});
				}
				else {
					setCreationMenu((currentCreationMenu) => {
						if (!currentCreationMenu) {
							return;
						}

						const filteredCreationMenu: IFrontendDataSetProps['creationMenu'] =
							{
								primaryItems: filterCreationActions({
									customActions:
										currentCreationMenu?.primaryItems,
									globalCollectionActions: data?.actions,
								}),
							};

						return filteredCreationMenu;
					});

					updateDataSetItems(data);
				}

				setDataLoading(false);

				setSearching(false);
			})
			.catch((error) => {

				// An aborted request is always followed by a newer one, which
				// takes over the loading state

				if (error.name === 'AbortError' || !isMounted()) {
					return;
				}

				setDataLoading(false);

				setSearching(false);
			});

		return () => abortController.abort();
	}, [
		apiURL,
		globalFDSStateInitialized,
		isMounted,
		requestData,
		updateDataSetItems,
	]);

	useEffect(() => {
		function handleRefreshFromTheOutside(event: any) {
			if (event.id !== id) {
				return;
			}

			if (event.resetSearch && globalFDSState.search.query) {
				const unfrozenGlobalFDSState: IFDSState =
					deepClone(globalFDSState);

				setGlobalFDSState({
					...unfrozenGlobalFDSState,
					search: {query: ''},
				});

				viewsDispatch(updatePageNumber(1));

				return;
			}

			refreshData();
		}

		function handleCloseSidePanel() {
			setHighlightedItemsValue([]);
		}

		Liferay.on(EVENTS.SIDE_PANEL_CLOSED, handleCloseSidePanel);
		Liferay.on(EVENTS.UPDATE_DISPLAY, handleRefreshFromTheOutside);

		const registerPopstateEvent =
			configInURLBehavior === EConfigInURLBehavior.PUSH &&
			(!Liferay.SPA || !Liferay.SPA.app);

		if (registerPopstateEvent) {
			window.addEventListener('popstate', handlePopState);
		}

		return () => {
			Liferay.detach(EVENTS.SIDE_PANEL_CLOSED, handleCloseSidePanel);
			Liferay.detach(
				EVENTS.UPDATE_DISPLAY,
				handleRefreshFromTheOutside as () => void
			);
			if (registerPopstateEvent) {
				window.removeEventListener('popstate', handlePopState);
			}
		};
	}, [
		configInURLBehavior,
		globalFDSState,
		handlePopState,
		id,
		refreshData,
		setGlobalFDSState,
		updatePageNumber,
		viewsDispatch,
	]);

	const fdsRef = useRef(null);

	const hasSearch = !!globalFDSState.search.query;
	const hasActiveFilters = globalFDSState.filters.some(
		(filter) => filter.active
	);

	const showManagementToolbar =
		showManagementBar &&
		(!!items.length ||
			hasSearch ||
			hasActiveFilters ||
			!hideManagementBarInEmptyState);

	const managementBar = showManagementToolbar ? (
		<div className="management-bar-wrapper">
			<ManagementBar
				bulkActions={bulkActions}
				creationMenu={creationMenu}
				dataLoading={dataLoading}
				deselectItems={(items: Array<any>) => {
					deselectItems(items);

					if (allItemsSelectedActive) {
						setAllItemsSelectedActive(false);
					}
				}}
				fluid={style === 'fluid'}
				items={items}
				onBulkActionsClear={() => {
					deselectItems(selectedItemsValue);

					setAllItemsSelectedActive(false);
				}}
				onSelectAll={(value: boolean) => {
					setAllItemsSelectedActive(value);
					setSelectAllExclusionItemsValue([]);
				}}
				selectAllExclusionItemsValue={selectAllExclusionItemsValue}
				selectAllInOneStep={paginationHidden && showSelectAll}
				selectItems={(items: Array<any>) => {
					selectItems(items);
				}}
				selectedItems={selectedItems}
				selectedItemsCount={selectedItemsCount}
				selectedItemsKey={selectedItemsKey}
				selectedItemsValue={selectedItemsValue}
				selectionType={selectionType}
				showFilters={!filteringDelegated}
				showNavBarWhenSelected={showNavBarWhenSelected}
				showSearch={showSearch}
				showSelectAll={showSelectAll}
				total={totalSelectableItems ?? total}
			/>
		</div>
	) : null;

	const InlineNotificationWrapper = ({
		inlineNotificationComponent,
	}: {
		inlineNotificationComponent: React.ComponentType<IInlineNotificationComponent>;
	}) => {
		return inlineNotificationComponent ? (
			<div
				className={classNames(
					'container-fluid align-items-center inline-notification-bar',
					style === 'fluid' && 'pb-1 px-0'
				)}
			>
				<InlineNotification
					component={inlineNotificationComponent}
				></InlineNotification>
			</div>
		) : (
			<></>
		);
	};

	const view =
		!dataLoading && !componentLoading && View ? (
			<div className="data-set-content-wrapper">
				<input
					name={`${namespace || id + '_'}${
						actionParameterName || selectedItemsKey
					}`}
					readOnly
					type="hidden"
					value={selectedItemsValue.filter(isItemSelected).join(',')}
				/>

				{items?.length ||
				overrideEmptyResultView ||
				inlineAddingSettings ? (
					<ViewErrorBoundary key={activeViewName} resetKey={items}>
						<View
							frontendDataSetContext={FrontendDataSetContext}
							header={header}
							items={items}
							itemsActions={itemsActions}
							onItemSelectionChange={(
								selectedItem: ISelectionFilterStateItem,
								forceSingleSelection: boolean
							) => {
								if (
									allItemsSelectedActive &&
									selectAllExclusionsEnabled
								) {
									toggleSelectAllExclusionItem(
										getObjectValueFromPath({
											object: selectedItem,
											path: selectedItemsKey,
										})
									);
								}
								else if (allItemsSelectedActive) {
									setSelectedItems(
										items.filter(
											(item) =>
												getObjectValueFromPath({
													object: item,
													path: selectedItemsKey,
												}) !==
												getObjectValueFromPath({
													object: selectedItem,
													path: selectedItemsKey,
												})
										)
									);

									setAllItemsSelectedActive(false);
								}
								else {
									selectItems(
										getObjectValueFromPath({
											object: selectedItem,
											path: selectedItemsKey,
										}),
										forceSingleSelection,
										selectedItem
									);
								}
							}}
							style={style}
							{...currentViewProps}
						/>
					</ViewErrorBoundary>
				) : (
					<EmptyState
						creationMenu={creationMenu}
						emptyStateConfiguration={emptyState}
						hideManagementBarInEmptyState={
							hideManagementBarInEmptyState
						}
						onClearFilters={onClearFilters}
					/>
				)}
			</div>
		) : (
			<ClayLoadingIndicator className="my-7" />
		);

	const paginationComponent = paginationEnabled ? (
		<div className="data-set-pagination-wrapper">
			<ClayPaginationBarWithBasicItems
				active={pageNumber}
				activeDelta={paginationDelta}
				deltas={pagination?.deltas}
				disableEllipsis={items.length / paginationDelta - 5 > 999}
				ellipsisBuffer={3}
				labels={{
					paginationResults: Liferay.Language.get(
						'showing-x-to-x-of-x-entries'
					),
					perPageItems: Liferay.Language.get('x-items'),
					selectPerPageItems: Liferay.Language.get('x-items'),
				}}
				onActiveChange={(page: number) =>
					viewsDispatch(updatePageNumber(page))
				}
				onDeltaChange={handleDeltaChange}
				totalItems={total}
			/>
		</div>
	) : null;

	function executeAsyncItemAction({
		errorMessage,
		method = 'GET',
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
	}): Promise<void> {
		const requestOptions: IRequestOptions = {
			headers: {
				'Accept': 'application/json',
				'Accept-Language': Liferay.ThemeDisplay.getBCP47LanguageId(),
				'Content-Type': 'application/json',
			},
			method,
		};

		if (method.toUpperCase() !== 'GET') {
			requestOptions.body = requestBody ? requestBody : '{}';
		}

		return fetch(url, requestOptions)
			.then((response) => {
				if (response.ok) {
					Liferay.fire(EVENTS.ACTION_PERFORMED, {
						id,
					});

					openToast({
						message:
							successMessage ||
							Liferay.Language.get(
								'your-request-completed-successfully'
							),
						type: 'success',
					});

					refreshData();
				}
				else {
					openToast({
						message:
							errorMessage ||
							Liferay.Language.get(
								'an-unexpected-error-occurred'
							),
						type: 'danger',
					});

					setActionItemLoading?.(false);
				}
			})
			.catch(() => {
				openToast({
					message:
						errorMessage ||
						Liferay.Language.get('an-unexpected-error-occurred'),
					type: 'danger',
				});

				setActionItemLoading?.(false);
			});
	}

	function openSidePanel(config: IModalConfig) {
		return Liferay.fire(EVENTS.OPEN_SIDE_PANEL, {
			id: dataSetSupportSidePanelIdRef.current,
			onSubmit: refreshData,
			...config,
		});
	}

	function openModal(config: IModalConfig) {
		return Liferay.fire(EVENTS.OPEN_MODAL, {
			id: dataSetSupportModalIdRef.current,
			onSubmit: refreshData,
			...config,
		});
	}

	function onItemsChange({
		itemKey = 'id',
		items: itemsChanged,
	}: {
		itemKey: string;
		items: any;
	}): void {
		const updatedItems = new Map(
			[...items, ...itemsChanged].map((item) => [
				getObjectValueFromPath({object: item, path: itemKey}),
				item,
			])
		);

		setItems(Array.from(updatedItems.values()));
	}

	function updateItem(
		itemKey: string,
		property: string,
		valuePath: string,
		value = null
	): void {
		const itemChanges = getCurrentItemUpdates(
			items,
			itemsChanges,
			selectedItemsKey,
			itemKey,
			property,
			value,
			valuePath
		);

		setItemsChanges({
			...itemsChanges,
			[itemKey]: itemChanges,
		});
	}

	const unfrozenGlobalFDSState: IFDSState = deepClone(globalFDSState);

	// Consumers debounce this callback, so it keeps a stable identity and
	// always reaches the current state

	const handleSearch = useStableCallback(({query}: {query: string}) => {
		skipSnapshotsUpdatedChangeRef.current = true;

		setGlobalFDSState({
			...unfrozenGlobalFDSState,
			search: {
				query,
			},
		});

		if (query !== unfrozenGlobalFDSState.search.query) {
			viewsDispatch(updatePageNumber(1));
		}
	});

	const offerCustomConfigs = (customConfigs: unknown) =>
		filteringOwnerAppId || customConfigs !== undefined
			? customConfigs ?? null
			: undefined;

	const handleSnapshotChange = ({defaultSnapshot, snapshots, value}: any) => {
		if (value === 'DEFAULT_VIEW') {
			const offeredCustomConfigs = offerCustomConfigs(undefined);

			updateConfigInURL({
				[EConfigInURLKeys.ACTIVE_FILTERS]: defaultSnapshot.filters,
				[EConfigInURLKeys.ACTIVE_SORTS]: defaultSnapshot.sorts,
				[EConfigInURLKeys.CUSTOM_CONFIGS]: undefined,
				[EConfigInURLKeys.DELTA]: {...defaultSnapshot.paginationDelta},
				[EConfigInURLKeys.VIEW_NAME]: {
					...defaultSnapshot.activeView.name,
				},
				[EConfigInURLKeys.VISIBLE_FIELDS]: {
					...defaultSnapshot.visibleFieldNames,
				},
			});

			viewsDispatch({
				type: EViewsActionTypes.RESET_TO_DEFAULT_SNAPSHOT,
			});

			skipSnapshotsUpdatedChangeRef.current = true;

			if (offeredCustomConfigs !== undefined) {
				setCustomConfigsOffered(true);
			}

			setGlobalFDSState({
				...unfrozenGlobalFDSState,
				filters: defaultSnapshot.filters,
				offeredCustomConfigs,
			});
		}
		else {
			const snapshot = deepClone(getSnapshotByERC(snapshots, value));

			const {customConfigs} = snapshot.configuration;

			const offeredCustomConfigs = offerCustomConfigs(customConfigs);

			updateConfigInURL({
				[EConfigInURLKeys.ACTIVE_FILTERS]:
					snapshot.configuration.filters,
				[EConfigInURLKeys.ACTIVE_SORTS]: updateSortsActivation({
					newSorts: snapshot.configuration.sorts,
					oldSorts: sorts,
				}),
				[EConfigInURLKeys.CUSTOM_CONFIGS]: customConfigs,
				[EConfigInURLKeys.DELTA]:
					snapshot.configuration.paginationDelta,
				[EConfigInURLKeys.VIEW_NAME]:
					snapshot.configuration.activeView.name,
				[EConfigInURLKeys.VISIBLE_FIELDS]:
					snapshot.configuration.visibleFieldNames,
			});

			viewsDispatch({
				type: EViewsActionTypes.UPDATE_ACTIVE_SNAPSHOT,
				value: snapshot,
			});

			skipSnapshotsUpdatedChangeRef.current = true;

			if (offeredCustomConfigs !== undefined) {
				setCustomConfigsOffered(true);
			}

			setGlobalFDSState({
				...unfrozenGlobalFDSState,
				filters: snapshot.configuration.filters,
				offeredCustomConfigs,
			});
		}
	};

	const updateUserConfiguration = (configuration: IUserConfiguration) => {
		if (!saveDataSetUserConfigurationURL) {
			return Promise.reject(new Error());
		}

		return fetch(saveDataSetUserConfigurationURL, {
			body: new URLSearchParams({
				configuration: JSON.stringify(configuration),
				fdsName: id,
			}),
			method: 'POST',
		})
			.then((response) => {
				if (!response.ok) {
					return response
						.json()
						.then((jsonResponse) =>
							Promise.reject(new Error(jsonResponse.title))
						);
				}

				return response.json();
			})
			.then((nextUserConfiguration) => {
				viewsDispatch({
					type: EViewsActionTypes.UPDATE_USER_CONFIGURATION,
					value: {userConfiguration: nextUserConfiguration},
				});
			});
	};

	const handleSnapshotChangeRef = useRef(handleSnapshotChange);
	const hasURLStateRef = useRef(hasURLState);
	const initialDataSetSnapshotERCAppliedRef = useRef(false);

	useLayoutEffect(() => {
		handleSnapshotChangeRef.current = handleSnapshotChange;
		hasURLStateRef.current = hasURLState;
	});

	useEffect(() => {
		const initialDataSetSnapshotERC =
			userConfiguration?.initialDataSetSnapshotERC;

		if (
			initialDataSetSnapshotERCAppliedRef.current ||
			!globalFDSStateInitialized ||
			!initialDataSetSnapshotERC
		) {
			return;
		}

		initialDataSetSnapshotERCAppliedRef.current = true;

		if (
			!getSnapshotByERC(
				viewsState.snapshots,
				initialDataSetSnapshotERC
			) ||
			hasURLStateRef.current()
		) {
			return;
		}

		handleSnapshotChangeRef.current({
			defaultSnapshot: viewsState.defaultSnapshot,
			snapshots: viewsState.snapshots,
			value: initialDataSetSnapshotERC,
		});
	}, [globalFDSStateInitialized, userConfiguration, viewsState]);

	function toggleItemInlineEdit(itemKey: any) {
		setItemsChanges(({[itemKey]: foundItem, ...itemsChanges}) => {
			return foundItem
				? itemsChanges
				: {
						...itemsChanges,
						[itemKey]: {},
					};
		});
	}

	function createInlineItem() {
		if (!inlineAddingSettings?.apiURL) {
			return;
		}

		const defaultBodyContent =
			inlineAddingSettings.defaultBodyContent || {};
		const newItemBodyContent = formatItemChanges(itemsChanges[0]);

		return fetch(inlineAddingSettings.apiURL, {
			body: JSON.stringify({
				...defaultBodyContent,
				...newItemBodyContent,
			}),
			headers: {
				'Accept': 'application/json',
				'Content-Type': 'application/json',
			},
			method: inlineAddingSettings.method || 'POST',
		})
			.then((response) => {
				if (!isMounted()) {
					return;
				}

				if (!response.ok) {
					return response
						.json()
						.then((jsonResponse) =>
							Promise.reject(new Error(jsonResponse.title))
						);
				}

				setItemsChanges((itemsChanges) => ({
					...itemsChanges,
					[0]: {},
				}));

				return refreshData({
					message: Liferay.Language.get(
						'item-was-successfully-created'
					),
					showSuccessNotification: true,
				});
			})
			.catch((error) => {
				logError(error);
				openToast({
					message: escapeHTML(String(error.message ?? '')),
					type: 'danger',
				});

				throw error;
			});
	}

	function requestItemUpdate(item: any, body: object) {
		const {href, method} = item.actions.update;

		return fetch(href, {
			body: JSON.stringify(body),
			headers: {
				'Accept': 'application/json',
				'Content-Type': 'application/json',
			},
			method,
		}).then((response) => {
			if (!response.ok) {
				return response
					.json()
					.then((jsonResponse) =>
						Promise.reject(new Error(jsonResponse.title))
					);
			}

			return response;
		});
	}

	function reportItemUpdateError(error: any, silent?: boolean): never {
		logError(error);

		if (!silent) {
			openToast({
				message: escapeHTML(String(error.message ?? '')),
				type: 'danger',
			});
		}

		throw error;
	}

	function applyItemInlineUpdates(itemKey: any) {
		const itemToBeUpdated = items.find(
			(item) =>
				getObjectValueFromPath({
					object: item,
					path: selectedItemsKey,
				}) === itemKey
		);

		const defaultBody = inlineEditingSettings?.defaultBodyContent || {};

		return requestItemUpdate(itemToBeUpdated, {
			...defaultBody,
			...formatItemChanges(itemsChanges[itemKey]),
		})
			.then(() => {
				if (!isMounted()) {
					return;
				}

				toggleItemInlineEdit(itemKey);

				return refreshData({
					message: Liferay.Language.get(
						'item-was-successfully-updated'
					),
					showSuccessNotification: true,
				});
			})
			.catch(reportItemUpdateError);
	}

	function patchItem(
		item: any,
		patch: object,
		{silent}: {silent?: boolean} = {}
	) {
		if (!canUpdateItem(item)) {
			return Promise.reject(new Error('The item cannot be updated'));
		}

		const itemKey = getObjectValueFromPath({
			object: item,
			path: selectedItemsKey,
		});

		return requestItemUpdate(item, patch)
			.then(async (response) => {
				const updatedItem = await response.json().catch(() => item);

				const data = (await refreshData(undefined, {
					background: true,
				}).catch(() => undefined)) as IDataSetData | undefined;

				return (
					transformDataSetItems(data?.items ?? []).find(
						(refreshedItem) =>
							getObjectValueFromPath({
								object: refreshedItem,
								path: selectedItemsKey,
							}) === itemKey
					) ?? transformDataSetItems([updatedItem])[0]
				);
			})
			.then((updatedItem) => {
				if (isMounted() && !silent) {
					openToast({
						message: Liferay.Language.get(
							'item-was-successfully-updated'
						),
						type: 'success',
					});
				}

				return updatedItem;
			})
			.catch((error) => reportItemUpdateError(error, silent));
	}

	function forceSortsUpdate(sorts: TSort[]) {
		viewsDispatch(updateActiveSorts(sorts));
	}

	function updateAdditionalAPIURLParameters(parameters: string) {
		setAdditionalAPIURLParameters(parameters);
	}

	const selectable = !!selectionType && (activeView.selectable ?? true);

	const {className} = useFDSDrop({
		targetDropRef: dataSetWrapperRef,
	});

	return (
		<FrontendDataSetContext.Provider
			value={{
				actionParameterName,
				allItemsSelectedActive,
				apiURL,
				appURL,
				applyItemInlineUpdates,
				createInlineItem,
				customDataRenderers,
				customRenderers,
				executeAsyncItemAction,
				forceSortsUpdate,
				formId,
				formName,
				getItemActionsHelpText,
				globalFDSState: unfrozenGlobalFDSState,
				hideManagementBarInEmptyState,
				highlightItems,
				highlightedItemsValue,
				id,
				infoPanelId: dataSetSupportInfoPanelIdRef.current,
				infoPanelOpen,
				inlineAddingSettings,
				inlineEditingSettings,
				isItemSelected,
				itemsActions,
				itemsChanges,
				loadData: refreshData,
				modalId: dataSetSupportModalIdRef.current,
				namespace,
				nestedItemsKey,
				nestedItemsReferenceKey,
				onActionDropdownItemClick,
				onBulkActionItemClick,
				onClearResultsBar: () => {
					const filters = filteringDelegated
						? unfrozenGlobalFDSState.filters
						: unfrozenGlobalFDSState.filters.map((filter) =>
								deactivateFilter(filter)
							);

					setGlobalFDSState({
						...unfrozenGlobalFDSState,
						filters,
						search: {
							query: '',
						},
					});
				},
				onClearSearch: () => {
					skipSnapshotsUpdatedChangeRef.current = true;

					setGlobalFDSState({
						...unfrozenGlobalFDSState,
						search: {
							query: '',
						},
					});
				},
				onFilterChange: ({
					changedFilter,
				}: {
					changedFilter: IBaseFilterState;
				}) => {
					const filters = unfrozenGlobalFDSState.filters.map(
						(filter) =>
							filter.id === changedFilter.id
								? changedFilter
								: filter
					);

					setGlobalFDSState({
						...unfrozenGlobalFDSState,
						filters,
					});
				},
				onInfoPanelToggleButtonClick: () => {
					setInfoPanelOpen((value) => !value);
				},
				onItemsChange,
				onSearch: handleSearch,
				onSnapshotChange: handleSnapshotChange,
				onViewChange: (viewName: string) => {
					const view = views.find(({name}) => name === viewName);

					if (!view) {
						return;
					}

					const paginationDelta =
						view.initialPaginationDelta ||
						pagination?.initialDelta ||
						DEFAULT_PAGINATION_DELTA;

					const stateUpdates: Array<{
						type: EViewsActionTypes;
						value: IConfigInURL[keyof IConfigInURL];
					}> = [
						{
							type: EViewsActionTypes.UPDATE_ACTIVE_VIEW,
							value: viewName,
						},
						{
							type: EViewsActionTypes.UPDATE_PAGINATION_DELTA,
							value: paginationDelta,
						},
					];

					const configInURLUpdates: Record<string, any> = {
						[EConfigInURLKeys.VIEW_NAME]: viewName,
						[EConfigInURLKeys.DELTA]: paginationDelta,
					};

					if (view.initialPaginationDelta) {
						stateUpdates.push({
							type: EViewsActionTypes.UPDATE_PAGE_NUMBER,
							value: 1,
						});

						configInURLUpdates[EConfigInURLKeys.PAGE_NUMBER] = 1;
					}

					updateConfigInURL(configInURLUpdates);

					viewsDispatch({
						type: EViewsActionTypes.BATCH_UPDATE,
						value: stateUpdates,
					});
				},
				openModal,
				openSidePanel,
				patchItem,
				portletId,
				requestPage,
				saveDataSetUserConfigurationURL,
				searchAsYouType,
				searchParam: unfrozenGlobalFDSState.search.query,
				searchSuggestionsEnabled,
				searching,
				selectItems,
				selectable,
				selectedItems,
				selectedItemsKey,
				selectedItemsValue,
				selectionType,
				showBulkActionsManagementBar,
				showBulkActionsManagementBarActions,
				showColumnsVisibility,
				showInfoPanel: infoPanelComponent ? true : false,
				sidePanelId: dataSetSupportSidePanelIdRef.current,
				sorts,
				style,
				toggleItemInlineEdit,
				total,
				uniformActionsDisplay,
				updateActiveSorts,
				updateAdditionalAPIURLParameters,
				updateDataSetItems,
				updateFilters,
				updateItem,
				updateTotalSelectableItems: setTotalSelectableItems,
				updateUserConfiguration,
				updateView,
				updateVisibleFields,
			}}
		>
			<ViewsContext.Provider value={[viewsState, viewsDispatch]}>
				{isFileDropEnabled(fileDropSettings) && (
					<DragLayer dataSetWrapperRef={dataSetWrapperRef} />
				)}

				{filterClientExtensionsLoading ||
				cellClientExtensionsLoading ? (
					<ClayLoadingIndicator className="my-7" />
				) : (
					<div className="fds" ref={fdsRef}>
						<Modal
							id={dataSetSupportModalIdRef.current}
							onClose={refreshData}
						/>

						{!sidePanelId && (
							<SidePanel
								id={dataSetSupportSidePanelIdRef.current}
								onAfterSubmit={refreshData}
							/>
						)}

						{infoPanelComponent && (
							<InfoPanel
								className="fds-info-panel"
								component={infoPanelComponent}
								containerRef={infoPanelContainerRef ?? fdsRef}
								id={dataSetSupportInfoPanelIdRef.current}
								onOpenChange={setInfoPanelOpen}
								open={infoPanelOpen}
								position={infoPanelPosition}
							/>
						)}

						<div
							className={classNames(
								`data-set-wrapper visualization-mode-${activeView.contentRenderer}`,
								className,
								{
									selectable,
								}
							)}
							data-testid={`visualization-mode-${activeView.name}`}
							ref={dataSetWrapperRef}
						>
							{style === 'default' && (
								<div className="data-set data-set-inline">
									{managementBar}

									{inlineNotificationComponent && (
										<InlineNotificationWrapper
											inlineNotificationComponent={
												inlineNotificationComponent
											}
										/>
									)}

									{view}

									{paginationComponent}
								</div>
							)}

							{style === 'stacked' && (
								<div className="data-set data-set-stacked">
									{managementBar}

									{inlineNotificationComponent && (
										<InlineNotificationWrapper
											inlineNotificationComponent={
												inlineNotificationComponent
											}
										/>
									)}

									{view}

									{paginationComponent}
								</div>
							)}

							{style === 'fluid' && (
								<div className="data-set data-set-fluid">
									{managementBar}

									{inlineNotificationComponent && (
										<InlineNotificationWrapper
											inlineNotificationComponent={
												inlineNotificationComponent
											}
										/>
									)}

									<div className="container-fluid mt-3">
										{view}

										{paginationComponent}
									</div>
								</div>
							)}
						</div>
					</div>
				)}
			</ViewsContext.Provider>
		</FrontendDataSetContext.Provider>
	);
};

const FrontendDataSet = ({
	fileDropSettings,
	selectedItemsKey,
	...otherProps
}: IFrontendDataSetProps) => {
	fileDropSettings = fileDropSettings
		? fileDropSettings
		: {
				enabled: false,
				isDropTarget: () => true,
			};

	const {handleFileDrop} = useFileUploader({
		fileDropSettings,
		selectedItemsKey,
	});

	if (!otherProps.views?.length) {
		return null;
	}

	return (
		<DnDContext.Provider
			value={{
				fileDropSettings,
				handleFileDrop,
			}}
		>
			<FDSDndProvider>
				<FrontendDataSetContent
					selectedItemsKey={selectedItemsKey}
					{...otherProps}
				/>
			</FDSDndProvider>
		</DnDContext.Provider>
	);
};

export default FrontendDataSet;
