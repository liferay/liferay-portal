import AuthSchemePicker from './AuthSchemePicker';
import ClayButton from '@clayui/button';
import ClayIcon from 'shared/components/Icon';
import ClayLabel from '@clayui/label';
import ClayLoadingIndicator from '@clayui/loading-indicator';
import ConnectedDataSource from './ConnectedDataSource';
import ConnectorInputField from './ConnectorInputField';
import DataSourceConnectionIntro from './DataSourceConnectionIntro';
import ErrorAlert from './ErrorAlert';
import Form, {validateRequired} from 'shared/components/form';
import React, {useState} from 'react';
import {Card} from 'shared/components/revamping/Card';
import {ConnectorAuthScheme} from '../utils/types';
import {
	findAuthScheme,
	getMissingFieldLabels,
	IConnectorFormValues,
	withDataSourceValues,
} from '../utils/connectorForm';
import {GetDataSourceInputsResponse} from '../queries/fetchDataSourceInputs';
import {sub} from 'shared/util/lang';
import {useFormikContext} from 'formik';

interface IConnectorDataSourceFormProps {
	authSchemes: ConnectorAuthScheme[];
	children?: React.ReactNode;
	connectorName: string;
	createdDataSourceId?: string;
	dataSourceInputs?: GetDataSourceInputsResponse;
	errorMessage?: string;
	isConnected: boolean;
	onDisconnect?: () => void;
	title: string;
}

export const ConnectorDataSourceForm: React.FC<
	IConnectorDataSourceFormProps
> = ({
	authSchemes,
	children,
	connectorName,
	createdDataSourceId,
	dataSourceInputs,
	errorMessage,
	isConnected,
	onDisconnect,
	title,
}) => {
	const {handleSubmit, isSubmitting, setFieldValue, values} =
		useFormikContext<IConnectorFormValues>();
	const [missingFieldLabels, setMissingFieldLabels] = useState<string[]>([]);

	const isEditing = !!dataSourceInputs;

	const authScheme = findAuthScheme({
		authSchemeKey: values.authScheme,
		authSchemes,
	});

	const inputs = withDataSourceValues({authScheme, dataSourceInputs});

	const alertMessage = missingFieldLabels.length
		? (sub(
				Liferay.Language.get(
					'fill-in-these-required-fields-before-continuing-x'
				),
				[missingFieldLabels.join(', ')]
			) as string)
		: errorMessage;

	const handleFormSubmit = (event: React.FormEvent<HTMLFormElement>) => {
		setMissingFieldLabels(getMissingFieldLabels({inputs, values}));

		handleSubmit(event);
	};

	const validateDataSourceName = (dataSourceName: string) =>
		validateRequired(
			dataSourceName,
			sub(Liferay.Language.get('the-x-field-is-required'), [
				Liferay.Language.get('data-source-name'),
			]) as string
		);

	return (
		<Form.Form onSubmit={handleFormSubmit}>
			{!isEditing && (
				<Card
					innerPadding={false}
					label={
						createdDataSourceId && (
							<ClayLabel displayType="success">
								{Liferay.Language.get('active')}
							</ClayLabel>
						)
					}
					title={title}
				>
					<div className="pb-4 pt-2 px-4">
						<DataSourceConnectionIntro
							message={Liferay.Language.get(
								'to-connect-your-data-source-with-liferay-data-platform,-finish-the-configuration-below'
							)}
						/>

						<Form.Input
							disabled={!!createdDataSourceId}
							label={Liferay.Language.get('data-source-name')}
							name="name"
							required
							showSuccess={false}
							type="text"
							validate={validateDataSourceName}
						/>
					</div>
				</Card>
			)}

			<Card
				innerPadding={false}
				title={isEditing ? title : Liferay.Language.get('connection')}
			>
				<div className="pb-4 pt-2 px-4">
					{children}

					{authSchemes.length > 1 && (
						<AuthSchemePicker
							authSchemes={authSchemes}
							disabled={isConnected}
							onChange={(authSchemeKey) =>
								setFieldValue('authScheme', authSchemeKey)
							}
							value={values.authScheme}
						/>
					)}

					{alertMessage && <ErrorAlert message={alertMessage} />}

					{createdDataSourceId ? (
						<ConnectedDataSource
							connectorName={connectorName}
							dataSourceId={createdDataSourceId}
						/>
					) : (
						inputs.map((input) => (
							<ConnectorInputField
								authSchemeKey={authScheme.key}
								disabled={isConnected}
								input={input}
								key={`${authScheme.key}.${input.key}`}
							/>
						))
					)}

					{!isConnected && (
						<ClayButton
							disabled={isSubmitting}
							displayType="secondary"
							type="submit"
						>
							{isSubmitting && (
								<span className="inline-item inline-item-before">
									<ClayLoadingIndicator
										displayType="secondary"
										size="sm"
									/>
								</span>
							)}

							{isSubmitting
								? Liferay.Language.get('connecting')
								: Liferay.Language.get('connect')}
						</ClayButton>
					)}

					{onDisconnect && (
						<ClayButton
							className={isConnected ? undefined : 'ml-2'}
							displayType="danger"
							onClick={onDisconnect}
							outline
						>
							<ClayIcon className="mr-2" symbol="logout" />

							{Liferay.Language.get('disconnect')}
						</ClayButton>
					)}
				</div>
			</Card>
		</Form.Form>
	);
};

export default ConnectorDataSourceForm;
