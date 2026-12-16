import sendRequest from 'shared/util/request';
import {AuthSchemeSummary} from '../utils/types';

export interface GetConnectorResponse {
	authSchemes: AuthSchemeSummary[];
	fieldSelectionEnabled: boolean;
	name: string;
	providerType: string;
}

export const fetchConnectors = ({
	groupId,
}: {
	groupId: string;
}): Promise<GetConnectorResponse[]> =>
	sendRequest({
		method: 'GET',
		path: `contacts/${groupId}/connector`,
	});
