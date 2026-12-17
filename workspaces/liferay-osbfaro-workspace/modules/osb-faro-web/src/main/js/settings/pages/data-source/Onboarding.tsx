import ConnectorOnboarding from 'settings/data-sources/connectors/ConnectorOnboarding';
import React from 'react';
import {getDataSourceDescriptor} from 'settings/components/data-source/getDataSourceDescriptor';
import {usePageConfig} from 'shared/context/pageConfig';

const DataSourceOnboarding = () => {
	const {
		groupId,
		params: {id = ''},
	} = usePageConfig();

	const OnboardingPage = getDataSourceDescriptor(id)?.OnboardingPage;

	if (OnboardingPage) {
		return <OnboardingPage />;
	}

	return (
		<ConnectorOnboarding
			groupId={groupId}
			providerType={id.toUpperCase()}
		/>
	);
};

export default DataSourceOnboarding;
