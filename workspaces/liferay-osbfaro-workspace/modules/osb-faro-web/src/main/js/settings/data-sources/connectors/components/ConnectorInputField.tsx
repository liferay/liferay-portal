import Form from 'shared/components/form';
import React from 'react';
import {ConnectorInput} from '../utils/types';
import {isRequiredInputMissing} from '../utils/connectorForm';
import {sub} from 'shared/util/lang';

interface IConnectorInputFieldProps {
	authSchemeKey: string;
	disabled: boolean;
	input: ConnectorInput;
}

export const ConnectorInputField: React.FC<IConnectorInputFieldProps> = ({
	authSchemeKey,
	disabled,
	input,
}) => {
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
							'a-value-was-saved.-leave-blank-to-keep-the-stored-value'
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
