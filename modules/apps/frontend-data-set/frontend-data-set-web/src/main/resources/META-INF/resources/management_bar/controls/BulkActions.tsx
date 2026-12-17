/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton, {ClayButtonWithIcon} from '@clayui/button';
import DropDown from '@clayui/drop-down';
import ClayIcon from '@clayui/icon';
import classNames from 'classnames';
import {ManagementToolbar} from 'frontend-js-components-web';

// @ts-ignore

import {postForm, sub} from 'frontend-js-web';
import React, {useContext, useEffect, useMemo, useState} from 'react';

import FrontendDataSetContext from '../../FrontendDataSetContext';
import filterBulkActions from '../../utils/actionItems/filterBulkActions';
import {OPEN_SIDE_PANEL} from '../../utils/eventsDefinitions';

// @ts-ignore

import {getOpenedSidePanel} from '../../utils/sidePanels';
import {IBaseFilterState, IBulkActionItem} from '../../utils/types';
import InfoPanelToggleButton from './InfoPanelToggleButton';

interface IRichPayload {
	baseURL: string | undefined;
	id: string | undefined;
	onAfterSubmit: () => void;
	slug: string | null;
}

function getQueryString(key: string, values: Array<any> = []) {
	return `?${key}=${values.join(',')}`;
}

function getRichPayload(
	payload: IRichPayload,
	key: string,
	values: Array<any> = []
) {
	const richPayload = {
		...payload,
		url: payload.baseURL + getQueryString(key, values),
	};

	return richPayload;
}

