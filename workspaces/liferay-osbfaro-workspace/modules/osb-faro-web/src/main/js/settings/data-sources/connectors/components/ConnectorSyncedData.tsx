import ClayList from '@clayui/list';
import ErrorAlert from './ErrorAlert';
import Loading from 'shared/components/Loading';
import React from 'react';
import SyncedDataEntityItem from './SyncedDataEntityItem';
import {Card} from 'shared/components/revamping/Card';
import {DataSource} from 'shared/util/records';
import {DataSourceStatuses} from 'shared/util/constants';
import {useConnector} from '../hooks/useConnector';
import {useDataSourceEntities} from '../hooks/useDataSourceEntities';

interface IConnectorSyncedDataProps {
	dataSource: DataSource;
	groupId: string;
}

export const ConnectorSyncedData: React.FC<IConnectorSyncedDataProps> = ({
	dataSource,
	groupId,
}) => {
	const {id = '', providerType = '', status} = dataSource;

	const {connector, isLoadingConnector} = useConnector({
		groupId,
		providerType,
	});
	const {dataSourceEntities, isLoadingDataSourceEntities} =
		useDataSourceEntities({groupId, id});

	if (isLoadingConnector || isLoadingDataSourceEntities) {
		return <Loading />;
	}

	if (!connector || !dataSourceEntities) {
		return (
			<Card title={Liferay.Language.get('synced-data')}>
				<ErrorAlert
					message={Liferay.Language.get(
						'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
					)}
				/>
			</Card>
		);
	}

	const isActive = status === DataSourceStatuses.Active;

	const enabledEntityTypes = dataSourceEntities
		.filter(({enabled}) => enabled)
		.map(({entityType}) => entityType);

	return (
		<Card title={Liferay.Language.get('synced-data')}>
			<Card.SubHeader title={Liferay.Language.get('available-data')} />

			<ClayList className="mb-0">
				{connector.entities.map(({entityType, label}) => (
					<SyncedDataEntityItem
						entityType={entityType}
						isSyncing={
							isActive && enabledEntityTypes.includes(entityType)
						}
						key={entityType}
						label={label}
					/>
				))}
			</ClayList>
		</Card>
	);
};

export default ConnectorSyncedData;
