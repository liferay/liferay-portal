import {AuthSchemeType, ConnectorInput} from '../utils/types';
import {GetConnectorDetailResponse} from '../queries';

const makeConnectorInput = (
	input: Pick<ConnectorInput, 'key' | 'label'> & Partial<ConnectorInput>
): ConnectorInput => ({
	hasValue: false,
	required: true,
	secret: false,
	...input,
});

export const ORACLE: GetConnectorDetailResponse = {
	authSchemes: [
		{
			inputs: [
				makeConnectorInput({key: 'HostURL', label: 'Host URL'}),
				makeConnectorInput({
					key: 'Password',
					label: 'Password',
					secret: true,
				}),
			],
			key: 'BASIC',
			label: 'Basic',
			type: AuthSchemeType.Credentials,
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
			inputs: [
				makeConnectorInput({key: 'TenantURL', label: 'Tenant URL'}),
			],
			key: 'SERVICE_PRINCIPAL',
			label: 'Service principal',
			type: AuthSchemeType.OAuthClientCredentials,
		},
		{
			inputs: [
				makeConnectorInput({
					key: 'OrganizationURL',
					label: 'Organization URL',
				}),
			],
			key: 'OAUTH',
			label: 'OAuth',
			type: AuthSchemeType.OAuthAuthorizationCode,
		},
	],
	entities: [],
	fieldSelectionEnabled: true,
	name: 'Dynamics 365',
	providerType: 'DYNAMICS_365',
};
