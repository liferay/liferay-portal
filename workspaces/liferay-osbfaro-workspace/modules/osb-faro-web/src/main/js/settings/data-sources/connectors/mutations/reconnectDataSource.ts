import sendRequest from 'shared/util/request';

export interface ReconnectDataSourceResponse {
	authScheme: string;
	id: string;
	name: string;
	providerType: string;
	state: string;
	status: string;
}

export const reconnectDataSource = ({
	authScheme,
	groupId,
	id,
	inputs,
}: {
	authScheme?: string;
	groupId: string;
	id: string;
	inputs: {[key: string]: string};
}): Promise<ReconnectDataSourceResponse> =>
	sendRequest({
		data: {authScheme, inputs},
		method: 'PATCH',
		path: `contacts/${groupId}/data_source/${id}/reconnect`,
	});
