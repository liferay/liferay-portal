import {
	AuthSchemeSummary,
	AuthSchemeType,
	ConnectorInput,
	ConnectorInputType,
} from '../utils/types';
import {DataSource} from 'shared/util/records';
import {GetConnectorResponse} from '../queries/fetchConnector';
import {GetDataSourceEntitiesResponse} from '../queries/fetchDataSourceEntities';
import {GetDataSourceInputsResponse} from '../queries/fetchDataSourceInputs';

export const makeConnectorInput = (
	input: Pick<ConnectorInput, 'key' | 'label'> & Partial<ConnectorInput>
): ConnectorInput => ({
	hasValue: false,
	required: true,
	secret: false,
	...input,
});

export const makeAuthScheme = (
	authScheme: Pick<AuthSchemeSummary, 'key' | 'label'> &
		Partial<AuthSchemeSummary>
): AuthSchemeSummary => ({
	type: AuthSchemeType.Credentials,
	...authScheme,
});

export const ORACLE: GetConnectorResponse = {
	authSchemes: [
		{
			...makeAuthScheme({key: 'BASIC', label: 'Basic'}),
			inputs: [
				makeConnectorInput({key: 'HostURL', label: 'Host URL'}),
				makeConnectorInput({
					key: 'Password',
					label: 'Password',
					secret: true,
				}),
			],
		},
	],
	entities: [],
	fieldSelectionEnabled: false,
	name: 'Oracle Sales Cloud',
	providerType: 'ORACLE_SALES_CLOUD',
};

export const DYNAMICS: GetConnectorResponse = {
	authSchemes: [
		{
			...makeAuthScheme({
				key: 'SERVICE_PRINCIPAL',
				label: 'Service principal',
				type: AuthSchemeType.OAuthClientCredentials,
			}),
			inputs: [
				makeConnectorInput({key: 'TenantURL', label: 'Tenant URL'}),
			],
		},
		{
			...makeAuthScheme({
				key: 'OAUTH',
				label: 'OAuth',
				type: AuthSchemeType.OAuthAuthorizationCode,
			}),
			inputs: [
				makeConnectorInput({
					key: 'OrganizationURL',
					label: 'Organization URL',
				}),
			],
		},
	],
	entities: [
		{entityType: 'ACCOUNT', label: 'Accounts'},
		{entityType: 'OPPORTUNITY', label: 'Opportunities'},
	],
	fieldSelectionEnabled: true,
	name: 'Dynamics 365',
	providerType: 'DYNAMICS_365',
};

export const G2: GetConnectorResponse = {
	authSchemes: [
		{
			...makeAuthScheme({key: 'API_TOKEN', label: 'API Token'}),
			inputs: [
				makeConnectorInput({
					key: 'APIToken',
					label: 'API Token',
					secret: true,
				}),
				makeConnectorInput({
					key: 'ProductIds',
					label: 'Product IDs',
					optionsDependOn: ['APIToken'],
					type: ConnectorInputType.MultiSelect,
				}),
			],
		},
	],
	entities: [],
	fieldSelectionEnabled: false,
	name: 'G2',
	providerType: 'G2',
};

export const SALESFORCE: GetConnectorResponse = {
	authSchemes: [
		{...makeAuthScheme({key: 'BASIC', label: 'Basic'}), inputs: []},
	],
	entities: [
		{entityType: 'ACCOUNT', label: 'Accounts'},
		{entityType: 'CAMPAIGN', label: 'Campaigns'},
		{entityType: 'CAMPAIGNMEMBER', label: 'Campaign Members'},
		{entityType: 'CONTACT', label: 'Contacts'},
	],
	fieldSelectionEnabled: true,
	name: 'Salesforce',
	providerType: 'SALESFORCE',
};

export const ORACLE_DATA_SOURCE_INPUTS: GetDataSourceInputsResponse = {
	authScheme: makeAuthScheme({key: 'BASIC', label: 'Basic'}),
	inputs: [
		makeConnectorInput({
			hasValue: true,
			key: 'HostURL',
			label: 'Host URL',
			value: 'https://example-pod.fa.us2.oraclecloud.com',
		}),
		makeConnectorInput({
			hasValue: true,
			key: 'Password',
			label: 'Password',
			secret: true,
		}),
	],
};

export const DYNAMICS_DATA_SOURCE_INPUTS: GetDataSourceInputsResponse = {
	authScheme: makeAuthScheme({
		key: 'SERVICE_PRINCIPAL',
		label: 'Service principal',
		type: AuthSchemeType.OAuthClientCredentials,
	}),
	inputs: [
		makeConnectorInput({
			hasValue: true,
			key: 'TenantURL',
			label: 'Tenant URL',
			value: 'https://login.example.com',
		}),
	],
};

export const G2_DATA_SOURCE_INPUTS: GetDataSourceInputsResponse = {
	authScheme: makeAuthScheme({key: 'API_TOKEN', label: 'API Token'}),
	inputs: [
		makeConnectorInput({
			hasValue: true,
			key: 'APIToken',
			label: 'API Token',
			secret: true,
		}),
		makeConnectorInput({
			hasValue: true,
			key: 'ProductIds',
			label: 'Product IDs',
			value: 'f24491ad,a8c2e7f1',
		}),
	],
};

export const ORACLE_DATA_SOURCE = new DataSource({
	id: '42',
	name: 'Oracle EMEA',
	providerType: ORACLE.providerType,
	status: 'ACTIVE',
});

export const EXPIRED_ORACLE_DATA_SOURCE = new DataSource({
	id: '42',
	name: 'Oracle EMEA',
	providerType: ORACLE.providerType,
	state: 'CREDENTIALS_INVALID',
	status: 'ACTIVE',
});

export const DYNAMICS_DATA_SOURCE = new DataSource({
	id: '42',
	name: 'Dynamics EMEA',
	providerType: DYNAMICS.providerType,
	status: 'ACTIVE',
});

export const G2_DATA_SOURCE = new DataSource({
	id: '42',
	name: 'My G2',
	providerType: G2.providerType,
	status: 'ACTIVE',
});

export const DYNAMICS_DATA_SOURCE_ENTITIES: GetDataSourceEntitiesResponse = [
	{
		enabled: true,
		entityType: 'ACCOUNT',
		label: 'Accounts',
		requiredEntityTypes: [],
	},
	{
		enabled: false,
		entityType: 'OPPORTUNITY',
		label: 'Opportunities',
		requiredEntityTypes: [],
	},
];

export const G2_PRODUCT_IDS_OPTIONS = [
	{label: 'Analytics Cloud', value: 'f24491ad'},
	{label: 'Liferay DXP', value: 'a8c2e7f1'},
	{label: 'Liferay Commerce', value: '0c9d33b2'},
];
