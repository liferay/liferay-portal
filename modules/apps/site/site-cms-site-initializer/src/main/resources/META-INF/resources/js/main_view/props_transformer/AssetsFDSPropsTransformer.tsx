/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	DisplayType,
	IBulkActionItem,
	IInternalRenderer,
	IView,
	replaceTokens,
} from '@liferay/frontend-data-set-web';
import {getCMSItemSelectorGroupedFilters} from '@liferay/frontend-js-item-selector-web';
import {openAddToLaunchModal} from '@liferay/launch-web';
import {sub} from 'frontend-js-web';
import React from 'react';

import SharedIcon from '../../common/components/SharedIcon';
import StatusLabel from '../../common/components/StatusLabel';
import SubscribedAncestorFolderLink from '../../common/components/SubscribedAncestorFolderLink';
import {openAssetUsageListModal} from '../../common/components/asset_usage/utils';
import {AssetLibrary} from '../../common/types/AssetLibrary';
import {
	IBreadcrumbItem,
	ISearchAssetObjectEntry,
} from '../../common/types/AssetType';
import {
	ASSET_STATUS_TO_DISPLAY_TYPE,
	CMSSiteInitializerFDSNames,
	NO_VALUE,
	OBJECT_ENTRY_CLASS_NAME,
	OBJECT_ENTRY_FOLDER_CLASS_NAME,
} from '../../common/utils/constants';
import {getAssetTitle} from '../../common/utils/getAssetTitle';
import {getFormattedLabel} from '../../common/utils/getFormattedText';
import {getScopeExternalReferenceCode} from '../../common/utils/getScopeExternalReferenceCode';
import {isSpaceMember} from '../../common/utils/isSpaceMember';
import {openBulkActionConfirmationModal} from '../../common/utils/openBulkActionConfirmationModal';
import {openCMSModal} from '../../common/utils/openCMSModal';
import refreshOnContentChanged from '../../common/utils/refreshOnContentChanged';
import {takeSelectedFolder} from '../../common/utils/selectedFolderStorage';
import EditAssetCategoriesModalContent from '../categorization/modal/EditAssetCategoriesModalContent';
import EditAssetTagsModalContent from '../categorization/modal/EditAssetTagsModalContent';
import {defaultPermissionsBulkAction} from '../default_permission/BulkDefaultPermissionModalContent';
import {permissionsBulkAction} from '../default_permission/BulkPermissionModalContent';
import DefaultPermissionModalContent from '../default_permission/DefaultPermissionModalContent';
import openResetAssetPermissionModal from '../default_permission/ResetPermissionModalContent';
import {handleFindAndReplace} from '../find_and_replace/utils/handleFindAndReplace';
import AssetTypeInfoPanel from '../info_panel/AssetTypeInfoPanelContent';
import ExportTranslationModalContent from '../modal/ExportTranslationModalContent';
import AssetNavigationModalContent from '../modal/asset_navigation_view/AssetNavigationModalContent';
import AddAssetsToProjectModalContent from '../projects/modal/AddAssetsToProjectModalContent';
import copyOrMoveBulkAction from './actions/copyOrMoveBulkAction';
import ACTIONS from './actions/creationMenuActions';
import deleteAssetEntriesBulkAction, {
	executeBulkDeleteAction,
} from './actions/deleteAssetEntriesBulkAction';
import deleteItemAction from './actions/deleteItemAction';
import duplicateBulkAction from './actions/duplicateBulkAction';
import editImageAction, {isEditableImage} from './actions/editImageAction';
import executeResetPermissionObjectBulkSelectionAction from './actions/executeResetPermissionObjectBulkSelectionAction';
import expireEntriesBulkAction from './actions/expireEntriesBulkAction';
import exportTranslationBulkAction from './actions/exportTranslationBulkAction';
import openFolderItemSelectorAction from './actions/openFolderItemSelectorAction';
import shareAction from './actions/shareAction';
import {triggerAssetDownloadBulkAction} from './actions/triggerAssetDownloadBulkAction';
import AdditionalItemInfoRenderer from './cell_renderers/AdditionalItemInfoRenderer';
import AuthorRenderer from './cell_renderers/AuthorRenderer';
import ReviewDateRenderer from './cell_renderers/ReviewDateRenderer';
import SimpleActionLinkRenderer from './cell_renderers/SimpleActionLinkRenderer';
import SpaceRendererWithCache from './cell_renderers/SpaceRendererWithCache';
import TypeRenderer from './cell_renderers/TypeRenderer';
import addOnClickToCreationMenuItems from './utils/addOnClickToCreationMenuItems';
import {
	isScheduleDateActionId,
	openScheduleDateModal,
} from './utils/createScheduleDateModalOpener';
import {executeAsyncItemAction} from './utils/executeAsyncItemAction';
import setFDSSearchInURL from './utils/setFDSSearchInURL';
import styleDeleteAction from './utils/styleDeleteAction';
import transformFDSBulkActions from './utils/transformFDSBulkActions';
import transformViewsItemsProps from './utils/transformViewsItemProps';
import GalleryView from './views/GalleryView';

