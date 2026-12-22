import {ComponentType} from 'react';
import {IntegrationType} from 'settings/components/data-source/types';

export enum Entity {
	Accounts = 'accounts',
	Campaigns = 'campaigns',
	Events = 'events',
	Individuals = 'individuals',
	Sites = 'sites',
	Users = 'users',
}

export interface ConnectorEntityCellProps {
	data: {
		channelId: string;
		count: number;
	};
}

export interface ConnectorEntityFetchParams {
	groupId: string;
	id: string;
}

export interface ConnectorEntityCount {
	label: string;
	value: number;
}

export interface ConnectorEntityDescriptor {
	description?: string;
	entity: Entity;
	fetchCount?: (params: ConnectorEntityFetchParams) => Promise<number>;

	fetchCounts?: (
		params: ConnectorEntityFetchParams
	) => Promise<ConnectorEntityCount[]>;

	label?: string;
}

export interface ConnectorColumnDescriptor {
	accessor: string;
	cellRenderer?: ComponentType<ConnectorEntityCellProps>;
	label: string;
}

export interface Languages {
	connectDescription: string;
	connectTitle: string;
	endpointHelper: string;
	endpointLabel: string;
	tokenLabel: string;
}

export interface ConnectorConfig {
	activeFromCreation?: boolean;

	columns?: ConnectorColumnDescriptor[];

	createWithProperties?: boolean;

	displayName: string;

	endpointPath: string | ((dataSourceId: string) => string);

	/**
	 * Entities tracked by the connector (e.g. accounts for Demandbase,
	 * events for Hubspot). The first entry is the primary entity used
	 * to derive the data-presence signal in the connection-status alert.
	 */
	entities: ConnectorEntityDescriptor[];

	helpUrl?: string;

	integrationType: IntegrationType;
	languages: Languages;

	requiresFeature?: boolean;

	requiresLDP?: boolean;
	showActiveEntityStatus?: boolean;
	showDataSourceDetails?: boolean;
	singleton?: boolean;
	slug: string;

	syncingAlertMessage?: string;

	type: string;
}

export enum ConnectorStatus {
	Active = 'ACTIVE',
	Disconnected = 'DISCONNECTED',
	Inactive = 'INACTIVE',
}
