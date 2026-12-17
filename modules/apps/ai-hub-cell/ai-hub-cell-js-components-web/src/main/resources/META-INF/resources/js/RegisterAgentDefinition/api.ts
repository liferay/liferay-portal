/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {fetch} from 'frontend-js-web';

export class RegisterAgentDefinitionError extends Error {}

export async function registerAgentDefinition(
	aiHubAgentDefinitionExternalReferenceCode: string,
	portletNamespace: string,
	registerAIHubAgentDefinitionURL: string
): Promise<void> {
	const formData = new FormData();

	formData.append(
		`${portletNamespace}aiHubAgentDefinitionExternalReferenceCode`,
		aiHubAgentDefinitionExternalReferenceCode
	);

	const response = await fetch(registerAIHubAgentDefinitionURL, {
		body: formData,
		method: 'POST',
	});

	if (!response.ok) {
		throw new Error(
			`Unable to register agent definition: ${response.statusText}`
		);
	}

	const {error, errorMessage} = await response.json();

	if (errorMessage) {
		throw new RegisterAgentDefinitionError(errorMessage);
	}

	if (error) {
		throw new Error('Unable to register agent definition');
	}
}