const FOLDER_ID_FILTER_REGEX = /^folderId eq (\d+)$/;

const FOLDER_ID_PARAMETER_REGEX = /filter=folderId eq (\d+)\b/;

export interface AdditionalAPIURLParametersTransformerArgs {
	additionalAPIURLParameters: string;
	searchParam: string;
}

export interface IBreadcrumbProps {
	breadcrumbItems: IBreadcrumbItem[];
	displayType: string;
	hideSpace?: boolean;
	size: string;
}

export type AdditionalProps = {
	additionalAPIURLParameters: string | undefined;
	assetLibraries: AssetLibrary[];
	autocompleteURL: string;
	availableExportFileFormats: any[];
	availableLocales: any[];
	baseFolderViewURL: string;
	breadcrumbProps?: IBreadcrumbProps;
	brokenLinksCheckerEnabled: boolean;
	candidateAssetLibraries: AssetLibrary[];
	cmpEnabled?: boolean;
	cmpProjectLinkObjectDefinitionId?: number;
	cmpProjectObjectDefinitionId?: number;
	cmpProjectViewURL?: string;
	cmsGroupId?: number;
	collaboratorURLs: Record<string, string>;
	contentViewURL: string;
	defaultPermissionAdditionalProps?: any;
	editableImageMIMETypes: string[];
	fileMimeTypeCssClasses: Record<string, string>;
	fileMimeTypeIcons: Record<string, string>;
	filter?: string;
	galleryViewEnabled?: boolean;
	objectDefinitionCssClasses: Record<string, string>;
	objectDefinitionIcons: Record<string, string>;
	objectEntryFolderExternalReferenceCode: string;
	parentObjectEntryFolderExternalReferenceCode: string;
	projectGroupExternalReferenceCode?: string;
	redirect: string;
	rootObjectEntryFolderExternalReferenceCode: string;
	showAdditionalItemInfo?: boolean;
	trashEnabled?: boolean;
};

export function additionalAPIURLParametersTransformer(
	args: AdditionalAPIURLParametersTransformerArgs
): string | undefined {
	const {additionalAPIURLParameters, searchParam} = args;

	if (!additionalAPIURLParameters) {
		return additionalAPIURLParameters;
	}

	if (!searchParam || !searchParam.trim().length) {
		return additionalAPIURLParameters;
	}

	const filterPrefix = 'filter=';
	const startIndex = additionalAPIURLParameters.indexOf(filterPrefix);

	if (startIndex === -1) {
		return additionalAPIURLParameters;
	}

	const prefixPart = additionalAPIURLParameters.substring(
		0,
		startIndex + filterPrefix.length
	);
	const filterContent = additionalAPIURLParameters.substring(
		startIndex + filterPrefix.length
	);

	const cleanedFilters = filterContent
		.split(/\s+and\s+/i)
		.map((part) => part.trim())
		.filter((part) => part !== '' && part !== 'cmsRoot eq true')
		.map((part) => {
			const matches = part.match(FOLDER_ID_FILTER_REGEX);

			if (matches) {
				return `treePath/any(t:t eq '${matches[1]}')`;
			}

			return part;
		});

	if (!cleanedFilters.length) {
		const beforeFilter = additionalAPIURLParameters.substring(
			0,
			startIndex
		);

		return beforeFilter.replace(/&$/, '').trim() || undefined;
	}

	return `${prefixPart}${cleanedFilters.join(' and ')}`.trim();
}

