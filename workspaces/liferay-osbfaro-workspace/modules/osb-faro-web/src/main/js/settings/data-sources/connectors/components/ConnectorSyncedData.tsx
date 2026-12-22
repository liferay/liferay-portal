import ClayList from '@clayui/list';
import EditSyncedData from './EditSyncedData';
import ErrorAlert from './ErrorAlert';
import Loading from 'shared/components/Loading';
import React from 'react';
import SyncedDataEntityItem from './SyncedDataEntityItem';
import {Card} from 'shared/components/revamping/Card';
import {DataSource} from 'shared/util/records';
import {DataSourceStatuses} from 'shared/util/constants';
import {GetConnectorResponse} from '../queries/fetchConnector';
import {useDataSourceEntities} from '../hooks/useDataSourceEntities';
import {usePageConfig} from 'shared/context/pageConfig';

interface IConnectorSyncedDataProps {
	connector: GetConnectorResponse;
	dataSource: DataSource;
	groupId: string;
}

export const ConnectorSyncedData: React.FC<IConnectorSyncedDataProps> = ({
	connector,
	dataSource,
	groupId,
}) => {
	const {currentUser} = usePageConfig();
	const {id = '', status} = dataSource;

	const {
		dataSourceEntities,
		isLoadingDataSourceEntities,
		refetchDataSourceEntities,
	} = useDataSourceEntities({groupId, id});

	if (isLoadingDataSourceEntities) {
		return <Loading />;
	}

	if (!dataSourceEntities) {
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
		<Card
			label={
				currentUser.isAdmin() && (
					<EditSyncedData
						dataSourceId={id}
						fieldSelectionEnabled={connector.fieldSelectionEnabled}
						groupId={groupId}
						onSave={refetchDataSourceEntities}
					/>
				)
			}
			title={Liferay.Language.get('synced-data')}
		>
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
