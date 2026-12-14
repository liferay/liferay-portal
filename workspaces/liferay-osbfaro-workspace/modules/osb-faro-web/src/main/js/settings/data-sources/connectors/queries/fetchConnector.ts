import sendRequest from 'shared/util/request';
import {GetConnectorDetailResponse} from '../utils/types';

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
