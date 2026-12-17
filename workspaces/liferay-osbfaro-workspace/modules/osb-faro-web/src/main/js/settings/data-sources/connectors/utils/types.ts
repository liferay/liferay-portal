export enum ConnectionErrorCategory {
	ApiLimitReached = 'API_LIMIT_REACHED',
	MissingPermissions = 'MISSING_PERMISSIONS',
	SignInExpiredOrRevoked = 'SIGN_IN_EXPIRED_OR_REVOKED',
	ToolUnreachable = 'TOOL_UNREACHABLE',
	Unknown = 'UNKNOWN',
}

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

export interface ConnectorEntity {
	entityType: string;
	label: string;
}

export interface DataSourceEntity {
	enabled: boolean;
	entityType: string;
}
