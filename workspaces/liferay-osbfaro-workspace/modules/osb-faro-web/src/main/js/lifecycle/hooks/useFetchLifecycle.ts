import * as API from 'shared/api';
import {usePageConfig} from 'shared/context/pageConfig';
import {useRequest} from 'shared/hooks/useRequest';

export const useFetchLifecycle = ({
	lifecycleId,
	skipRequest = false,
}: {
	lifecycleId?: string | null;
	skipRequest?: boolean;
}) => {
	const {groupId} = usePageConfig();

	const {data, error, loading, refetch} = useRequest({
		dataSourceFn: API.lifecycle.fetchLifecycle,
		resetStateIfSkipingRequest: true,
		skipRequest: skipRequest || !lifecycleId,
		variables: {groupId: groupId!, lifecycleId: lifecycleId!},
	});

	return {error, lifecycle: data, loading, refetch};
};
