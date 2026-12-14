export enum AuthSchemeType {
	Credentials = 'CREDENTIALS',
	OAuthAuthorizationCode = 'OAUTH_AUTHORIZATION_CODE',
	OAuthClientCredentials = 'OAUTH_CLIENT_CREDENTIALS',
}

export interface AuthSchemeSummary {
	key: string;
	label: string;
	type: AuthSchemeType;
}

export interface GetConnectorResponse {
	authSchemes: AuthSchemeSummary[];
	fieldSelectionEnabled: boolean;
	name: string;
	providerType: string;
}

export interface ConnectorInput {
	hasValue: boolean;
	helpText?: string;
	key: string;
	label: string;
	required: boolean;
	secret: boolean;
	value?: string;
}

export interface ConnectorAuthScheme {
	inputs: ConnectorInput[];
	key: string;
	label: string;
	type: AuthSchemeType;
}

export interface GetConnectorDetailResponse {
	authSchemes: ConnectorAuthScheme[];
	entities: unknown[];
	fieldSelectionEnabled: boolean;
	name: string;
	providerType: string;
}

export interface GetDataSourceInputsResponse {
	authScheme: string;
	inputs: ConnectorInput[];
	name: string;
}