export default function AssetsFDSPropsTransformer({
	additionalProps,
	bulkActions = [],
	creationMenu,
	itemsActions = [],
	views,
	...otherProps
}: {
	additionalProps: AdditionalProps;
	apiURL?: string;
	bulkActions?: Array<IBulkActionItem>;
	creationMenu: any;
	hideManagementBarInEmptyState?: boolean;
	id?: string;
	itemsActions?: any[];
	searchAsYouType?: boolean;
	searchSuggestionsEnabled?: boolean;
	views: IView[];
}) {
	refreshOnContentChanged(otherProps?.id);

	let mergedViews = views;

	const isAllSectionView = otherProps?.id?.endsWith(
		CMSSiteInitializerFDSNames.ALL_SECTION
	);

	const hideManagementBarInEmptyState = isAllSectionView
		? otherProps?.hideManagementBarInEmptyState
		: true;

	if (additionalProps.galleryViewEnabled) {
		const galleryViewRenderer: IView = {
			component: (props: any) => GalleryView({...props}),
			default: true,
			label: Liferay.Language.get('gallery'),
			name: 'gallery',
			schema: {
				description: 'description',
				image: 'imageURL',
				labels: [
					{
						displayTypeKey: 'embedded.status.label',
						displayTypeValues:
							ASSET_STATUS_TO_DISPLAY_TYPE as Record<
								string,
								DisplayType
							>,
						value: 'embedded.status.label_i18n',
					},
				],
				link: '',
				sticker: '',
				symbol: '',
				title: 'embedded.title',
			},
			thumbnail: 'gallery',
		};

		const nonDefaultViews = views.map((view) => {
			return {
				...view,
				default: false,
			};
		});

		mergedViews = [...nonDefaultViews, galleryViewRenderer];
	}

	const {additionalAPIURLParameters, ...remainingAdditionalProps} =
		additionalProps || {};

	const folderIdMatches = additionalAPIURLParameters?.match(
		FOLDER_ID_PARAMETER_REGEX
	);

	const selectedFolder =
		otherProps.id && folderIdMatches
			? takeSelectedFolder(Number(folderIdMatches[1]))
			: null;

	if (selectedFolder && otherProps.id) {
		setFDSSearchInURL(otherProps.id, selectedFolder.title);
	}

	let selectedFolderSearchActive = Boolean(selectedFolder);

	const bulkActionAPIURL =
		additionalAPIURLParameters && otherProps.apiURL
			? `${otherProps.apiURL}${
					otherProps.apiURL.includes('?') ? '&' : '?'
				}${additionalAPIURLParameters}`
			: otherProps.apiURL;

	const GENERATE_WITH_AI_ACTIONS = [
		'generateContentWithAI',
		'generateImageWithAI',
	];

	return {
		...otherProps,
		additionalAPIURLParameters,
		additionalAPIURLParametersTransformer: (
			args: AdditionalAPIURLParametersTransformerArgs
		) => {
			const transformedAPIURLParameters =
				additionalAPIURLParametersTransformer(args);

			if (!selectedFolder || !selectedFolderSearchActive) {
				return transformedAPIURLParameters;
			}

			if (args.searchParam !== selectedFolder.title) {
				selectedFolderSearchActive = false;

				return transformedAPIURLParameters;
			}

			return transformedAPIURLParameters?.replace(
				'filter=',
				`filter=entryClassPK eq ${selectedFolder.id} and `
			);
		},
		additionalProps: remainingAdditionalProps,
		bulkActions: transformFDSBulkActions(bulkActions),
		creationMenu: {
			...creationMenu,
			primaryItems: addOnClickToCreationMenuItems(
				creationMenu.primaryItems,
				ACTIONS
			).map((item) =>
				GENERATE_WITH_AI_ACTIONS.includes(item.data?.action ?? '')
					? {...item, className: 'cms-generate-with-ai'}
					: item
			),
		},
		customRenderers: {
			tableCell: [
				{
					component: AuthorRenderer,
					name: 'authorTableCellRenderer',
					type: 'internal',
				} as IInternalRenderer,
				{
					component: ({actions, itemData, options}) => {
						const spaceMember = isSpaceMember({
							assetLibraries: additionalProps.assetLibraries,
							itemData,
							projectGroupExternalReferenceCode:
								additionalProps.projectGroupExternalReferenceCode,
						});

						// Pass no actions to non-members so the title renders
						// as plain text instead of an edit or view link

						const simpleActionLink = (
							<SimpleActionLinkRenderer
								actions={spaceMember ? actions : []}
								additionalProps={additionalProps}
								itemData={itemData}
								onViewClick={(item) => {
									openCMSModal({
										contentComponent: () =>
											AssetNavigationModalContent({
												additionalProps,
												contentViewURL:
													additionalProps.contentViewURL,
												currentIndex: 0,
												dataSetId: otherProps.id,
												items: [item],
											}),
										size: 'full-screen',
									});
								}}
								options={options}
								systemIconLabel={Liferay.Language.get(
									'system-default-structure'
								)}
								trailingIcon={
									itemData?.embedded?.systemProperties
										?.collaboratorBrief && (
										<SharedIcon
											className="c-ml-2"
											spaceName={
												itemData?.embedded?.scopeKey
											}
										/>
									)
								}
								value={getAssetTitle(itemData)}
							/>
						);

						if (!additionalProps.showAdditionalItemInfo) {
							return simpleActionLink;
						}

						return (
							<>
								{simpleActionLink}
								<AdditionalItemInfoRenderer
									itemData={itemData}
								/>
							</>
						);
					},
					name: 'simpleActionLinkTableCellRenderer',
					type: 'internal',
				} as IInternalRenderer,
				{
					component: ({itemData}) => (
						<SpaceRendererWithCache
							scopeKey={itemData.embedded?.scopeKey}
							spaceExternalReferenceCode={getScopeExternalReferenceCode(
								itemData
							)}
						/>
					),
					name: 'spaceTableCellRenderer',
					type: 'internal',
				} as IInternalRenderer,
				{
					component: TypeRenderer,
					name: 'typeTableCellRenderer',
					type: 'internal',
				} as IInternalRenderer,
				{
					component: ReviewDateRenderer,
					name: 'reviewDateTableCellRenderer',
					type: 'internal',
				} as IInternalRenderer,
				{
					component: ({itemData, value}) => {
						if (
							itemData?.entryClassName ===
							OBJECT_ENTRY_FOLDER_CLASS_NAME
						) {
							return NO_VALUE;
						}

						return (
							<StatusLabel
								expirationDate={
									itemData?.embedded?.expirationDate ??
									undefined
								}
								label={value?.label}
							/>
						);
					},
					name: 'statusTableCellRenderer',
					type: 'internal',
				} as IInternalRenderer,
			],
		},
		defaultInfoPanelOpen: Boolean(selectedFolder),
		defaultSelectedItems: selectedFolder
			? [{embedded: {id: selectedFolder.id}, placeholder: true}]
			: undefined,
		getItemActionsHelpText: (item: ItemData) => {
			const subscribedAncestorFolder =
				item.embedded?.subscribedObjectEntryFolderBrief;

			if (!subscribedAncestorFolder) {
				return;
			}

			return sub(
				Liferay.Language.get(
					'this-folder-is-subscribed-through-the-x-folder-manage-the-subscription-from-there'
				),
				<SubscribedAncestorFolderLink
					baseFolderViewURL={additionalProps.baseFolderViewURL}
					key="link"
					subscribedAncestorFolder={subscribedAncestorFolder}
				/>
			);
		},
		groupedFilters: getCMSItemSelectorGroupedFilters('scopeGroupId'),
		hideManagementBarInEmptyState,
		infoPanelComponent: (items: {items: ISearchAssetObjectEntry[]}) => (
			<AssetTypeInfoPanel
				additionalProps={additionalProps as any}
				dataSetId={otherProps.id}
				{...items}
			/>
		),
		itemsActions: itemsActions.map((action) => {
			if (action?.data?.id === 'copy' || action?.data?.id === 'move') {
				return {
					...action,
					isVisible: () => true,
				};
			}
			else if (
				action?.data?.id === 'default-permissions' ||
				action?.data?.id === 'edit-and-propagate-default-permissions'
			) {
				return {
					...action,
					isVisible: (item: any) =>
						Boolean(
							item?.entryClassName ===
								OBJECT_ENTRY_FOLDER_CLASS_NAME
						),
				};
			}
			else if (action?.data?.id === 'download') {
				return {
					...action,
					isVisible: (item: any) =>
						Boolean(item?.embedded?.file?.link?.href),
				};
			}
			else if (action?.data?.id === 'edit-image') {
				return {
					...action,
					isVisible: (item: any) =>
						isEditableImage(
							item,
							additionalProps.editableImageMIMETypes
						) &&
						isSpaceMember({
							assetLibraries: additionalProps.assetLibraries,
							itemData: item,
							projectGroupExternalReferenceCode:
								additionalProps.projectGroupExternalReferenceCode,
						}),
				};
			}
			else if (action?.data?.id === 'actionLink') {
				return {
					...action,
					isVisible: (item: any) =>
						item?.entryClassName !==
							OBJECT_ENTRY_FOLDER_CLASS_NAME &&
						isSpaceMember({
							assetLibraries: additionalProps.assetLibraries,
							itemData: item,
							projectGroupExternalReferenceCode:
								additionalProps.projectGroupExternalReferenceCode,
						}),
				};
			}
			else if (action?.data?.id === 'subscribe') {
				return {
					...action,
					target: 'event',
				};
			}
			else if (action?.data?.id === 'unsubscribe') {
				return {
					...action,
					data: {...action.data, permissionKey: undefined},
					href: undefined,
					isDisabled: (item: any) => !item?.actions?.unsubscribe,
					isVisible: (item: any) =>
						Boolean(
							item?.actions?.unsubscribe ||
								item?.embedded?.subscribedObjectEntryFolderBrief
						),
					target: 'event',
				};
			}
			else if (action?.data?.id === 'update-dates-menu') {
				return {
					...action,
					isVisible: (item: any) =>
						item?.entryClassName !== OBJECT_ENTRY_FOLDER_CLASS_NAME,
				};
			}
			else if (
				action?.data?.id === 'export-for-translation' ||
				action?.data?.id === 'import-translation' ||
				action?.data?.id === 'translate'
			) {
				return {
					...action,
					isVisible: (item: any) =>
						Boolean(
							item?.entryClassName !==
								OBJECT_ENTRY_FOLDER_CLASS_NAME &&
								!item?.embedded?.file
						) &&
						isSpaceMember({
							assetLibraries: additionalProps.assetLibraries,
							itemData: item,
							projectGroupExternalReferenceCode:
								additionalProps.projectGroupExternalReferenceCode,
						}),
				};
			}
			else if (action?.data?.id === 'view-content') {
				return {
					...action,
					isVisible: (item: any) =>
						Boolean(
							item?.entryClassName !==
								OBJECT_ENTRY_FOLDER_CLASS_NAME &&
								!item?.embedded?.file
						) &&
						isSpaceMember({
							assetLibraries: additionalProps.assetLibraries,
							itemData: item,
							projectGroupExternalReferenceCode:
								additionalProps.projectGroupExternalReferenceCode,
						}),
					target: 'event',
				};
			}
			else if (action?.data?.id === 'view-file') {
				return {
					...action,
					isVisible: (item: any) =>
						Boolean(item?.embedded?.file) &&
						Boolean(
							item?.entryClassName !==
								OBJECT_ENTRY_FOLDER_CLASS_NAME
						) &&
						isSpaceMember({
							assetLibraries: additionalProps.assetLibraries,
							itemData: item,
							projectGroupExternalReferenceCode:
								additionalProps.projectGroupExternalReferenceCode,
						}),
					target: 'event',
				};
			}

			return styleDeleteAction(action);
		}),
		async onActionDropdownItemClick({
			action,
			event,
			itemData,
			items,
			loadData,
		}: {
			action: any;
			event: Event;
			itemData: ItemData;
			items: any;
			loadData: () => {};
		}) {
			if (isScheduleDateActionId(action?.data?.id)) {
				event?.preventDefault();

				openScheduleDateModal({
					actionId: action.data.id,
					apiURL: bulkActionAPIURL,
					dataSetId: otherProps.id,
					itemData,
				});
			}
			else if (action?.data?.id === 'addToLaunch') {
				event?.preventDefault();

				if (!itemData.embedded?.systemProperties?.version) {
					return;
				}

				openAddToLaunchModal({
					className: OBJECT_ENTRY_CLASS_NAME,
					classPK: itemData.embedded.id,
					classVersion: String(
						itemData.embedded.systemProperties.version.number
					),
				});
			}
			else if (
				action?.data?.id === 'copy' ||
				action?.data?.id === 'move'
			) {
				openFolderItemSelectorAction(
					action?.data?.id,
					additionalProps.assetLibraries,
					itemData,
					loadData,
					'',
					additionalProps.rootObjectEntryFolderExternalReferenceCode ||
						additionalProps.parentObjectEntryFolderExternalReferenceCode
				);
			}
			else if (action?.data?.id === 'duplicate') {
				const href = itemData.actions.duplicate?.href;

				if (!href) {
					return;
				}

				event?.preventDefault();

				executeAsyncItemAction({
					method: 'POST',
					refreshData: loadData,
					successMessage: sub(
						Liferay.Language.get('x-was-successfully-duplicated'),
						`<strong>"${Liferay.Util.escapeHTML(itemData.title)}"</strong>`
					),
					url: href,
				});
			}
			else if (
				action?.data?.id === 'subscribe' ||
				action?.data?.id === 'unsubscribe'
			) {
				const actionId: 'subscribe' | 'unsubscribe' = action.data.id;

				const href = itemData.actions[actionId]?.href;

				if (!href) {
					return;
				}

				event?.preventDefault();

				executeAsyncItemAction({
					method: 'POST',
					refreshData: loadData,
					successMessage: sub(
						actionId === 'subscribe'
							? Liferay.Language.get(
									'you-have-successfully-subscribed-to-x'
								)
							: Liferay.Language.get(
									'you-have-successfully-unsubscribed-from-x'
								),
						getFormattedLabel(
							itemData.title ||
								itemData.embedded?.title ||
								Liferay.Language.get('untitled-asset')
						)
					),
					url: href,
				});
			}
			else if (action?.data?.id === 'edit-image') {
				event?.preventDefault();

				editImageAction(itemData, loadData);
			}
			else if (
				action?.data?.id === 'default-permissions' ||
				action?.data?.id === 'edit-and-propagate-default-permissions'
			) {
				openCMSModal({
					contentComponent: ({
						closeModal,
					}: {
						closeModal: () => void;
					}) =>
						DefaultPermissionModalContent({
							...(additionalProps.defaultPermissionAdditionalProps ||
								{}),
							allowPropagate:
								action.data.id ===
								'edit-and-propagate-default-permissions',
							apiURL: bulkActionAPIURL,
							classExternalReferenceCode:
								itemData.embedded?.externalReferenceCode,
							className: itemData.entryClassName,
							closeModal,
							section:
								additionalProps.rootObjectEntryFolderExternalReferenceCode ||
								additionalProps.parentObjectEntryFolderExternalReferenceCode,
						}),
					size: 'full-screen',
				});
			}
			else if (action?.data?.id === 'delete') {
				const title =
					itemData.title ||
					itemData.embedded?.title ||
					Liferay.Language.get('untitled-asset');

				const confirmationMessage =
					itemData.entryClassName === OBJECT_ENTRY_FOLDER_CLASS_NAME
						? sub(
								Liferay.Language.get(
									'delete-folder-confirmation-body'
								),
								getFormattedLabel(title)
							)
						: sub(
								Liferay.Language.get(
									'delete-asset-confirmation-body'
								),
								getFormattedLabel(title)
							);

				if (additionalProps.brokenLinksCheckerEnabled) {
					openAssetUsageListModal({
						itemsData: [itemData],
						onDelete: async () => {
							await deleteItemAction(
								confirmationMessage,
								itemData,
								loadData
							);
						},
						selectAll: false,
					});
				}
				else {
					await deleteItemAction(
						confirmationMessage,
						itemData,
						loadData
					);
				}
			}
			else if (action?.data?.id === 'export-for-translation') {
				event?.preventDefault();

				openCMSModal({
					contentComponent: ({
						closeModal,
					}: {
						closeModal: () => void;
					}) =>
						ExportTranslationModalContent({
							availableExportFileFormats:
								additionalProps.availableExportFileFormats,
							availableSourceLocales: Object.keys(
								itemData.embedded?.title_i18n || {}
							)
								.map((languageId) =>
									additionalProps.availableLocales.find(
										(locale) =>
											locale.languageId === languageId
									)
								)
								.filter(Boolean),
							availableTargetLocales:
								additionalProps.availableLocales,
							closeModal,
							defaultSourceLanguageId:
								itemData.embedded?.defaultLanguageId,
							translationsAPIURL: `${itemData.actions.get.href}/translations`,
						}),
				});
			}
			else if (action?.data?.id === 'import-translation') {
				event?.preventDefault();

				if (!itemData.embedded) {
					return;
				}

				const formattedHref = replaceTokens(action.href, itemData);

				ACTIONS.importTranslation(itemData, formattedHref, loadData);
			}
			else if (action?.data?.id === 'reset-to-default-permissions') {
				if (!itemData.embedded) {
					return;
				}

				openResetAssetPermissionModal({
					className: itemData.entryClassName,
					classPK: itemData.embedded.id,
					loadData,
				});
			}
			else if (action?.data?.id === 'share') {
				if (!itemData.embedded) {
					return;
				}

				const {autocompleteURL, collaboratorURLs} = additionalProps;

				shareAction({
					autocompleteURL,
					collaboratorURL: collaboratorURLs[itemData.entryClassName],
					creator: itemData.embedded.creator,
					entryClassName: itemData.entryClassName,
					itemId: itemData.embedded.id,
					title: getAssetTitle(itemData),
				});
			}
			else if (
				action?.data?.id === 'view-content' ||
				action?.data?.id === 'view-file'
			) {
				event?.preventDefault();

				if (!itemData.embedded) {
					return;
				}

				const filteredItems = items.filter(
					(item: any) =>
						item?.entryClassName !==
							OBJECT_ENTRY_FOLDER_CLASS_NAME &&
						isSpaceMember({
							assetLibraries: additionalProps.assetLibraries,
							itemData: item,
							projectGroupExternalReferenceCode:
								additionalProps.projectGroupExternalReferenceCode,
						})
				);

				const currentItemPos = filteredItems.findIndex(
					(item: any) => item.embedded?.id === itemData.embedded.id
				);

				openCMSModal({
					contentComponent: () =>
						AssetNavigationModalContent({
							additionalProps,
							contentViewURL: additionalProps.contentViewURL,
							currentIndex: currentItemPos,
							dataSetId: otherProps.id,
							items: filteredItems,
						}),
					size: 'full-screen',
				});
			}
		},
		onBulkActionItemClick: async ({
			action,
			selectedData,
		}: {
			action: any;
			selectedData: any;
		}) => {
			if (isScheduleDateActionId(action?.data?.id)) {
				openScheduleDateModal({
					actionId: action.data.id,
					apiURL: bulkActionAPIURL,
					dataSetId: otherProps.id,
					selectedData,
				});
			}
			else if (action?.data?.id === 'add-assets-to-project') {
				openCMSModal({
					center: true,
					containerProps: {
						className: 'modal-height-lg',
					},
					contentComponent: ({
						closeModal,
					}: {
						closeModal: () => void;
					}) =>
						AddAssetsToProjectModalContent({
							apiURL: bulkActionAPIURL,
							closeModal,
							cmpProjectObjectDefinitionId:
								additionalProps.cmpProjectObjectDefinitionId as number,
							cmpProjectViewURL:
								additionalProps.cmpProjectViewURL,
							selectedData,
						}),
					size: 'md',
				});
			}
			else if (action?.data?.id === 'edit-categories') {
				openCMSModal({
					center: true,
					containerProps: {
						className: 'modal-height-lg',
					},
					contentComponent: ({
						closeModal,
					}: {
						closeModal: () => void;
					}) =>
						EditAssetCategoriesModalContent({
							apiURL: bulkActionAPIURL,
							assetLibraries:
								additionalProps.candidateAssetLibraries,
							closeModal,
							cmsGroupId: additionalProps.cmsGroupId as number,
							selectedData,
						}),
					size: 'md',
				});
			}
			else if (action?.data?.id === 'edit-tags') {
				openCMSModal({
					center: true,
					containerProps: {
						className: 'modal-height-lg',
					},
					contentComponent: ({
						closeModal,
					}: {
						closeModal: () => void;
					}) =>
						EditAssetTagsModalContent({
							apiURL: bulkActionAPIURL,
							assetLibraries:
								additionalProps.candidateAssetLibraries,
							closeModal,
							cmsGroupId: additionalProps.cmsGroupId as number,
							selectedData,
						}),
					size: 'md',
				});
			}
			else if (action?.data?.id === 'default-permissions') {
				defaultPermissionsBulkAction({
					apiURL: bulkActionAPIURL,
					className: OBJECT_ENTRY_FOLDER_CLASS_NAME,
					defaultPermissionAdditionalProps:
						additionalProps.defaultPermissionAdditionalProps || {},
					section:
						additionalProps.rootObjectEntryFolderExternalReferenceCode ||
						additionalProps.parentObjectEntryFolderExternalReferenceCode,
					selectedData,
				});
			}
			else if (action?.data?.id === 'delete') {
				if (additionalProps.brokenLinksCheckerEnabled) {
					openAssetUsageListModal({
						apiURL: bulkActionAPIURL,
						itemsData: selectedData.items,
						onDelete: async () => {
							executeBulkDeleteAction(
								bulkActionAPIURL as string,
								otherProps.id || '',
								selectedData
							);
						},

						// Callback triggered after the request returns all assets
						// with no usages, will skip the asset usage list modal.
						// Instead, the default delete asset entries bulk action modal
						// will be displayed.

						onSkip: async () => {
							deleteAssetEntriesBulkAction({
								apiURL: bulkActionAPIURL,
								dataSetId: otherProps.id,
								selectedData,
								trashEnabled: additionalProps.trashEnabled,
							});
						},
						selectAll: selectedData.selectAll,
					});
				}
				else {
					deleteAssetEntriesBulkAction({
						apiURL: bulkActionAPIURL,
						selectedData,
						trashEnabled: additionalProps.trashEnabled,
					});
				}
			}
			else if (action?.data?.id === 'download') {
				triggerAssetDownloadBulkAction({
					apiURL: bulkActionAPIURL,
					selectedData,
					type: 'DownloadBulkAction',
				});
			}
			else if (action?.data?.id === 'export-for-translation') {
				exportTranslationBulkAction({
					additionalProps,
					apiURL: bulkActionAPIURL,
					selectedData,
				});
			}
			else if (
				action?.data?.id === 'edit-default-permissions-by-role'
			) {
				defaultPermissionsBulkAction({
					apiURL: bulkActionAPIURL,
					className: OBJECT_ENTRY_FOLDER_CLASS_NAME,
					defaultPermissionAdditionalProps:
						additionalProps.defaultPermissionAdditionalProps || {},
					section:
						additionalProps.rootObjectEntryFolderExternalReferenceCode ||
						additionalProps.parentObjectEntryFolderExternalReferenceCode,
					selectedData,
					singleRoleMode: true,
				});
			}
			else if (action?.data?.id === 'edit-permissions-by-role') {
				permissionsBulkAction({
					apiURL: bulkActionAPIURL,
					className: OBJECT_ENTRY_FOLDER_CLASS_NAME,
					defaultPermissionAdditionalProps:
						additionalProps.defaultPermissionAdditionalProps || {},
					section:
						additionalProps.rootObjectEntryFolderExternalReferenceCode ||
						additionalProps.parentObjectEntryFolderExternalReferenceCode,
					selectedData,
					singleRoleMode: true,
				});
			}
			else if (action?.data.id === 'duplicate') {
				duplicateBulkAction({
					apiURL: otherProps.apiURL,
					dataSetId: otherProps.id,
					selectedData,
				});
			}
			else if (action?.data.id === 'expire') {
				expireEntriesBulkAction({
					apiURL: bulkActionAPIURL,
					dataSetId: otherProps.id,
					selectedData,
				});
			}
			else if (action?.data.id === 'find-and-replace') {
				handleFindAndReplace({
					availableLocales: additionalProps.availableLocales,
					dataSetId: otherProps.id,
					fdsItems: selectedData.items,
					stickerConfig: {
						fileMimeTypeCssClasses:
							additionalProps.fileMimeTypeCssClasses,
						fileMimeTypeIcons: additionalProps.fileMimeTypeIcons,
						objectDefinitionCssClasses:
							additionalProps.objectDefinitionCssClasses,
						objectDefinitionIcons:
							additionalProps.objectDefinitionIcons,
					},
				});
			}
			else if (action?.data?.id === 'permissions') {
				permissionsBulkAction({
					apiURL: bulkActionAPIURL,
					className: OBJECT_ENTRY_FOLDER_CLASS_NAME,
					defaultPermissionAdditionalProps:
						additionalProps.defaultPermissionAdditionalProps || {},
					section:
						additionalProps.rootObjectEntryFolderExternalReferenceCode ||
						additionalProps.parentObjectEntryFolderExternalReferenceCode,
					selectedData,
				});
			}
			else if (action?.data?.id === 'reset-to-default-permissions') {
				openBulkActionConfirmationModal({
					confirmDisplayType: 'warning',
					confirmLabel: Liferay.Language.get('confirm'),
					message: Liferay.Language.get(
						'are-you-sure-you-want-to-reset-the-permissions-to-the-default-values'
					),
					onConfirm: () => {
						executeResetPermissionObjectBulkSelectionAction({
							apiURL: bulkActionAPIURL,
							selectedData,
						});
					},
					status: 'warning',
					title: Liferay.Language.get(
						'confirm-reset-to-default-permissions'
					),
				});
			}
			else if (
				action?.data.id === 'copy-to' ||
				action?.data.id === 'move-to'
			) {
				copyOrMoveBulkAction({
					action: action.data.id === 'copy-to' ? 'copy' : 'move',
					additionalProps,
					apiURL: bulkActionAPIURL,
					dataSetId: otherProps.id,
					selectedData,
				});
			}
		},
		searchAsYouType: otherProps.searchAsYouType ?? true,
		searchSuggestionsEnabled: otherProps.searchSuggestionsEnabled ?? true,
		snapshotsEnabled: true,
		views: transformViewsItemsProps({
			fileMimeTypeCssClasses: additionalProps.fileMimeTypeCssClasses,
			fileMimeTypeIcons: additionalProps.fileMimeTypeIcons,
			objectDefinitionCssClasses:
				additionalProps.objectDefinitionCssClasses,
			objectDefinitionIcons: additionalProps.objectDefinitionIcons,
			views: mergedViews,
		}),
	};
}
