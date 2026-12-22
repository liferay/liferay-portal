import {DataSource} from 'shared/util/records';
import {Entity} from 'settings/components/3rd-party-connector/types';
import {
	getLiferayConfiguredEntities,
	getMarketoCampaignConfiguredEntities,
	getSalesforceConfiguredEntities,
	hasMarketoCampaignLegacyConfiguration,
} from '../configuredEntities';

const createDataSource = (props: Record<string, unknown>) =>
	new DataSource(props as ConstructorParameters<typeof DataSource>[0]);

describe('getLiferayConfiguredEntities', () => {
	it.each([
		[true, true],
		[false, true],
		[true, false],
		[false, false],
		[null, null],
	])(
		'reads %p sites and %p individuals',
		(sitesSelected, contactsSelected) => {
			expect(
				getLiferayConfiguredEntities(
					createDataSource({contactsSelected, sitesSelected})
				)
			).toEqual({
				[Entity.Individuals]: Boolean(contactsSelected),
				[Entity.Sites]: Boolean(sitesSelected),
			});
		}
	);
});

describe('getMarketoCampaignConfiguredEntities', () => {
	it.each([[true], [false]])('reads leads set to %p', (enableAllLeads) => {
		expect(
			getMarketoCampaignConfiguredEntities(
				createDataSource({
					provider: {contactsConfiguration: {enableAllLeads}},
				})
			)
		).toEqual({[Entity.Individuals]: enableAllLeads});
	});

	it('reads nothing as not configured', () => {
		expect(
			getMarketoCampaignConfiguredEntities(createDataSource({}))
		).toEqual({[Entity.Individuals]: false});
	});
});

describe('hasMarketoCampaignLegacyConfiguration', () => {
	it.each([[true], [false]])(
		'reads leads set to %p as legacy settings',
		(enableAllLeads) => {
			expect(
				hasMarketoCampaignLegacyConfiguration(
					createDataSource({
						provider: {contactsConfiguration: {enableAllLeads}},
					})
				)
			).toBe(true);
		}
	);

	it.each([[{}], [null]])(
		'reads the provider %p as no legacy settings',
		(provider) => {
			expect(
				hasMarketoCampaignLegacyConfiguration(
					createDataSource({provider})
				)
			).toBe(false);
		}
	);
});

describe('getSalesforceConfiguredEntities', () => {
	const salesforce = (provider: Record<string, unknown>) =>
		createDataSource({provider});

	it('always configures the read only campaigns', () => {
		expect(getSalesforceConfiguredEntities(salesforce({}))).toEqual({
			[Entity.Accounts]: false,
			[Entity.Campaigns]: true,
			[Entity.Individuals]: false,
		});
	});

	it('configures accounts from enableAllAccounts', () => {
		expect(
			getSalesforceConfiguredEntities(
				salesforce({accountsConfiguration: {enableAllAccounts: true}})
			)[Entity.Accounts]
		).toBe(true);
	});

	it.each([
		[true, true],
		[true, false],
		[false, true],
	])(
		'configures individuals for contacts %p and leads %p',
		(enableAllContacts, enableAllLeads) => {
			expect(
				getSalesforceConfiguredEntities(
					salesforce({
						contactsConfiguration: {
							enableAllContacts,
							enableAllLeads,
						},
					})
				)[Entity.Individuals]
			).toBe(true);
		}
	);

	it('does not configure individuals when contacts and leads are off', () => {
		expect(
			getSalesforceConfiguredEntities(
				salesforce({
					contactsConfiguration: {
						enableAllContacts: false,
						enableAllLeads: false,
					},
				})
			)[Entity.Individuals]
		).toBe(false);
	});

	it('does not read opportunities', () => {
		expect(
			getSalesforceConfiguredEntities(
				salesforce({
					opportunitiesConfiguration: {enableAllOpportunities: true},
				})
			)
		).toEqual({
			[Entity.Accounts]: false,
			[Entity.Campaigns]: true,
			[Entity.Individuals]: false,
		});
	});
});
