import * as API from 'shared/api';
import {usePageConfig} from 'shared/context/pageConfig';
import {useRequest} from 'shared/hooks/useRequest';

export const useOverviewMetrics = () => {
	const {channelId, groupId} = usePageConfig();

	const {data, error, loading, refetch} = useRequest({
		dataSourceFn: API.overviewMetrics.fetchOverviewMetrics,
		variables: {channelId: channelId!, groupId: groupId!},
	});

	return {error, loading, metrics: data ?? [], refetch};
};
