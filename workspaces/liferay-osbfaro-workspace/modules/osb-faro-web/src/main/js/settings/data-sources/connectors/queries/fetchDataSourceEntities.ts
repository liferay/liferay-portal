import sendRequest from 'shared/util/request';
import {DataSourceEntity} from '../utils/types';

export type GetDataSourceEntitiesResponse = DataSourceEntity[];

export const fetchDataSourceEntities = ({
	groupId,
	id,
}: {
	groupId: string;
	id: string;
}): Promise<GetDataSourceEntitiesResponse> =>
	sendRequest({
		method: 'GET',
		path: `contacts/${groupId}/data_source/${id}/entities`,
	});
