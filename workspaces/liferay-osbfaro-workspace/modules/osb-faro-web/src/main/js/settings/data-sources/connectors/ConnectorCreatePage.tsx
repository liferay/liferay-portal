import BaseEditPage from 'shared/components/base-edit-page';
import BasePage from 'settings/components/base-page/BasePage';
import ConnectorDataSourceForm from './components/ConnectorDataSourceForm';
import Form from 'shared/components/form';
import Loading from 'shared/components/Loading';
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
import {useConnector, useDataSource} from './hooks';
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

	if (isLoadingConnector) {
		return <Loading />;
	}

	if (!connector) {
		return <RouteNotFound />;
	}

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

			<BasePage
				pageTitle={sub(Liferay.Language.get('add-x'), [connector.name])}
			>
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
						errorMessage={errorMessage}
						isConnected={false}
					/>
				</Form>
			</BasePage>
		</>
	);
};

export default ConnectorCreatePage;
