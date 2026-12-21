import sendRequest from 'shared/util/request';
import {SyncedDataFilterValue} from '../utils/types';

export const fetchDataSourceEntityFilterValues = ({
	entityType,
	groupId,
	id,
}: {
	entityType: string;
	groupId: string;
	id: string;
}): Promise<SyncedDataFilterValue[]> =>
	sendRequest({
		method: 'GET',
		path: `contacts/${groupId}/data_source/${id}/entities/${entityType}/filter-values`,
	});
