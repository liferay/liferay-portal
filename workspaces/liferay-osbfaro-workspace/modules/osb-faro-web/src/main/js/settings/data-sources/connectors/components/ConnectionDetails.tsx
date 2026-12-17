import ClayAlert from '@clayui/alert';
import DataSourceConnectionIntro from './DataSourceConnectionIntro';
import React from 'react';
import {Card} from 'shared/components/revamping/Card';
import {ClayInput} from '@clayui/form';
import {DataSource} from 'shared/util/records';
import {getConnectionStatusAlert} from '../utils/getConnectionStatusAlert';

interface IConnectionDetailsProps {
	connectorName: string;
	dataSource: DataSource;
}

export const ConnectionDetails: React.FC<IConnectionDetailsProps> = ({
	connectorName,
	dataSource,
}) => {
	const connectionStatusAlert = getConnectionStatusAlert(dataSource);

	return (
		<>
			{connectionStatusAlert && (
				<>
					<Card.SubHeader
						title={Liferay.Language.get('connection-status')}
					/>

					<ClayAlert
						displayType={connectionStatusAlert.displayType}
						title={connectionStatusAlert.title}
					>
						{connectionStatusAlert.message}
					</ClayAlert>
				</>
			)}

			<DataSourceConnectionIntro
				message={Liferay.Language.get(
					'manage-how-liferay-data-platform-connects-to-this-data-source'
				)}
			/>

			<ClayInput.Group className="mb-3">
				<ClayInput.GroupItem>
					<label htmlFor="connectionSource">
						{Liferay.Language.get('source')}
					</label>

					<ClayInput
						id="connectionSource"
						readOnly
						type="text"
						value={connectorName}
					/>
				</ClayInput.GroupItem>

				<ClayInput.GroupItem>
					<label htmlFor="connectionDataSourceId">
						{Liferay.Language.get('data-source-id')}
					</label>

					<ClayInput
						id="connectionDataSourceId"
						readOnly
						type="text"
						value={dataSource.id}
					/>
				</ClayInput.GroupItem>
			</ClayInput.Group>
		</>
	);
};

export default ConnectionDetails;
