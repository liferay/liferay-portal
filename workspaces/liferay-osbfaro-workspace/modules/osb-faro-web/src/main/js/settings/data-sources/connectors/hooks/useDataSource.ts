import {createDataSource} from '../mutations';

export const useDataSource = ({groupId}: {groupId: string}) => {
	const createConnectorDataSource = (values: {
		authScheme: string;
		inputs: {[key: string]: string};
		name: string;
		providerType: string;
	}) => {
		return createDataSource({...values, groupId});
	};

	return {
		createConnectorDataSource,
	};
};
