import {ConfiguredEntities} from './types';
import {DataSource} from 'shared/util/records';
import {Entity} from 'settings/components/3rd-party-connector/types';

const isEnabled = (dataSource: DataSource, path: string[]): boolean =>
	Boolean(dataSource.provider?.getIn(path, false));

export const getLiferayConfiguredEntities = (
	dataSource: DataSource
): ConfiguredEntities => ({
	[Entity.Individuals]: Boolean(dataSource.contactsSelected),
	[Entity.Sites]: Boolean(dataSource.sitesSelected),
});

export const getMarketoCampaignConfiguredEntities = (
	dataSource: DataSource
): ConfiguredEntities => ({
	[Entity.Individuals]: isEnabled(dataSource, [
		'contactsConfiguration',
		'enableAllLeads',
	]),
});

export const hasMarketoCampaignLegacyConfiguration = (
	dataSource: DataSource
): boolean => Boolean(dataSource.provider?.get('contactsConfiguration'));

export const getSalesforceConfiguredEntities = (
	dataSource: DataSource
): ConfiguredEntities => ({
	[Entity.Accounts]: isEnabled(dataSource, [
		'accountsConfiguration',
		'enableAllAccounts',
	]),
	[Entity.Campaigns]: true,
	[Entity.Individuals]:
		isEnabled(dataSource, ['contactsConfiguration', 'enableAllContacts']) ||
		isEnabled(dataSource, ['contactsConfiguration', 'enableAllLeads']),
});
