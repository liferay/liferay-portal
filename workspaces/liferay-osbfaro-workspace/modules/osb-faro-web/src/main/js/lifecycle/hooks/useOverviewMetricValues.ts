import * as API from 'shared/api';
import {useLifecycle} from 'lifecycle/context/LifecycleContext';
import {usePageConfig} from 'shared/context/pageConfig';
import {useRequest} from 'shared/hooks/useRequest';

export const useOverviewMetricValues = () => {
	const {groupId} = usePageConfig();

	const {filters, lifecycleId} = useLifecycle();

	const {data, error, loading} = useRequest({
		dataSourceFn: API.lifecycle.fetchOverviewMetricValues,
		variables: {
			country: filters.countryFilter,
			groupId: groupId!,
			industry: filters.industryFilter,
			lifecycleId,
		},
	});

	return {error: !!error, loading, metricValues: data};
};
