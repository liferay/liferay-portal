import sendRequest from 'shared/util/request';
import {ConnectorInputOption} from '../utils/types';
import {InputValues} from '../utils/connectorForm';

export const fetchConnectorInputOptions = ({
	dataSourceId,
	groupId,
	inputKey,
	inputs,
	providerType,
}: {
	dataSourceId?: string;
	groupId: string;
	inputKey: string;
	inputs: InputValues;
	providerType: string;
}): Promise<ConnectorInputOption[]> =>
	sendRequest({
		data: {dataSourceId, inputs},
		method: 'POST',
		path: `contacts/${groupId}/connector/${providerType}/inputs/${inputKey}/options`,
	});
