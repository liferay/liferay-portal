import ConnectConnector from './ConnectConnector';
import ConnectLiferayDXP from './ConnectLiferayDXP';
import ConnectMarketoCampaign from './ConnectMarketoCampaign';
import ConnectorCreatePage from 'settings/data-sources/connectors/ConnectorCreatePage';
import ConnectSalesforce from './ConnectSalesforce';
import Loading from 'shared/components/Loading';
import React from 'react';
import RouteNotFound from 'shared/components/RouteNotFound';
import {DataSourceTypes} from 'shared/util/constants';
import {getConnectorConfig} from 'settings/components/3rd-party-connector/registry';
import {useConnectors} from 'settings/data-sources/connectors/hooks';
import {usePageConfig} from 'shared/context/pageConfig';

const PAGE_MAP = {
	[DataSourceTypes.Liferay]: ConnectLiferayDXP,
	[DataSourceTypes.MarketoCampaign]: ConnectMarketoCampaign,
	[DataSourceTypes.Salesforce]: ConnectSalesforce,
};

const DataSourceOnboarding = () => {
	const {
		groupId,
		params: {id = ''},
	} = usePageConfig();

	const {connectors, isLoadingConnectors} = useConnectors({groupId});

	const normalizedId = id.toUpperCase();

	if (getConnectorConfig(normalizedId)) {
		return <ConnectConnector />;
	}

	const Component = (PAGE_MAP as {[key: string]: React.ComponentType})[
		normalizedId
	];

	if (Component) {
		return <Component />;
	}

	if (isLoadingConnectors) {
		return <Loading />;
	}

	const connector = connectors?.find(
		({providerType}) => providerType === normalizedId
	);

	if (connector) {
		return (
			<ConnectorCreatePage
				groupId={groupId}
				providerType={connector.providerType}
			/>
		);
	}

	return <RouteNotFound />;
};

export default DataSourceOnboarding;
