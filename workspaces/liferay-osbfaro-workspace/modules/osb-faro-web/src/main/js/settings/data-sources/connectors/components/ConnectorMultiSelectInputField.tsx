import ClayMultiSelect from '@clayui/multi-select';
import Form from 'shared/components/form';
import Loading, {Align} from 'shared/components/Loading';
import React, {useState} from 'react';
import {ConnectorInput} from '../utils/types';
import {
	IConnectorFormValues,
	joinInputValues,
	splitInputValue,
} from '../utils/connectorForm';
import {Item} from '@clayui/multi-select/lib/types';
import {sub} from 'shared/util/lang';
import {useConnectorInputOptions} from '../hooks/useConnectorInputOptions';
import {useFormikContext} from 'formik';
import {usePageConfig} from 'shared/context/pageConfig';

interface IConnectorMultiSelectInputFieldProps {
	authSchemeKey: string;
	dataSourceId?: string;
	dependencies: ConnectorInput[];
	disabled: boolean;
	input: ConnectorInput;
	providerType: string;
}

export const ConnectorMultiSelectInputField: React.FC<
	IConnectorMultiSelectInputFieldProps
> = ({
	authSchemeKey,
	dataSourceId,
	dependencies,
	disabled,
	input,
	providerType,
}) => {
	const {groupId} = usePageConfig();
	const {setFieldValue, values} = useFormikContext<IConnectorFormValues>();
	const [inputValue, setInputValue] = useState('');

	const inputValues = values.inputs[authSchemeKey] ?? {};

	const dependencyValues = Object.fromEntries(
		dependencies.map(({key}) => [key, inputValues[key] ?? ''])
	);

	const isWaitingForDependencies =
		!dataSourceId &&
		Object.values(dependencyValues).some((value) => !value);

	const {hasOptionsError, isLoadingOptions, options} =
		useConnectorInputOptions({
			dataSourceId,
			groupId,
			inputKey: input.key,
			inputs: dependencyValues,
			providerType,
			skipRequest: isWaitingForDependencies,
		});

	const name = `inputs.${authSchemeKey}.${input.key}`;

	const selectedValues = splitInputValue(inputValues[input.key]);

	const isEnteringValues =
		!isLoadingOptions &&
		(hasOptionsError || (!!options && !options.length));

	const getHelpText = () => {
		if (isWaitingForDependencies) {
			return sub(Liferay.Language.get('fill-in-x-to-see-the-options'), [
				dependencies.map(({label}) => label).join(', '),
			]) as string;
		}

		if (isEnteringValues) {
			return Liferay.Language.get(
				'no-options-are-available.-enter-each-value-and-press-enter'
			);
		}

		return input.helpText;
	};

	const helpText = getHelpText();

	const sourceItems = options ?? [];

	return (
		<div className="connector-input-field form-group mb-3">
			<Form.Label htmlFor={name} required={input.required}>
				{input.label}

				{isLoadingOptions && <Loading align={Align.Right} />}
			</Form.Label>

			{helpText && (
				<Form.Label className="font-weight-normal" htmlFor={name}>
					<p>{helpText}</p>
				</Form.Label>
			)}

			<ClayMultiSelect
				allowsCustomLabel={isEnteringValues}
				clearAllTitle={Liferay.Language.get('clear-all')}
				closeButtonAriaLabel={Liferay.Language.get('remove-x')}
				disabled={
					disabled || isWaitingForDependencies || isLoadingOptions
				}
				id={name}
				items={selectedValues.map((value) => ({
					label:
						sourceItems.find((option) => option.value === value)
							?.label ?? value,
					value,
				}))}
				key={sourceItems.map(({value}) => value).join(',')}
				onChange={setInputValue}
				onItemsChange={(items: Item[]) => {
					setInputValue('');

					setFieldValue(
						name,
						joinInputValues(items.map(({value}) => String(value)))
					);
				}}
				placeholder={
					selectedValues.length
						? undefined
						: Liferay.Language.get('select')
				}
				sourceItems={sourceItems}
				value={inputValue}
			/>
		</div>
	);
};

export default ConnectorMultiSelectInputField;
