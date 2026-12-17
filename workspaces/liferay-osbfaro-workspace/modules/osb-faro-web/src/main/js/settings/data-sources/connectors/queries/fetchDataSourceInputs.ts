import sendRequest from 'shared/util/request';
import {AuthSchemeSummary, ConnectorInput} from '../utils/types';

export interface GetDataSourceInputsResponse {
	authScheme: AuthSchemeSummary;
	inputs: ConnectorInput[];
}

export const fetchDataSourceInputs = ({
	groupId,
	id,
}: {
	groupId: string;
	id: string;
}): Promise<GetDataSourceInputsResponse> =>
	sendRequest({
		method: 'GET',
		path: `contacts/${groupId}/data_source/${id}/inputs`,
	});
