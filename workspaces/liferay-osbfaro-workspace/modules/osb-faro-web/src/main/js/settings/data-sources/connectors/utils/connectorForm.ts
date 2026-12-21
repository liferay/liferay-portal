import {AuthSchemeType, ConnectorAuthScheme, ConnectorInput} from './types';
import {GetDataSourceInputsResponse} from '../queries/fetchDataSourceInputs';

export type InputValues = Record<string, string>;

export interface IConnectorFormValues {
	authScheme: string;
	inputs: Record<string, InputValues>;
	name: string;
}

export const findAuthScheme = ({
	authSchemeKey,
	authSchemes,
}: {
	authSchemeKey: string;
	authSchemes: ConnectorAuthScheme[];
}): ConnectorAuthScheme => {
	const authScheme = authSchemes.find(({key}) => key === authSchemeKey);

	if (!authScheme) {
		throw new Error(`Unknown auth scheme ${authSchemeKey}`);
	}

	return authScheme;
};

export const getDefaultAuthScheme = (
	authSchemes: ConnectorAuthScheme[]
): string => {
	const oAuthScheme = authSchemes.find(
		({type}) => type === AuthSchemeType.OAuthAuthorizationCode
	);

	return (oAuthScheme ?? authSchemes[0]).key;
};

export const withDataSourceValues = ({
	authScheme,
	dataSourceInputs,
}: {
	authScheme: ConnectorAuthScheme;
	dataSourceInputs?: GetDataSourceInputsResponse;
}): ConnectorInput[] => {
	if (dataSourceInputs?.authScheme.key !== authScheme.key) {
		return authScheme.inputs;
	}

	return authScheme.inputs.map((input) => {
		const dataSourceInput = dataSourceInputs.inputs.find(
			({key}) => key === input.key
		);

		if (!dataSourceInput) {
			return input;
		}

		return {
			...input,
			hasValue: dataSourceInput.hasValue,
			value: dataSourceInput.value,
		};
	});
};

const getInitialInputValues = ({
	authScheme,
	dataSourceInputs,
}: {
	authScheme: ConnectorAuthScheme;
	dataSourceInputs?: GetDataSourceInputsResponse;
}): InputValues => {
	const inputs = withDataSourceValues({authScheme, dataSourceInputs});

	return Object.fromEntries(
		inputs.map(({key, secret, value}) => [key, secret ? '' : value ?? ''])
	);
};

export const getInitialValues = ({
	authSchemes,
	dataSourceInputs,
	name,
}: {
	authSchemes: ConnectorAuthScheme[];
	dataSourceInputs?: GetDataSourceInputsResponse;
	name: string;
}): IConnectorFormValues => {
	const inputs = Object.fromEntries(
		authSchemes.map((authScheme) => [
			authScheme.key,
			getInitialInputValues({authScheme, dataSourceInputs}),
		])
	);

	return {
		authScheme:
			dataSourceInputs?.authScheme.key ??
			getDefaultAuthScheme(authSchemes),
		inputs,
		name,
	};
};

export const getChangedInputs = ({
	initialInputValues,
	inputValues,
	inputs,
}: {
	initialInputValues: InputValues;
	inputs: ConnectorInput[];
	inputValues: InputValues;
}): InputValues => {
	const changedInputs = inputs.filter(({key, secret}) => {
		if (secret) {
			return inputValues[key] !== '';
		}

		return inputValues[key] !== initialInputValues[key];
	});

	return Object.fromEntries(
		changedInputs.map(({key}) => [key, inputValues[key]])
	);
};

export const isRequiredInputMissing = ({
	input,
	inputValue,
}: {
	input: ConnectorInput;
	inputValue?: string;
}): boolean => {
	if (!input.required || input.hasValue) {
		return false;
	}

	return !inputValue?.trim();
};

export const getMissingFieldLabels = ({
	inputs,
	values,
}: {
	inputs: ConnectorInput[];
	values: IConnectorFormValues;
}): string[] => {
	const inputValues = values.inputs[values.authScheme];

	const missingInputLabels = inputs
		.filter((input) =>
			isRequiredInputMissing({input, inputValue: inputValues[input.key]})
		)
		.map(({label}) => label);

	if (!values.name.trim()) {
		return [
			Liferay.Language.get('data-source-name'),
			...missingInputLabels,
		];
	}

	return missingInputLabels;
};

export const joinInputValues = (values: string[]): string =>
	Array.from(
		new Set(values.map((value) => value.trim()).filter(Boolean))
	).join(',');

export const splitInputValue = (value?: string): string[] =>
	(value ?? '')
		.split(',')
		.map((item) => item.trim())
		.filter(Boolean);
