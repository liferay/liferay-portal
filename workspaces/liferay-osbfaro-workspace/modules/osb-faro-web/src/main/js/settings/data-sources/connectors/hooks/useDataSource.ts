import {createDataSource} from '../mutations/createDataSource';

export const useDataSource = ({groupId}: {groupId: string}) => {
	const createConnectorDataSource = (values: {
		authScheme: string;
		inputs: {[key: string]: string};
		name: string;
		providerType: string;
	}) => createDataSource({...values, groupId});

	return {
		createConnectorDataSource,
	};
};
