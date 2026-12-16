import Form from 'shared/components/form';
import React from 'react';
import {ConnectorInput} from '../utils/types';
import {isRequiredInputMissing} from '../utils/connectorForm';
import {sub} from 'shared/util/lang';

interface IConnectorInputFieldProps {
	authSchemeKey: string;
	input: ConnectorInput;
}

export const ConnectorInputField: React.FC<IConnectorInputFieldProps> = ({
	authSchemeKey,
	input,
}) => {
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
			label={input.label}
			name={`inputs.${authSchemeKey}.${input.key}`}
			placeholder={
				input.secret && input.hasValue ? '••••••••' : undefined
			}
			required={input.required}
			secondaryInfo={input.helpText}
			showSuccess={false}
			type={input.secret ? 'password' : 'text'}
			validate={validateRequiredInput}
		/>
	);
};

export default ConnectorInputField;
