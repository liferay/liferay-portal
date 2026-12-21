import {ConnectorConfig} from './types';

export function getConnectorEndpointURL(
	config: ConnectorConfig,
	dataSourceId?: string
): string {
	const {endpointPath} = config;

	if (typeof endpointPath === 'function') {
		if (!dataSourceId) {
			return '';
		}

		return `${window.location.origin}${endpointPath(dataSourceId)}`;
	}

	return `${window.location.origin}${endpointPath}`;
}
