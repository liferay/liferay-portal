import {DataSource} from 'shared/util/records';
import {
	fetchDataSource,
	GetDataSourceResponse,
} from '../queries/fetchDataSource';
import {useRef} from 'react';
import {useRequest} from 'shared/hooks/useRequest';

export const useLatestDataSource = ({
	dataSource,
	groupId,
}: {
	dataSource: DataSource;
	groupId: string;
}) => {
	const {data, error, refetch} = useRequest({
		dataSourceFn: fetchDataSource,
		skipRequest: true,
		variables: {groupId, id: dataSource.id ?? ''},
	});

	// useRequest clears its data while it refetches

	const fetchedDataSourceRef = useRef<GetDataSourceResponse>();

	if (data) {
		fetchedDataSourceRef.current = data;
	}

	return {
		dataSource: fetchedDataSourceRef.current
			? new DataSource(fetchedDataSourceRef.current)
			: dataSource,
		hasDataSourceError: error,
		refetchDataSource: refetch,
	};
};
