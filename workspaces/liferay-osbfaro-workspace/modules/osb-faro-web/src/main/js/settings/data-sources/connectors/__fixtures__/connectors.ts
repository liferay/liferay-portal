import {
	AuthSchemeSummary,
	AuthSchemeType,
	ConnectorInput,
} from '../utils/types';
import {GetConnectorDetailResponse} from '../queries';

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

export const ORACLE: GetConnectorDetailResponse = {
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

export const DYNAMICS: GetConnectorDetailResponse = {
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
	entities: [],
	fieldSelectionEnabled: true,
	name: 'Dynamics 365',
	providerType: 'DYNAMICS_365',
};
