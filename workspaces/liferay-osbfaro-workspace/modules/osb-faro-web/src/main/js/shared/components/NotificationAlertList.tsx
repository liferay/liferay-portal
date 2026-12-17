import * as API from 'shared/api';
import ClayLink from '@clayui/link';
import EmbeddedAlertList from 'shared/components/EmbeddedAlertList';
import React from 'react';
import TimeZoneAlert from './TimeZoneAlert';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {
	NotificationSubtypes,
	NotificationTypes,
} from 'shared/util/records/Notification';
import {useRequest} from 'shared/hooks/useRequest';
import {setUriQueryValues} from 'shared/util/url';
import {usePageConfig} from 'shared/context/pageConfig';

interface INotificationAlertListProps {
	groupId: string;
	loading?: boolean;
	notifications: {
		id: string;
		modifiedTime: string;
		subtype: NotificationSubtypes;
	}[];
	refetch?: () => void;
	stripe?: boolean;
	subtypes?: NotificationSubtypes[];
}

type NotificationStrategyParams = {
	eventDefinitionsURL: string;
	groupId: string;
	modifiedTime: number;
	notificationId: string;
	onClose: (id: string) => void;
	stripe: boolean;
};

const notificationStrategies = new Map<string, Function>([
	[
		NotificationSubtypes.TimeZoneChanged,
		({
			modifiedTime,
			notificationId,
			onClose,
			stripe,
		}: NotificationStrategyParams) => ({
			customComponent: () => (
				<TimeZoneAlert
					key={notificationId}
					modifiedTime={modifiedTime}
					onClose={() => onClose(notificationId)}
					stripe={stripe}
				/>
			),
		}),
	],
	[
		NotificationSubtypes.BlockedEventsLimit,
		({
			eventDefinitionsURL,
			notificationId,
			onClose,
			stripe,
		}: NotificationStrategyParams) => ({
			alertType: 'warning',
			className: 'd-flex align-items-center',
			id: notificationId,
			key: notificationId,
			message: (
				<>
					<span>
						{Liferay.Language.get(
							'100-event-limit-reached,-resulting-in-blocked-events'
						)}
					</span>

					<ClayLink
						className="button-root py-0"
						href={setUriQueryValues(
							{
								tab: 'block-list',
							},
							eventDefinitionsURL
						)}
						small
					>
						{Liferay.Language.get('view-block-list')}
					</ClayLink>
				</>
			),
			onClose,
			stripe,
			title: Liferay.Language.get('limit-reached'),
		}),
	],
]);

export const useNotificationsAPI = (groupId: string) => {
	const {data, loading, refetch} = useRequest({
		dataSourceFn: ({groupId, type}) =>
			API.notifications.fetchNotifications({groupId, type}),
		variables: {
			groupId,
			type: NotificationTypes.Alert,
		},
	});

	return {
		isLoadingNotifications: loading,
		notifications: data,
		refetchNotifications: refetch,
	};
};

const NotificationAlertList: React.FC<INotificationAlertListProps> = ({
	groupId,
	loading,
	notifications = [],
	refetch,
	stripe = false,
	subtypes = [NotificationSubtypes.TimeZoneChanged],
}) => {
	const {eventDefinitionsURL} = usePageConfig();

	if (loading || !notifications?.length) return null;

	const removeNotification = (notificationId: string) => {
		API.notifications
			.readNotification(groupId, notificationId)
			.then(refetch)
			.catch(() => {
				addAlert &&
					addAlert({
						alertType: Alert.Types.Error,
						message: Liferay.Language.get(
							'there-was-an-error-processing-your-request.-please-try-again'
						),
						timeout: false,
					});
			});
	};

	const filterSubtypes = ({subtype}: {subtype: NotificationSubtypes}) =>
		subtypes.includes(subtype);

	const transformData = ({
		id,
		modifiedTime,
		subtype,
	}: {
		id: string;
		modifiedTime: string;
		subtype: NotificationSubtypes;
	}) => {
		const transformer = notificationStrategies.get(subtype);

		if (transformer) {
			return transformer({
				eventDefinitionsURL,
				groupId,
				modifiedTime: Number(modifiedTime),
				notificationId: id,
				onClose: removeNotification,
				stripe,
			});
		}
	};

	return (
		<EmbeddedAlertList
			alerts={notifications.filter(filterSubtypes).map(transformData)}
			className="notification-alert-list-root"
		/>
	);
};

export default NotificationAlertList;
