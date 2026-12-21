import {fetchConnectorInputOptions} from '../queries/fetchConnectorInputOptions';
import {InputValues} from '../utils/connectorForm';
import {useRequest} from 'shared/hooks/useRequest';

export const useConnectorInputOptions = ({
	dataSourceId,
	groupId,
	inputKey,
	inputs,
	providerType,
	skipRequest,
}: {
	dataSourceId?: string;
	groupId: string;
	inputKey: string;
	inputs: InputValues;
	providerType: string;
	skipRequest: boolean;
}) => {
	const {data, error, loading} = useRequest({
		dataSourceFn: fetchConnectorInputOptions,
		debounceDelay: 500,
		initialState: {data: null, error: false, loading: false},
		resetStateIfSkipingRequest: true,
		skipRequest,
		variables: {dataSourceId, groupId, inputKey, inputs, providerType},
	});

	return {
		hasOptionsError: error,
		isLoadingOptions: loading,
		options: data,
	};
};
