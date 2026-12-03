/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React, {useContext} from 'react';

import {ISearchAssetObjectEntry} from '../../common/types/AssetType';
import {AssetTypeInfoPanelContext, IAssetTypeInfoPanelContext} from './context';

import '../../../css/components/AssetTypeInfoPanel.scss';

import {SidePanel} from '@clayui/core';
import ClayIcon from '@clayui/icon';
import ClayLoadingIndicator from '@clayui/loading-indicator';
import ClaySticker from '@clayui/sticker';
import {FrontendDataSetContext} from '@liferay/frontend-data-set-web';
import classNames from 'classnames';
import {sub} from 'frontend-js-web';

import {getFileMimeTypeObjectDefinitionStickerValue} from '../props_transformer/utils/transformViewsItemProps';
import AssetTypeInfoPanelEmptyState from './AssetTypeInfoPanelEmptyState';
import AssetTypeInfoPanelFilesView from './AssetTypeInfoPanelFilesView';
import AssetTypeInfoPanelFolderView from './AssetTypeInfoPanelFolderView';
import SubscriptionButton from './components/SubscriptionButton';
import {getAssetType} from './util';
import {ASSET_TYPE} from './util/constants';

const AssetTypeInfoPanelContent = ({
	additionalProps: {
		breadcrumbProps,
		candidateAssetLibraries,
		cmsGroupId,
		commentsProps,
		...otherProps
	},
	dataSetId,
	items = [],
}: {
	additionalProps: any;
	dataSetId?: string;
	items: ISearchAssetObjectEntry[];
}) => {
	const {searching} = useContext(FrontendDataSetContext);

	const selectedAssetNotLoaded = items.length === 1 && items[0].placeholder;

	if (selectedAssetNotLoaded && searching) {
		return (
			<SidePanel.Body>
				<ClayLoadingIndicator className="my-4" />
			</SidePanel.Body>
		);
	}

	const selectedAssets = selectedAssetNotLoaded ? [] : items;

	if (selectedAssets?.length !== 1) {
		return (
			<>
				<SidePanel.Header>
					<SidePanel.Title>
						<span className="inline-flex text-nowrap">
							{!selectedAssets.length
								? Liferay.Language.get('no-assets-selected')
								: sub(
										Liferay.Language.get(
											'x-assets-selected'
										),
										selectedAssets.length
									)}
						</span>
					</SidePanel.Title>
				</SidePanel.Header>

				<SidePanel.Body>
					<AssetTypeInfoPanelEmptyState
						selected={selectedAssets.length}
					/>
				</SidePanel.Body>
			</>
		);
	}

	const asset = selectedAssets[0].embedded || {};
	const stickerClassName = classNames(
		getFileMimeTypeObjectDefinitionStickerValue(
			otherProps.fileMimeTypeCssClasses,
			otherProps.objectDefinitionCssClasses,
			selectedAssets[0]
		)
	);
	const stickerSymbol = getFileMimeTypeObjectDefinitionStickerValue(
		otherProps.fileMimeTypeIcons,
		otherProps.objectDefinitionIcons,
		selectedAssets[0]
	);

	const type = getAssetType(asset);

	const title =
		asset?.title_i18n?.[Liferay.ThemeDisplay.getLanguageId()] ||
		asset?.title ||
		Liferay.Language.get('untitled-asset');

	return (
		<AssetTypeInfoPanelContext.Provider
			value={
				{
					actions: selectedAssets[0].actions,
					asset,
					assetLibrary: candidateAssetLibraries.find(
						({groupId}: {groupId: number}) =>
							Number(groupId) === Number(asset.scopeId)
					),
					baseFolderViewURL: otherProps.baseFolderViewURL,
					breadcrumbProps,
					cmpEnabled: otherProps.cmpEnabled,
					cmpProjectLinkObjectDefinitionId:
						otherProps.cmpProjectLinkObjectDefinitionId,
					cmpProjectObjectDefinitionId:
						otherProps.cmpProjectObjectDefinitionId,
					cmpProjectViewURL: otherProps.cmpProjectViewURL,
					cmsGroupId,
					commentsProps,
					dataSetId,
					entryClassName: selectedAssets[0].entryClassName,
					selectedAssets,
					type,
				} as IAssetTypeInfoPanelContext
			}
		>
			<SidePanel.Header>
				<div className="autofit-row">
					<div className="autofit-col autofit-col-expand">
						<SidePanel.Title>
							<span className="inline-flex text-nowrap">
								<ClaySticker className={stickerClassName}>
									<ClayIcon symbol={stickerSymbol} />
								</ClaySticker>

								<span className="inline-item text-truncate-inline">
									<h3 className="inline-item-after mb-0 text-truncate">
										{title}
									</h3>
								</span>
							</span>
						</SidePanel.Title>
					</div>

					<div className="autofit-col flex-row">
						<SubscriptionButton title={title} />
					</div>
				</div>
			</SidePanel.Header>

			{type === ASSET_TYPE.FOLDER ? (
				<AssetTypeInfoPanelFolderView />
			) : (
				<AssetTypeInfoPanelFilesView />
			)}
		</AssetTypeInfoPanelContext.Provider>
	);
};

export default AssetTypeInfoPanelContent;
