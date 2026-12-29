import BaseEditPage from 'shared/components/base-edit-page';
import ClayLayout from '@clayui/layout';
import ConnectorDataSourceForm from './components/ConnectorDataSourceForm';
import DocumentTitle from 'shared/components/DocumentTitle';
import ErrorAlert from './components/ErrorAlert';
import Form from 'shared/components/form';
import Loading from 'shared/components/Loading';
import MaintenanceAlert from 'shared/components/MaintenanceAlert';
import NotificationAlertList from 'shared/components/NotificationAlertList';
import React, {useState} from 'react';
import RouteNotFound from 'shared/components/RouteNotFound';
import SyncedDataCard from './components/SyncedDataCard';
import {
	findAuthScheme,
	getInitialValues,
	IConnectorFormValues,
} from './utils/connectorForm';
import {sub} from 'shared/util/lang';
import {SyncedDataFilterValues, SyncedDataSelection} from './utils/types';
import {useConnector} from './hooks/useConnector';
import {useDataSource} from './hooks/useDataSource';
import {useDisconnectDataSource} from 'settings/components/data-source/utils';
import {useNotificationsAPI} from 'shared/hooks/useNotificationsAPI';
import {useSaveSyncedData} from './hooks/useSaveSyncedData';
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
	const [createdDataSourceId, setCreatedDataSourceId] = useState<string>();
	const [errorMessage, setErrorMessage] = useState<string>();
	const [filterValues, setFilterValues] = useState<SyncedDataFilterValues>(
		{}
	);
	const {connector, isLoadingConnector} = useConnector({
		groupId,
		providerType,
	});
	const [selection, setSelection] = useState<SyncedDataSelection>({});
	const {createConnectorDataSource} = useDataSource({groupId});
	const {disconnectModal, handleDisconnect} = useDisconnectDataSource({
		groupId,
		id: createdDataSourceId ?? '',
		onSubmit: () => Liferay.Util.navigate(dataSourcesURL),
	});
	const {hasSaveSyncedDataError, isSavingSyncedData, saveSyncedData} =
		useSaveSyncedData({groupId});
	const {isLoadingNotifications, notifications, refetchNotifications} =
		useNotificationsAPI(groupId);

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

	const handleSave = async () => {
		if (
			createdDataSourceId &&
			(await saveSyncedData({
				fieldSelectionEnabled: connector.fieldSelectionEnabled,
				filterValues,
				id: createdDataSourceId,
				selection,
			}))
		) {
			goToList();
		}
	};

	const handleSubmit = async (values: IConnectorFormValues) => {
		const authScheme = findAuthScheme({
			authSchemeKey: values.authScheme,
			authSchemes: connector.authSchemes,
		});

		try {
			const {id} = await createConnectorDataSource({
				authScheme: authScheme.key,
				channelsConfiguration: {enableAllChannels: true},
				inputs: values.inputs[authScheme.key],
				name: values.name,
				providerType,
			});

			setCreatedDataSourceId(id);
			setErrorMessage(undefined);
		}
		catch {
			setErrorMessage(
				Liferay.Language.get(
					'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
				)
			);
		}
	};

	return (
		<>
			<BaseEditPage.Toolbar
				backURL={dataSourcesURL}
				title={Liferay.Language.get('add-data-source')}
			>
				<BaseEditPage.Toolbar.Cancel href={dataSourcesURL} />

				<BaseEditPage.Toolbar.Save
					disabled={!createdDataSourceId || isSavingSyncedData}
					label={Liferay.Language.get('save')}
					onClick={handleSave}
				/>
			</BaseEditPage.Toolbar>

			<ClayLayout.ContainerFluid className="pt-4" size="md">
				<DocumentTitle
					title={`${title} - ${Liferay.Language.get('settings')}`}
				/>

				<NotificationAlertList
					groupId={groupId}
					loading={isLoadingNotifications}
					notifications={notifications}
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
						connectorName={connector.name}
						createdDataSourceId={createdDataSourceId}
						errorMessage={errorMessage}
						isReadOnly={!!createdDataSourceId}
						onDisconnect={
							createdDataSourceId ? handleDisconnect : undefined
						}
						providerType={providerType}
						title={title}
					/>
				</Form>

				{hasSaveSyncedDataError && (
					<ErrorAlert
						message={Liferay.Language.get(
							'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
						)}
					/>
				)}

				{createdDataSourceId && connector.entities.length > 0 && (
					<SyncedDataCard
						dataSourceId={createdDataSourceId}
						filterValues={filterValues}
						groupId={groupId}
						onSelectionChange={(
							newSelection: SyncedDataSelection,
							newFilterValues: SyncedDataFilterValues
						) => {
							setFilterValues(newFilterValues);
							setSelection(newSelection);
						}}
						selection={selection}
					/>
				)}

				{disconnectModal}
			</ClayLayout.ContainerFluid>
		</>
	);
};

export default ConnectorCreatePage;
