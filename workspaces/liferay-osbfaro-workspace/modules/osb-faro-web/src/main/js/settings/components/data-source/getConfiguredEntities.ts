import {DataSource} from 'shared/util/records';
import {DataSourceTypes} from 'shared/util/constants';
import {getConnectorConfig} from 'settings/components/3rd-party-connector/registry';
import {getDataSourceStatusDisplay} from './getDataSourceStatusDisplay';

const countTrue = (flags: boolean[]): number => flags.filter(Boolean).length;

const isEnabled = (dataSource: DataSource, path: string[]): boolean =>
	Boolean(dataSource.provider?.getIn(path, false));

function countConfiguredEntities(
	dataSource: DataSource,
	type: DataSourceTypes
): number {
	const connectorConfig = getConnectorConfig(type);

	if (connectorConfig) {
		return connectorConfig.entities.length;
	}

	if (type === DataSourceTypes.Liferay) {
		return countTrue([
			Boolean(dataSource.sitesSelected),
			Boolean(dataSource.contactsSelected),
		]);
	}

	if (type === DataSourceTypes.MarketoCampaign) {
		return Number(
			isEnabled(dataSource, ['contactsConfiguration', 'enableAllLeads'])
		);
	}

	if (type === DataSourceTypes.Salesforce) {
		const accounts = isEnabled(dataSource, [
			'accountsConfiguration',
			'enableAllAccounts',
		]);

		const individuals =
			isEnabled(dataSource, [
				'contactsConfiguration',
				'enableAllContacts',
			]) ||
			isEnabled(dataSource, ['contactsConfiguration', 'enableAllLeads']);

		const campaigns = true;

		return countTrue([accounts, individuals, campaigns]);
	}

	return 0;
}

export function getConfiguredEntities(dataSource: DataSource): number | null {
	const type = dataSource.providerType as DataSourceTypes;

	if (
		!Object.values(DataSourceTypes).includes(type) ||
		type === DataSourceTypes.Csv
	) {
		return null;
	}

	if (!getDataSourceStatusDisplay(dataSource).active) {
		return 0;
	}

	return countConfiguredEntities(dataSource, type);
}
