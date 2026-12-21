import {ConnectorStatus} from 'settings/components/3rd-party-connector/types';
import {DataSource} from 'shared/util/records';
import {getConnectorConfig} from 'settings/components/3rd-party-connector/registry';
import {getConnectorStatus} from 'settings/components/3rd-party-connector/getConnectorStatus';
import {getConnectorStatusDisplay} from 'settings/components/3rd-party-connector/getConnectorStatusDisplay';
import {
	getDataSourceDisplayObject,
	STATUS_DISPLAY,
} from 'shared/util/data-sources';

interface DataSourceStatusDisplay {
	active: boolean;
	display: string;
	label: string;
}

export function getDataSourceStatusDisplay(
	dataSource: DataSource
): DataSourceStatusDisplay {
	const connectorConfig = getConnectorConfig(dataSource.providerType);

	if (connectorConfig) {
		const options = {
			activeFromCreation: connectorConfig.activeFromCreation,
		};
		const {display, label} = getConnectorStatusDisplay(dataSource, options);

		return {
			active:
				getConnectorStatus(dataSource, options) ===
				ConnectorStatus.Active,
			display,
			label,
		};
	}

	const displayObject = getDataSourceDisplayObject(dataSource);

	return {
		active: displayObject === STATUS_DISPLAY.active,
		display: displayObject.display,
		label: displayObject.label,
	};
}
