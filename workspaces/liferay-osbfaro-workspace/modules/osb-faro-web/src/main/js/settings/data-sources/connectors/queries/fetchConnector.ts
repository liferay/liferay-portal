import sendRequest from 'shared/util/request';
import {ConnectorAuthScheme} from '../utils/types';

export interface GetConnectorDetailResponse {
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
}): Promise<GetConnectorDetailResponse> =>
	sendRequest({
		method: 'GET',
		path: `contacts/${groupId}/connector/${providerType}`,
	});
