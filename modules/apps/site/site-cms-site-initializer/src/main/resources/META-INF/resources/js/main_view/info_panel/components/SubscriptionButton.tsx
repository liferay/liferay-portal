/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayButtonWithIcon} from '@clayui/button';
import ClayPopover from '@clayui/popover';
import {sub} from 'frontend-js-web';
import React, {useContext, useState} from 'react';

import SubscribedAncestorFolderLink from '../../../common/components/SubscribedAncestorFolderLink';
import {ISubscribedAncestorFolder} from '../../../common/types/AssetType';
import {FDS_EVENT_UPDATE_DISPLAY} from '../../../common/utils/constants';
import {getFormattedLabel} from '../../../common/utils/getFormattedText';
import {executeAsyncItemAction} from '../../props_transformer/utils/executeAsyncItemAction';
import {
	AssetTypeInfoPanelContext,
	IAssetTypeInfoPanelContext,
} from '../context';
import ObjectEntryService from '../services/ObjectEntryService';

type Actions = IAssetTypeInfoPanelContext['actions'];

const BUTTON_PROPS = {
	subscribe: {
		label: Liferay.Language.get('subscribe'),
		successMessage: Liferay.Language.get(
			'you-have-successfully-subscribed-to-x'
		),
		symbol: 'bell-on',
	},
	unsubscribe: {
		label: Liferay.Language.get('unsubscribe'),
		successMessage: Liferay.Language.get(
			'you-have-successfully-unsubscribed-from-x'
		),
		symbol: 'bell-off',
	},
};

const InheritedSubscriptionPopover = ({
	subscribedAncestorFolder,
}: {
	subscribedAncestorFolder: ISubscribedAncestorFolder;
}) => {
	const {baseFolderViewURL} = useContext(AssetTypeInfoPanelContext);

	const [show, setShow] = useState(false);

	const helpLabel = Liferay.Language.get('help');

	return (
		<ClayPopover
			alignPosition="bottom-right"
			closeOnClickOutside
			header={Liferay.Language.get('subscribed-to-a-parent-folder')}
			onShowChange={setShow}
			show={show}
			trigger={
				<ClayButtonWithIcon
					aria-expanded={show}
					aria-label={helpLabel}
					borderless
					className="lfr-portal-tooltip"
					displayType="secondary"
					monospaced
					size="sm"
					symbol="question-circle"
					title={helpLabel}
				/>
			}
		>
			{sub(
				Liferay.Language.get(
					'this-folder-is-subscribed-through-the-x-folder-manage-the-subscription-from-there'
				),
				<SubscribedAncestorFolderLink
					baseFolderViewURL={baseFolderViewURL}
					key="link"
					subscribedAncestorFolder={subscribedAncestorFolder}
				/>
			)}
		</ClayPopover>
	);
};

const SubscriptionButton = ({title}: {title: string}) => {
	const {
		actions: assetActions,
		asset,
		dataSetId,
	} = useContext(AssetTypeInfoPanelContext);

	const [loading, setLoading] = useState(false);

	const [reloadedActions, setReloadedActions] = useState<
		Record<string, {actions: Actions; assetActions: Actions}>
	>({});

	const assetReloadedActions = reloadedActions[assetActions?.get?.href];

	const actions =
		assetReloadedActions &&
		assetReloadedActions.assetActions === assetActions
			? assetReloadedActions.actions
			: assetActions;

	const subscribedAncestorFolder = asset?.subscribedObjectEntryFolderBrief;

	const actionId =
		actions?.unsubscribe || subscribedAncestorFolder
			? 'unsubscribe'
			: 'subscribe';

	const action = actions?.[actionId];

	if (
		!Liferay.FeatureFlags['LPD-103654'] ||
		(!action && !subscribedAncestorFolder)
	) {
		return null;
	}

	const {label, successMessage, symbol} = BUTTON_PROPS[actionId];

	return (
		<>
			<ClayButtonWithIcon
				aria-label={label}
				borderless
				className="lfr-portal-tooltip"
				disabled={loading || !action}
				displayType="secondary"
				monospaced
				onClick={() => {
					setLoading(true);

					executeAsyncItemAction({
						method: 'POST',
						refreshData: async () => {
							try {
								const {data} =
									await ObjectEntryService.getObjectEntry(
										actions.get.href,
										''
									);

								if (data?.actions) {
									setReloadedActions(
										(currentReloadedActions) => ({
											...currentReloadedActions,
											[assetActions.get.href]: {
												actions: data.actions,
												assetActions,
											},
										})
									);
								}

								if (dataSetId) {
									Liferay.fire(FDS_EVENT_UPDATE_DISPLAY, {
										id: dataSetId,
									});
								}
							}
							finally {
								setLoading(false);
							}
						},
						setActionItemLoading: setLoading,
						successMessage: sub(
							successMessage,
							getFormattedLabel(title)
						),
						url: action.href,
					});
				}}
				size="sm"
				symbol={symbol}
				title={label}
			/>

			{subscribedAncestorFolder ? (
				<InheritedSubscriptionPopover
					subscribedAncestorFolder={subscribedAncestorFolder}
				/>
			) : null}
		</>
	);
};

export default SubscriptionButton;
