/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {getObjectValueFromPath, navigate} from 'frontend-js-web';
import React, {useContext, useEffect, useMemo, useRef, useState} from 'react';

import FrontendDataSetContext, {
	IFrontendDataSetContext,
} from '../../FrontendDataSetContext';
import filterItemActions from '../../utils/actionItems/filterItemActions';
import formatActionURL from '../../utils/actionItems/formatActionURL';
import handleActionClick from '../../utils/actionItems/handleActionClick';
import canUpdateItem from '../../utils/canUpdateItem';
import {getLocalizedValue} from '../../utils/getLocalizedValue';
import {EItemActionsType, IItemsActions} from '../../utils/types';
import ViewErrorAlert from '../ViewErrorAlert';

import type {
	FDSVisualizationMode,
	FDSVisualizationModeArgs,
	FDSVisualizationModeInstance,
	FDSVisualizationModeItem,
	FDSVisualizationModeItemAction,
	FDSVisualizationModeSchema,
} from '@liferay/js-api/data-set';

interface IClientExtensionViewProps {
	configuration?: Record<string, unknown>;
	items: Array<FDSVisualizationModeItem>;
	moduleURL?: string;
	onItemSelectionChange: (
		item: FDSVisualizationModeItem,
		forceSingleSelection: boolean
	) => void;
	schema?: FDSVisualizationModeSchema;
	visualizationMode?: FDSVisualizationMode;
}

export function getModuleURL(contentRendererModuleURL?: string) {
	return contentRendererModuleURL?.replace(/^\S+ from /, '');
}

function getModuleScope(moduleURL: string) {
	try {
		const {origin, pathname} = new URL(moduleURL, window.location.href);

		const directory = pathname.slice(0, pathname.lastIndexOf('/') + 1);

		return directory.length > 1 ? origin + directory : moduleURL;
	}
	catch {
		return moduleURL;
	}
}

function isModuleFile(moduleURL: string | undefined, filename?: string) {
	return (
		!!moduleURL &&
		!!filename &&
		(filename === moduleURL ||
			filename.startsWith(getModuleScope(moduleURL)))
	);
}

function isFromModule(moduleURL: string | undefined, error: unknown) {
	return (
		!!moduleURL &&
		error instanceof Error &&
		typeof error.stack === 'string' &&
		error.stack.includes(getModuleScope(moduleURL))
	);
}

function logError(
	visualizationMode: FDSVisualizationMode | undefined,
	error: unknown
) {
	console.error(
		'The client extension implemented by the function',
		visualizationMode,
		'caused an error when trying to render its HTML content.',
		'Please fix your client extension.',
		error
	);
}

function flattenActions(actions: Array<IItemsActions>): Array<IItemsActions> {
	return actions.flatMap((action) =>
		action.type === EItemActionsType.GROUP ||
		action.type === EItemActionsType.CONTEXTUAL
			? flattenActions(action.items ?? [])
			: [action]
	);
}

function isItemSelected({
	allItemsSelectedActive,
	item,
	selectedItemsKey,
	selectedItemsValue,
}: Pick<
	IFrontendDataSetContext,
	'allItemsSelectedActive' | 'selectedItemsKey' | 'selectedItemsValue'
> & {item: FDSVisualizationModeItem}) {
	const itemKey = getObjectValueFromPath({
		object: item,
		path: selectedItemsKey,
	});

	return (
		allItemsSelectedActive ||
		!!selectedItemsValue?.some((value) => String(value) === String(itemKey))
	);
}

