import React from 'react';
import {ConnectorAuthScheme} from '../utils/types';
import {Option, Picker} from '@clayui/core';

interface IAuthSchemePickerProps {
	authSchemes: ConnectorAuthScheme[];
	disabled: boolean;
	onChange: (authSchemeKey: string) => void;
	value: string;
}

export const AuthSchemePicker: React.FC<IAuthSchemePickerProps> = ({
	authSchemes,
	disabled,
	onChange,
	value,
}) => (
	<div className="form-group">
		<label id="authSchemeLabel">
			{Liferay.Language.get('authentication-method')}
		</label>

		<Picker
			aria-describedby="authSchemeHelpText"
			aria-labelledby="authSchemeLabel"
			disabled={disabled}
			items={authSchemes}
			onSelectionChange={(key) => onChange(String(key))}
			selectedKey={value}
			shrink
		>
			{({key, label}) => <Option key={key}>{label}</Option>}
		</Picker>

		<div className="form-text" id="authSchemeHelpText">
			{Liferay.Language.get(
				'select-how-to-authenticate-with-this-connector'
			)}
		</div>
	</div>
);

export default AuthSchemePicker;
