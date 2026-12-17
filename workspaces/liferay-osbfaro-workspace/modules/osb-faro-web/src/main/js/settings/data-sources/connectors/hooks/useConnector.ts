import {fetchConnector} from '../queries/fetchConnector';
import {useRequest} from 'shared/hooks/useRequest';

export const useConnector = ({
	groupId,
	providerType,
}: {
	groupId: string;
	providerType: string;
}) => {
	const {data, error, loading} = useRequest({
		dataSourceFn: fetchConnector,
		variables: {groupId, providerType},
	});

	return {
		connector: data,
		hasConnectorError: error,
		isLoadingConnector: loading,
	};
};
