/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import getModelParameterValueError from './getModelParameterValueError';
import getModelParameters from './getModelParameters';

export default async function getInvalidParameters(elements, languageId) {
	const modelParametersMap = new Map();

	for (const element of elements) {
		const modelProvider = element.data?.modelProvider;
		const parameters = element.data?.parameters ?? [];

		if (!modelProvider || !parameters.length) {
			continue;
		}

		if (!modelParametersMap.has(modelProvider)) {
			modelParametersMap.set(
				modelProvider,
				await getModelParameters(modelProvider)
			);
		}

		const modelParameters = modelParametersMap.get(modelProvider);

		for (const parameter of parameters) {
			if (!parameter) {
				continue;
			}

			const {name, value} = parameter;

			const modelParameter = modelParameters.find(
				(currentModelParameter) => currentModelParameter.name === name
			);

			if (
				modelParameter &&
				getModelParameterValueError(modelParameter, value)
			) {
				return {
					label: element.data?.label?.[languageId] || element.id,
					name,
					value,
				};
			}
		}
	}

	return null;
}