export default function ClientExtensionView({
	configuration,
	items,
	moduleURL,
	onItemSelectionChange,
	schema,
	visualizationMode,
}: IClientExtensionViewProps) {
	const context: IFrontendDataSetContext = useContext(FrontendDataSetContext);

	const {
		allItemsSelectedActive,
		loadData,
		requestPage,
		selectable,
		selectedItemsKey,
		selectedItemsValue,
		selectionType,
		total,
	} = context;

	const config = useMemo<FDSVisualizationModeArgs['config']>(() => {
		const options = {...configuration};

		delete options.sectionFields;

		return Object.keys(options).length ? options : undefined;
	}, [configuration]);

	const containerRef = useRef<HTMLDivElement>(null);
	const [error, setError] = useState(false);
	const instanceRef = useRef<FDSVisualizationModeInstance | null>(null);
	const contextRef = useRef(context);
	const loadDataRef = useRef(loadData);
	const requestPageRef = useRef(requestPage);
	const onItemSelectionChangeRef = useRef(onItemSelectionChange);

	useEffect(() => {
		contextRef.current = context;
		loadDataRef.current = loadData;
		requestPageRef.current = requestPage;
		onItemSelectionChangeRef.current = onItemSelectionChange;
	});

	useEffect(() => {
		setError(false);
	}, [items]);

	const args = useMemo<FDSVisualizationModeArgs>(
		() => ({
			canUpdateItem,
			config,
			getItemActions: (item) => {
				const current = contextRef.current;

				const actions =
					(current.itemsActions?.length && current.itemsActions) ||
					item.actionDropdownItems;

				if (!actions) {
					return [];
				}

				const itemId = getObjectValueFromPath({
					object: item,
					path: current.selectedItemsKey,
				});

				return flattenActions(
					filterItemActions({
						actions: actions as Array<IItemsActions>,
						infoPanelOpen: current.infoPanelOpen,
						itemData: item,
						selectable: current.selectable,
						selectedItemsKey: current.selectedItemsKey,
						selectedItemsValue: current.selectedItemsValue,
					})
				).map<FDSVisualizationModeItemAction>((action) => ({
					disabled: !!action.disabled,
					execute: () => {
						handleActionClick({
							...contextRef.current,
							action,
							event: new Event('click'),
							fdsName: contextRef.current.id,
							isItemSelected: isItemSelected({
								...contextRef.current,
								item,
							}),
							itemData: item,
							itemId,
							items,
							onItemSelectionChange:
								onItemSelectionChangeRef.current,
						});

						if (
							(!action.target || action.target === 'link') &&
							action.href &&
							!action.data?.confirmationMessage
						) {
							navigate(
								formatActionURL(
									action.href,
									item,
									action.target
								)
							);
						}
					},
					icon: action.icon,
					label: action.label ?? '',
				}));
			},
			getItemKey: (item) =>
				getObjectValueFromPath({
					object: item,
					path: contextRef.current.selectedItemsKey,
				}),
			getItemValue: (item, section) => {
				const fieldName = schema?.[section];

				if (!fieldName) {
					return undefined;
				}

				try {
					return getLocalizedValue(item, fieldName)?.value;
				}
				catch {
					return undefined;
				}
			},
			items,
			loadData: async () => {
				await loadDataRef.current();
			},
			loadPage: async (page, options) => {
				if (!requestPageRef.current) {
					throw new Error('The data set cannot load pages');
				}

				const {
					items,
					lastPage,
					page: loadedPage,
					stale,
					totalCount,
				} = await requestPageRef.current(
					page,
					undefined,
					options?.pageSize
				);

				return {
					items,
					lastPage,
					page: loadedPage,
					stale,
					total: totalCount,
				};
			},
			locale: Liferay.ThemeDisplay.getBCP47LanguageId(),
			schema,
			selection:
				selectable && selectionType
					? {
							isSelected: (item) =>
								isItemSelected({
									allItemsSelectedActive,
									item,
									selectedItemsKey,
									selectedItemsValue,
								}),
							itemsKey: selectedItemsKey,
							selectedValues: selectedItemsValue ?? [],
							toggleItem: (item) =>
								onItemSelectionChangeRef.current(
									item,
									selectionType === 'single'
								),
							type: selectionType,
						}
					: undefined,
			total: total ?? items.length,
			updateItem: (item, patch, options) =>
				contextRef.current.patchItem(item, patch, options),
		}),
		[
			allItemsSelectedActive,
			config,
			items,
			schema,
			selectable,
			selectedItemsKey,
			selectedItemsValue,
			selectionType,
			total,
		]
	);

	useEffect(() => {
		const {current: container} = containerRef;

		if (!container || error) {
			return;
		}

		try {
			if (typeof visualizationMode !== 'function') {
				throw new Error(
					'The client extension does not export a visualization mode'
				);
			}

			if (instanceRef.current) {
				instanceRef.current.update(args);
			}
			else {
				instanceRef.current = visualizationMode(container, args);

				instanceRef.current.update(args);
			}
		}
		catch (error) {
			logError(visualizationMode, error);

			setError(true);
		}
	}, [args, error, visualizationMode]);

	useEffect(() => {

		// Errors thrown from async callbacks, unhandled promise rejections and
		// DOM event listeners do not reach the try/catch blocks above, so
		// listen globally and only react to those originating in this module.

		const handleError = (event: ErrorEvent) => {
			if (
				isModuleFile(moduleURL, event.filename) ||
				isFromModule(moduleURL, event.error)
			) {
				logError(visualizationMode, event.error ?? event.message);

				setError(true);
			}
		};

		const handleRejection = (event: PromiseRejectionEvent) => {
			if (isFromModule(moduleURL, event.reason)) {
				logError(visualizationMode, event.reason);

				setError(true);
			}
		};

		window.addEventListener('error', handleError);
		window.addEventListener('unhandledrejection', handleRejection);

		return () => {
			window.removeEventListener('error', handleError);
			window.removeEventListener('unhandledrejection', handleRejection);
		};
	}, [moduleURL, visualizationMode]);

	useEffect(() => {
		const {current: container} = containerRef;

		return () => {
			const {current: instance} = instanceRef;

			instanceRef.current = null;

			try {
				instance?.destroy();
			}
			catch (error) {
				logError(visualizationMode, error);
			}

			container?.replaceChildren();
		};
	}, [error, visualizationMode]);

	return (
		<>
			{error && <ViewErrorAlert />}

			<div hidden={error} ref={containerRef} />
		</>
	);
}

export function getClientExtensionViewComponent(
	visualizationMode: FDSVisualizationMode,
	contentRendererModuleURL: string
) {
	const moduleURL = getModuleURL(contentRendererModuleURL);

	return function VisualizationModeClientExtensionView(
		props: Omit<
			IClientExtensionViewProps,
			'moduleURL' | 'visualizationMode'
		>
	) {
		return (
			<ClientExtensionView
				{...props}
				moduleURL={moduleURL}
				visualizationMode={visualizationMode}
			/>
		);
	};
}
