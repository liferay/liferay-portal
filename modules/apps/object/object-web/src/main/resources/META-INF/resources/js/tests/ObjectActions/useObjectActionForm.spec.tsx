/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, renderHook} from '@testing-library/react-hooks';
import React from 'react';

import {useObjectActionForm} from '../../components/ObjectAction/useObjectActionForm';

jest.mock('@liferay/object-js-components-web', () => ({
	...jest.requireActual('@liferay/object-js-components-web'),
	openToast: jest.fn(),
}));

describe('The useObjectActionForm hook should', () => {
	it('block saving an action whose AI Hub agent is no longer available', () => {
		const onSubmit = jest.fn();

		const {result} = renderHook(() =>
			useObjectActionForm({
				aiHubAgentDefinitions: [
					{
						description:
							'Fixes the spelling and grammar of a text.',
						externalReferenceCode: 'fix-spelling',
						inputVariables: [{name: 'text'}],
						system: true,
						title: 'Fix Spelling and Grammar',
					},
				],
				initialValues: {
					label: {en_US: 'Summarize'},
					name: 'summarize',
					objectActionExecutorKey: 'ai-hub-agent',
					objectActionTriggerKey: 'onAfterAdd',
					parameters: {
						agentDefinitionExternalReferenceCode:
							'deactivated-agent',
						predefinedValues: [],
					},
				},
				onSubmit,
			})
		);

		act(() => {
			result.current.handleSubmit({
				preventDefault: () => {},
			} as React.FormEvent<HTMLFormElement>);
		});

		expect(onSubmit).not.toHaveBeenCalled();
		expect(result.current.errors.agentDefinitionExternalReferenceCode).toBe(
			'the-selected-agent-is-no-longer-available.-please-choose-another-agent'
		);
	});
});
