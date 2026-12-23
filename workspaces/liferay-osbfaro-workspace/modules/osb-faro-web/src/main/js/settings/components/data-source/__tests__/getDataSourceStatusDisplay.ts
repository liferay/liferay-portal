import {DataSource} from 'shared/util/records';
import {
	CredentialTypes,
	DataSourceStates,
	DataSourceStatuses,
	DataSourceTypes,
} from 'shared/util/constants';
import {getDataSourceStatusDisplay} from '../getDataSourceStatusDisplay';

const createDataSource = (props: Record<string, unknown>) =>
	new DataSource(props as ConstructorParameters<typeof DataSource>[0]);

describe('getDataSourceStatusDisplay', () => {
	describe('connectors of the 3rd-party connector framework', () => {
		it('is active when the status is ACTIVE', () => {
			expect(
				getDataSourceStatusDisplay(
					new DataSource({
						providerType: DataSourceTypes.Hubspot,
						state: DataSourceStates.CredentialsValid,
						status: DataSourceStatuses.Active,
					})
				)
			).toMatchObject({active: true, label: 'Active'});
		});

		it('is active for Imported Accounts whatever the status', () => {
			expect(
				getDataSourceStatusDisplay(
					new DataSource({
						providerType: DataSourceTypes.ImportedAccounts,
						state: DataSourceStates.CredentialsValid,
						status: DataSourceStatuses.Inactive,
					})
				)
			).toMatchObject({active: true, label: 'Active'});
		});

		it('is not active when the status is INACTIVE', () => {
			expect(
				getDataSourceStatusDisplay(
					new DataSource({
						providerType: DataSourceTypes.Demandbase,
						state: DataSourceStates.CredentialsValid,
						status: DataSourceStatuses.Inactive,
					})
				)
			).toMatchObject({active: false, label: 'Inactive'});
		});

		it('is not active when the state is DISCONNECTED, even with status ACTIVE', () => {
			expect(
				getDataSourceStatusDisplay(
					new DataSource({
						providerType: DataSourceTypes.MarketoEventStream,
						state: DataSourceStates.Disconnected,
						status: DataSourceStatuses.Active,
					})
				)
			).toMatchObject({active: false, label: 'Disconnected'});
		});
	});

	describe('other data sources', () => {
		it('is active when the state is READY', () => {
			expect(
				getDataSourceStatusDisplay(
					new DataSource({
						providerType: DataSourceTypes.Liferay,
						state: DataSourceStates.Ready,
					})
				)
			).toMatchObject({active: true, label: 'Active'});
		});

		it.each([
			['Disconnected', DataSourceStates.Disconnected],
			['Invalid Credentials', DataSourceStates.CredentialsInvalid],
			['Deletion in Progress', DataSourceStates.InProgressDeleting],
		])('is not active and shows %s', (label, state) => {
			expect(
				getDataSourceStatusDisplay(
					new DataSource({
						providerType: DataSourceTypes.Salesforce,
						state,
					})
				)
			).toMatchObject({active: false, label});
		});

		describe('Salesforce with valid credentials', () => {
			const salesforce = (enabled: boolean) =>
				createDataSource({
					credentials: {type: CredentialTypes.OAuth2},
					provider: {
						accountsConfiguration: {enableAllAccounts: enabled},
						contactsConfiguration: {
							enableAllContacts: enabled,
							enableAllLeads: enabled,
						},
					},
					providerType: DataSourceTypes.Salesforce,
					state: DataSourceStates.CredentialsValid,
					status: DataSourceStatuses.Active,
				});

			it('is active when the status is ACTIVE and something is configured', () => {
				expect(
					getDataSourceStatusDisplay(salesforce(true))
				).toMatchObject({active: true, label: 'Active'});
			});

			it('is not active and shows Connected when nothing is configured', () => {
				expect(
					getDataSourceStatusDisplay(salesforce(false))
				).toMatchObject({active: false, label: 'Connected'});
			});
		});

		it('is not active when the data source has no state', () => {
			expect(
				getDataSourceStatusDisplay(
					new DataSource({providerType: DataSourceTypes.Liferay})
				)
			).toMatchObject({active: false, label: 'Not Configured'});
		});
	});
});
