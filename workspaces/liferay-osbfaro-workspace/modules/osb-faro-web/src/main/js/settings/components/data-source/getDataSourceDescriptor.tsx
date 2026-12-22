import React, {ComponentProps, lazy} from 'react';
import {ConnectorConfig} from 'settings/components/3rd-party-connector/types';
import {DataSource} from 'shared/util/records';
import {DataSourceDescriptor, DataSourcePage, IntegrationType} from './types';
import {DataSourceTypes} from 'shared/util/constants';
import {
	getLiferayConfiguredEntities,
	getMarketoCampaignConfiguredEntities,
	getSalesforceConfiguredEntities,
	hasMarketoCampaignLegacyConfiguration,
} from './configuredEntities';
import {getConnectorConfig} from 'settings/components/3rd-party-connector/registry';

const ConfigureCSV = lazy(
	() => import('settings/pages/data-source/ConfigureCSV')
);
const ConnectConnector = lazy(
	() => import('settings/pages/data-source/ConnectConnector')
);
const ConnectLiferayDXP = lazy(
	() => import('settings/pages/data-source/ConnectLiferayDXP')
);
const ConnectorOverview = lazy(
	() => import('settings/components/3rd-party-connector/ConnectorOverview')
);
const ConnectSalesforce = lazy(
	() => import('settings/pages/data-source/ConnectSalesforce')
);
const CSV = lazy(() => import('settings/pages/data-source/CSV'));
const LiferayOverview = lazy(
	() => import('settings/components/liferay/LiferayOverview')
);
const MarketoCampaignOverview = lazy(
	() => import('settings/components/marketo/MarketoCampaignOverview')
);
const SalesforceOverview = lazy(
	() => import('settings/components/salesforce/SalesforceOverview')
);

const STANDALONE_DESCRIPTORS: DataSourceDescriptor[] = [
	{
		getConfiguredEntities: getLiferayConfiguredEntities,
		integrationType: IntegrationType.Native,
		label: Liferay.Language.get('liferay-portal'),
		menuLabel: Liferay.Language.get('liferay-dxp'),
		OnboardingPage: ConnectLiferayDXP,
		OverviewPage: LiferayOverview,
		type: DataSourceTypes.Liferay,
	},
	{
		getConfiguredEntities: getMarketoCampaignConfiguredEntities,
		hasLegacyConfiguration: hasMarketoCampaignLegacyConfiguration,
		integrationType: IntegrationType.AppConnector,
		label: Liferay.Language.get('marketo-campaign'),
		OverviewPage: MarketoCampaignOverview,
		requiresLDP: true,
		type: DataSourceTypes.MarketoCampaign,
	},
	{
		getConfiguredEntities: getSalesforceConfiguredEntities,
		integrationType: IntegrationType.AppConnector,
		label: Liferay.Language.get('salesforce'),
		OnboardingPage: ConnectSalesforce,
		OverviewPage: SalesforceOverview,
		requiresLDP: true,
		type: DataSourceTypes.Salesforce,
	},
	{
		EditPage: ConfigureCSV,
		integrationType: IntegrationType.Csv,
		label: Liferay.Language.get('.csv'),
		OverviewPage: CSV,
		type: DataSourceTypes.Csv,
	},
];

const connectorDescriptors = new WeakMap<
	ConnectorConfig,
	DataSourceDescriptor
>();

function getConnectorDescriptor(config: ConnectorConfig): DataSourceDescriptor {
	let descriptor = connectorDescriptors.get(config);

	if (!descriptor) {
		descriptor = {
			getConfiguredEntities: () =>
				Object.fromEntries(
					config.entities.map(({entity}) => [entity, true])
				),
			integrationType: config.integrationType,
			label: config.displayName,
			OnboardingPage: ConnectConnector,
			OverviewPage: (
				props: Omit<ComponentProps<typeof ConnectorOverview>, 'config'>
			) => <ConnectorOverview {...props} config={config} />,
			requiresLDP: config.requiresLDP,
			type: config.type as DataSourceTypes,
		};

		connectorDescriptors.set(config, descriptor);
	}

	return descriptor;
}

export function getDataSourceDescriptor(
	providerType?: string
): DataSourceDescriptor | undefined {
	if (!providerType) {
		return undefined;
	}

	const type = providerType.toUpperCase();

	const connectorConfig = getConnectorConfig(type);

	if (connectorConfig) {
		return getConnectorDescriptor(connectorConfig);
	}

	return STANDALONE_DESCRIPTORS.find(
		(descriptor) => descriptor.type === type
	);
}

export function getOverviewPage(
	dataSource: DataSource
): DataSourcePage | undefined {
	const descriptor = getDataSourceDescriptor(dataSource.providerType);

	if (descriptor?.hasLegacyConfiguration?.(dataSource) === false) {
		return undefined;
	}

	return descriptor?.OverviewPage;
}

export function listStandaloneDescriptors(): DataSourceDescriptor[] {
	return STANDALONE_DESCRIPTORS;
}
