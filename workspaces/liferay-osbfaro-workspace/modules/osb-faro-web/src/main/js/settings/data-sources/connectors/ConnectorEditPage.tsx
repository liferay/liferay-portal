import * as breadcrumbs from 'shared/util/breadcrumbs';
import BasePage from 'settings/components/base-page/BasePage';
import ConnectorAuthentication from './components/ConnectorAuthentication';
import ConnectorSyncedData from './components/ConnectorSyncedData';
import ErrorAlert from './components/ErrorAlert';
import React from 'react';
import {DataSource} from 'shared/util/records';
import {DataSourceEditableTitle} from 'settings/components/data-source/DataSourceEditableTitle';
import {getConnectorStatusDisplay} from 'settings/components/3rd-party-connector/getConnectorStatusDisplay';
import {useDataSource} from './hooks/useDataSource';
import {useLatestDataSource} from './hooks/useLatestDataSource';
import {usePageConfig} from 'shared/context/pageConfig';

interface IConnectorEditPageProps {
	dataSource: DataSource;
	groupId: string;
}

export const ConnectorEditPage: React.FC<IConnectorEditPageProps> = ({
	dataSource: initialDataSource,
	groupId,
}) => {
	const pageConfig = usePageConfig();
	const {dataSource, hasDataSourceError, refetchDataSource} =
		useLatestDataSource({dataSource: initialDataSource, groupId});
	const {updateConnectorDataSource} = useDataSource({groupId});
	const {id: dataSourceId = '', name = ''} = dataSource;

	const updateName = async (name: string) => {
		await updateConnectorDataSource({id: dataSourceId, name});

		refetchDataSource();
	};

	const {display, label} = getConnectorStatusDisplay(dataSource);

	return (
		<BasePage
			breadcrumbItems={[
				breadcrumbs.getDataSources(pageConfig),
				breadcrumbs.getDataSourceName(
					{active: true, label: name},
					pageConfig
				),
			]}
			documentTitle={Liferay.Language.get('configure-data-source')}
		>
			<DataSourceEditableTitle
				dataSource={dataSource}
				description={`${Liferay.Language.get('id').toUpperCase()}: ${dataSourceId}`}
				displayType={display}
				editable={pageConfig.currentUser.isAdmin()}
				groupId={groupId}
				label={label}
				onUpdateName={updateName}
			/>

			{hasDataSourceError && (
				<ErrorAlert
					message={Liferay.Language.get(
						'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
					)}
				/>
			)}

			<ConnectorAuthentication
				dataSource={dataSource}
				groupId={groupId}
				onRefresh={refetchDataSource}
			/>

			<ConnectorSyncedData dataSource={dataSource} groupId={groupId} />
		</BasePage>
	);
};

export default ConnectorEditPage;
