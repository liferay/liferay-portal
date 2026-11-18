import * as API from 'shared/api';
import ConfirmationModal from 'shared/components/ConfirmationModal';
import ManageLifecycleNotificationsModal from 'shared/components/modals/ManageLifecycleNotificationsModal';
import React from 'react';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {getLifecycleSaveErrorMessage} from 'lifecycle/utils/lifecycleErrors';
import {ILifecycle} from 'shared/api/lifecycle';
import {sub} from 'shared/util/lang';
import {useModal} from '@clayui/modal';
import {usePageConfig} from 'shared/context/pageConfig';
import {setUriQueryValues} from 'shared/util/url';

interface ILifecycleAction {
	className?: string;
	icon: {symbol: string};
	label: string;
	onClick: () => void;
}

interface IUseLifecycleActionsResult {
	actions: ILifecycleAction[];
	deleteLifecycleModal: React.ReactNode;
	manageNotificationsModal: React.ReactNode;
}

interface IUseLifecycleActionsOptions {
	lifecycle?: ILifecycle | null;
	onDefaultChange?: () => void;
	onDelete?: (lifecycle: ILifecycle) => void;
	onShowDetails?: () => void;
	onView?: () => void;
}

export const useLifecycleActions = ({
	lifecycle,
	onDefaultChange,
	onDelete,
	onShowDetails,
	onView,
}: IUseLifecycleActionsOptions): IUseLifecycleActionsResult => {
	const {
		currentUser,
		editLifecycleURL,
		groupId,
		lifecycleURL,
		lifecyclesURL,
		params: {lifecycleId: openLifecycleId},
	} = usePageConfig();

	const deleteModal = useModal();

	const notificationsModal = useModal();

	if (!lifecycle) {
		return {
			actions: [],
			deleteLifecycleModal: null,
			manageNotificationsModal: null,
		};
	}

	const lifecycleId = lifecycle.id;

	const lifecycleERC = lifecycle.externalReferenceCode;

	const lifecycleName = lifecycle.name || lifecycleId;

	const isDefault = lifecycle.defaultAccountLifecycle;

	const authorized = currentUser.isAdmin();

	const setDefault = () =>
		API.lifecycle
			.setDefaultLifecycle({groupId: groupId!, lifecycleId})
			.then(() => {
				addAlert({
					alertType: Alert.Types.Success,
					message: Liferay.Language.get(
						'the-default-lifecycle-was-updated-successfully'
					),
				});

				onDefaultChange?.();
			})
			.catch((error) =>
				addAlert({
					alertType: Alert.Types.Error,
					message: getLifecycleSaveErrorMessage(error),
				})
			);

	const removeLifecycle = () =>
		API.lifecycle.deleteLifecycle({groupId: groupId!, lifecycleId}).then(
			() => {
				addAlert({
					alertType: Alert.Types.Success,
					message: sub(Liferay.Language.get('x-was-deleted'), [
						lifecycleName,
					]) as string,
				});

				if (lifecycleERC === openLifecycleId) {
					window.location.replace(lifecyclesURL);
				}
				else {
					onDelete?.(lifecycle);
				}
			},
			() =>
				addAlert({
					alertType: Alert.Types.Error,
					message: Liferay.Language.get(
						'the-delete-process-failed-to-complete.-try-again-later'
					),
				})
		);

	const actions = [
		...(onView
			? [
					{
						icon: {symbol: 'view'},
						label: Liferay.Language.get('view'),
						onClick: () => {
							Liferay.Util.navigate(
								setUriQueryValues(
									{
										lifecycleId: lifecycleERC,
									},
									lifecycleURL
								)
							);

							onView();
						},
					},
				]
			: []),
		...(authorized
			? [
					{
						icon: {symbol: 'pencil'},
						label: Liferay.Language.get('edit'),
						onClick: () =>
							Liferay.Util.navigate(
								setUriQueryValues(
									{
										lifecycleId: lifecycleERC,
									},
									editLifecycleURL
								)
							),
					},
					{
						icon: {symbol: 'copy'},
						label: Liferay.Language.get('duplicate'),
						onClick: () =>
							Liferay.Util.navigate(
								setUriQueryValues(
									{
										sourceLifecycleId: lifecycleERC,
									},
									editLifecycleURL
								)
							),
					},
				]
			: []),
		{
			icon: {symbol: 'bell-on'},
			label: Liferay.Language.get('manage-notifications'),
			onClick: () => notificationsModal.onOpenChange(true),
		},
		...(isDefault === false
			? [
					{
						icon: {symbol: 'pin'},
						label: Liferay.Language.get('set-default'),
						onClick: setDefault,
					},
				]
			: []),
		...(onShowDetails
			? [
					{
						icon: {symbol: 'info-circle'},
						label: Liferay.Language.get('show-details'),
						onClick: onShowDetails,
					},
				]
			: []),
		...(authorized
			? [
					{
						className: 'text-danger',
						icon: {symbol: 'trash'},
						label: Liferay.Language.get('delete'),
						onClick: () => deleteModal.onOpenChange(true),
					},
				]
			: []),
	];

	return {
		actions,
		deleteLifecycleModal: deleteModal.open ? (
			<ConfirmationModal
				message={sub(
					Liferay.Language.get(
						'you-are-about-to-delete-the-lifecycle-x,-but-its-underlying-account-data-will-not-be-removed-from-the-workspace.-this-action-is-permanent-and-cannot-be-undone.-are-you-sure-you-want-to-proceed'
					),
					[lifecycleName]
				)}
				observer={deleteModal.observer}
				onClose={() => deleteModal.onOpenChange(false)}
				onSubmit={removeLifecycle}
				submitButtonDisplay="danger"
				submitMessage={Liferay.Language.get('delete')}
				title={sub(Liferay.Language.get('delete-lifecycle-x?'), [
					lifecycleName,
				])}
				type="danger"
			/>
		) : null,
		manageNotificationsModal: notificationsModal.open ? (
			<ManageLifecycleNotificationsModal
				groupId={groupId!}
				lifecycleId={lifecycleId}
				observer={notificationsModal.observer}
				onClose={() => notificationsModal.onOpenChange(false)}
			/>
		) : null,
	};
};
