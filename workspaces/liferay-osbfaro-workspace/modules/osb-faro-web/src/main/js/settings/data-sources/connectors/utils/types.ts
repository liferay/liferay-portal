export enum ConnectionErrorCategory {
	ApiLimitReached = 'API_LIMIT_REACHED',
	MissingPermissions = 'MISSING_PERMISSIONS',
	SignInExpiredOrRevoked = 'SIGN_IN_EXPIRED_OR_REVOKED',
	ToolUnreachable = 'TOOL_UNREACHABLE',
	Unknown = 'UNKNOWN',
}

export interface ConnectionTestResult {
	connectionErrorCategory?: ConnectionErrorCategory;
	success: boolean;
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

export interface ChannelsConfiguration {
	enableAllChannels: boolean;
}

export enum ConnectorInputType {
	MultiSelect = 'MULTI_SELECT',
	Text = 'TEXT',
}

export interface ConnectorInput {
	hasValue: boolean;
	helpText?: string;
	key: string;
	label: string;
	optionsDependOn?: string[];
	required: boolean;
	secret: boolean;
	type?: ConnectorInputType;
	value?: string;
}

export interface ConnectorInputOption {
	label: string;
	value: string;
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
	filterValues?: string[] | null;
	label: string;
	parentEntityType?: string;
	requiredEntityTypes: string[];
}

export interface SyncedDataField {
	name: string;
	required: boolean;
	selectable: boolean;
	selected: boolean;
	type: string;
}

export interface SyncedDataEntity {
	entityType: string;
	fields: SyncedDataField[];
	filterable?: boolean;
	label: string;
	requiredEntityTypes: string[];
}

export interface SyncedDataFilterValue {
	description?: string;
	label: string;
	value: string;
}

export type SyncedDataFilterValues = Record<string, string[]>;

export type SyncedDataSelection = Record<string, string[]>;

export interface ITreeItem {
	children?: ITreeItem[];
	disabled: boolean;
	hint?: string;
	id: string;
	isPartiallySelected?: boolean;
	label: string;
}
