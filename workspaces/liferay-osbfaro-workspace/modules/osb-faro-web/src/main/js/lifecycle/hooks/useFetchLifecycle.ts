import * as API from 'shared/api';
import {usePageConfig} from 'shared/context/pageConfig';
import {useRequest} from 'shared/hooks/useRequest';

export const useFetchLifecycle = (lifecycleId: string) => {
	const {groupId} = usePageConfig();

	const {data, error, loading} = useRequest({
		dataSourceFn: API.lifecycle.fetchLifecycle,
		variables: {groupId, lifecycleId},
	});

	return {error, lifecycle: data, loading};
};
