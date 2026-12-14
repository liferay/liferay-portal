import Form from 'shared/components/form';
import React from 'react';
import {ConnectorInput} from '../utils/types';
import {isMissing} from '../utils/connectorForm';
import {sub} from 'shared/util/lang';

interface IConnectorInputFieldProps {
	authSchemeKey: string;
	input: ConnectorInput;
}

export const ConnectorInputField: React.FC<IConnectorInputFieldProps> = ({
	authSchemeKey,
	input,
}) => {
	const validate = (value: string) => {
		if (!isMissing(input, value)) {
			return undefined;
		}

		return sub(Liferay.Language.get('the-x-field-is-required'), [
			input.label,
		]);
	};

	return (
		<Form.Input
			label={input.label}
			name={`inputs.${authSchemeKey}.${input.key}`}
			placeholder={
				input.secret && input.hasValue ? '••••••••' : undefined
			}
			required={input.required}
			secondaryInfo={input.helpText}
			type={input.secret ? 'password' : 'text'}
			validate={validate}
		/>
	);
};

export default ConnectorInputField;
