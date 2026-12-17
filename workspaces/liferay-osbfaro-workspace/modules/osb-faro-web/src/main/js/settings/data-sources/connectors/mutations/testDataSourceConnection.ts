import sendRequest from 'shared/util/request';
import {ConnectionErrorCategory} from '../utils/types';

export interface TestDataSourceConnectionResponse {
	connectionErrorCategory?: ConnectionErrorCategory;
	message?: string;
	success: boolean;
}

export const testDataSourceConnection = ({
	groupId,
	id,
}: {
	groupId: string;
	id: string;
}): Promise<TestDataSourceConnectionResponse> =>
	sendRequest({
		method: 'POST',
		path: `contacts/${groupId}/data_source/${id}/connection-test`,
	});
