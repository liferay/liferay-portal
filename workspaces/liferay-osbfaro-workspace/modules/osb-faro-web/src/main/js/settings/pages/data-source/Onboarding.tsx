import ConnectConnector from './ConnectConnector';
import ConnectLiferayDXP from './ConnectLiferayDXP';
import ConnectMarketoCampaign from './ConnectMarketoCampaign';
import ConnectorOnboarding from 'settings/data-sources/connectors/ConnectorOnboarding';
import ConnectSalesforce from './ConnectSalesforce';
import React from 'react';
import {DataSourceTypes} from 'shared/util/constants';
import {getConnectorConfig} from 'settings/components/3rd-party-connector/registry';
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

	const normalizedId = id.toUpperCase();

	if (getConnectorConfig(normalizedId)) {
		return <ConnectConnector />;
	}

	const OnboardingPage = (PAGE_MAP as {[key: string]: React.ComponentType})[
		normalizedId
	];

	if (OnboardingPage) {
		return <OnboardingPage />;
	}

	return (
		<ConnectorOnboarding groupId={groupId} providerType={normalizedId} />
	);
};

export default DataSourceOnboarding;
