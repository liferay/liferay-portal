import sendRequest from 'shared/util/request';

export interface GetDataSourceResponse {
	id: string;
	name: string;
	providerType: string;
	state: string;
	status: string;
}

export const fetchDataSource = ({
	groupId,
	id,
}: {
	groupId: string;
	id: string;
}): Promise<GetDataSourceResponse> =>
	sendRequest({
		method: 'GET',
		path: `contacts/${groupId}/data_source/${id}`,
	});
