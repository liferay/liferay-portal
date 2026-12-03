/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {AIAssistant} from '@liferay/ai-hub-cell-js-components-web';

export const AI_ASSISTANT_TRIGGER_ID = 'layoutPageTemplateAIAssistantTrigger';

export const TEMPLATE_TYPES = [
	'display-page-template',
	'master',
	'page-template',
] as const;

export type TemplateType = (typeof TEMPLATE_TYPES)[number];

const ACTION_TYPES: Record<string, TemplateType> = {
	generateDisplayPageTemplateWithAI: 'display-page-template',
	generateMasterWithAI: 'master',
	generatePageTemplateWithAI: 'page-template',
};

export const CHATBOT_ERCS: Record<TemplateType, string> = {
	'display-page-template': 'L_GENERATE_DISPLAY_PAGE_TEMPLATE_CHATBOT',
	'master': 'L_GENERATE_MASTER_CHATBOT',
	'page-template': 'L_GENERATE_PAGE_TEMPLATE_CHATBOT',
};

export function getGreeting(type: TemplateType) {
	if (type === 'display-page-template') {
		return Liferay.Language.get(
			'hi-i-can-help-you-generate-display-page-templates'
		);
	}

	if (type === 'master') {
		return Liferay.Language.get('hi-i-can-help-you-generate-master-pages');
	}

	return Liferay.Language.get('hi-i-can-help-you-generate-page-templates');
}

function getInitialMessage(type: TemplateType) {
	if (type === 'display-page-template') {
		return Liferay.Language.get('generate-display-page-template');
	}

	if (type === 'master') {
		return Liferay.Language.get('generate-master-page');
	}

	return Liferay.Language.get('generate-page-template');
}

export function generateWithAI({action, ...context}: {[key: string]: string}) {
	const type = ACTION_TYPES[action];

	AIAssistant.open({
		anchorId: AI_ASSISTANT_TRIGGER_ID,
		chatbotExternalReferenceCode: CHATBOT_ERCS[type],
		context,
		defaultExpanded: true,
		greeting: getGreeting(type),
		initialMessage: getInitialMessage(type),
		instructionDefinitionScope: '',
		presentation: 'dropdown',
		pushContainer: '#main-content',
		triggerId: AI_ASSISTANT_TRIGGER_ID,
	});
}
