import {ComponentType, LazyExoticComponent} from 'react';
import {DataSource} from 'shared/util/records';
import {DataSourceTypes} from 'shared/util/constants';

export enum IntegrationType {
	AppConnector = 'APP_CONNECTOR',
	Csv = 'CSV',
	Native = 'NATIVE',
	Webhook = 'WEBHOOK',
}

export type ConfiguredEntities = Record<string, boolean>;

export type DataSourcePage =
	| ComponentType<any>
	| LazyExoticComponent<ComponentType<any>>;

export interface DataSourceDescriptor {
	EditPage?: DataSourcePage;
	getConfiguredEntities?: (dataSource: DataSource) => ConfiguredEntities;
	hasLegacyConfiguration?: (dataSource: DataSource) => boolean;
	integrationType: IntegrationType;
	label: string;
	menuLabel?: string;
	OnboardingPage?: DataSourcePage;
	OverviewPage: DataSourcePage;
	requiresLDP?: boolean;
	type: DataSourceTypes;
}
