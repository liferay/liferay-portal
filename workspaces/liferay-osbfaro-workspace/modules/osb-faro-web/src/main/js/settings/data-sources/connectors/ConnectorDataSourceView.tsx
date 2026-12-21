import ConnectorEditPage from './ConnectorEditPage';
import React from 'react';
import {DataSource} from 'shared/util/records';
import {usePageConfig} from 'shared/context/pageConfig';

interface IConnectorDataSourceViewProps {
	dataSource: DataSource;
}

export const ConnectorDataSourceView: React.FC<
	IConnectorDataSourceViewProps
> = ({dataSource}) => {
	const {groupId} = usePageConfig();

	if (!dataSource.id || !dataSource.providerType) {
		return null;
	}

	return <ConnectorEditPage dataSource={dataSource} groupId={groupId} />;
};

export default ConnectorDataSourceView;
