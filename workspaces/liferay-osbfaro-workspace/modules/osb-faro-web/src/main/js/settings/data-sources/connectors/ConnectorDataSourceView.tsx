import ConnectorEditPage from './ConnectorEditPage';
import Loading from 'shared/components/Loading';
import React from 'react';
import {DataSource} from 'shared/util/records';
import {useConnectors} from './hooks/useConnectors';
import {usePageConfig} from 'shared/context/pageConfig';

interface IConnectorDataSourceViewProps {
	dataSource: DataSource;
}

export const ConnectorDataSourceView: React.FC<
	IConnectorDataSourceViewProps
> = ({dataSource}) => {
	const {groupId} = usePageConfig();
	const {connectors, isLoadingConnectors} = useConnectors({groupId});

	if (isLoadingConnectors) {
		return <Loading />;
	}

	const listed = connectors?.some(
		({providerType}) => providerType === dataSource.providerType
	);

	if (!listed || !dataSource.id || !dataSource.providerType) {
		return null;
	}

	return <ConnectorEditPage dataSource={dataSource} groupId={groupId} />;
};

export default ConnectorDataSourceView;
