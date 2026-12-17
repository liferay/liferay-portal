import ConnectorAuthenticationForm from './ConnectorAuthenticationForm';
import ErrorAlert from './ErrorAlert';
import Loading from 'shared/components/Loading';
import React, {useState} from 'react';
import {Card} from 'shared/components/revamping/Card';
import {DataSource} from 'shared/util/records';
import {useConnector} from '../hooks/useConnector';
import {useDataSourceInputs} from '../hooks/useDataSourceInputs';

interface IConnectorAuthenticationProps {
	dataSource: DataSource;
	groupId: string;
	onRefresh: () => void;
}

export const ConnectorAuthentication: React.FC<
	IConnectorAuthenticationProps
> = ({dataSource, groupId, onRefresh}) => {
	const [errorMessage, setErrorMessage] = useState<string>();
	const {id: dataSourceId = '', providerType = ''} = dataSource;

	const {connector, isLoadingConnector} = useConnector({
		groupId,
		providerType,
	});
	const {
		dataSourceInputs,
		isLoadingDataSourceInputs,
		refetchDataSourceInputs,
	} = useDataSourceInputs({
		groupId,
		id: dataSourceId,
	});

	if (isLoadingConnector || isLoadingDataSourceInputs) {
		return <Loading />;
	}

	if (!connector || !dataSourceInputs) {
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
			errorMessage={errorMessage}
			groupId={groupId}
			onErrorMessageChange={setErrorMessage}
			onRefresh={onRefresh}
			onRefreshInputs={refetchDataSourceInputs}
		/>
	);
};

export default ConnectorAuthentication;
