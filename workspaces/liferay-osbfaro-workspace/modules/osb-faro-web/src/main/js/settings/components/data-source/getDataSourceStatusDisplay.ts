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
	if (getConnectorConfig(dataSource.providerType)) {
		const {display, label} = getConnectorStatusDisplay(dataSource);

		return {
			active: getConnectorStatus(dataSource) === ConnectorStatus.Active,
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
