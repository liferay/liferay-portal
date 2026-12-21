/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayButtonWithIcon} from '@clayui/button';
import ClayEmptyState from '@clayui/empty-state';
import ClayIcon from '@clayui/icon';
import {ReactPortal} from '@liferay/frontend-js-react-web';
import classNames from 'classnames';
import React from 'react';

import MultiSelectMessage from '../../common/components/MultiSelectMessage';
import {AI_ASSISTANT_CONTAINER_ID} from '../config/constants/aiAssistant';
import {useActiveItemIds, useActiveItemType} from '../contexts/ControlsContext';
import {useDispatch, useSelector} from '../contexts/StoreContext';
import {ItemConfiguration} from '../js-index';
import selectItemConfigurationOpen from '../selectors/selectItemConfigurationOpen';
import switchSidebarPanel from '../thunks/switchSidebarPanel';
import useAIAssistantOpen from './ai_assistant/useAIAssistantOpen';

export default function ItemConfigurationSidebar() {
	const [activeItemId] = useActiveItemIds();
	const aiAssistantOpen = useAIAssistantOpen();

	const itemConfigurationOpen = useSelector(selectItemConfigurationOpen);

	return (
		<ReactPortal className="cadmin">
			<div
				aria-label={Liferay.Language.get('configuration-panel')}
				className={classNames(
					'flex-column page-editor__item-configuration-sidebar',
					{
						'page-editor__item-configuration-sidebar--open':
							itemConfigurationOpen,
					}
				)}
				tabIndex={activeItemId || aiAssistantOpen ? undefined : 0}
			>
				<AIAssistantContainer open={aiAssistantOpen} />

				{!aiAssistantOpen && <ItemConfigurationPanel />}
			</div>
		</ReactPortal>
	);
}

function AIAssistantContainer({open}: {open: boolean}) {
	return (
		<div
			className={classNames(
				'flex-column flex-grow-1 page-editor__ai-assistant',
				{
					'd-flex': open,
					'd-none': !open,
				}
			)}
			id={AI_ASSISTANT_CONTAINER_ID}
		/>
	);
}

function ItemConfigurationPanel() {
	const activeItemIds = useActiveItemIds();
	const activeItemType = useActiveItemType();
	const dispatch = useDispatch();

	const [activeItemId] = activeItemIds;

	const ItemConfigurationSidebarContent = () => {
		if (activeItemIds.length > 1) {
			return <MultiSelectMessage />;
		}
		else if (activeItemId) {
			return (
				<ItemConfiguration
					activeItemId={activeItemId}
					activeItemType={activeItemType}
				/>
			);
		}
		else {
			return (
				<ClayEmptyState
					className="p-5"
					description={Liferay.Language.get(
						'select-a-page-element-to-activate-this-panel'
					)}
					image={
						<ClayIcon
							className="c-empty-state-icon c-empty-state-icon-page-element"
							illustration
							symbol="page-element"
						/>
					}
					small
					title={Liferay.Language.get('select-a-page-element')}
				/>
			);
		}
	};

	return (
		<>
			<div className="d-flex d-md-none justify-content-end mr-2 mt-3">
				<ClayButtonWithIcon
					aria-label={Liferay.Language.get('close')}
					borderless
					displayType="unstyled"
					monospaced
					onClick={() => {
						dispatch(
							switchSidebarPanel({
								itemConfigurationOpen: false,
							})
						);

						document
							.getElementById(
								'page-editor__toolbar__configuration-button'
							)
							?.focus();
					}}
					size="sm"
					symbol="times"
					title={Liferay.Language.get('close')}
				/>
			</div>

			<ItemConfigurationSidebarContent />
		</>
	);
}
