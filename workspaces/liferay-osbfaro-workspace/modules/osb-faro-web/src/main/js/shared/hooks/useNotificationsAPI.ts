import * as API from 'shared/api';
import {NotificationTypes} from 'shared/util/records/Notification';
import {useRequest} from 'shared/hooks/useRequest';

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
