import AuthSchemePicker from './AuthSchemePicker';
import ClayButton from '@clayui/button';
import ClayIcon from 'shared/components/Icon';
import ClayLink from '@clayui/link';
import ConnectorInputField from './ConnectorInputField';
import ErrorAlert from './ErrorAlert';
import Form, {validateRequired} from 'shared/components/form';
import React, {useState} from 'react';
import URLConstants from 'shared/util/url-constants';
import {Card} from 'shared/components/revamping/Card';
import {ConnectorAuthScheme, GetDataSourceInputsResponse} from '../utils/types';
import {
	findAuthScheme,
	hasMissingFields,
	IConnectorFormValues,
	withDataSourceValues,
} from '../utils/connectorForm';
import {sub} from 'shared/util/lang';
import {useFormikContext} from 'formik';

interface IConnectorDataSourceFormProps {
	authSchemes: ConnectorAuthScheme[];
	dataSourceInputs?: GetDataSourceInputsResponse;
	errorMessage?: string;
	isConnected: boolean;
	onCancel?: () => void;
	onDisconnect?: () => void;
	title: string;
}

export const ConnectorDataSourceForm: React.FC<
	IConnectorDataSourceFormProps
> = ({
	authSchemes,
	dataSourceInputs,
	errorMessage,
	isConnected,
	onCancel,
	onDisconnect,
	title,
}) => {
	const {handleSubmit, isSubmitting, setFieldValue, values} =
		useFormikContext<IConnectorFormValues>();
	const [isMissingFields, setIsMissingFields] = useState(false);

	const isEditing = !!dataSourceInputs;

	const authScheme = findAuthScheme({
		authSchemeKey: values.authScheme,
		authSchemes,
	});

	const inputs = withDataSourceValues({authScheme, dataSourceInputs});

	const alertMessage = isMissingFields
		? Liferay.Language.get(
				'please-fill-the-required-fields-before-continuing'
			)
		: errorMessage;

	const handleFormSubmit = (event: React.FormEvent<HTMLFormElement>) => {
		setIsMissingFields(hasMissingFields({inputs, values}));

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
			<Card innerPadding={false} title={title}>
				<div className="pb-4 pt-2 px-4">
					<p className="mb-2 text-5 text-secondary">
						{Liferay.Language.get(
							'to-connect-your-data-source-with-liferay-data-platform,-finish-the-configuration-below'
						)}
					</p>

					<ClayLink
						className="d-block mb-3 text-4 text-weight-semi-bold"
						decoration="underline"
						href={URLConstants.DataSourceConnection}
						target="_blank"
					>
						{Liferay.Language.get('learn-more-about-data-sources')}

						<span className="inline-item inline-item-after">
							<ClayIcon fontSize={16} symbol="shortcut" />
						</span>
					</ClayLink>

					<Form.Input
						label={Liferay.Language.get('data-source-name')}
						name="name"
						required
						showSuccess={false}
						type="text"
						validate={validateDataSourceName}
					/>
				</div>
			</Card>

			<Card
				innerPadding={false}
				title={Liferay.Language.get('connection')}
			>
				<div className="pb-4 pt-2 px-4">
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

					{inputs.map((input) => (
						<ConnectorInputField
							authSchemeKey={authScheme.key}
							input={input}
							key={`${authScheme.key}.${input.key}`}
						/>
					))}

					<ClayButton
						disabled={isSubmitting}
						displayType={isEditing ? 'primary' : 'secondary'}
						type="submit"
					>
						{isEditing
							? Liferay.Language.get('save')
							: Liferay.Language.get('connect')}
					</ClayButton>

					{onCancel && (
						<ClayButton
							borderless
							className="ml-2"
							displayType="secondary"
							onClick={onCancel}
						>
							{Liferay.Language.get('cancel')}
						</ClayButton>
					)}

					{onDisconnect && isConnected && (
						<ClayButton
							className="ml-2"
							displayType="danger"
							onClick={onDisconnect}
							outline
						>
							<ClayIcon className="mr-2" symbol="logout" />

							{Liferay.Language.get('disconnect-data-source')}
						</ClayButton>
					)}
				</div>
			</Card>
		</Form.Form>
	);
};

export default ConnectorDataSourceForm;
