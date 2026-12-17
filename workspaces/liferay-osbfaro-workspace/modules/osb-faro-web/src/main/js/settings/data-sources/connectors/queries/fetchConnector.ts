import sendRequest from 'shared/util/request';
import {ConnectorAuthScheme} from '../utils/types';

export interface GetConnectorResponse {
	authSchemes: ConnectorAuthScheme[];
	entities: unknown[];
	fieldSelectionEnabled: boolean;
	name: string;
	providerType: string;
}

export const fetchConnector = ({
	groupId,
	providerType,
}: {
	groupId: string;
	providerType: string;
}): Promise<GetConnectorResponse> =>
	sendRequest({
		method: 'GET',
		path: `contacts/${groupId}/connector/${providerType}`,
	});
