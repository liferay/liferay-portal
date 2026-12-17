import {useRequest} from 'shared/hooks/useRequest';
import {fetchConnectors} from '../queries/fetchConnectors';

export const useConnectors = ({groupId}: {groupId: string}) => {
	const {data, error, loading} = useRequest({
		dataSourceFn: fetchConnectors,
		variables: {groupId},
	});

	return {
		connectors: data,
		hasConnectorsError: error,
		isLoadingConnectors: loading,
	};
};
