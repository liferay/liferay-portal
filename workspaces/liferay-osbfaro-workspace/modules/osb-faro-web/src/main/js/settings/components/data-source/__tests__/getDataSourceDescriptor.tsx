import {DataSource} from 'shared/util/records';
import {DataSourceTypes} from 'shared/util/constants';
import {
	getDataSourceDescriptor,
	getOverviewPage,
	listStandaloneDescriptors,
} from '../getDataSourceDescriptor';
import {IntegrationType} from '../types';

describe('getDataSourceDescriptor', () => {
	it.each([
		[DataSourceTypes.Csv, '.CSV', IntegrationType.Csv],
		[DataSourceTypes.Demandbase, 'Demandbase', IntegrationType.Webhook],
		[DataSourceTypes.Hubspot, 'HubSpot', IntegrationType.Webhook],
		[DataSourceTypes.Liferay, 'Liferay Portal', IntegrationType.Native],
		[
			DataSourceTypes.MarketoCampaign,
			'Marketo Campaign',
			IntegrationType.AppConnector,
		],
		[
			DataSourceTypes.MarketoEventStream,
			'Marketo Event Stream',
			IntegrationType.Webhook,
		],
		[
			DataSourceTypes.Salesforce,
			'Salesforce',
			IntegrationType.AppConnector,
		],
		[
			DataSourceTypes.ImportedAccounts,
			'Imported Accounts',
			IntegrationType.Webhook,
		],
	])('describes %s', (providerType, label, integrationType) => {
		const descriptor = getDataSourceDescriptor(providerType);

		expect(descriptor?.label).toBe(label);
		expect(descriptor?.integrationType).toBe(integrationType);
		expect(descriptor?.type).toBe(providerType);
		expect(descriptor?.OverviewPage).toBeDefined();
	});

	it.each([[undefined], [''], ['NEW_TYPE']])(
		'returns undefined for %p',
		(providerType) => {
			expect(getDataSourceDescriptor(providerType)).toBeUndefined();
		}
	);

	it('resolves a provider type regardless of its case', () => {
		expect(getDataSourceDescriptor('salesforce')?.type).toBe(
			DataSourceTypes.Salesforce
		);
		expect(getDataSourceDescriptor('hubspot')?.type).toBe(
			DataSourceTypes.Hubspot
		);
	});

	it('returns the same descriptor for a connector on every lookup', () => {
		expect(getDataSourceDescriptor(DataSourceTypes.Hubspot)).toBe(
			getDataSourceDescriptor(DataSourceTypes.Hubspot)
		);
	});

	it.each([
		[DataSourceTypes.Liferay],
		[DataSourceTypes.Salesforce],
		[DataSourceTypes.Demandbase],
		[DataSourceTypes.Hubspot],
		[DataSourceTypes.MarketoEventStream],
	])('gives %s an onboarding page', (providerType) => {
		expect(
			getDataSourceDescriptor(providerType)?.OnboardingPage
		).toBeDefined();
	});

	it('gives Marketo Campaign no onboarding page, so new connections use the connector flow', () => {
		expect(
			getDataSourceDescriptor(DataSourceTypes.MarketoCampaign)
				?.OnboardingPage
		).toBeUndefined();
	});

	it('gives only CSV an edit page and no onboarding page', () => {
		const csv = getDataSourceDescriptor(DataSourceTypes.Csv);

		expect(csv?.EditPage).toBeDefined();
		expect(csv?.OnboardingPage).toBeUndefined();

		expect(
			getDataSourceDescriptor(DataSourceTypes.Salesforce)?.EditPage
		).toBeUndefined();
	});

	it('gives only Liferay a menu label that differs from its label', () => {
		const liferay = getDataSourceDescriptor(DataSourceTypes.Liferay);

		expect(liferay?.label).toBe('Liferay Portal');
		expect(liferay?.menuLabel).toBe('Liferay DXP');

		expect(
			listStandaloneDescriptors()
				.filter(({type}) => type !== DataSourceTypes.Liferay)
				.every(({menuLabel}) => menuLabel === undefined)
		).toBe(true);
	});

	it('requires LDP for Marketo Campaign, Salesforce and the connectors only', () => {
		expect(
			getDataSourceDescriptor(DataSourceTypes.Liferay)?.requiresLDP
		).toBeFalsy();
		expect(
			getDataSourceDescriptor(DataSourceTypes.MarketoCampaign)
				?.requiresLDP
		).toBe(true);
		expect(
			getDataSourceDescriptor(DataSourceTypes.Salesforce)?.requiresLDP
		).toBe(true);
		expect(
			getDataSourceDescriptor(DataSourceTypes.Hubspot)?.requiresLDP
		).toBe(true);
	});
});

describe('getOverviewPage', () => {
	const createDataSource = (props: Record<string, unknown>) =>
		new DataSource(props as ConstructorParameters<typeof DataSource>[0]);

	it('keeps the Marketo Campaign overview for a data source with legacy settings', () => {
		expect(
			getOverviewPage(
				createDataSource({
					provider: {contactsConfiguration: {enableAllLeads: false}},
					providerType: DataSourceTypes.MarketoCampaign,
				})
			)
		).toBe(
			getDataSourceDescriptor(DataSourceTypes.MarketoCampaign)
				?.OverviewPage
		);
	});

	it.each([[{}], [null]])(
		'uses the connector page for a Marketo Campaign data source with the provider %p',
		(provider) => {
			expect(
				getOverviewPage(
					createDataSource({
						provider,
						providerType: DataSourceTypes.MarketoCampaign,
					})
				)
			).toBeUndefined();
		}
	);

	it('keeps the overview of data sources without legacy settings', () => {
		expect(
			getOverviewPage(
				createDataSource({providerType: DataSourceTypes.Salesforce})
			)
		).toBe(
			getDataSourceDescriptor(DataSourceTypes.Salesforce)?.OverviewPage
		);
	});

	it('returns undefined for a connector without a descriptor', () => {
		expect(
			getOverviewPage(createDataSource({providerType: 'ORACLE'}))
		).toBeUndefined();
	});
});

describe('listStandaloneDescriptors', () => {
	it('lists the standalone providers in the order of the Add Data Source menu', () => {
		expect(listStandaloneDescriptors().map(({type}) => type)).toEqual([
			DataSourceTypes.Liferay,
			DataSourceTypes.MarketoCampaign,
			DataSourceTypes.Salesforce,
			DataSourceTypes.Csv,
		]);
	});
});
