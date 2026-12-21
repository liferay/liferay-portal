import ConnectionDetails from './ConnectionDetails';
import ConnectorDataSourceForm from './ConnectorDataSourceForm';
import Form from 'shared/components/form';
import React, {useState} from 'react';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {DataSource} from 'shared/util/records';
import {DataSourceStates, DataSourceStatuses} from 'shared/util/constants';
import {
	findAuthScheme,
	getChangedInputs,
	getInitialValues,
	IConnectorFormValues,
} from '../utils/connectorForm';
import {getConnectionErrorMessage} from '../utils/getConnectionErrorMessage';
import {GetConnectorResponse} from '../queries/fetchConnector';
import {GetDataSourceInputsResponse} from '../queries/fetchDataSourceInputs';
import {useDataSource} from '../hooks/useDataSource';
import {useDisconnectDataSource} from 'settings/components/data-source/utils';
import {usePageConfig} from 'shared/context/pageConfig';

interface IConnectorAuthenticationFormProps {
	connector: GetConnectorResponse;
	dataSource: DataSource;
	dataSourceInputs: GetDataSourceInputsResponse;
	groupId: string;
	onRefresh: () => void;
	onRefreshInputs: () => void;
}

export const ConnectorAuthenticationForm: React.FC<
	IConnectorAuthenticationFormProps
> = ({
	connector,
	dataSource,
	dataSourceInputs,
	groupId,
	onRefresh,
	onRefreshInputs,
}) => {
	const {currentUser} = usePageConfig();
	const [errorMessage, setErrorMessage] = useState<string>();
	const {id: dataSourceId = '', name = ''} = dataSource;

	const {reconnectConnectorDataSource, testConnectorDataSourceConnection} =
		useDataSource({groupId});

	const {disconnectModal, handleDisconnect} = useDisconnectDataSource({
		groupId,
		id: dataSourceId,
		onSubmit: onRefresh,
	});

	const isActive = dataSource.status === DataSourceStatuses.Active;
	const isConnected =
		isActive && dataSource.state !== DataSourceStates.CredentialsInvalid;

	const initialValues = getInitialValues({
		authSchemes: connector.authSchemes,
		dataSourceInputs,
		name,
	});

	const getConnectionTestErrorMessage = async () => {
		try {
			const {connectionErrorCategory, success} =
				await testConnectorDataSourceConnection(dataSourceId);

			return success
				? undefined
				: getConnectionErrorMessage(connectionErrorCategory);
		}
		catch {
			return getConnectionErrorMessage();
		}
	};

	const handleSubmit = async (values: IConnectorFormValues) => {
		const authScheme = findAuthScheme({
			authSchemeKey: values.authScheme,
			authSchemes: connector.authSchemes,
		});

		setErrorMessage(undefined);

		try {
			await reconnectConnectorDataSource({
				id: dataSourceId,
				inputs: getChangedInputs({
					initialInputValues: initialValues.inputs[authScheme.key],
					inputs: authScheme.inputs,
					inputValues: values.inputs[authScheme.key],
				}),
				...(values.authScheme !== initialValues.authScheme && {
					authScheme: values.authScheme,
				}),
			});
		}
		catch {
			setErrorMessage(
				Liferay.Language.get(
					'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
				)
			);

			return;
		}

		const connectionErrorMessage = await getConnectionTestErrorMessage();

		onRefresh();
		onRefreshInputs();

		if (connectionErrorMessage) {
			setErrorMessage(connectionErrorMessage);

			return;
		}

		addAlert({
			alertType: Alert.Types.Success,
			message: Liferay.Language.get(
				'connection-established-successfully'
			),
		});
	};

	return (
		<>
			<Form<IConnectorFormValues>
				initialValues={initialValues}
				key={JSON.stringify(dataSourceInputs)}
				onSubmit={handleSubmit}
			>
				<ConnectorDataSourceForm
					authSchemes={connector.authSchemes}
					connectorName={connector.name}
					dataSourceId={dataSourceId}
					dataSourceInputs={dataSourceInputs}
					errorMessage={errorMessage}
					isReadOnly={isConnected || !currentUser.isAdmin()}
					onDisconnect={
						isActive && currentUser.isAdmin()
							? handleDisconnect
							: undefined
					}
					providerType={dataSource.providerType}
					title={Liferay.Language.get('authentication')}
				>
					<ConnectionDetails
						connectorName={connector.name}
						dataSource={dataSource}
					/>
				</ConnectorDataSourceForm>
			</Form>

			{disconnectModal}
		</>
	);
};

export default ConnectorAuthenticationForm;
