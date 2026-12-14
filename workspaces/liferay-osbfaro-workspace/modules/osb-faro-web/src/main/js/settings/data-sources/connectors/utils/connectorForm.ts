import {
	AuthSchemeType,
	ConnectorAuthScheme,
	ConnectorInput,
	GetDataSourceInputsResponse,
} from './types';

export type InputValues = Record<string, string>;

export interface IConnectorFormValues {
	authScheme: string;
	inputs: Record<string, InputValues>;
	name: string;
}

export const findAuthScheme = (
	authSchemes: ConnectorAuthScheme[],
	key: string
): ConnectorAuthScheme => {
	const authScheme = authSchemes.find((authScheme) => authScheme.key === key);

	if (!authScheme) {
		throw new Error(`Unknown auth scheme ${key}`);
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

export const withDataSourceValues = (
	authScheme: ConnectorAuthScheme,
	dataSourceInputs?: GetDataSourceInputsResponse
): ConnectorInput[] => {
	if (dataSourceInputs?.authScheme !== authScheme.key) {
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

const getInitialInputValues = (
	authScheme: ConnectorAuthScheme,
	dataSourceInputs?: GetDataSourceInputsResponse
): InputValues => {
	const inputs = withDataSourceValues(authScheme, dataSourceInputs);

	return Object.fromEntries(
		inputs.map(({key, secret, value}) => [key, secret ? '' : value ?? ''])
	);
};

export const getInitialValues = (
	authSchemes: ConnectorAuthScheme[],
	connectorName: string,
	dataSourceInputs?: GetDataSourceInputsResponse
): IConnectorFormValues => {
	const inputs = Object.fromEntries(
		authSchemes.map((authScheme) => [
			authScheme.key,
			getInitialInputValues(authScheme, dataSourceInputs),
		])
	);

	return {
		authScheme:
			dataSourceInputs?.authScheme ?? getDefaultAuthScheme(authSchemes),
		inputs,
		name: dataSourceInputs?.name ?? connectorName,
	};
};

export const getChangedInputs = (
	inputs: ConnectorInput[],
	initialValues: InputValues,
	values: InputValues
): InputValues => {
	const changedInputs = inputs.filter(({key, secret}) => {
		if (secret) {
			return values[key] !== '';
		}

		return values[key] !== initialValues[key];
	});

	return Object.fromEntries(changedInputs.map(({key}) => [key, values[key]]));
};

export const isMissing = (input: ConnectorInput, value?: string): boolean => {
	if (!input.required || input.hasValue) {
		return false;
	}

	return !value?.trim();
};

export const hasMissingFields = (
	values: IConnectorFormValues,
	inputs: ConnectorInput[]
): boolean => {
	if (!values.name.trim()) {
		return true;
	}

	const inputValues = values.inputs[values.authScheme];

	return inputs.some((input) => isMissing(input, inputValues[input.key]));
};
