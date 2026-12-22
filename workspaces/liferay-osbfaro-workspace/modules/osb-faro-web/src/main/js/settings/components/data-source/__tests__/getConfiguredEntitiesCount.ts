import {DataSource} from 'shared/util/records';
import {
	DataSourceStates,
	DataSourceStatuses,
	DataSourceTypes,
} from 'shared/util/constants';
import {getConfiguredEntitiesCount} from '../getConfiguredEntitiesCount';

const createDataSource = (props: Record<string, unknown>) =>
	new DataSource(props as ConstructorParameters<typeof DataSource>[0]);

describe('getConfiguredEntitiesCount', () => {
	describe('connectors with a single entity', () => {
		it.each([
			[DataSourceTypes.Demandbase],
			[DataSourceTypes.Hubspot],
			[DataSourceTypes.MarketoEventStream],
		])('returns 1 for an active %s data source', (providerType) => {
			expect(
				getConfiguredEntitiesCount(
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
					getConfiguredEntitiesCount(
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
				getConfiguredEntitiesCount(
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

		it('counts the selected sites and individuals', () => {
			expect(
				getConfiguredEntitiesCount(
					liferay({contactsSelected: true, sitesSelected: true})
				)
			).toBe(2);
		});

		it('returns 0 when disconnected', () => {
			expect(
				getConfiguredEntitiesCount(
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
				getConfiguredEntitiesCount(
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
				getConfiguredEntitiesCount(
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

		it('returns 0 when the credentials are invalid', () => {
			expect(
				getConfiguredEntitiesCount(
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
				getConfiguredEntitiesCount(
					marketoCampaign({
						contactsConfiguration: {enableAllLeads: true},
					})
				)
			).toBe(1);
		});

		it('returns 0 when disconnected', () => {
			expect(
				getConfiguredEntitiesCount(
					marketoCampaign(
						{contactsConfiguration: {enableAllLeads: true}},
						DataSourceStates.Disconnected
					)
				)
			).toBe(0);
		});

		it('returns null for a data source without legacy settings', () => {
			expect(getConfiguredEntitiesCount(marketoCampaign({}))).toBeNull();
		});
	});

	describe('data sources without a count', () => {
		it('returns null for CSV', () => {
			expect(
				getConfiguredEntitiesCount(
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
					getConfiguredEntitiesCount(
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
