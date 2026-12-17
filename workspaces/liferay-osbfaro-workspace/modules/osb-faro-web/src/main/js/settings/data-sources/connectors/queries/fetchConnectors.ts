import sendRequest from 'shared/util/request';
import {AuthSchemeSummary} from '../utils/types';

export interface ConnectorSummary {
	authSchemes: AuthSchemeSummary[];
	fieldSelectionEnabled: boolean;
	name: string;
	providerType: string;
}

export type GetConnectorsResponse = ConnectorSummary[];

export const fetchConnectors = ({
	groupId,
}: {
	groupId: string;
}): Promise<GetConnectorsResponse> =>
	sendRequest({
		method: 'GET',
		path: `contacts/${groupId}/connector`,
	});
