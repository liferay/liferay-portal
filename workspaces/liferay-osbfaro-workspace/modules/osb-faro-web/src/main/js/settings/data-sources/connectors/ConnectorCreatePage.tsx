import BaseEditPage from 'shared/components/base-edit-page';
import ClayLayout from '@clayui/layout';
import ConnectorDataSourceForm from './components/ConnectorDataSourceForm';
import DocumentTitle from 'shared/components/DocumentTitle';
import Form from 'shared/components/form';
import Loading from 'shared/components/Loading';
import MaintenanceAlert from 'shared/components/MaintenanceAlert';
import NotificationAlertList, {
	useNotificationsAPI,
} from 'shared/components/NotificationAlertList';
import React, {useState} from 'react';
import RouteNotFound from 'shared/components/RouteNotFound';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {
	findAuthScheme,
	getInitialValues,
	IConnectorFormValues,
} from './utils/connectorForm';
import {sub} from 'shared/util/lang';
import {useConnector} from './hooks/useConnector';
import {useDataSource} from './hooks/useDataSource';
import {usePageConfig} from 'shared/context/pageConfig';

interface IConnectorCreatePageProps {
	groupId: string;
	providerType: string;
}

export const ConnectorCreatePage: React.FC<IConnectorCreatePageProps> = ({
	groupId,
	providerType,
}) => {
	const {dataSourcesURL} = usePageConfig();
	const [errorMessage, setErrorMessage] = useState<string>();
	const {connector, isLoadingConnector} = useConnector({
		groupId,
		providerType,
	});
	const {createConnectorDataSource} = useDataSource({groupId});
	const {
		data: notifications,
		loading: isLoadingNotifications,
		refetch: refetchNotifications,
	} = useNotificationsAPI(groupId);

	if (isLoadingConnector) {
		return <Loading />;
	}

	if (!connector) {
		return <RouteNotFound />;
	}

	const title = sub(Liferay.Language.get('add-x'), [
		connector.name,
	]) as string;

	const goToList = () => {
		Liferay.Util.navigate(dataSourcesURL);
	};

	const handleSubmit = async (values: IConnectorFormValues) => {
		const authScheme = findAuthScheme({
			authSchemeKey: values.authScheme,
			authSchemes: connector.authSchemes,
		});

		try {
			await createConnectorDataSource({
				authScheme: authScheme.key,
				inputs: values.inputs[authScheme.key],
				name: values.name,
				providerType,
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

		addAlert({
			alertType: Alert.Types.Success,
			message: Liferay.Language.get(
				'connection-established-successfully'
			),
		});

		goToList();
	};

	return (
		<>
			<BaseEditPage.Toolbar
				backURL={dataSourcesURL}
				title={Liferay.Language.get('add-data-source')}
			>
				<BaseEditPage.Toolbar.Cancel href={dataSourcesURL} />

				<BaseEditPage.Toolbar.Save
					disabled
					label={Liferay.Language.get('save')}
				/>
			</BaseEditPage.Toolbar>

			<ClayLayout.ContainerFluid className="pt-4" size="md">
				<DocumentTitle
					title={`${title} - ${Liferay.Language.get('settings')}`}
				/>

				<NotificationAlertList
					data={notifications}
					groupId={groupId}
					loading={isLoadingNotifications}
					refetch={refetchNotifications}
				/>

				<MaintenanceAlert />

				<Form<IConnectorFormValues>
					initialValues={getInitialValues({
						authSchemes: connector.authSchemes,
						name: connector.name,
					})}
					onSubmit={handleSubmit}
				>
					<ConnectorDataSourceForm
						authSchemes={connector.authSchemes}
						errorMessage={errorMessage}
						isConnected={false}
						title={title}
					/>
				</Form>
			</ClayLayout.ContainerFluid>
		</>
	);
};

export default ConnectorCreatePage;
