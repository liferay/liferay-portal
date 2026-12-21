import {createDataSource} from '../mutations/createDataSource';
import {reconnectDataSource} from '../mutations/reconnectDataSource';
import {testDataSourceConnection} from '../mutations/testDataSourceConnection';
import {updateDataSource} from '../mutations/updateDataSource';
import {ChannelsConfiguration} from '../utils/types';

export const useDataSource = ({groupId}: {groupId: string}) => {
	const createConnectorDataSource = (values: {
		authScheme: string;
		channelsConfiguration: ChannelsConfiguration;
		inputs: {[key: string]: string};
		name: string;
		providerType: string;
	}) => createDataSource({...values, groupId});

	const reconnectConnectorDataSource = (values: {
		authScheme?: string;
		id: string;
		inputs: {[key: string]: string};
	}) => reconnectDataSource({...values, groupId});

	const testConnectorDataSourceConnection = (id: string) =>
		testDataSourceConnection({groupId, id});

	const updateConnectorDataSource = (values: {id: string; name: string}) =>
		updateDataSource({...values, groupId});

	return {
		createConnectorDataSource,
		reconnectConnectorDataSource,
		testConnectorDataSourceConnection,
		updateConnectorDataSource,
	};
};
