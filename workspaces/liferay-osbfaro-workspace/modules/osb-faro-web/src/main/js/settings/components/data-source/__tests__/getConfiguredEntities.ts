import {DataSource} from 'shared/util/records';
import {
	DataSourceStates,
	DataSourceStatuses,
	DataSourceTypes,
} from 'shared/util/constants';
import {getConfiguredEntities} from '../getConfiguredEntities';

const createDataSource = (props: Record<string, unknown>) =>
	new DataSource(props as ConstructorParameters<typeof DataSource>[0]);

describe('getConfiguredEntities', () => {
	describe('connectors with a single entity', () => {
		it.each([
			[DataSourceTypes.Demandbase],
			[DataSourceTypes.Hubspot],
			[DataSourceTypes.MarketoEventStream],
		])('returns 1 for an active %s data source', (providerType) => {
			expect(
				getConfiguredEntities(
					createDataSource({
						providerType,
						state: DataSourceStates.CredentialsValid,
						status: DataSourceStatuses.Active,
					})
				)
			).toBe(1);
		});

		it.each([
			[DataSourceTypes.Demandbase, DataSourceStatuses.Inactive],
			[DataSourceTypes.Hubspot, DataSourceStatuses.Inactive],
			[DataSourceTypes.MarketoEventStream, DataSourceStatuses.Inactive],
		])(
			'returns 0 for an inactive %s data source',
			(providerType, status) => {
				expect(
					getConfiguredEntities(
						createDataSource({
							providerType,
							state: DataSourceStates.CredentialsValid,
							status,
						})
					)
				).toBe(0);
			}
		);

		it('returns 0 for a disconnected data source', () => {
			expect(
				getConfiguredEntities(
					createDataSource({
						providerType: DataSourceTypes.Hubspot,
						state: DataSourceStates.Disconnected,
						status: DataSourceStatuses.Active,
					})
				)
			).toBe(0);
		});
	});

	describe('Liferay', () => {
		const liferay = (props: Record<string, unknown>) =>
			createDataSource({
				providerType: DataSourceTypes.Liferay,
				state: DataSourceStates.Ready,
				...props,
			});

		it.each([
			[true, true, 2],
			[false, true, 1],
			[true, false, 1],
			[false, false, 0],
			[null, null, 0],
		])(
			'counts %p sites and %p individuals as %i',
			(sitesSelected, contactsSelected, expected) => {
				expect(
					getConfiguredEntities(
						liferay({contactsSelected, sitesSelected})
					)
				).toBe(expected);
			}
		);

		it('does not count properties', () => {
			expect(
				getConfiguredEntities(
					liferay({
						contactsSelected: true,
						provider: {
							channelsConfiguration: {
								channels: [{channelId: '1'}, {channelId: '2'}],
							},
						},
						sitesSelected: false,
					})
				)
			).toBe(1);
		});

		it('returns 0 when disconnected', () => {
			expect(
				getConfiguredEntities(
					liferay({
						contactsSelected: true,
						sitesSelected: true,
						state: DataSourceStates.Disconnected,
					})
				)
			).toBe(0);
		});
	});

	describe('Salesforce', () => {
		const salesforce = (
			provider: Record<string, unknown>,
			state = DataSourceStates.Ready
		) =>
			createDataSource({
				provider,
				providerType: DataSourceTypes.Salesforce,
				state,
			});

		it('counts accounts, individuals and the always on campaigns', () => {
			expect(
				getConfiguredEntities(
					salesforce({
						accountsConfiguration: {enableAllAccounts: true},
						contactsConfiguration: {
							enableAllContacts: true,
							enableAllLeads: true,
						},
					})
				)
			).toBe(3);
		});

		it('counts campaigns even when nothing else is enabled', () => {
			expect(
				getConfiguredEntities(
					salesforce({
						accountsConfiguration: {enableAllAccounts: false},
						campaignsConfiguration: {enableAllCampaigns: false},
						contactsConfiguration: {
							enableAllContacts: false,
							enableAllLeads: false,
						},
					})
				)
			).toBe(1);
		});

		it('counts individuals when only leads are enabled', () => {
			expect(
				getConfiguredEntities(
					salesforce({
						accountsConfiguration: {enableAllAccounts: false},
						contactsConfiguration: {
							enableAllContacts: false,
							enableAllLeads: true,
						},
					})
				)
			).toBe(2);
		});

		it('does not count opportunities', () => {
			expect(
				getConfiguredEntities(
					salesforce({
						accountsConfiguration: {enableAllAccounts: false},
						contactsConfiguration: {
							enableAllContacts: false,
							enableAllLeads: false,
						},
						opportunitiesConfiguration: {
							enableAllOpportunities: true,
						},
					})
				)
			).toBe(1);
		});

		it('returns 0 when the credentials are invalid', () => {
			expect(
				getConfiguredEntities(
					salesforce(
						{accountsConfiguration: {enableAllAccounts: true}},
						DataSourceStates.CredentialsInvalid
					)
				)
			).toBe(0);
		});
	});

	describe('Marketo Campaign', () => {
		const marketoCampaign = (
			provider: Record<string, unknown>,
			state = DataSourceStates.Ready
		) =>
			createDataSource({
				provider,
				providerType: DataSourceTypes.MarketoCampaign,
				state,
			});

		it('returns 1 when leads are enabled', () => {
			expect(
				getConfiguredEntities(
					marketoCampaign({
						contactsConfiguration: {enableAllLeads: true},
					})
				)
			).toBe(1);
		});

		it('returns 0 when leads are not enabled', () => {
			expect(
				getConfiguredEntities(
					marketoCampaign({
						contactsConfiguration: {enableAllLeads: false},
					})
				)
			).toBe(0);
		});

		it('returns 0 when disconnected', () => {
			expect(
				getConfiguredEntities(
					marketoCampaign(
						{contactsConfiguration: {enableAllLeads: true}},
						DataSourceStates.Disconnected
					)
				)
			).toBe(0);
		});
	});

	describe('data sources without a count', () => {
		it('returns null for CSV', () => {
			expect(
				getConfiguredEntities(
					createDataSource({
						providerType: DataSourceTypes.Csv,
						state: DataSourceStates.Ready,
					})
				)
			).toBeNull();
		});

		it.each([[undefined], [''], ['NEW_TYPE']])(
			'returns null for the providerType %p',
			(providerType) => {
				expect(
					getConfiguredEntities(
						createDataSource({
							providerType,
							state: DataSourceStates.Ready,
						})
					)
				).toBeNull();
			}
		);
	});
});
