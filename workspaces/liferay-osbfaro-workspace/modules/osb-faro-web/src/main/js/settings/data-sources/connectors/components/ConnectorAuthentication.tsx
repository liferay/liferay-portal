import ConnectorAuthenticationForm from './ConnectorAuthenticationForm';
import ErrorAlert from './ErrorAlert';
import Loading from 'shared/components/Loading';
import React from 'react';
import {Card} from 'shared/components/revamping/Card';
import {DataSource} from 'shared/util/records';
import {GetConnectorResponse} from '../queries/fetchConnector';
import {useDataSourceInputs} from '../hooks/useDataSourceInputs';

interface IConnectorAuthenticationProps {
	connector: GetConnectorResponse;
	dataSource: DataSource;
	groupId: string;
	onRefresh: () => void;
}

export const ConnectorAuthentication: React.FC<
	IConnectorAuthenticationProps
> = ({connector, dataSource, groupId, onRefresh}) => {
	const {id: dataSourceId = ''} = dataSource;

	const {
		dataSourceInputs,
		isLoadingDataSourceInputs,
		refetchDataSourceInputs,
	} = useDataSourceInputs({
		groupId,
		id: dataSourceId,
	});

	if (isLoadingDataSourceInputs) {
		return <Loading />;
	}

	if (!dataSourceInputs) {
		return (
			<Card title={Liferay.Language.get('authentication')}>
				<ErrorAlert
					message={Liferay.Language.get(
						'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
					)}
				/>
			</Card>
		);
	}

	return (
		<ConnectorAuthenticationForm
			connector={connector}
			dataSource={dataSource}
			dataSourceInputs={dataSourceInputs}
			groupId={groupId}
			onRefresh={onRefresh}
			onRefreshInputs={refetchDataSourceInputs}
		/>
	);
};

export default ConnectorAuthentication;
