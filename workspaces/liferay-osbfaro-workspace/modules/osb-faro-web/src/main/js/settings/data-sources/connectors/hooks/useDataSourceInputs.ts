import {
	fetchDataSourceInputs,
	GetDataSourceInputsResponse,
} from '../queries/fetchDataSourceInputs';
import {useRef} from 'react';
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

	const fetchedDataSourceInputsRef = useRef<GetDataSourceInputsResponse>();

	if (data) {
		fetchedDataSourceInputsRef.current = data;
	}

	return {
		dataSourceInputs: fetchedDataSourceInputsRef.current,
		isLoadingDataSourceInputs:
			loading && !fetchedDataSourceInputsRef.current,
		refetchDataSourceInputs: refetch,
	};
};
