import ConnectorCreatePage from './ConnectorCreatePage';
import Loading from 'shared/components/Loading';
import React from 'react';
import RouteNotFound from 'shared/components/RouteNotFound';
import {useConnectors} from './hooks/useConnectors';

interface IConnectorOnboardingProps {
	groupId: string;
	providerType: string;
}

export const ConnectorOnboarding: React.FC<IConnectorOnboardingProps> = ({
	groupId,
	providerType,
}) => {
	const {connectors, isLoadingConnectors} = useConnectors({groupId});

	if (isLoadingConnectors) {
		return <Loading />;
	}

	const isListed = connectors?.some(
		(connector) => connector.providerType === providerType
	);

	if (!isListed) {
		return <RouteNotFound />;
	}

	return (
		<ConnectorCreatePage groupId={groupId} providerType={providerType} />
	);
};

export default ConnectorOnboarding;
