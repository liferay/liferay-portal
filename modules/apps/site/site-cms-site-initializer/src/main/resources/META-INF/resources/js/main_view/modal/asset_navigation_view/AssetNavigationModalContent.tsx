/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {SidePanel} from '@clayui/core';
import ClayModal from '@clayui/modal';
import {sub} from 'frontend-js-web';
import React, {useCallback, useEffect, useRef, useState} from 'react';

import {SharingPermission} from '../../../common/types/SharingPermission';
import getAssetCommentsURLs from '../../../common/utils/getAssetCommentsURLs';
import CommentsPanel from '../../../content_editor/components/panels/CommentsPanel';
import AssetTypeInfoPanel from '../../info_panel/AssetTypeInfoPanelContent';
import Carousel from './Carousel';
import Header from './Header';

import '../../../../css/components/AssetNavigation.scss';
import {ISearchAssetObjectEntry} from '../../../common/types/AssetType';
interface AssetNavigationModalContentProps {
	additionalProps: any;
	contentViewURL: string;
	currentIndex: number;
	dataSetId?: string;
	items: ISearchAssetObjectEntry[];
	showInfoPanel?: boolean;
}

const KEY_CODE = {
	LEFT: 37,
	RIGHT: 39,
};

const PANELS = {
	commentPanel: 'commentPanel',
	infoPanel: 'infoPanel',
};

const AssetNavigationCommentsPanel = ({
	additionalProps: {commentsProps},
	item,
	readOnly,
}: {
	additionalProps: any;
	item: ISearchAssetObjectEntry;
	readOnly: boolean;
}) => {
	const {
		embedded: {id},
		entryClassName,
	}: ISearchAssetObjectEntry = item;

	const commentsURLs = getAssetCommentsURLs(
		commentsProps,
		entryClassName,
		id
	);

	return (
		<>
			<h3 className="font-weight-semi-bold px-3 py-4 text-7">
				{Liferay.Language.get('comments')}
			</h3>

			<CommentsPanel
				{...commentsProps}
				{...commentsURLs}
				addCommentURL={readOnly ? '' : commentsURLs.addCommentURL}
				emptyStateDescription={
					readOnly
						? Liferay.Language.get(
								'you-do-not-have-permission-to-add-comments'
							)
						: ''
				}
				readOnly={readOnly}
			/>
		</>
	);
};

export default function AssetNavigationModalContent({
	additionalProps,
	contentViewURL,
	currentIndex = 0,
	dataSetId,
	items,
	showInfoPanel = true,
}: AssetNavigationModalContentProps) {
	const [currentItemIndex, setCurrentItemIndex] = useState(currentIndex);
	const [openSidePanel, setOpenSidePanel] = useState(false);
	const [currentPanel, setCurrentPanel] = useState<
		keyof typeof PANELS | null
	>(null);
	const containerRef = useRef(null);
	const currentItem = items[currentItemIndex];

	const handleClickNext = useCallback(() => {
		if (items.length > 1) {
			setCurrentItemIndex((index) => {
				const lastIndex = items.length - 1;
				const shouldResetIndex = index === lastIndex;

				return shouldResetIndex ? 0 : index + 1;
			});
		}
	}, [items.length]);

	const handleClickPrevious = useCallback(() => {
		if (items.length > 1) {
			setCurrentItemIndex((index) => {
				const lastIndex = items.length - 1;
				const shouldResetIndex = index === 0;

				return shouldResetIndex ? lastIndex : index - 1;
			});
		}
	}, [items.length]);

	const handleOnKeyDown = useCallback(
		(event: any) => {
			switch (event.which || event.keyCode) {
				case KEY_CODE.LEFT:
					handleClickPrevious();
					break;
				case KEY_CODE.RIGHT:
					handleClickNext();
					break;
				default:
					break;
			}
		},
		[handleClickNext, handleClickPrevious]
	);

	const handleClickComments = () => {
		if (currentPanel === PANELS.commentPanel && openSidePanel) {
			setOpenSidePanel(false);

			return;
		}

		setCurrentPanel(PANELS.commentPanel as keyof typeof PANELS);
		setOpenSidePanel(true);
	};

	const handleClickInfo = () => {
		if (currentPanel === PANELS.infoPanel && openSidePanel) {
			setOpenSidePanel(false);

			return;
		}

		setCurrentPanel(PANELS.infoPanel as keyof typeof PANELS);
		setOpenSidePanel(true);
	};

	useEffect(() => {
		document.documentElement.addEventListener('keydown', handleOnKeyDown);

		return () => {
			document.documentElement.removeEventListener(
				'keydown',
				handleOnKeyDown
			);
		};
	}, [handleOnKeyDown]);

	const activePanel = openSidePanel ? currentPanel : null;

	const showCommentsPanel = !showInfoPanel;

	const canComment =
		currentItem.actionIds?.includes(SharingPermission.Comment) ?? true;

	return (
		<>
			<ClayModal.Header
				closeButtonAriaLabel={Liferay.Language.get('close')}
			>
				<Header
					activePanel={activePanel}
					handleClickComments={handleClickComments}
					handleClickInfo={handleClickInfo}
					item={currentItem}
					showCommentsPanel={showCommentsPanel}
					showInfoPanel={showInfoPanel}
				/>
			</ClayModal.Header>

			<ClayModal.Body className="p-0">
				<div
					className="asset-navigation-container h-100"
					ref={containerRef}
				>
					<Carousel
						contentViewURL={contentViewURL}
						currentItem={currentItem}
						handleClickNext={handleClickNext}
						handleClickPrevious={handleClickPrevious}
						showArrows={items.length > 1}
					/>

					<SidePanel
						containerRef={containerRef}
						onOpenChange={setOpenSidePanel}
						open={openSidePanel}
					>
						{currentPanel === PANELS.commentPanel &&
						showCommentsPanel ? (
							<AssetNavigationCommentsPanel
								additionalProps={additionalProps as any}
								item={currentItem}
								key={`${currentItem.entryClassName}-${currentItem.embedded.id}`}
								readOnly={!canComment}
							/>
						) : showInfoPanel ? (
							<AssetTypeInfoPanel
								additionalProps={additionalProps as any}
								dataSetId={dataSetId}
								items={[currentItem]}
							/>
						) : null}
					</SidePanel>
				</div>
			</ClayModal.Body>

			<ClayModal.Footer
				className="text-center"
				middle={
					<span className="text-3">
						{sub(Liferay.Language.get('x-of-x'), [
							currentItemIndex + 1,
							items.length,
						])}
					</span>
				}
			/>
		</>
	);
}

export {PANELS};
