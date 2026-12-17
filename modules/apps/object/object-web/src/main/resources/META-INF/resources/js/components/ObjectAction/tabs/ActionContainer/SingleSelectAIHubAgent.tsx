/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Option, Text} from '@clayui/core';
import ClayLabel from '@clayui/label';
import {SingleSelect} from '@liferay/object-js-components-web';
import React, {useMemo} from 'react';

import {ActionError} from '../../ObjectActionContainer';
import {getAIHubAgentPredefinedValues} from './getAIHubAgentPredefinedValues';

interface SingleSelectAIHubAgentProps {
	aiHubAgentDefinitions: AIHubAgentDefinition[];
	errors: ActionError;
	setValues: (values: Partial<ObjectAction>) => void;
	values: Partial<ObjectAction>;
}

type AIHubAgentOption = {
	description?: string;
	label: string;
	system?: boolean;
	value: string;
};

export function SingleSelectAIHubAgent({
	aiHubAgentDefinitions,
	errors,
	setValues,
	values,
}: SingleSelectAIHubAgentProps) {
	const agentDefinitionExternalReferenceCode =
		values.parameters?.agentDefinitionExternalReferenceCode;

	const aiHubAgentOptions = useMemo(
		() =>
			aiHubAgentDefinitions.map(
				({description, externalReferenceCode, system, title}) => ({
					description,
					label: title,
					system,
					value: externalReferenceCode,
				})
			),
		[aiHubAgentDefinitions]
	);

	const aiHubAgentDefinitionMissing =
		!!agentDefinitionExternalReferenceCode &&
		!aiHubAgentDefinitions.some(
			({externalReferenceCode}) =>
				externalReferenceCode === agentDefinitionExternalReferenceCode
		);

	return (
		<>
			<span className="text-lowercase">
				{Liferay.Language.get('with')}
			</span>

			<SingleSelect<AIHubAgentOption>
				disabled={values.system || !aiHubAgentOptions.length}
				error={
					errors.agentDefinitionExternalReferenceCode ??
					(aiHubAgentDefinitionMissing
						? Liferay.Language.get(
								'the-selected-agent-is-no-longer-available.-please-choose-another-agent'
							)
						: undefined)
				}
				items={aiHubAgentOptions}
				onSelectionChange={(value) => {
					if (value === agentDefinitionExternalReferenceCode) {
						return;
					}

					const aiHubAgentDefinition = aiHubAgentDefinitions.find(
						({externalReferenceCode}) =>
							externalReferenceCode === value
					);

					if (!aiHubAgentDefinition) {
						return;
					}

					setValues({
						parameters: {
							...values.parameters,
							agentDefinitionExternalReferenceCode:
								aiHubAgentDefinition.externalReferenceCode,
							predefinedValues:
								getAIHubAgentPredefinedValues(
									aiHubAgentDefinition
								),
						},
					});
				}}
				placeholder={
					aiHubAgentOptions.length
						? Liferay.Language.get('choose-an-agent')
						: Liferay.Language.get('no-agents-were-found')
				}
				required
				selectedKey={agentDefinitionExternalReferenceCode}
			>
				{(item) => (
					<Option key={item.value} textValue={item.label}>
						<div className="lfr-objects__object-action-builder-when-option">
							<Text size={3} weight="semi-bold">
								{item.label}
							</Text>

							<Text aria-hidden color="secondary" size={2}>
								{item.description}
							</Text>

							{item.system ? (
								<ClayLabel
									className="align-self-start mt-1"
									displayType="info"
								>
									{Liferay.Language.get(
										'provided-by-liferay'
									)}
								</ClayLabel>
							) : (
								<ClayLabel
									className="align-self-start mt-1"
									displayType="secondary"
								>
									{Liferay.Language.get('custom')}
								</ClayLabel>
							)}
						</div>
					</Option>
				)}
			</SingleSelect>
		</>
	);
}
