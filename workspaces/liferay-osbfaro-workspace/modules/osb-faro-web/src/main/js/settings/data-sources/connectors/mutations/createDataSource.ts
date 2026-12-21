import sendRequest from 'shared/util/request';

import {ChannelsConfiguration} from '../utils/types';

export interface CreateDataSourceResponse {
	authScheme: string;
	id: string;
	name: string;
	providerType: string;
	state: string;
	status: string;
}

export const createDataSource = ({
	authScheme,
	channelsConfiguration,
	groupId,
	inputs,
	name,
	providerType,
}: {
	authScheme: string;
	channelsConfiguration: ChannelsConfiguration;
	groupId: string;
	inputs: {[key: string]: string};
	name: string;
	providerType: string;
}): Promise<CreateDataSourceResponse> =>
	sendRequest({
		data: {authScheme, channelsConfiguration, inputs, name, providerType},
		method: 'POST',
		path: `contacts/${groupId}/data_source`,
	});
