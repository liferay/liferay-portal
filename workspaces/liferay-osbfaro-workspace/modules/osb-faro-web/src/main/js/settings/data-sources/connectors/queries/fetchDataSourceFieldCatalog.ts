import sendRequest from 'shared/util/request';
import {SyncedDataField} from '../utils/types';

export type GetDataSourceFieldCatalogResponse = Record<
	string,
	SyncedDataField[]
>;

export const fetchDataSourceFieldCatalog = ({
	groupId,
	id,
}: {
	groupId: string;
	id: string;
}): Promise<GetDataSourceFieldCatalogResponse> =>
	sendRequest({
		method: 'GET',
		path: `contacts/${groupId}/data_source/${id}/field-catalog`,
	});
