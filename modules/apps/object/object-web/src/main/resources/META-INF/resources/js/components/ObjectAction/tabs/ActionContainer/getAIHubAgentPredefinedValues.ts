/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {defaultLanguageId} from '../../../../utils/constants';

/**
 * Returns one predefined value per input of the AI Hub agent, in the agent's
 * order. An input keeps its saved predefined value, and an input without one
 * gets an empty value. Saved predefined values of inputs the agent no longer
 * has are left out.
 */
export function getAIHubAgentPredefinedValues(
	aiHubAgentDefinition: AIHubAgentDefinition,
	predefinedValues: PredefinedValue[] = []
): PredefinedValue[] {
	return (aiHubAgentDefinition.inputVariables ?? []).map(
		({name}) =>
			predefinedValues.find(
				(predefinedValue) => predefinedValue.name === name
			) ?? {
				businessType: 'Text',
				inputAsValue: false,
				label: {[defaultLanguageId]: name},
				name,
				value: '',
			}
	);
}
