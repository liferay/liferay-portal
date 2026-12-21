import ConnectorMultiSelectInputField from './ConnectorMultiSelectInputField';
import Form from 'shared/components/form';
import React from 'react';
import {ConnectorInput, ConnectorInputType} from '../utils/types';
import {isRequiredInputMissing} from '../utils/connectorForm';
import {sub} from 'shared/util/lang';

interface IConnectorInputFieldProps {
	authSchemeKey: string;
	dataSourceId?: string;
	dependencies?: ConnectorInput[];
	disabled: boolean;
	input: ConnectorInput;
	providerType?: string;
}

export const ConnectorInputField: React.FC<IConnectorInputFieldProps> = ({
	authSchemeKey,
	dataSourceId,
	dependencies = [],
	disabled,
	input,
	providerType,
}) => {
	if (input.type === ConnectorInputType.MultiSelect && providerType) {
		return (
			<ConnectorMultiSelectInputField
				authSchemeKey={authSchemeKey}
				dataSourceId={dataSourceId}
				dependencies={dependencies}
				disabled={disabled}
				input={input}
				providerType={providerType}
			/>
		);
	}

	const isSavedSecret = input.secret && input.hasValue;

	const validateRequiredInput = (inputValue: string) => {
		if (!isRequiredInputMissing({input, inputValue})) {
			return undefined;
		}

		return sub(Liferay.Language.get('the-x-field-is-required'), [
			input.label,
		]);
	};

	return (
		<Form.Input
			className="connector-input-field mb-3"
			disabled={disabled}
			label={input.label}
			name={`inputs.${authSchemeKey}.${input.key}`}
			placeholder={isSavedSecret ? '••••••••' : undefined}
			required={input.required}
			secondaryInfo={
				isSavedSecret && !disabled
					? Liferay.Language.get(
							'leave-it-blank-to-keep-the-stored-value'
						)
					: input.helpText
			}
			showSuccess={false}
			type={input.secret ? 'password' : 'text'}
			validate={validateRequiredInput}
		/>
	);
};

export default ConnectorInputField;
