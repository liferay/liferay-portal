import sendRequest from 'shared/util/request';
import {ConnectionTestResult} from '../utils/types';

export interface ReconnectDataSourceResponse {
	authScheme: string;
	connectionTestResult: ConnectionTestResult | null;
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
