/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayAlert from '@clayui/alert';
import ClayForm, {ClaySelectWithOption} from '@clayui/form';
import {FieldBase} from 'frontend-js-components-web';
import {getOpener} from 'frontend-js-web';
import React, {useEffect, useState} from 'react';

import {RegisterAgentDefinitionError, registerAgentDefinition} from './api';

interface AgentDefinition {
	externalReferenceCode: string;
	title: string;
}

interface RegisterAgentDefinitionProps {
	agentDefinitions: AgentDefinition[] | null;
	portletNamespace: string;
	redirect: string;
	registerAIHubAgentDefinitionURL: string;
	submitButtonId: string;
}

export default function RegisterAgentDefinition({
	agentDefinitions,
	portletNamespace,
	redirect,
	registerAIHubAgentDefinitionURL,
	submitButtonId,
}: RegisterAgentDefinitionProps) {
	const [
		aiHubAgentDefinitionExternalReferenceCode,
		setAIHubAgentDefinitionExternalReferenceCode,
	] = useState(agentDefinitions?.[0]?.externalReferenceCode ?? '');
	const [errorMessage, setErrorMessage] = useState<string | null>(
		agentDefinitions === null
			? Liferay.Language.get('an-unexpected-error-occurred')
			: null
	);
	const [submitting, setSubmitting] = useState(false);

	const opener = getOpener();

	const disabled = !agentDefinitions?.length || submitting;

	useEffect(() => {
		const submitButton = opener.document.getElementById(submitButtonId);

		if (submitButton) {
			submitButton.disabled = disabled;
		}
	}, [disabled, opener, submitButtonId]);

	async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
		event.preventDefault();

		if (disabled) {
			return;
		}

		setErrorMessage(null);
		setSubmitting(true);

		try {
			await registerAgentDefinition(
				aiHubAgentDefinitionExternalReferenceCode,
				portletNamespace,
				registerAIHubAgentDefinitionURL
			);

			opener.Liferay.fire('closeModal', {redirect});
		}
		catch (error) {
			setErrorMessage(
				error instanceof RegisterAgentDefinitionError
					? error.message
					: Liferay.Language.get('an-unexpected-error-occurred')
			);
			setSubmitting(false);
		}
	}

	const id = `${portletNamespace}aiHubAgentDefinitionExternalReferenceCode`;

	return (
		<ClayForm className="p-3" onSubmit={handleSubmit}>
			{errorMessage && (
				<ClayAlert displayType="danger">{errorMessage}</ClayAlert>
			)}

			{agentDefinitions?.length ? (
				<FieldBase
					id={id}
					label={Liferay.Language.get('agent-name')}
					required
					tooltip={Liferay.Language.get(
						'background-runs-of-the-agent-act-as-the-service-account-created-for-it'
					)}
				>
					<ClaySelectWithOption
						aria-required="true"
						disabled={submitting}
						id={id}
						onChange={(event) =>
							setAIHubAgentDefinitionExternalReferenceCode(
								event.target.value
							)
						}
						options={agentDefinitions.map((agentDefinition) => ({
							label: agentDefinition.title,
							value: agentDefinition.externalReferenceCode,
						}))}
						required
						value={aiHubAgentDefinitionExternalReferenceCode}
					/>
				</FieldBase>
			) : (
				agentDefinitions && (
					<ClayAlert displayType="info">
						{Liferay.Language.get(
							'all-agents-are-already-registered'
						)}
					</ClayAlert>
				)
			)}
		</ClayForm>
	);
}