function BulkActions({
	bulkActions,
	handleSelectAll,
	items,
	onClear,
	pageSelectedItemsValue,
	selectAllExclusionItemsValue,
	selectedItems,
	selectedItemsCount,
	selectedItemsKey,
	selectedItemsValue,
	showSelectAll,
	total,
}: {
	bulkActions: Array<IBulkActionItem>;
	handleSelectAll: (value: boolean) => void;
	items: Array<any>;
	onClear: () => void;
	pageSelectedItemsValue: Array<any>;
	selectAllExclusionItemsValue: Array<any>;
	selectedItems: Array<any>;
	selectedItemsCount: number;
	selectedItemsKey: string;
	selectedItemsValue: Array<any>;
	showSelectAll?: boolean;
	total: number;
}) {
	const {
		actionParameterName,
		allItemsSelectedActive,
		apiURL,
		globalFDSState,
		onBulkActionItemClick,
		searchParam,
		showBulkActionsManagementBar,
		showBulkActionsManagementBarActions,
		showInfoPanel,
	} = useContext(FrontendDataSetContext);

	const [currentSidePanelActionPayload, setCurrentSidePanelActionPayload] =
		useState<IRichPayload | null>(null);

	function getAdditionalData(
		filters: Array<IBaseFilterState>,
		searchParam: string | undefined
	) {
		return {
			filters: filters
				.filter((item) => item.active)
				.map((item) => {
					return {
						id: item.id,
						multiple: item.multiple,
						odataFilterString: item.odataFilterString,
						selectedItemsLabel: item.selectedItemsLabel,
					};
				}),
			searchQuery: searchParam,
		};
	}

	function handleActionClick(
		actionDefinition: IBulkActionItem,
		formId: string | undefined,
		formName: string | undefined,
		loadData: Function,
		namespace: string | undefined,
		sidePanelId: string | undefined
	) {
		const {data, href, slug, target} = actionDefinition;

		if (data?.disabled) {
			return;
		}

		if (target === 'sidePanel') {
			const sidePanelActionPayload = {
				baseURL: href,
				id: sidePanelId,
				onAfterSubmit: () => loadData(),
				slug: slug ?? null,
			};

			Liferay.fire(
				OPEN_SIDE_PANEL,
				getRichPayload(
					sidePanelActionPayload,
					selectedItemsKey,
					selectedItemsValue
				)
			);

			setCurrentSidePanelActionPayload(sidePanelActionPayload);
		}
		else if (onBulkActionItemClick) {
			onBulkActionItemClick({
				action: actionDefinition,
				formId,
				formName,
				loadData,
				namespace,
				selectedData: {
					apiURL,
					items: allItemsSelectedActive ? [] : selectedItems,
					keyValues: allItemsSelectedActive ? [] : selectedItemsValue,
					selectAll: allItemsSelectedActive,
					selectedItemsCount,
					...(allItemsSelectedActive && {
						...getAdditionalData(
							globalFDSState.filters,
							searchParam
						),
						excludedKeyValues: selectAllExclusionItemsValue,
					}),
				},
			});
		}
		else if (formId || (formName && namespace)) {
			const namespacedId = formId || `${namespace}${formName}`;

			const form = document.getElementById(
				namespacedId
			) as HTMLFormElement;

			if (form) {
				postForm(form, {
					data: {
						...data,
						[`${actionParameterName || selectedItemsKey}`]:
							allItemsSelectedActive
								? []
								: selectedItemsValue.join(','),
						selectAll: allItemsSelectedActive,
						...(allItemsSelectedActive && {
							...getAdditionalData(
								globalFDSState.filters,
								searchParam
							),
							excludedKeyValues:
								selectAllExclusionItemsValue.join(','),
						}),
					},
					url: href || form.action,
				});
			}
		}
	}

	useEffect(() => {
		if (!currentSidePanelActionPayload) {
			return;
		}

		const currentOpenedSidePanel = getOpenedSidePanel();

		if (
			currentOpenedSidePanel?.id === currentSidePanelActionPayload.id &&
			currentOpenedSidePanel.url.indexOf(
				currentSidePanelActionPayload.baseURL
			) > -1
		) {
			Liferay.fire(
				OPEN_SIDE_PANEL,
				getRichPayload(
					currentSidePanelActionPayload,
					selectedItemsKey,
					selectedItemsValue
				)
			);
		}
	}, [currentSidePanelActionPayload, selectedItemsKey, selectedItemsValue]);

	const filteredBulkActions = useMemo(
		() =>
			filterBulkActions({
				allItemsSelectedActive,
				bulkActions,
				globalFDSState,
				selectAllExclusionItemsValue,
				selectedItems,
			}),
		[
			allItemsSelectedActive,
			bulkActions,
			globalFDSState,
			selectAllExclusionItemsValue,
			selectedItems,
		]
	);

	return showBulkActionsManagementBar && selectedItemsValue.length ? (
		<FrontendDataSetContext.Consumer>
			{({formId, formName, loadData, namespace, sidePanelId}) => (
				<div
					className="container-fluid ml-2 navbar navbar-expand-md"
					data-qa-id="selectionToolbar"
				>
					<ManagementToolbar.ItemList className="d-flex justify-content-between ml-2">
						<li className="nav-item">
							<span className="text-truncate">
								{selectedItemsCount === total
									? sub(
											Liferay.Language.get(
												'all-selected-x-of-x-items'
											),
											total,
											total
										)
									: sub(
											Liferay.Language.get(
												'x-of-x-items-selected'
											),
											selectedItemsCount,
											total
										)}
							</span>

							<ClayButton
								className="c-ml-1"
								displayType="link"
								onClick={onClear}
								size="sm"
							>
								{Liferay.Language.get('clear')}
							</ClayButton>

							{pageSelectedItemsValue.length === items.length &&
								showSelectAll &&
								!allItemsSelectedActive &&
								selectedItemsValue.length !== total && (
									<ClayButton
										className="c-ml-1"
										displayType="link"
										onClick={() => handleSelectAll(true)}
										size="sm"
									>
										{Liferay.Language.get('select-all')}
									</ClayButton>
								)}
						</li>
					</ManagementToolbar.ItemList>

					{showBulkActionsManagementBarActions && (
						<ManagementToolbar.ItemList className="bulk-actions">
							{!!filteredBulkActions.length &&
								filteredBulkActions
									.filter(
										(bulkAction) =>
											bulkAction.data?.highlighted
									)
									.map((highlightedBulkAction) => {
										return (
											<li
												className="nav-item"
												key={
													highlightedBulkAction.data
														?.id
												}
											>
												<ClayButton
													className={classNames(
														'bulk-action-btn nav-link',
														!highlightedBulkAction
															.data?.disabled &&
															highlightedBulkAction.className
													)}
													disabled={
														highlightedBulkAction
															.data?.disabled
													}
													displayType="unstyled"
													onClick={() =>
														handleActionClick(
															highlightedBulkAction,
															formId,
															formName,
															loadData,
															namespace,
															sidePanelId
														)
													}
												>
													<span className="bulk-action-btn-icon inline-item inline-item-before">
														<ClayIcon
															symbol={
																highlightedBulkAction.icon ||
																''
															}
														/>
													</span>

													<span className="bulk-action-btn-text">
														{
															highlightedBulkAction.label
														}
													</span>
												</ClayButton>
											</li>
										);
									})}

							{!!filteredBulkActions.length && (
								<li className="nav-item">
									<DropDown
										closeOnClick
										hasLeftSymbols
										trigger={
											<ClayButtonWithIcon
												aria-label={Liferay.Language.get(
													'actions'
												)}
												className="nav-link nav-link-monospaced"
												displayType="unstyled"
												symbol="ellipsis-v"
												title={Liferay.Language.get(
													'actions'
												)}
											/>
										}
									>
										<DropDown.ItemList>
											{filteredBulkActions.map(
												(actionDefinition) => (
													<DropDown.Item
														className={
															actionDefinition
																.data?.disabled
																? undefined
																: actionDefinition.className
														}
														disabled={
															actionDefinition
																.data?.disabled
														}
														key={
															actionDefinition.label
														}
														onClick={() =>
															handleActionClick(
																actionDefinition,
																formId,
																formName,
																loadData,
																namespace,
																sidePanelId
															)
														}
														symbolLeft={
															actionDefinition.icon
														}
													>
														{actionDefinition.label}
													</DropDown.Item>
												)
											)}
										</DropDown.ItemList>
									</DropDown>
								</li>
							)}

							{showInfoPanel && (
								<li className="nav-item">
									<InfoPanelToggleButton symbol="info-circle" />
								</li>
							)}
						</ManagementToolbar.ItemList>
					)}
				</div>
			)}
		</FrontendDataSetContext.Consumer>
	) : null;
}

export default BulkActions;
