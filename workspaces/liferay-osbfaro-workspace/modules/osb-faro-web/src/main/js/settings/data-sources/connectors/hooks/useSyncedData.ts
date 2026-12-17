import {fetchDataSourceEntities} from '../queries/fetchDataSourceEntities';
import {fetchDataSourceFieldCatalog} from '../queries/fetchDataSourceFieldCatalog';
import {toSyncedDataEntities} from '../utils/syncedDataEntities';
import {useRequest} from 'shared/hooks/useRequest';

export const useSyncedData = ({groupId, id}: {groupId: string; id: string}) => {
	const {
		data: dataSourceEntities,
		error: hasDataSourceEntitiesError,
		loading: isLoadingDataSourceEntities,
	} = useRequest({
		dataSourceFn: fetchDataSourceEntities,
		variables: {groupId, id},
	});
	const {
		data: fieldCatalog,
		error: hasFieldCatalogError,
		loading: isLoadingFieldCatalog,
	} = useRequest({
		dataSourceFn: fetchDataSourceFieldCatalog,
		variables: {groupId, id},
	});

	return {
		hasSyncedDataError: hasDataSourceEntitiesError || hasFieldCatalogError,
		isLoadingSyncedData:
			isLoadingDataSourceEntities || isLoadingFieldCatalog,
		syncedDataEntities:
			dataSourceEntities && fieldCatalog
				? toSyncedDataEntities({dataSourceEntities, fieldCatalog})
				: undefined,
	};
};
