import sendRequest from 'shared/util/request';
import {GetConnectorResponse} from '../utils/types';

export const fetchConnectors = ({
	groupId,
}: {
	groupId: string;
}): Promise<GetConnectorResponse[]> =>
	sendRequest({
		method: 'GET',
		path: `contacts/${groupId}/connector`,
	});
