import {fetchDataSourceInputs} from '../queries/fetchDataSourceInputs';
import {useRequest} from 'shared/hooks/useRequest';

export const useDataSourceInputs = ({
	groupId,
	id,
}: {
	groupId: string;
	id: string;
}) => {
	const {data, loading, refetch} = useRequest({
		dataSourceFn: fetchDataSourceInputs,
		variables: {groupId, id},
	});

	return {
		dataSourceInputs: data,
		isLoadingDataSourceInputs: loading,
		refetchDataSourceInputs: refetch,
	};
};
