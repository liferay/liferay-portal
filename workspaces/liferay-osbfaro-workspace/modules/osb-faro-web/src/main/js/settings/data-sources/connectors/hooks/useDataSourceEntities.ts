import {fetchDataSourceEntities} from '../queries/fetchDataSourceEntities';
import {useRequest} from 'shared/hooks/useRequest';

export const useDataSourceEntities = ({
	groupId,
	id,
}: {
	groupId: string;
	id: string;
}) => {
	const {data, loading, refetch} = useRequest({
		dataSourceFn: fetchDataSourceEntities,
		variables: {groupId, id},
	});

	return {
		dataSourceEntities: data,
		isLoadingDataSourceEntities: loading,
		refetchDataSourceEntities: refetch,
	};
};
