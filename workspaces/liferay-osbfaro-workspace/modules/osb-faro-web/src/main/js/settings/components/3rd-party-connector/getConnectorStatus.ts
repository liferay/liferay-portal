import {ConnectorStatus} from './types';
import {DataSource} from 'shared/util/records';
import {DataSourceStates, DataSourceStatuses} from 'shared/util/constants';

export interface IConnectorStatusOptions {
	activeFromCreation?: boolean;
}

export function getConnectorStatus(
	dataSource?: DataSource,
	{activeFromCreation = false}: IConnectorStatusOptions = {}
): ConnectorStatus {
	if (dataSource?.state === DataSourceStates.Disconnected) {
		return ConnectorStatus.Disconnected;
	}

	if (
		activeFromCreation ||
		dataSource?.status === DataSourceStatuses.Active
	) {
		return ConnectorStatus.Active;
	}

	return ConnectorStatus.Inactive;
}
