import sendRequest from 'shared/util/request';

export interface UpdateDataSourceResponse {
	authScheme: string;
	id: string;
	name: string;
	providerType: string;
	state: string;
	status: string;
}

export const updateDataSource = ({
	groupId,
	id,
	name,
}: {
	groupId: string;
	id: string;
	name: string;
}): Promise<UpdateDataSourceResponse> =>
	sendRequest({
		data: {name},
		method: 'PATCH',
		path: `contacts/${groupId}/data_source/${id}`,
	});
